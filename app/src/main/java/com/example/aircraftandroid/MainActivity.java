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
    private AlertDialog dialog;
    private TextView matchStatus;
    private boolean foreground;
    private int selectedDifficulty;
    private GameClient client;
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

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private void showMenu() {
        session++;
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
        difficulty.setOnClickListener(v -> showDifficulty(names, difficulty));
        settings.addView(difficulty, new LinearLayout.LayoutParams(-1, dp(48)));
        addVolumeControl(settings);
        TitleMenu menu = new TitleMenu(this, settings, start, hex, online, board);
        scroll.addView(menu, new ScrollView.LayoutParams(-1, -2));
        container.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
    }

    private LinearLayout settingsPanel(String title) {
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

    private void showDifficulty(String[] names, ArcadeSettings.Label difficulty) {
        LinearLayout panel = settingsPanel("选择难度");
        for (int i = 0; i < names.length; i++) {
            int level = i;
            ArcadeSettings.Label item = new ArcadeSettings.Label(this, names[i],
                    i == selectedDifficulty ? ArcadeSettings.GOLD : ArcadeSettings.IVORY);
            item.setSelected(i == selectedDifficulty);
            item.setFocusable(true);
            item.setOnClickListener(v -> {
                selectedDifficulty = level;
                getPreferences(MODE_PRIVATE).edit().putInt("difficulty", level).apply();
                difficulty.setValue(names[level]);
                dismissDialog();
            });
            panel.addView(item, new LinearLayout.LayoutParams(-1, dp(52)));
        }
        dialog = new AlertDialog.Builder(this).setView(panel).show();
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

    private void showLobby() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        LinearLayout form = new LinearLayout(builder.getContext());
        form.setOrientation(LinearLayout.VERTICAL);
        form.setPadding(dp(24), dp(8), dp(24), 0);
        EditText host = new EditText(form.getContext());
        host.setHint("服务器 IP 或主机名");
        host.setSingleLine();
        host.setText(getPreferences(MODE_PRIVATE).getString("host", "10.0.2.2"));
        EditText id = new EditText(form.getContext());
        id.setHint("数字玩家 ID");
        id.setInputType(InputType.TYPE_CLASS_NUMBER);
        id.setText(getPreferences(MODE_PRIVATE).getString("player_id", ""));
        form.addView(host);
        form.addView(id);
        AlertDialog lobby = builder.setTitle("双人积分赛")
                .setMessage("普通难度 · 180 秒 · 阵亡后锁分\n退出或切到后台将取消对局。\n服务器端口 " + Message.PORT)
                .setView(form).setPositiveButton("开始匹配", null)
                .setNeutralButton("云排行榜", null).setNegativeButton("返回", null).create();
        dialog = lobby;
        lobby.show();
        View.OnClickListener connect = button -> {
            String address = host.getText().toString().trim();
            if (address.isEmpty()) { host.setError("请输入服务器地址"); return; }
            getPreferences(MODE_PRIVATE).edit().putString("host", address).apply();
            if (button == lobby.getButton(AlertDialog.BUTTON_NEUTRAL)) {
                dismissDialog();
                startActivity(new Intent(this, LeaderboardActivity.class).putExtra("host", address));
                return;
            }
            try {
                int player = Integer.parseInt(id.getText().toString().trim());
                if (player < 0) throw new NumberFormatException();
                getPreferences(MODE_PRIVATE).edit().putString("player_id", String.valueOf(player)).apply();
                match(address, player);
            } catch (NumberFormatException e) { id.setError("请输入 0 至 2147483647 的数字 ID"); }
        };
        lobby.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(connect);
        lobby.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener(connect);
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

    private void handleNetwork(Message event) {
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
        if (gameView == null) return;
        String rival = "对手 " + rivalId + " · " + rivalScore + " 分";
        String clock = "剩余 " + secondsLeft + " 秒" + (rivalFinished ? " · 对手已阵亡" : "");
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
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        int current = session;
        gameView = new BaseGame(this, client == null ? selectedDifficulty : 1, hexMode, audio.soundEffects(),
                audio::music, score -> {
                    if (current == session) showGameOver(score, hexMode);
                }, this::showPause, this::showHexChoice);
        gameView.setShowStats(getPreferences(MODE_PRIVATE).getBoolean(SHOW_STATS, true));
        if (client != null) gameView.setOnline(client::updateScore);
        WindowInsetsControllerCompat bars = WindowCompat.getInsetsController(getWindow(), container);
        bars.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        bars.hide(WindowInsetsCompat.Type.systemBars());
        ViewCompat.requestApplyInsets(container);
        container.removeAllViews();
        container.addView(gameView, new FrameLayout.LayoutParams(-1, -1));
        if (foreground) { audio.resume(); gameView.activate(); }
        audio.music(false);
    }
    private void showPause() {
        if (gameView == null || gameView.isOver()) return;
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
        audio.pause();
        String[] items = new String[choices.size()];
        for (int i = 0; i < items.length; i++) {
            HexUpgrade upgrade = choices.get(i);
            items[i] = upgrade.title + "\n" + upgrade.description;
        }
        dialog = new AlertDialog.Builder(this).setTitle("第一波结束 · 选择海克斯")
                .setItems(items, (selection, index) -> {
                    if (gameView != battle || !battle.chooseHex(choices.get(index))) return;
                    dialog = null;
                    if (foreground) audio.resume();
                })
                .setNegativeButton("结束本局", (selection, which) -> showMenu())
                .setCancelable(false).create();
        dialog.show();
    }

    private LinearLayout resultPanel(String title, Integer score) {
        LinearLayout panel = settingsPanel(title);
        if (score != null) {
            addResultNote(panel, "本 局 得 分");
            panel.addView(new ArcadeSettings.Score(this, score), new LinearLayout.LayoutParams(-1, dp(64)));
        }
        return panel;
    }

    private TextView addResultNote(LinearLayout panel, String message) {
        TextView note = new TextView(this);
        note.setText(message);
        note.setGravity(Gravity.CENTER);
        note.setTextColor(0xFFBCD1FF);
        note.setTextSize(15);
        note.setPadding(0, dp(10), 0, dp(6));
        panel.addView(note);
        return note;
    }

    private void addAction(LinearLayout panel, String name, int color, View.OnClickListener click) {
        ArcadeSettings.Label action = new ArcadeSettings.Label(this, name, color);
        action.setFocusable(true);
        action.setOnClickListener(click);
        panel.addView(action, new LinearLayout.LayoutParams(-1, dp(52)));
    }

    private void showResult(LinearLayout panel) {
        ScrollView scroll = new ScrollView(this);
        scroll.addView(panel);
        dialog = new AlertDialog.Builder(this).setView(scroll).setCancelable(false).show();
    }

    private void showGameOver(int score, boolean hexMode) {
        audio.stopMusic();
        dismissDialog();
        if (client != null) {
            client.finish(score);
            LinearLayout panel = resultPanel("等待结算", score);
            matchStatus = addResultNote(panel, "对手 " + rivalId + " · " + rivalScore + " 分\n剩余 " + secondsLeft + " 秒");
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
    private void dismissDialog() {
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
        if (client != null) showMenu();
        if (gameView != null) gameView.deactivate();
        audio.pause();
        super.onPause();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("difficulty", selectedDifficulty);
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() {
        session++;
        if (client != null) client.close();
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        audio.release();
        super.onDestroy();
    }
}
