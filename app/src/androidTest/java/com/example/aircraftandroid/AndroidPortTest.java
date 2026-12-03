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
    @Test public void menuStartsGameAndBackgroundRequiresExplicitResume() {
        try (ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity -> {
                View start = findText(activity.getWindow().getDecorView(), "开始游戏");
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
                    assertTrue(pause.getButton(android.content.DialogInterface.BUTTON_POSITIVE).performClick());
                } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
            });
            // AlertDialog delivers its button listener through a Handler message.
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
