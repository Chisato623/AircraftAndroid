package com.example.aircraftandroid;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.lifecycle.Lifecycle;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class AndroidPortTest {
    @Test public void launchHoldsFirstWaveUntilTheAircraftArrives() throws Exception {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            java.lang.reflect.Field transition = MainActivity.class.getDeclaredField("launch");
            transition.setAccessible(true);
            java.lang.reflect.Field model = BaseGame.class.getDeclaredField("game");
            model.setAccessible(true);
            java.util.concurrent.CountDownLatch arrived = new java.util.concurrent.CountDownLatch(1);
            scenario.onActivity(activity -> {
                View root = activity.getWindow().getDecorView();
                findText(root, "海克斯模式").performClick();
                BaseGame battle = findGame(root);
                assertNotNull(battle);
                try {
                    View overlay = (View) transition.get(activity);
                    if (android.os.Build.VERSION.SDK_INT >= 26 && !android.animation.ValueAnimator.areAnimatorsEnabled()) {
                        assertNull(overlay);
                        arrived.countDown();
                        return;
                    }
                    assertNotNull(overlay);
                    edu.hitsz.application.Game game = (edu.hitsz.application.Game) model.get(battle);
                    assertEquals(0, game.getBackgroundTop());
                    assertEquals(12, game.getWaveSecondsLeft());
                    assertTrue(game.getHeroBullets().isEmpty());
                    overlay.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
                        @Override public void onViewAttachedToWindow(View view) { }
                        @Override public void onViewDetachedFromWindow(View view) { arrived.countDown(); }
                    });
                } catch (IllegalAccessException e) { throw new AssertionError(e); }
            });
            assertTrue(arrived.await(6, java.util.concurrent.TimeUnit.SECONDS));
            scenario.onActivity(activity -> {
                View root = activity.getWindow().getDecorView();
                assertNull(findText(root, "海克斯模式"));
                assertFalse(findGame(root).isPaused());
            });
        }
    }

    @Test public void leaderboardRebindsRecycledRows() {
        try (ActivityScenario<LeaderboardActivity> scenario = ActivityScenario.launch(LeaderboardActivity.class)) {
            scenario.onActivity(activity -> {
                LeaderboardAdapter adapter = new LeaderboardAdapter();
                adapter.setRecords(java.util.Arrays.asList(new ScoreRecord(42, 12345),
                        new ScoreRecord(23, 900), new ScoreRecord(14, 700), new ScoreRecord(2147483647, 80)));
                ViewGroup parent = new android.widget.ListView(activity);
                View row = adapter.getView(0, null, parent);
                assertNotNull(findText(row, "012345"));
                assertSame(row, adapter.getView(3, row, parent));
                assertNotNull(findText(row, "2147483647"));
                assertNotNull(findText(row, "000080"));
                assertNull(findText(row, "012345"));
            });
        }
    }

    @Test public void choosingCardAdvancesToNextWave() throws Exception {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            java.lang.reflect.Field field = BaseGame.class.getDeclaredField("game");
            field.setAccessible(true);
            java.lang.reflect.Field dialog = MainActivity.class.getDeclaredField("dialog");
            dialog.setAccessible(true);
            scenario.onActivity(activity -> {
                View root = activity.getWindow().getDecorView();
                findText(root, "海克斯模式").performClick();
                BaseGame battle = findGame(root);
                battle.pauseGame();
                try {
                    edu.hitsz.application.Game game = (edu.hitsz.application.Game) field.get(battle);
                    // Keep the hero beyond the reach of wave one while advancing the model.
                    game.resizeField(3200);
                    for (int i = 0; i < 12000 / edu.hitsz.application.Game.TICK_MS; i++) game.tick();
                    assertTrue(game.isChoosingHex());
                    game.resizeField(768);
                } catch (IllegalAccessException e) { throw new AssertionError(e); }
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                try {
                    android.app.Dialog selection = (android.app.Dialog) dialog.get(activity);
                    View panel = selection.getWindow().getDecorView();
                    View first = findText(panel, "双翼交火");
                    View second = findText(panel, "连发加速");
                    View third = findText(panel, "充能护盾");
                    assertTrue(first.getParent() instanceof HexCard);
                    assertTrue(third.getParent() instanceof HexCard);
                    assertTrue(((HexCard) second.getParent()).performClick());
                    assertFalse(selection.isShowing());
                    BaseGame battle = findGame(activity.getWindow().getDecorView());
                    assertFalse(battle.isPaused());
                    edu.hitsz.application.Game game = (edu.hitsz.application.Game) field.get(battle);
                    assertEquals(2, game.getWaveNumber());
                    assertEquals(edu.hitsz.application.HexUpgrade.RAPID_FIRE, game.getActiveHex());
                } catch (IllegalAccessException e) { throw new AssertionError(e); }
            });
        }
    }

    @Test public void titleDifficultyCyclesAndSavesEachTap() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                android.content.SharedPreferences prefs = activity.getPreferences(MainActivity.MODE_PRIVATE);
                String[] labels = {"难度 简单", "难度 普通", "难度 困难"};
                int level = prefs.getInt("difficulty", 0);
                View root = activity.getWindow().getDecorView();
                View row = findText(root, labels[level]);
                assertNotNull(row);
                for (int i = 0; i < labels.length; i++) {
                    assertTrue(row.performClick());
                    level = (level + 1) % labels.length;
                    assertSame(row, findText(root, labels[level]));
                    assertEquals(level, prefs.getInt("difficulty", -1));
                }
            });
        }
    }

    @Test public void classicResultShowsScoreAndSupportsRetry() throws Exception {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            java.lang.reflect.Method finish = MainActivity.class.getDeclaredMethod("showGameOver", int.class, boolean.class);
            finish.setAccessible(true);
            java.lang.reflect.Field current = MainActivity.class.getDeclaredField("dialog");
            current.setAccessible(true);
            scenario.onActivity(activity -> {
                findText(activity.getWindow().getDecorView(), "经典模式").performClick();
                findGame(activity.getWindow().getDecorView()).pauseGame();
                try {
                    finish.invoke(activity, 1250, false);
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> {
                try {
                    android.app.Dialog result = (android.app.Dialog) current.get(activity);
                    View panel = result.getWindow().getDecorView();
                    assertTrue(findText(panel, "001250") instanceof ArcadeSettings.Score);
                    assertNotNull(findText(panel, "保存成绩"));
                    assertNotNull(findText(panel, "返回菜单"));
                    assertTrue(findText(panel, "再来一次").performClick());
                    assertFalse(result.isShowing());
                    assertFalse(findGame(activity.getWindow().getDecorView()).isPaused());
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
        }
    }

    @Test public void menuStartsGameAndBackgroundRequiresExplicitResume() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View start = findText(activity.getWindow().getDecorView(), "经典模式");
                assertNotNull(start);
                assertTrue(start.performClick());
            });
            scenario.onActivity(activity -> assertNotNull(findGame(activity.getWindow().getDecorView())));
            scenario.moveToState(Lifecycle.State.CREATED);
            scenario.moveToState(Lifecycle.State.RESUMED);
            scenario.onActivity(activity -> {
                BaseGame game = findGame(activity.getWindow().getDecorView());
                assertTrue(game.isPaused());
                try {
                    java.lang.reflect.Field field = MainActivity.class.getDeclaredField("dialog");
                    field.setAccessible(true);
                    androidx.appcompat.app.AlertDialog pause = (androidx.appcompat.app.AlertDialog) field.get(activity);
                    assertNotNull(pause);
                    assertTrue(pause.isShowing());
                    View panel = pause.getWindow().getDecorView();
                    assertTrue(findText(panel, "游戏已暂停") instanceof ArcadeSettings.Label);
                    assertTrue(findText(panel, "返回菜单") instanceof ArcadeSettings.Label);
                    java.util.ArrayList<View> meters = new java.util.ArrayList<>();
                    panel.findViewsWithText(meters, "游戏音量", View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
                    assertEquals(1, meters.size());
                    assertTrue(meters.get(0) instanceof ArcadeSettings.Meter);
                    assertTrue(findText(panel, "继续游戏").performClick());
                    assertFalse(pause.isShowing());
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            InstrumentationRegistry.getInstrumentation().waitForIdleSync();
            scenario.onActivity(activity -> assertFalse(findGame(activity.getWindow().getDecorView()).isPaused()));
        }
    }

    private static View findText(View view, String text) {
        if (view instanceof TextView && text.contentEquals(((TextView) view).getText())) return view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                View result = findText(group.getChildAt(i), text);
                if (result != null) return result;
            }
        }
        return null;
    }
    private static BaseGame findGame(View view) {
        if (view instanceof BaseGame) return (BaseGame) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                BaseGame result = findGame(group.getChildAt(i));
                if (result != null) return result;
            }
        }
        return null;
    }
}
