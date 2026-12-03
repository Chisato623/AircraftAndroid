package com.example.aircraftandroid;

import android.content.Context;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/** The local database owns highest scores, ranking and deletion. */
final class RecordStore extends SQLiteOpenHelper {
    static final Executor IO = Executors.newSingleThreadExecutor();
    private static final String TABLE = "scores";
    private final Context legacyContext;

    RecordStore(Context context) {
        this(context.getApplicationContext(), "aircraft_scores.db");
    }

    RecordStore(Context context, String databaseName) {
        super(context, databaseName, null, 1);
        legacyContext = context;
    }

    @Override public void onCreate(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE scores (player_id INTEGER PRIMARY KEY CHECK(player_id >= 0), "
                + "score INTEGER NOT NULL CHECK(score >= 0))");
        Map<String, ?> legacy = legacyContext.getSharedPreferences("aircraft_records", Context.MODE_PRIVATE).getAll();
        for (Map.Entry<String, ?> entry : legacy.entrySet()) {
            if (!entry.getKey().startsWith("score.") || !(entry.getValue() instanceof Integer)) continue;
            int playerId;
            try {
                playerId = Integer.parseInt(entry.getKey().substring(6));
            } catch (NumberFormatException ignored) {
                continue;
            }
            int score = (Integer) entry.getValue();
            if (playerId >= 0 && score >= 0) saveHighest(database, playerId, score);
        }
    }

    @Override public void onUpgrade(SQLiteDatabase database, int oldVersion, int newVersion) {
        throw new IllegalStateException("Missing score database migration from " + oldVersion + " to " + newVersion);
    }

    void save(int playerId, int score) {
        if (playerId < 0 || score < 0) throw new IllegalArgumentException("ID and score must be non-negative");
        SQLiteDatabase database = getWritableDatabase();
        database.beginTransaction();
        try {
            saveHighest(database, playerId, score);
            database.setTransactionSuccessful();
        } finally {
            database.endTransaction();
        }
    }

    private static void saveHighest(SQLiteDatabase database, int playerId, int score) {
        ContentValues values = new ContentValues();
        values.put("player_id", playerId);
        values.put("score", score);
        long row = database.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_IGNORE);
        if (row == -1) {
            database.update(TABLE, values, "player_id = ? AND score < ?",
                    new String[]{String.valueOf(playerId), String.valueOf(score)});
        }
    }

    List<ScoreRecord> topTen() {
        List<ScoreRecord> results = new ArrayList<>();
        try (Cursor cursor = getReadableDatabase().query(TABLE, new String[]{"player_id", "score"},
                null, null, null, null, "score DESC, player_id ASC", "10")) {
            while (cursor.moveToNext()) results.add(new ScoreRecord(cursor.getInt(0), cursor.getInt(1)));
        }
        return results;
    }

    void delete(int playerId) {
        getWritableDatabase().delete(TABLE, "player_id = ?", new String[]{String.valueOf(playerId)});
    }
}
