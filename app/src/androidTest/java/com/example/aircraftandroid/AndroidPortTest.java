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
