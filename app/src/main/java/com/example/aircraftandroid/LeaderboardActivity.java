package com.example.aircraftandroid;

import android.content.res.Configuration;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

public final class LeaderboardActivity extends AppCompatActivity {
    private final LeaderboardAdapter adapter = new LeaderboardAdapter();
    private ListView list;
    private TextView empty;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        ViewCompat.setOnApplyWindowInsetsListener(page, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            page.setPadding(bars.left + dp(16), bars.top + dp(8), bars.right + dp(16), bars.bottom + dp(8));
            return insets;
        });

        Button back = new Button(this);
        back.setText("返回");
        back.setOnClickListener(view -> finish());
        page.addView(back, new LinearLayout.LayoutParams(-2, -2));

        TextView title = new TextView(this);
        title.setText("排行榜 · 前十名");
        title.setTextSize(28);
        page.addView(title, new LinearLayout.LayoutParams(-1, -2));

        TextView hint = new TextView(this);
        hint.setText("点按一条成绩可删除");
        hint.setPadding(0, dp(8), 0, dp(8));
        page.addView(hint, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout content = new FrameLayout(this);
        page.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        list = new ListView(this);
        content.addView(list, new FrameLayout.LayoutParams(-1, -1));
        empty = new TextView(this);
        empty.setGravity(Gravity.CENTER);
        empty.setText("正在读取成绩…");
        content.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        list.setAdapter(adapter);
        list.setEmptyView(empty);
        list.setOnItemClickListener((parent, row, position, id) -> confirmDelete(adapter.getItem(position)));
        setContentView(page);
        boolean lightTheme = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)
                != Configuration.UI_MODE_NIGHT_YES;
        WindowCompat.getInsetsController(getWindow(), page).setAppearanceLightStatusBars(lightTheme);
        ViewCompat.requestApplyInsets(page);
        updateRecords(null);
    }

    private void confirmDelete(ScoreRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("删除成绩")
                .setMessage("删除玩家 " + record.playerId + " 的 " + record.score + " 分记录？")
                .setNegativeButton("取消", null)
                .setPositiveButton("删除", (dialog, which) -> updateRecords(record.playerId))
                .show();
    }

    private void updateRecords(Integer deletePlayerId) {
        list.setEnabled(false);
        RecordStore.IO.execute(() -> {
            try (RecordStore store = new RecordStore(this)) {
                if (deletePlayerId != null) store.delete(deletePlayerId);
                List<ScoreRecord> records = store.topTen();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    empty.setText("暂无记录，开始你的第一次飞行吧。");
                    adapter.setRecords(records);
                    list.setEnabled(true);
                });
            } catch (SQLiteException exception) {
                Log.w("Leaderboard", "Cannot update scores", exception);
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    String message = deletePlayerId == null ? "读取排行榜失败" : "删除失败，请重试";
                    empty.setText(message);
                    list.setEnabled(true);
                    Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
                });
            }
        });
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
