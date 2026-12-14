package com.example.aircraftandroid;

import android.graphics.drawable.ColorDrawable;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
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
import java.util.ArrayList;
import java.util.Collections;
import edu.hitsz.net.GameClient;
import edu.hitsz.net.Message;

public final class LeaderboardActivity extends AppCompatActivity {
    private final LeaderboardAdapter adapter = new LeaderboardAdapter();
    private ListView list;
    private TextView empty;
    private GameClient client;

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        ArcadePanel page = new ArcadePanel(this);
        ViewCompat.setOnApplyWindowInsetsListener(page, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            page.setPadding(bars.left + dp(16), bars.top + dp(8), bars.right + dp(16), bars.bottom + dp(8));
            return insets;
        });

        String host = getIntent().getStringExtra("host");
        boolean cloud = host != null;
        page.heading(cloud ? "云排行榜" : "排行榜");
        page.note(cloud ? "快速匹配  ·  TOP 10" : "本地成绩  ·  TOP 10");
        page.addView(LeaderboardAdapter.header(this), new LinearLayout.LayoutParams(-1, dp(38)));

        FrameLayout content = new FrameLayout(this);
        page.addView(content, new LinearLayout.LayoutParams(-1, 0, 1f));
        list = new ListView(this);
        list.setDivider(new ColorDrawable(0xFF263862));
        list.setDividerHeight(dp(1));
        list.setSelector(new ColorDrawable(0x443859A5));
        list.setDrawSelectorOnTop(true);
        content.addView(list, new FrameLayout.LayoutParams(-1, -1));
        empty = new TextView(this);
        empty.setGravity(Gravity.CENTER);
        empty.setTextColor(0xFFBBD5FF);
        empty.setTextSize(17);
        empty.setText("正在读取成绩…");
        content.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        list.setAdapter(adapter);
        list.setEmptyView(empty);
        if (!cloud) list.setOnItemClickListener((parent, row, position, id) -> confirmDelete(adapter.getItem(position)));
        setContentView(page);
        WindowCompat.getInsetsController(getWindow(), page).setAppearanceLightStatusBars(false);
        WindowCompat.getInsetsController(getWindow(), page).setAppearanceLightNavigationBars(false);
        ViewCompat.requestApplyInsets(page);
        if (cloud) {
            TextView refresh = page.action("刷新排名", ArcadeSettings.GOLD, v -> loadCloud(host, v));
            loadCloud(host, refresh);
        } else {
            page.note("点击成绩可删除记录");
            updateRecords(null);
        }
        page.action("返回菜单", ArcadeSettings.IVORY, v -> finish());
    }

    private void loadCloud(String host, android.view.View refresh) {
        refresh.setEnabled(false);
        refresh.setAlpha(.45f);
        empty.setText("正在读取云端成绩…");
        adapter.setRecords(Collections.emptyList());
        client = new GameClient(message -> runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            refresh.setEnabled(true);
            refresh.setAlpha(1f);
            if (message.type != Message.Type.BOARD) {
                empty.setText("无法读取云排行榜，请检查服务器地址和网络。");
                return;
            }
            List<ScoreRecord> rows = new ArrayList<>();
            for (int i = 0; i < message.size(); i += 2)
                rows.add(new ScoreRecord(message.get(i), message.get(i + 1)));
            empty.setText("暂无已完成的联机对战");
            adapter.setRecords(rows);
        }));
        client.start(host, Message.PORT, new Message(Message.Type.RANK));
    }

    @Override protected void onDestroy() {
        if (client != null) client.close();
        super.onDestroy();
    }

    private void confirmDelete(ScoreRecord record) {
        ArcadePanel panel = new ArcadePanel(this);
        panel.setPadding(dp(20), dp(14), dp(20), dp(14));
        panel.heading("删除成绩");
        panel.note("玩家 " + record.playerId + "  ·  " + record.score + " 分");
        AlertDialog confirm = new AlertDialog.Builder(this).setView(panel).create();
        panel.action("取消", ArcadeSettings.GOLD, v -> confirm.dismiss());
        panel.action("确认删除", 0xFFFF7586, v -> {
            confirm.dismiss();
            updateRecords(record.playerId);
        });
        confirm.show();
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
