package com.example.aircraftandroid;

import android.content.Intent;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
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
import edu.hitsz.application.HexUpgrade;
import edu.hitsz.application.ImageManager;
import java.util.List;

public final class MainActivity extends AppCompatActivity {
    private static final String VOLUME_PREFERENCE = "volume_percent";
    private static final int MAX_VOLUME_PERCENT = 100;
    private FrameLayout container;
    private AudioManager audio;
    private BaseGame gameView;
    private AlertDialog dialog;
    private boolean foreground;
    private int selectedDifficulty;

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
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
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
    private TextView text(String value, int size, int color) {
        TextView text = new TextView(this);
        text.setText(value); text.setTextSize(size); text.setTextColor(color);
        text.setGravity(Gravity.CENTER); text.setPadding(0, dp(8), 0, dp(8));
        return text;
    }
    private void showMenu() {
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        gameView = null;
        audio.stopMusic();
        if (foreground) audio.resume();
        container.removeAllViews();
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        LinearLayout menu = new LinearLayout(this);
        menu.setOrientation(LinearLayout.VERTICAL);
        menu.setGravity(Gravity.CENTER);
        menu.setPadding(dp(28), dp(16), dp(28), dp(16));
        scroll.addView(menu, new ScrollView.LayoutParams(-1, -1));
        menu.addView(text("AIRCRAFT", 34, Color.WHITE));
        menu.addView(text("飞机大战", 24, 0xFF80D8FF));
        ImageView hero = new ImageView(this);
        hero.setImageBitmap(ImageManager.HERO_IMAGE);
        hero.setContentDescription("英雄飞机");
        hero.setScaleType(ImageView.ScaleType.FIT_CENTER);
        menu.addView(hero, new LinearLayout.LayoutParams(-1, dp(100)));
        RadioGroup levels = new RadioGroup(this);
        levels.setOrientation(RadioGroup.HORIZONTAL);
        levels.setGravity(Gravity.CENTER);
        String[] names = {"简单", "普通", "困难"};
        for (int i = 0; i < names.length; i++) {
            RadioButton button = new RadioButton(this);
            button.setId(View.generateViewId());
            button.setText(names[i]); button.setTextColor(Color.WHITE);
            final int level = i;
            levels.addView(button);
            button.setChecked(i == selectedDifficulty);
            button.setOnClickListener(v -> {
                selectedDifficulty = level;
                getPreferences(MODE_PRIVATE).edit().putInt("difficulty", level).apply();
            });
        }
        menu.addView(levels);
        Button start = new Button(this);
        start.setText("经典模式"); start.setOnClickListener(v -> startGame(false)); menu.addView(start);
        Button hex = new Button(this);
        hex.setText("海克斯模式"); hex.setOnClickListener(v -> startGame(true)); menu.addView(hex);
        Button board = new Button(this);
        board.setText("排行榜"); board.setOnClickListener(v -> showLeaderboard()); menu.addView(board);
        addVolumeControl(menu, true);
        container.addView(scroll, new FrameLayout.LayoutParams(-1, -1));
    }

    private void addVolumeControl(LinearLayout parent, boolean useMenuColors) {
        int percent = Math.round(audio.getVolume() * MAX_VOLUME_PERCENT);
        TextView label = new TextView(parent.getContext());
        label.setText("游戏音量 " + percent + "%");
        label.setTextSize(16);
        label.setGravity(Gravity.CENTER);
        label.setPadding(0, dp(8), 0, dp(8));
        if (useMenuColors) label.setTextColor(Color.WHITE);
        SeekBar volume = new SeekBar(parent.getContext());
        volume.setContentDescription("游戏音量");
        volume.setMax(MAX_VOLUME_PERCENT);
        volume.setProgress(percent);
        volume.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int value, boolean fromUser) {
                label.setText("游戏音量 " + value + "%");
                if (fromUser) {
                    audio.setVolume(value / (float) MAX_VOLUME_PERCENT);
                    getPreferences(MODE_PRIVATE).edit().putInt(VOLUME_PREFERENCE, value).apply();
                }
            }

            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        parent.addView(label);
        parent.addView(volume, new LinearLayout.LayoutParams(-1, -2));
    }

    private void startGame(boolean hexMode) {
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        gameView = new BaseGame(this, selectedDifficulty, hexMode, audio.soundEffects(),
                audio::music, score -> showGameOver(score, hexMode), this::showPause, this::showHexChoice);
        container.removeAllViews();
        container.addView(gameView, new FrameLayout.LayoutParams(-1, -1));
        if (foreground) { audio.resume(); gameView.activate(); }
        audio.music(false);
    }
    private void showPause() {
        if (gameView == null || gameView.isOver()) return;
        if (!gameView.hexChoices().isEmpty()) {
            showHexChoice();
            return;
        }
        gameView.pauseGame();
        audio.pause();
        if (dialog != null && dialog.isShowing()) return;
        AlertDialog.Builder pauseDialog = new AlertDialog.Builder(this);
        LinearLayout controls = new LinearLayout(pauseDialog.getContext());
        controls.setOrientation(LinearLayout.VERTICAL);
        controls.setPadding(dp(24), dp(8), dp(24), dp(8));
        addVolumeControl(controls, false);
        dialog = pauseDialog.setTitle("游戏已暂停")
                .setView(controls)
                .setPositiveButton("继续", (d, w) -> {
                    dialog = null; audio.resume(); gameView.resumeGame();
                }).setNegativeButton("返回菜单", (d, w) -> showMenu())
                .setCancelable(false).create();
        dialog.show();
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

    private void showGameOver(int score, boolean hexMode) {
        audio.stopMusic();
        if (hexMode) {
            boolean cleared = gameView != null && gameView.isHexRunCleared();
            dialog = new AlertDialog.Builder(this)
                    .setTitle(cleared ? "海克斯试飞通关" : "海克斯试飞结束")
                    .setMessage("本局得分 " + score)
                    .setPositiveButton("再来一次", (d, w) -> startGame(true))
                    .setNegativeButton("返回菜单", (d, w) -> showMenu()).setCancelable(false).create();
            dialog.show();
            return;
        }
        EditText id = new EditText(this);
        id.setHint("数字玩家 ID");
        id.setInputType(InputType.TYPE_CLASS_NUMBER);
        String lastId = getPreferences(MODE_PRIVATE).getString("player_id", "");
        id.setText(lastId); id.setSelectAllOnFocus(true);
        AlertDialog result = new AlertDialog.Builder(this).setTitle("游戏结束 · 得分 " + score)
                .setMessage("输入玩家 ID 保存成绩，同一 ID 保留最高分。")
                .setView(id).setPositiveButton("保存成绩", null)
                .setNeutralButton("再来一次", (d, w) -> startGame(false))
                .setNegativeButton("返回菜单", (d, w) -> showMenu()).setCancelable(false).create();
        dialog = result;
        result.setOnShowListener(d -> result.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            try {
                int playerId = Integer.parseInt(id.getText().toString().trim());
                if (playerId < 0) throw new NumberFormatException();
                v.setEnabled(false);
                saveScore(result, id, v, playerId, score);
            } catch (NumberFormatException e) { id.setError("请输入 0 至 2147483647 的数字 ID"); }
        }));
        result.show();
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
    private void dismissDialog() { if (dialog != null) { dialog.dismiss(); dialog = null; } }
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
        if (gameView != null) gameView.deactivate();
        audio.pause();
        super.onPause();
    }
    @Override protected void onSaveInstanceState(Bundle state) {
        state.putInt("difficulty", selectedDifficulty);
        super.onSaveInstanceState(state);
    }
    @Override protected void onDestroy() {
        dismissDialog();
        if (gameView != null) gameView.deactivate();
        audio.release();
        super.onDestroy();
    }
}
