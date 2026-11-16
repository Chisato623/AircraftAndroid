package edu.hitsz.application;

import javax.sound.sampled.*;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 综合管理音效的加载与播放
 * @author hitsz
 */
public class AudioManager {

    private static final Map<String, Clip> AUDIO_MAP = new HashMap<>();

    // 音效常量
    public static final String BGM = "bgm";
    public static final String BGM_BOSS = "bgm_boss";
    public static final String BOMB_EXPLOSION = "bomb_explosion";
    public static final String BULLET_HIT = "bullet_hit";
    public static final String GAME_OVER = "game_over";
    public static final String GET_SUPPLY = "get_supply";

    private static Clip currentBgmClip = null;

    static {
        try {
            loadAudio(BGM, "src/videos/bgm.wav");
            loadAudio(BGM_BOSS, "src/videos/bgm_boss.wav");
            loadAudio(BOMB_EXPLOSION, "src/videos/bomb_explosion.wav");
            loadAudio(BULLET_HIT, "src/videos/bullet_hit.wav");
            loadAudio(GAME_OVER, "src/videos/game_over.wav");
            loadAudio(GET_SUPPLY, "src/videos/get_supply.wav");
        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("音效加载失败，游戏将继续运行但无音效");
        }
    }

    /**
     * 从文件加载音频到 Clip 并缓存
     */
    private static void loadAudio(String key, String filePath) throws IOException, UnsupportedAudioFileException, LineUnavailableException {
        File audioFile = new File(filePath);
        AudioInputStream audioStream = AudioSystem.getAudioInputStream(audioFile);
        Clip clip = AudioSystem.getClip();
        clip.open(audioStream);
        AUDIO_MAP.put(key, clip);
    }

    /**
     * 获取指定音效的 Clip 对象
     */
    public static Clip getClip(String key) {
        return AUDIO_MAP.get(key);
    }

    /**
     * 播放一次音效（短音效如爆炸、命中、道具、游戏结束）
     * 每次播放会创建一个新的 Clip 副本，避免同一 Clip 被同时播放导致的问题
     */
    public static void playOnce(String key) {
        Clip clip = AUDIO_MAP.get(key);
        if (clip == null) {
            return;
        }
        clip.setFramePosition(0);
        clip.start();
    }
    // 停止当前播放（如果正在播放），重置到开头，然后播放

    /**
     * 停止当前 BGM 并播放新的循环 BGM
     */
    public static void playBgm(String key) {
        // 停止当前 BGM
        stopCurrentBgm();

        Clip clip = AUDIO_MAP.get(key);
        if (clip == null) {
            return;
        }
        currentBgmClip = clip;
        clip.setFramePosition(0);
        clip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    /**
     * 停止当前正在播放的 BGM
     */
    public static void stopCurrentBgm() {
        if (currentBgmClip != null) {
            currentBgmClip.stop();
            currentBgmClip.setFramePosition(0);
            currentBgmClip = null;
        }
    }

    /**
     * 停止所有音效（游戏退出时调用）
     */
    public static void stopAll() {
        for (Clip clip : AUDIO_MAP.values()) {
            if (clip.isRunning()) {
                clip.stop();
            }
            clip.setFramePosition(0);
        }
        currentBgmClip = null;
    }
}