package com.example.aircraftandroid;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.util.Log;
import edu.hitsz.music.MySoundPool;
import java.io.IOException;

/** Activity-scoped audio; no file paths or storage permissions are required. */
final class AudioManager {
    private final Context context;
    private final MySoundPool effects;
    private MediaPlayer music;
    private float volume;
    private boolean suspended = true, prepared, released;

    AudioManager(Context context, float volume) {
        this.context = context.getApplicationContext();
        effects = new MySoundPool(this.context);
        setVolume(volume);
    }
    MySoundPool soundEffects() { return effects; }
    void music(boolean boss) {
        stopMusic();
        if (released) return;
        MediaPlayer player = new MediaPlayer();
        music = player;
        try (AssetFileDescriptor file = context.getAssets().openFd("videos/" + (boss ? "bgm_boss" : "bgm") + ".wav")) {
            player.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build());
            player.setDataSource(file.getFileDescriptor(), file.getStartOffset(), file.getLength());
            player.setLooping(true);
            player.setOnPreparedListener(p -> {
                if (music != p || released) return;
                prepared = true;
                p.setVolume(volume, volume);
                if (!suspended) p.start();
            });
            player.setOnErrorListener((p, what, extra) -> { stopMusic(); return true; });
            player.prepareAsync();
        } catch (IOException | IllegalStateException e) {
            Log.w("AircraftAudio", "Cannot play background music", e);
            stopMusic();
        }
    }
    void stopMusic() {
        prepared = false;
        if (music != null) { music.release(); music = null; }
    }
    void pause() {
        suspended = true;
        effects.pause();
        if (music != null && prepared && music.isPlaying()) music.pause();
    }
    void resume() {
        suspended = false;
        effects.resume();
        if (music != null && prepared && !music.isPlaying()) music.start();
    }
    float getVolume() { return volume; }
    void setVolume(float value) {
        volume = Math.max(0f, Math.min(1f, value));
        effects.setVolume(volume);
        if (music != null && prepared) music.setVolume(volume, volume);
    }
    void release() {
        released = true;
        stopMusic();
        effects.release();
    }
}
