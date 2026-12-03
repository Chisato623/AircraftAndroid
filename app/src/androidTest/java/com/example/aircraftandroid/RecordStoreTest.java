package com.example.aircraftandroid;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.SharedPreferences;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

@RunWith(AndroidJUnit4.class)
public class RecordStoreTest {
    private Context target;
    private Context isolated;
    private String name;

    @Before public void setUp() {
        target = InstrumentationRegistry.getInstrumentation().getTargetContext();
        name = "record_test_" + System.nanoTime();
        isolated = new ContextWrapper(target) {
            @Override public SharedPreferences getSharedPreferences(String ignored, int mode) {
                return target.getSharedPreferences(name, mode);
            }
        };
    }

    @After public void cleanUp() {
        target.deleteDatabase(name);
        target.deleteSharedPreferences(name);
    }

    @Test public void highestScoresPersistAndTopTenRefillsAfterDeletion() {
        try (RecordStore store = new RecordStore(isolated, name)) {
            assertTrue(store.topTen().isEmpty());
            for (int id = 1; id <= 11; id++) store.save(id, 100);
            store.save(2, 50);
            store.save(11, 150);
        }
        try (RecordStore store = new RecordStore(isolated, name)) {
            List<ScoreRecord> records = store.topTen();
            assertEquals(10, records.size());
            assertEquals(11, records.get(0).playerId);
            assertEquals(150, records.get(0).score);
            assertEquals(1, records.get(1).playerId);
            assertEquals(2, records.get(2).playerId);
            assertEquals(100, records.get(2).score);
            assertEquals(9, records.get(9).playerId);
            store.delete(11);
        }
        try (RecordStore store = new RecordStore(isolated, name)) {
            List<ScoreRecord> records = store.topTen();
            assertEquals(10, records.size());
            assertEquals(1, records.get(0).playerId);
            assertEquals(10, records.get(9).playerId);
        }
    }

    @Test public void legacyScoresMigrateOnceAndDoNotReturnAfterDeletion() {
        isolated.getSharedPreferences("aircraft_records", Context.MODE_PRIVATE).edit()
                .putInt("score.7", 100).putInt("score.8", 0).putInt("score.invalid", 200).apply();
        try (RecordStore store = new RecordStore(isolated, name)) {
            List<ScoreRecord> records = store.topTen();
            assertEquals(2, records.size());
            assertEquals(7, records.get(0).playerId);
            assertEquals(100, records.get(0).score);
            store.delete(7);
        }
        try (RecordStore store = new RecordStore(isolated, name)) {
            assertEquals(1, store.topTen().size());
            assertEquals(8, store.topTen().get(0).playerId);
            assertEquals(0, store.topTen().get(0).score);
        }
    }
}
