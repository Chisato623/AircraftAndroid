package com.example.aircraftandroid;

import android.app.Dialog;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.platform.app.InstrumentationRegistry;
import edu.hitsz.net.GameClient;
import edu.hitsz.net.Message;
import edu.hitsz.net.RoomServer;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.Test;
import static edu.hitsz.net.Message.Type.*;
import static org.junit.Assert.*;

public class RoomLobbyTest {
    private static TextView find(View view, String name) {
        if (view instanceof TextView && (name.contentEquals(((TextView) view).getText())
                || name.equals(view.getContentDescription()))) return (TextView) view;
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                TextView match = find(group.getChildAt(i), name);
                if (match != null) return match;
            }
        }
        return null;
    }

    private static View panel(MainActivity activity) {
        try {
            java.lang.reflect.Field field = MainActivity.class.getDeclaredField("dialog");
            field.setAccessible(true);
            return ((Dialog) field.get(activity)).getWindow().getDecorView();
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    // Use -e discover true on a multicast-capable test network with LAN permission granted.
    @Test public void joinByCodeAndReady() throws Exception {
        boolean discover = Boolean.parseBoolean(InstrumentationRegistry.getArguments().getString("discover"));
        BlockingQueue<Message> events = new LinkedBlockingQueue<>();
        try (RoomServer room = new RoomServer();
             GameClient host = new GameClient(events::add);
             ActivityScenario<MainActivity> scenario = ActivityScenario.launch(MainActivity.class)) {
            host.start("127.0.0.1", room.port(), room.hostRequest(2147483646));
            assertEquals(ROOM_INFO, events.poll(5, TimeUnit.SECONDS).type);
            RoomDiscovery ad = new RoomDiscovery(InstrumentationRegistry.getInstrumentation().getTargetContext());
            try {
                scenario.onActivity(activity -> {
                    if (discover) ad.advertise(room.code(), room.port(), text -> fail(text));
                    activity.returnToLobby();
                    find(panel(activity), "加入房间").performClick();
                    find(panel(activity), "房间号").setText(String.valueOf(room.code()));
                    if (!discover) find(panel(activity), "直连地址（选填）").setText("127.0.0.1:" + room.port());
                    find(panel(activity), "确认加入").performClick();
                });
                Message joined = events.poll(13, TimeUnit.SECONDS);
                assertNotNull("No guest joined", joined);
                assertEquals(ROOM_INFO, joined.type);
                assertTrue(joined.get(1) >= 0);
                java.util.concurrent.atomic.AtomicBoolean clicked = new java.util.concurrent.atomic.AtomicBoolean();
                for (int i = 0; i < 50 && !clicked.get(); i++) {
                    scenario.onActivity(activity -> {
                        TextView ready = find(panel(activity), "准备");
                        if (ready != null) clicked.set(ready.performClick());
                    });
                    if (!clicked.get()) Thread.sleep(50);
                }
                assertTrue(clicked.get());
                assertEquals(1, events.poll(5, TimeUnit.SECONDS).get(2));
            } finally {
                InstrumentationRegistry.getInstrumentation().runOnMainSync(ad::close);
            }
        }
    }
}
