package edu.hitsz.music;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.SoundPool;
import android.util.Log;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Preloads and plays short game effects. Call from the main thread. */
public final class MySoundPool {
    private static final int MAX_STREAMS = 8;
    private static final float EFFECT_GAIN = 0.7f;
    private final SoundPool pool;
    private final Map<String, Integer> sounds = new HashMap<>();
    private final Set<Integer> loaded = new HashSet<>();
    private final ArrayDeque<Integer> recentStreams = new ArrayDeque<>();
    private float gain = EFFECT_GAIN;
    private boolean paused = true;
    private boolean released;

    public MySoundPool(Context context) {
        pool = new SoundPool.Builder().setMaxStreams(MAX_STREAMS).setAudioAttributes(
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        pool.setOnLoadCompleteListener((soundPool, id, status) -> {
            if (status == 0) loaded.add(id);
            else Log.w("MySoundPool", "Cannot decode sound sample " + id + ": " + status);
        });
        for (String name : new String[]{"bullet_hit", "bomb_explosion", "get_supply", "game_over"}) {
            try (AssetFileDescriptor file = context.getAssets().openFd("videos/" + name + ".wav")) {
                sounds.put(name, pool.load(file, 1));
            } catch (IOException exception) {
                Log.w("MySoundPool", "Cannot load " + name, exception);
            }
        }
    }

    public void play(String name) {
        Integer id = sounds.get(name);
        if (!released && !paused && gain > 0f && id != null && loaded.contains(id)) {
            int stream = pool.play(id, gain, gain, 1, 0, 1f);
            if (stream != 0) {
                if (recentStreams.size() == MAX_STREAMS) recentStreams.removeFirst();
                recentStreams.addLast(stream);
            }
        }
    }

    public void setVolume(float volume) {
        if (released) return;
        gain = volume * EFFECT_GAIN;
        for (int stream : recentStreams) pool.setVolume(stream, gain, gain);
    }

    public void pause() {
        if (released) return;
        paused = true;
        pool.autoPause();
    }

    public void resume() {
        if (released) return;
        paused = false;
        pool.autoResume();
    }

    public void release() {
        if (released) return;
        released = true;
        pool.release();
    }
}
