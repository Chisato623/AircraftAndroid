package com.example.aircraftandroid;

import android.content.Context;
import android.content.res.Resources;
import androidx.annotation.WorkerThread;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Build;
import android.os.Debug;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import edu.hitsz.aircraft.*;
import edu.hitsz.application.Game;
import edu.hitsz.application.HexUpgrade;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.music.MySoundPool;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Renders the game on a worker thread while Android owns input and dialogs. */
final class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private static final long TICK_NANOS = TimeUnit.MILLISECONDS.toNanos(Game.TICK_MS);
    private static final long FRAME_NANOS = TimeUnit.SECONDS.toNanos(1) / 60;
    private final Object stateLock = new Object();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final int difficulty;
    private final SurfaceHolder renderHolder;
    private final Resources resources;
    private final Game game;
    private final Runnable pauseRequested;
    private float scale = 1, offsetX, offsetY, touchX, touchY;
    private int pointerId = -1;
    private boolean foreground, paused, surfaceReady, redraw;
    private Thread renderThread;
    private volatile String ramLabel = "RAM: --";
    private int displayedScore, displayedHp, displayedWave, displayedSeconds;
    private String scoreLabel, hpLabel, waveLabel;
    private IntConsumer publishScore;
    private String rivalLabel, timeLabel;

    void setOnline(IntConsumer publishScore) {
        synchronized (stateLock) { this.publishScore = publishScore; }
    }

    void updateMatch(String rival, String time) {
        synchronized (stateLock) {
            rivalLabel = rival;
            timeLabel = time;
            requestFrame();
        }
    }

    BaseGame(Context context, int difficulty, boolean hexMode, MySoundPool sounds, Consumer<Boolean> bossMusic,
             IntConsumer gameOver, Runnable pauseRequested, Runnable hexChoiceReady) {
        super(context);
        this.difficulty = difficulty;
        this.pauseRequested = pauseRequested;
        game = new Game(difficulty, new Game.Events() {
            @Override public void sound(String name) { onUi(() -> sounds.play(name)); }
            @Override public void bossMusic(boolean boss) { onUi(() -> bossMusic.accept(boss)); }
            @Override public void gameOver(int score) { onUi(() -> gameOver.accept(score)); }
            @Override public void hexChoiceReady() { onUi(hexChoiceReady); }
        }, hexMode);
        setContentDescription("飞机大战：拖动手指移动飞机，自动射击。右上角暂停。");
        setFocusable(true);
        setKeepScreenOn(true);
        resources = context.getResources();
        renderHolder = getHolder();
        renderHolder.addCallback(this);
    }

    private void onUi(Runnable action) {
        post(() -> {
            if (isAttachedToWindow()) action.run();
        });
    }

    boolean isOver() {
        synchronized (stateLock) { return game.isOver(); }
    }

    boolean isPaused() {
        synchronized (stateLock) { return paused; }
    }

    List<HexUpgrade> hexChoices() {
        synchronized (stateLock) { return game.getHexChoices(); }
    }

    boolean chooseHex(HexUpgrade upgrade) {
        synchronized (stateLock) {
            if (!game.chooseHex(upgrade)) return false;
            pointerId = -1;
            paused = false;
            requestFrame();
            return true;
        }
    }

    boolean isHexRunCleared() {
        synchronized (stateLock) { return game.isHexRunCleared(); }
    }

    void activate() {
        synchronized (stateLock) {
            foreground = true;
            requestFrame();
        }
    }

    void deactivate() {
        synchronized (stateLock) {
            foreground = false;
            paused = true;
            pointerId = -1;
            // Detaching a surface must not enqueue a final hardware frame.
            redraw = false;
            stateLock.notifyAll();
        }
    }

    void pauseGame() {
        synchronized (stateLock) {
            paused = true;
            pointerId = -1;
            requestFrame();
        }
    }

    void resumeGame() {
        synchronized (stateLock) {
            paused = false;
            requestFrame();
        }
    }

    // Called with stateLock held.
    private void requestFrame() {
        redraw = true;
        stateLock.notifyAll();
    }

    @Override public void surfaceCreated(SurfaceHolder holder) {
        synchronized (stateLock) {
            surfaceReady = true;
            requestFrame();
            renderThread = new Thread(this, "AircraftRender");
            renderThread.start();
        }
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        synchronized (stateLock) {
            scale = Math.max(0.001f, Math.min(width / (float) Main.WINDOW_WIDTH, height / (float) Main.WINDOW_HEIGHT));
            offsetX = (width - Main.WINDOW_WIDTH * scale) / 2;
            offsetY = (height - Main.WINDOW_HEIGHT * scale) / 2;
            requestFrame();
        }
    }

    @Override public void surfaceDestroyed(SurfaceHolder holder) {
        synchronized (stateLock) {
            surfaceReady = false;
            pointerId = -1;
            stateLock.notifyAll();
        }
        // Android may release the surface as soon as this callback returns.
        boolean interrupted = false;
        while (renderThread != null) {
            try {
                renderThread.join();
                renderThread = null;
            } catch (InterruptedException exception) {
                interrupted = true;
            }
        }
        if (interrupted) Thread.currentThread().interrupt();
    }

    @WorkerThread
    @Override public void run() {
        SurfaceHolder holder = renderHolder;
        Bitmap background = ImageManager.loadBackground(resources, difficulty);
        long nextTick = 0, nextFrame = 0, lastTick = 0;
        boolean wasPlaying = false, hasTick = false;
        boolean hardwareCanvas = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O;
        boolean hasHardwareFrame = false;
        long fpsWindowStart = -1;
        int postedFrames = 0;
        String fpsLabel = "FPS：--";
        ramLabel = "RAM: --";
        ScheduledExecutorService memorySampler = Executors.newSingleThreadScheduledExecutor();
        try {
            Debug.MemoryInfo memoryInfo = new Debug.MemoryInfo();
            memorySampler.scheduleWithFixedDelay(() -> {
                Debug.getMemoryInfo(memoryInfo);
                ramLabel = "RAM: " + Math.round(memoryInfo.getTotalPss() / 1024.0) + " MB";
            }, 0, 2, TimeUnit.SECONDS);
            while (true) {
                boolean playing;
                synchronized (stateLock) {
                    if (!surfaceReady) return;
                    playing = isPlaying();
                    long now = System.nanoTime();
                    if (playing && !wasPlaying) {
                        nextTick = now + TICK_NANOS;
                        nextFrame = now;
                    }
                    if (playing && now >= nextTick) {
                        game.tick();
                        if (publishScore != null) publishScore.accept(game.getScore());
                        lastTick = now;
                        hasTick = true;
                        nextTick = Math.max(nextTick + TICK_NANOS, now);
                        playing = isPlaying();
                        if (!playing) redraw = true;
                    }
                    wasPlaying = playing;
                    if (!playing) {
                        hasTick = false;
                        fpsWindowStart = -1;
                        postedFrames = 0;
                        fpsLabel = "FPS：--";
                    }
                    if (playing && now < nextFrame) {
                        TimeUnit.NANOSECONDS.timedWait(stateLock, Math.min(nextTick, nextFrame) - now);
                        continue;
                    }
                    if (!playing && !redraw) {
                        stateLock.wait();
                        continue;
                    }
                    if (playing) nextFrame += ((now - nextFrame) / FRAME_NANOS + 1) * FRAME_NANOS;
                    redraw = false;
                }
                Canvas canvas;
                try {
                    canvas = hardwareCanvas ? holder.lockHardwareCanvas() : holder.lockCanvas();
                } catch (IllegalStateException unavailable) {
                    if (hardwareCanvas && !hasHardwareFrame) {
                        hardwareCanvas = false;
                        synchronized (stateLock) {
                            if (surfaceReady) requestFrame();
                        }
                    }
                    continue;
                }
                if (canvas == null) continue;
                hasHardwareFrame |= hardwareCanvas;
                try {
                    synchronized (stateLock) {
                        if (surfaceReady) {
                            float progress = hasTick && isPlaying()
                                    ? Math.min(1f, (System.nanoTime() - lastTick) / (float) TICK_NANOS) : 1f;
                            drawFrame(canvas, background, fpsLabel, progress);
                        }
                    }
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
                if (playing) {
                    long now = SystemClock.uptimeMillis();
                    if (fpsWindowStart < 0) {
                        fpsWindowStart = now;
                    } else {
                        postedFrames++;
                        long elapsed = now - fpsWindowStart;
                        if (elapsed >= 1_000) {
                            fpsLabel = "FPS：" + Math.round(postedFrames * 1_000.0 / elapsed);
                            fpsWindowStart = now;
                            postedFrames = 0;
                        }
                    }
                }
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } finally {
            memorySampler.shutdownNow();
        }
    }

    // Called with stateLock held.
    private boolean isPlaying() {
        return foreground && !paused && !game.isOver() && !game.isChoosingHex();
    }

    private void drawFrame(Canvas canvas, Bitmap background, String fpsLabel, float progress) {
        canvas.drawColor(Color.rgb(7, 14, 25));
        int saved = canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);
        canvas.clipRect(0, 0, Main.WINDOW_WIDTH, Main.WINDOW_HEIGHT);
        // Each tick scrolls one pixel. Wrap the interpolated offset at the tile seam.
        float top = game.getBackgroundTop() - 1f + progress;
        if (top < 0) top += Main.WINDOW_HEIGHT;
        destination.set(0, top - Main.WINDOW_HEIGHT, Main.WINDOW_WIDTH, top);
        canvas.drawBitmap(background, null, destination, paint);
        destination.offset(0, Main.WINDOW_HEIGHT);
        canvas.drawBitmap(background, null, destination, paint);
        drawObjects(canvas, game.getEnemyBullets(), progress);
        drawObjects(canvas, game.getHeroBullets(), progress);
        List<AbstractAircraft> enemies = game.getEnemies();
        for (int i = 0; i < enemies.size(); i++) {
            AbstractAircraft enemy = enemies.get(i);
            drawObject(canvas, enemy, enemyImage(enemy), progress);
        }
        drawObjects(canvas, game.getProps(), progress);
        HeroAircraft hero = game.getHero();
        Bitmap heroImage = hero.getFireMode() == HeroAircraft.FIRE_MODE_SCATTER ? ImageManager.HERO_FIRE_IMAGE
                : hero.getFireMode() == HeroAircraft.FIRE_MODE_CIRCULAR ? ImageManager.HERO_SUPER_FIRE_IMAGE : ImageManager.HERO_IMAGE;
        drawObject(canvas, hero, heroImage, 1f);
        if (game.isShieldReady()) {
            paint.setColor(0x8846CEF4);
            canvas.drawCircle(hero.getLocationX(), hero.getLocationY(), 28, paint);
        }
        paint.setColor(Color.YELLOW);
        canvas.drawCircle(hero.getLocationX(), hero.getLocationY(), 5, paint);
        paint.setColor(0xCC0B1423);
        canvas.drawRect(0, 0, 512, 57, paint);
        paint.setColor(Color.WHITE);
        paint.setTextSize(21);
        paint.setFakeBoldText(true);
        updateHudLabels(hero.getHp());
        canvas.drawText(scoreLabel, 14, 25, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(16);
        canvas.drawText(hpLabel, 14, 47, paint);
        if (rivalLabel != null) {
            paint.setColor(0xFF80D8FF);
            canvas.drawText(rivalLabel, 155, 25, paint);
            canvas.drawText(timeLabel, 155, 47, paint);
            paint.setColor(Color.WHITE);
        } else if (displayedWave > 0) {
            canvas.drawText(waveLabel, 170, 25, paint);
            if (game.hasShield()) canvas.drawText(game.isShieldReady() ? "护盾就绪" : "护盾充能中", 170, 47, paint);
        }
        paint.setTextAlign(Paint.Align.RIGHT);
        paint.setTextSize(14);
        canvas.drawText(fpsLabel, 498, 16, paint);
        canvas.drawText(ramLabel, 498, 33, paint);
        paint.setTextSize(16);
        canvas.drawText(publishScore == null ? "暂停" : "退出", 498, 51, paint);
        paint.setTextAlign(Paint.Align.LEFT);
        if ((paused || game.isChoosingHex()) && !game.isOver()) {
            paint.setColor(0x88000000);
            canvas.drawRect(0, 57, 512, 768, paint);
        }
        canvas.restoreToCount(saved);
    }

    private void updateHudLabels(int hp) {
        int score = game.getScore();
        if (scoreLabel == null || displayedScore != score) {
            displayedScore = score;
            scoreLabel = "得分 " + score;
        }
        if (hpLabel == null || displayedHp != hp) {
            displayedHp = hp;
            hpLabel = "生命 " + hp + " / 100";
        }
        int wave = game.getWaveNumber();
        int seconds = game.getWaveSecondsLeft();
        if (displayedWave != wave || displayedSeconds != seconds) {
            displayedWave = wave;
            displayedSeconds = seconds;
            if (wave > 0) waveLabel = "第 " + wave + " / 3 波 · " + seconds + " 秒";
        }
    }

    private Bitmap enemyImage(AbstractAircraft enemy) {
        if (!enemy.isFrozenOrSlowed()) return enemy.getImage();
        if (enemy instanceof MobEnemy) return ImageManager.MOB_ENEMY_FROZEN_IMAGE;
        if (enemy instanceof EliteEnemyPro) return ImageManager.ELITE_PRO_ENEMY_FROZEN_IMAGE;
        if (enemy instanceof EliteEnemyPlus) return ImageManager.ELITE_PLUS_ENEMY_FROZEN_IMAGE;
        if (enemy instanceof EliteEnemy) return ImageManager.ELITE_ENEMY_FROZEN_IMAGE;
        return enemy.getImage();
    }
    private void drawObjects(Canvas canvas, List<? extends AbstractFlyingObject> objects, float progress) {
        for (int i = 0; i < objects.size(); i++) {
            AbstractFlyingObject object = objects.get(i);
            drawObject(canvas, object, object.getImage(), progress);
        }
    }
    private void drawObject(Canvas canvas, AbstractFlyingObject object, Bitmap image, float progress) {
        if (!object.notValid()) canvas.drawBitmap(image, object.renderX(progress) - image.getWidth() / 2f,
                object.renderY(progress) - image.getHeight() / 2f, paint);
    }
    @Override public boolean onTouchEvent(MotionEvent event) {
        synchronized (stateLock) {
            return handleTouch(event);
        }
    }

    private boolean handleTouch(MotionEvent event) {
        if (game.isChoosingHex()) return true;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float x = (event.getX() - offsetX) / scale, y = (event.getY() - offsetY) / scale;
            if (x < 0 || x > 512 || y < 0 || y > 768) return false;
            if (x >= 420 && y <= 57) { performClick(); pauseRequested.run(); return true; }
            if (paused || game.isOver()) return true;
            pointerId = event.getPointerId(0);
            touchX = event.getX(); touchY = event.getY();
            return true;
        }
        if (event.getActionMasked() == MotionEvent.ACTION_MOVE && !paused && !game.isOver()) {
            int index = event.findPointerIndex(pointerId);
            if (index >= 0) {
                float x = event.getX(index), y = event.getY(index);
                game.moveHero(game.getHero().getLocationX() + (x - touchX) / scale,
                        game.getHero().getLocationY() + (y - touchY) / scale);
                touchX = x; touchY = y;
                requestFrame();
            }
        }
        if (event.getActionMasked() == MotionEvent.ACTION_UP || event.getActionMasked() == MotionEvent.ACTION_CANCEL
                || (event.getActionMasked() == MotionEvent.ACTION_POINTER_UP && event.getPointerId(event.getActionIndex()) == pointerId)) {
            pointerId = -1;
            if (event.getActionMasked() == MotionEvent.ACTION_UP) performClick();
        }
        return true;
    }
    @Override public boolean performClick() { super.performClick(); return true; }
}
