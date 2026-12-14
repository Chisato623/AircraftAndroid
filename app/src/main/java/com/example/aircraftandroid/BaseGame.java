package com.example.aircraftandroid;

import android.content.Context;
import android.content.res.Resources;
import androidx.annotation.WorkerThread;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.LightingColorFilter;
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
    private final RectF heroBounds = new RectF();
    private final LightingColorFilter scatterTint = new LightingColorFilter(0xFFFFB5BC, 0xFF700000);
    private final LightingColorFilter circularTint = new LightingColorFilter(0xFFFFEA99, 0xFF704000);
    private final RectF destination = new RectF();
    private final int difficulty;
    private final SurfaceHolder renderHolder;
    private final Resources resources;
    private final Game game;
    private final Runnable pauseRequested;
    private float scale = 1, touchX, touchY;
    private int pointerId = -1;
    private boolean foreground, paused, surfaceReady, redraw;
    // Negative during normal play. The UI clock drives preview frames without advancing the game.
    private float launch = -1;
    private Runnable afterLaunchFrame;
    private Thread renderThread;
    private volatile String ramLabel = "RAM: --";
    private final BattleHud hud;
    private final Explosions explosions = new Explosions();
    private volatile boolean showStats = true;
    private IntConsumer publishScore;

    void setShowStats(boolean enabled) {
        synchronized (stateLock) {
            showStats = enabled;
            requestFrame();
        }
    }

    void setOnline(IntConsumer publishScore) {
        synchronized (stateLock) { this.publishScore = publishScore; }
    }

    void updateMatch(String rival, String time) {
        synchronized (stateLock) {
            hud.updateMatch(rival, time);
            requestFrame();
        }
    }

    BaseGame(Context context, int difficulty, boolean hexMode, long seed, MySoundPool sounds, Consumer<Boolean> bossMusic,
             IntConsumer gameOver, Runnable pauseRequested, Runnable hexChoiceReady) {
        super(context);
        this.difficulty = difficulty;
        hud = new BattleHud(difficulty);
        this.pauseRequested = pauseRequested;
        game = new Game(difficulty, new Game.Events() {
            @Override public void sound(String name) { onUi(() -> sounds.play(name)); }
            @Override public void bossMusic(boolean boss) { onUi(() -> bossMusic.accept(boss)); }
            @Override public void gameOver(int score) { onUi(() -> gameOver.accept(score)); }
            @Override public void hexChoiceReady() { onUi(hexChoiceReady); }
            @Override public void enemyDestroyed(AbstractAircraft enemy) { explosions.spawn(enemy); }
        }, hexMode, seed);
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

    void previewLaunch(float fraction, Runnable posted) {
        synchronized (stateLock) {
            launch = fraction;
            afterLaunchFrame = posted;
            requestFrame();
        }
    }

    void initialHeroBounds(RectF bounds) {
        synchronized (stateLock) {
            HeroAircraft hero = game.getHero();
            float x = hero.getLocationX(), y = hero.getLocationY();
            float half = hero.getHeight() / 2f;
            bounds.set((x - half) * scale, (y - half) * scale, (x + half) * scale, (y + half) * scale);
        }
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
        }
    }

    @Override public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        synchronized (stateLock) {
            if (!surfaceReady || width <= 0 || height <= 0) return;
            scale = width / (float) Main.WINDOW_WIDTH;
            game.resizeField((int) Math.ceil(height * (double) Main.WINDOW_WIDTH / width));
            pointerId = -1;
            requestFrame();
            if (renderThread == null) {
                renderThread = new Thread(this, "AircraftRender");
                renderThread.start();
            }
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
        String fpsLabel = "FPS: --";
        ramLabel = "RAM: --";
        ScheduledExecutorService memorySampler = Executors.newSingleThreadScheduledExecutor();
        try {
            Debug.MemoryInfo memoryInfo = new Debug.MemoryInfo();
            memorySampler.scheduleWithFixedDelay(() -> {
                if (!showStats) return;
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
                        explosions.tick();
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
                        fpsLabel = "FPS: --";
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
                Runnable posted = null;
                try {
                    synchronized (stateLock) {
                        if (surfaceReady) {
                            float progress = hasTick && isPlaying()
                                    ? Math.min(1f, (System.nanoTime() - lastTick) / (float) TICK_NANOS) : 1f;
                            drawFrame(canvas, background, fpsLabel, progress);
                            posted = afterLaunchFrame;
                            afterLaunchFrame = null;
                        }
                    }
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
                if (posted != null) onUi(posted);
                if (playing) {
                    long now = SystemClock.uptimeMillis();
                    if (fpsWindowStart < 0) {
                        fpsWindowStart = now;
                    } else {
                        postedFrames++;
                        long elapsed = now - fpsWindowStart;
                        if (elapsed >= 1_000) {
                            fpsLabel = "FPS: " + Math.round(postedFrames * 1_000.0 / elapsed);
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
        return launch < 0 && foreground && !paused && !game.isOver() && !game.isChoosingHex();
    }

    private void drawFrame(Canvas canvas, Bitmap background, String fpsLabel, float progress) {
        canvas.drawColor(Color.rgb(7, 14, 25));
        int saved = canvas.save();
        canvas.scale(scale, scale);
        // Each tick scrolls one pixel. Wrap the interpolated offset at the tile seam.
        float top = game.getBackgroundTop() - 1f + progress;
        if (launch >= 0) top = -26f * (1 - launch);
        if (top < 0) top += Main.WINDOW_HEIGHT;
        for (float y = top - Main.WINDOW_HEIGHT; y < game.getFieldHeight(); y += Main.WINDOW_HEIGHT) {
            destination.set(0, y, Main.WINDOW_WIDTH, y + Main.WINDOW_HEIGHT);
            canvas.drawBitmap(background, null, destination, paint);
        }
        if (launch >= 0 && launch < 1f) {
            // The overlay owns the aircraft until the final frame has been posted.
            if (launch > .74f) {
                float remaining = (1 - launch) / .26f;
                canvas.translate(0, -BattleHud.HEIGHT * remaining * remaining);
                hud.draw(canvas, game, null, fpsLabel, ramLabel, showStats);
            }
            canvas.restoreToCount(saved);
            return;
        }
        explosions.draw(canvas, progress);
        drawObjects(canvas, game.getEnemyBullets(), progress);
        drawObjects(canvas, game.getHeroBullets(), progress);
        List<AbstractAircraft> enemies = game.getEnemies();
        BossEnemy boss = null;
        for (int i = 0; i < enemies.size(); i++) {
            AbstractAircraft enemy = enemies.get(i);
            if (enemy instanceof BossEnemy && !enemy.notValid()) boss = (BossEnemy) enemy;
            drawObject(canvas, enemy, enemyImage(enemy), progress);
        }
        drawObjects(canvas, game.getProps(), progress);
        HeroAircraft hero = game.getHero();
        if (!hero.notValid()) {
            float x = hero.getLocationX(), y = hero.getLocationY(), half = hero.getHeight() / 2f;
            heroBounds.set(x - half, y - half, x + half, y + half);
            paint.setColorFilter(hero.getFireMode() == HeroAircraft.FIRE_MODE_SCATTER ? scatterTint
                    : hero.getFireMode() == HeroAircraft.FIRE_MODE_CIRCULAR ? circularTint : null);
            canvas.drawBitmap(hero.getImage(), null, heroBounds, paint);
            paint.setColorFilter(null);
        }
        if (game.isShieldReady()) {
            paint.setColor(0x8846CEF4);
            canvas.drawCircle(hero.getLocationX(), hero.getLocationY(), 28, paint);
        }
        paint.setColor(Color.YELLOW);
        canvas.drawCircle(hero.getLocationX(), hero.getLocationY(), 5, paint);
        hud.draw(canvas, game, boss, fpsLabel, ramLabel, showStats);
        if ((paused || game.isChoosingHex()) && !game.isOver()) {
            paint.setColor(0x88000000);
            canvas.drawRect(0, BattleHud.HEIGHT, Main.WINDOW_WIDTH, game.getFieldHeight(), paint);
        }
        canvas.restoreToCount(saved);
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
        if (launch >= 0 || game.isChoosingHex()) return true;
        if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
            float x = event.getX() / scale, y = event.getY() / scale;
            if (x < 0 || x > Main.WINDOW_WIDTH || y < 0 || y > game.getFieldHeight()) return false;
            if (BattleHud.hitsButton(x, y)) { performClick(); pauseRequested.run(); return true; }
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
