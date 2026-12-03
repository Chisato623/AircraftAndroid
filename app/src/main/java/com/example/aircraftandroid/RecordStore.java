package com.example.aircraftandroid;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/** Private app storage. Each numeric player ID retains its highest score. */
public final class RecordStore {
    private final SharedPreferences preferences;
    public RecordStore(Context context) {
        preferences = context.getSharedPreferences("aircraft_records", Context.MODE_PRIVATE);
    }
    public void save(int playerId, int score) {
        if (playerId < 0 || score < 0) throw new IllegalArgumentException("ID and score must be non-negative");
        String key = "score." + playerId;
        if (!preferences.contains(key) || score > preferences.getInt(key, 0)) {
            preferences.edit().putInt(key, score).apply();
        }
    }
    public String topTen() {
        List<int[]> records = new ArrayList<>();
        for (Map.Entry<String, ?> entry : preferences.getAll().entrySet()) {
            if (entry.getKey().startsWith("score.") && entry.getValue() instanceof Integer) {
                records.add(new int[]{Integer.parseInt(entry.getKey().substring(6)), (Integer) entry.getValue()});
            }
        }
        records.sort(Comparator.<int[]>comparingInt(row -> row[1]).reversed().thenComparingInt(row -> row[0]));
        if (records.isEmpty()) return "暂无记录，开始你的第一次飞行吧。";
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < Math.min(10, records.size()); i++) {
            int[] row = records.get(i);
            text.append(i + 1).append(".  玩家 ").append(row[0]).append("    ").append(row[1]).append(" 分\n\n");
        }
        return text.toString().trim();
    }
}
