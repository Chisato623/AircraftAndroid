package com.example.aircraftandroid;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.view.View;
import android.view.Gravity;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.WindowManager;
import android.widget.*;
import android.text.InputType;
import android.util.Log;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import edu.hitsz.application.HexUpgrade;
import edu.hitsz.application.ImageManager;
import java.util.List;
import edu.hitsz.net.GameClient;
import edu.hitsz.net.Message;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

public final class MainActivity extends AppCompatActivity {
    private static final String VOLUME_PREFERENCE = "volume_percent";
    private static final String SHOW_STATS = "show_stats";
    private static final int MAX_VOLUME_PERCENT = 100;
    private FrameLayout container;
    private AudioManager audio;
    private BaseGame gameView;
    private TitleMenu title;
    private LaunchTransition launch;
    private AlertDialog dialog;
    private TextView matchStatus;
    private boolean foreground;
    private int selectedDifficulty;
    private GameClient client;
    private RoomLobby lobby;
    private int session, rivalId, rivalScore, secondsLeft;
    private boolean rivalFinished;
    private final ActivityResultLauncher<String> networkPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) showLobby();
                else Toast.makeText(this, "连接局域网服务器需要本地网络权限", Toast.LENGTH_LONG).show();
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        ImageManager.initialize(getResources());
        int legacyVolume = getPreferences(MODE_PRIVATE).getBoolean("muted", false) ? 0 : MAX_VOLUME_PERCENT;
        int savedVolume = getPreferences(MODE_PRIVATE).getInt(VOLUME_PREFERENCE, legacyVolume);
        audio = new AudioManager(this, savedVolume / (float) MAX_VOLUME_PERCENT);
        selectedDifficulty = state == null ? getPreferences(MODE_PRIVATE).getInt("difficulty", 0) : state.getInt("difficulty", 0);
        container = new FrameLayout(this);
        container.setBackgroundColor(0xFF071019);
        ViewCompat.setOnApplyWindowInsetsListener(container, (view, insets) -> {
            int types = WindowInsetsCompat.Type.displayCutout();
            if (gameView == null) types |= WindowInsetsCompat.Type.systemBars();
            Insets bars = insets.getInsets(types);
            if (launch != null) launch.alignMenu(bars.left, bars.top);
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        setContentView(container);
        ViewCompat.requestApplyInsets(container);
        showMenu();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (gameView != null && !gameView.isOver()) showPause();
                else if (gameView != null) showMenu();
                else finish();
            }
        });
    }

    int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    void showMenu() {
        finishLaunch();
        session++;
        closeLobby();
        if (client != null) client.close();
        client = null;
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        gameView = null;
        WindowCompat.getInsetsController(getWindow(), container).show(WindowInsetsCompat.Type.systemBars());
        ViewCompat.requestApplyInsets(container);
        audio.stopMusic();
        if (foreground) audio.resume();
        container.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        TitleMenu.Option start = new TitleMenu.Option(this, "经典模式");
        start.setOnClickListener(v -> startGame(false));
        TitleMenu.Option hex = new TitleMenu.Option(this, "海克斯模式");
        hex.setOnClickListener(v -> startGame(true));
        TitleMenu.Option online = new TitleMenu.Option(this, "联机对战");
        online.setContentDescription("联机对战与云排行榜");
        online.setOnClickListener(v -> {
            if (android.os.Build.VERSION.SDK_INT >= 37)
                networkPermission.launch(android.Manifest.permission.ACCESS_LOCAL_NETWORK);
            else showLobby();
        });
        TitleMenu.Option board = new TitleMenu.Option(this, "排行榜");
        board.setOnClickListener(v -> showLeaderboard());
        LinearLayout settings = new LinearLayout(this);
        settings.setOrientation(LinearLayout.VERTICAL);
        String[] names = {"简单", "普通", "困难"};
        settings.setPadding(dp(12), 0, dp(12), 0);
        ArcadeSettings.Label difficulty = new ArcadeSettings.Label(this, "难度", ArcadeSettings.IVORY);
        difficulty.setValue(names[selectedDifficulty]);
        difficulty.setFocusable(true);
        difficulty.setOnClickListener(v -> {
            selectedDifficulty = (selectedDifficulty + 1) % names.length;
            difficulty.setValue(names[selectedDifficulty]);
            getPreferences(MODE_PRIVATE).edit().putInt("difficulty", selectedDifficulty).apply();
        });
        settings.addView(difficulty, new LinearLayout.LayoutParams(-1, dp(48)));
        addVolumeControl(settings);
        title = new TitleMenu(this, settings, start, hex, online, board);
        scroll.addView(title, new ScrollView.LayoutParams(-1, -2));
        container.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
    }

    LinearLayout settingsPanel(String title) {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackgroundColor(0xFF080D26);
        panel.setPadding(dp(32), dp(14), dp(32), dp(14));
        panel.addView(new ArcadeSettings.Label(this, title, ArcadeSettings.IVORY),
                new LinearLayout.LayoutParams(-1, dp(48)));
        View rule = new View(this);
        rule.setBackgroundColor(0xFF394874);
        panel.addView(rule, new LinearLayout.LayoutParams(-1, dp(2)));
        return panel;
    }

    private void addVolumeControl(LinearLayout parent) {
        int percent = Math.round(audio.getVolume() * MAX_VOLUME_PERCENT);
        ArcadeSettings.Label label = new ArcadeSettings.Label(this, "音量", ArcadeSettings.IVORY);
        label.setValue(percent + "%");
        parent.addView(label, new LinearLayout.LayoutParams(-1, dp(32)));
        SeekBar volume = new ArcadeSettings.Meter(this);
        volume.setContentDescription("游戏音量");
        volume.setMax(MAX_VOLUME_PERCENT);
        volume.setProgress(percent);
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                label.setValue(value + "%");
                if (fromUser) {
                    audio.setVolume(value / (float) MAX_VOLUME_PERCENT);
                    getPreferences(MODE_PRIVATE).edit().putInt(VOLUME_PREFERENCE, value).apply();
                }
            }

            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        parent.addView(volume, new LinearLayout.LayoutParams(-1, dp(48)));
    }

    private void closeLobby() {
        if (lobby != null) lobby.close();
        lobby = null;
    }

    private void showLobby() {
        closeLobby();
        lobby = new RoomLobby(this);
        lobby.open();
    }

    void returnToLobby() {
        showMenu();
        showLobby();
    }

    void useRoomClient(GameClient roomClient) {
        client = roomClient;
    }

    void startRoomRound(Message start) {
        rivalId = start.get(0);
        secondsLeft = start.get(1);
        rivalScore = 0;
        rivalFinished = false;
        startGame(false, start.get(2), start.get(3));
        updateMatchHud();
    }

    void stopRoomRound() {
        session++;
        if (gameView != null) gameView.pauseGame();
        audio.stopMusic();
    }

    void connectCloud(String host, int player, boolean ranking) {
        closeLobby();
        dismissDialog();
        if (ranking) startActivity(new Intent(this, LeaderboardActivity.class).putExtra("host", host));
        else match(host, player);
    }

    private void match(String host, int player) {
        dismissDialog();
        dialog = new AlertDialog.Builder(this).setTitle("玩家 " + player)
                .setMessage("正在连接服务器…").setCancelable(false)
                .setNegativeButton("取消匹配", (d, w) -> showMenu()).show();
        int current = ++session;
        client = new GameClient(event -> runOnUiThread(() -> {
            if (current == session && !isFinishing() && !isDestroyed()) handleNetwork(event);
        }));
        client.start(host, Message.PORT, new Message(Message.Type.JOIN, player));
    }

    void handleNetwork(Message event) {
        switch (event.type) {
            case WAIT: dialog.setMessage("连接成功，正在等待另一位玩家…"); return;
            case START:
                rivalId = event.get(0);
                secondsLeft = event.get(1);
                rivalScore = 0;
                rivalFinished = false;
                startGame(false);
                break;
            case SCORE: case FINISH:
                rivalScore = event.get(0);
                rivalFinished = event.type == Message.Type.FINISH;
                break;
            case CLOCK: secondsLeft = event.get(0); break;
            case RESULT:
                int mine = event.get(0), theirs = event.get(1);
                endMatch(mine == theirs ? "平局" : mine > theirs ? "胜利" : "惜败",
                        "对手 " + theirs + " 分\n已更新云排行榜", mine);
                return;
            case DUPLICATE: endMatch("匹配失败", "该玩家 ID 已在线，请使用不同的 ID。"); return;
            case LEFT: endMatch("对手已离线", "本局取消，成绩不计入云排行榜。"); return;
            default: endMatch("联机失败", "请检查服务器地址、网络和服务端运行状态。"); return;
        }
        updateMatchHud();
    }

    private void updateMatchHud() {
        if (gameView == null) return;
        String rival = "对手 " + rivalId + " · " + rivalScore + " 分";
        String clock = secondsLeft == Message.SURVIVAL ? "生存赛" : "剩余 " + secondsLeft + " 秒";
        if (rivalFinished) clock += " · 对手已阵亡";
        else if (matchStatus != null && secondsLeft == Message.SURVIVAL) clock += " · 等待对手阵亡";
        gameView.updateMatch(rival, clock);
        if (matchStatus != null) matchStatus.setText(rival + "\n" + clock);
    }

    private void endMatch(String title, String message) {
        endMatch(title, message, null);
    }

    private void endMatch(String title, String message, Integer score) {
        session++;
        client.close();
        dismissDialog();
        audio.stopMusic();
        if (gameView != null) gameView.pauseGame();
        LinearLayout panel = resultPanel(title, score);
        addResultNote(panel, message);
        addAction(panel, "返回菜单", ArcadeSettings.GOLD, v -> showMenu());
        showResult(panel);
    }

    private void startGame(boolean hexMode) {
        startGame(hexMode, client == null ? selectedDifficulty : 1, java.util.concurrent.ThreadLocalRandom.current().nextLong());
    }

    private void startGame(boolean hexMode, int level, long seed) {
        if (launch != null) return;
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        int current = session;
        gameView = new BaseGame(this, level, hexMode, seed, audio.soundEffects(),
                audio::music, score -> {
                    if (current == session) showGameOver(score, hexMode);
                }, this::showPause, this::showHexChoice);
        gameView.setShowStats(getPreferences(MODE_PRIVATE).getBoolean(SHOW_STATS, true));
        if (client != null) gameView.setOnline(client::updateScore);
        if (client == null && title != null && title.isLaidOut() && foreground
                && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled())) {
            launch = new LaunchTransition(container, title, gameView, () -> launch = null);
            launch.attach();
        } else {
            container.removeAllViews();
            container.addView(gameView, new FrameLayout.LayoutParams(-1, -1));
        }
        title = null;
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), container);
        bars.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        bars.hide(WindowInsetsCompat.Type.systemBars());
        ViewCompat.requestApplyInsets(container);
        if (foreground) { audio.resume(); gameView.activate(); }
        audio.music(false);
    }

    private void finishLaunch() {
        if (launch != null) launch.finish();
    }

    private void showPause() {
        if (gameView == null || gameView.isOver()) return;
        finishLaunch();
        if (client != null) {
            if (dialog == null || !dialog.isShowing()) {
                dialog = new AlertDialog.Builder(this).setTitle("退出联机对战？")
                        .setMessage("对战仍在继续。退出后双方都不会记录本局成绩。")
                        .setNegativeButton("继续", null).setPositiveButton("退出", (d, w) -> showMenu()).show();
            }
            return;
        }
        if (!gameView.hexChoices().isEmpty()) {
            showHexChoice();
            return;
        }
        gameView.pauseGame();
        audio.pause();
        if (dialog != null && dialog.isShowing()) return;
        LinearLayout controls = settingsPanel("游戏已暂停");
        LinearLayout volume = new LinearLayout(this);
        volume.setOrientation(LinearLayout.VERTICAL);
        volume.setPadding(0, dp(14), 0, dp(6));
        addVolumeControl(volume);
        controls.addView(volume);
        ArcadeSettings.Label stats = new ArcadeSettings.Label(this, "性能显示", ArcadeSettings.IVORY);
        stats.setValue(getPreferences(MODE_PRIVATE).getBoolean(SHOW_STATS, true) ? "开" : "关");
        stats.setFocusable(true);
        stats.setOnClickListener(v -> {
            boolean enabled = !getPreferences(MODE_PRIVATE).getBoolean(SHOW_STATS, true);
            getPreferences(MODE_PRIVATE).edit().putBoolean(SHOW_STATS, enabled).apply();
            stats.setValue(enabled ? "开" : "关");
            gameView.setShowStats(enabled);
        });
        controls.addView(stats, new LinearLayout.LayoutParams(-1, dp(48)));
        addAction(controls, "继续游戏", ArcadeSettings.GOLD, v -> {
            dismissDialog();
            audio.resume();
            gameView.resumeGame();
        });
        addAction(controls, "返回菜单", ArcadeSettings.IVORY, v -> showMenu());
        dialog = new AlertDialog.Builder(this).setView(controls).setCancelable(false).show();
    }
    private void showHexChoice() {
        if (!foreground || gameView == null || (dialog != null && dialog.isShowing())) return;
        BaseGame battle = gameView;
        List<HexUpgrade> choices = battle.hexChoices();
        if (choices.isEmpty()) return;
        finishLaunch();
        audio.pause();
        ArcadePanel deck = new ArcadePanel(this);
        deck.setWillNotDraw(true); // Keep the battlefield visible between cards.
        deck.setPadding(dp(16), dp(12), dp(16), dp(12));
        deck.heading("选择海克斯");
        for (HexUpgrade upgrade : choices) {
            HexCard card = new HexCard(this, upgrade);
            card.setOnClickListener(v -> {
                if (gameView != battle || !battle.chooseHex(upgrade)) return;
                dismissDialog();
                if (foreground) audio.resume();
            });
            LinearLayout.LayoutParams row = new LinearLayout.LayoutParams(-1, -2);
            row.topMargin = dp(12);
            deck.addView(card, row);
        }
        showResult(deck);
        android.view.Window window = dialog.getWindow();
        if (window != null) {
            window.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT));
            window.setDimAmount(0f); // BaseGame already darkens the paused battlefield.
            window.setLayout(Math.min(getResources().getDisplayMetrics().widthPixels, dp(520)), -2);
        }
    }

    LinearLayout resultPanel(String title, Integer score) {
        LinearLayout panel = settingsPanel(title);
        if (score != null) {
            addResultNote(panel, "本 局 得 分");
            panel.addView(new ArcadeSettings.Score(this, score), new LinearLayout.LayoutParams(-1, dp(64)));
        }
        return panel;
    }

    TextView addResultNote(LinearLayout panel, String message) {
        TextView note = new TextView(this);
        note.setText(message);
        note.setGravity(Gravity.CENTER);
        note.setTextColor(0xFFBCD1FF);
        note.setTextSize(15);
        note.setPadding(0, dp(10), 0, dp(6));
        panel.addView(note);
        return note;
    }

    void addAction(LinearLayout panel, String name, int color, View.OnClickListener click) {
        ArcadeSettings.Label action = new ArcadeSettings.Label(this, name, color);
        action.setFocusable(true);
        action.setOnClickListener(click);
        panel.addView(action, new LinearLayout.LayoutParams(-1, dp(52)));
    }

    void showResult(LinearLayout panel) {
        ScrollView scroll = new ScrollView(this);
        scroll.addView(panel);
        dialog = new AlertDialog.Builder(this).setView(scroll).setCancelable(false).show();
    }

    private void showGameOver(int score, boolean hexMode) {
        finishLaunch();
        audio.stopMusic();
        dismissDialog();
        if (client != null) {
            client.finish(score);
            LinearLayout panel = resultPanel("等待结算", score);
            matchStatus = addResultNote(panel, "");
            updateMatchHud();
            addAction(panel, "放弃本局", ArcadeSettings.IVORY, v -> showMenu());
            showResult(panel);
            return;
        }
        if (hexMode) {
            boolean cleared = gameView != null && gameView.isHexRunCleared();
            LinearLayout panel = resultPanel(cleared ? "试飞通关" : "试飞结束", score);
            addAction(panel, "再来一次", ArcadeSettings.GOLD, v -> startGame(true));
            addAction(panel, "返回菜单", ArcadeSettings.IVORY, v -> showMenu());
            showResult(panel);
            return;
        }
        LinearLayout panel = resultPanel("游戏结束", score);
        EditText id = new EditText(this);
        id.setHint("数字玩家 ID");
        id.setContentDescription("数字玩家 ID");
        id.setInputType(InputType.TYPE_CLASS_NUMBER);
        id.setSingleLine();
        id.setGravity(Gravity.CENTER);
        id.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        id.setTextColor(ArcadeSettings.IVORY);
        id.setHintTextColor(0xFF9EAFD3);
        GradientDrawable field = new GradientDrawable();
        field.setColor(0xFF101B3B);
        field.setStroke(dp(2), 0xFF496398);
        id.setBackground(field);
        id.setText(getPreferences(MODE_PRIVATE).getString("player_id", ""));
        id.setSelectAllOnFocus(true);
        LinearLayout.LayoutParams input = new LinearLayout.LayoutParams(-1, dp(48));
        input.topMargin = dp(12);
        panel.addView(id, input);
        addAction(panel, "保存成绩", ArcadeSettings.GOLD, v -> {
            try {
                int playerId = Integer.parseInt(id.getText().toString().trim());
                if (playerId < 0) throw new NumberFormatException();
                v.setEnabled(false);
                saveScore(dialog, id, v, playerId, score);
            } catch (NumberFormatException e) { id.setError("请输入 0 至 2147483647 的数字 ID"); }
        });
        addAction(panel, "再来一次", ArcadeSettings.IVORY, v -> startGame(false));
        addAction(panel, "返回菜单", ArcadeSettings.IVORY, v -> showMenu());
        showResult(panel);
    }

    private void saveScore(AlertDialog result, EditText id, View button, int playerId, int score) {
        RecordStore.IO.execute(() -> {
            try (RecordStore store = new RecordStore(this)) {
                store.save(playerId, score);
                getPreferences(MODE_PRIVATE).edit().putString("player_id", String.valueOf(playerId)).apply();
                runOnUiThread(() -> {
                    if (dialog != result || isFinishing() || isDestroyed()) return;
                    showMenu();
                    showLeaderboard();
                });
            } catch (SQLiteException exception) {
                Log.w("MainActivity", "Cannot save score", exception);
                runOnUiThread(() -> {
                    if (dialog != result || isFinishing() || isDestroyed()) return;
                    id.setError("保存成绩失败，请重试");
                    button.setEnabled(true);
                });
            }
        });
    }

    private void showLeaderboard() {
        startActivity(new Intent(this, LeaderboardActivity.class));
    }
    void dismissDialog() {
        matchStatus = null;
        if (dialog != null) { dialog.dismiss(); dialog = null; }
    }
    @Override protected void onResume() {
        super.onResume(); foreground = true;
        if (gameView != null) {
            gameView.activate();
            if (!gameView.hexChoices().isEmpty()) {
                showHexChoice();
                return;
            }
            if (!gameView.isOver() && gameView.isPaused()) showPause();
        }
        if (gameView == null || !gameView.isPaused()) audio.resume();
    }
    @Override protected void onPause() {
        foreground = false;
        if (client != null || lobby != null) showMenu();
        if (gameView != null) gameView.deactivate();
        finishLaunch();
        audio.pause();
        super.onPause();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("difficulty", selectedDifficulty);
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() {
        session++;
        closeLobby();
        if (client != null) client.close();
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        audio.release();
        super.onDestroy();
    }
}
