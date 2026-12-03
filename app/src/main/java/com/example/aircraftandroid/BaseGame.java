package com.example.aircraftandroid;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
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
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Renders the game on a worker thread while Android owns input and dialogs. */
final class BaseGame extends SurfaceView implements SurfaceHolder.Callback, Runnable {
    private final Object stateLock = new Object();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    private final RectF destination = new RectF();
    private final Bitmap background;
    private final Game game;
    private final Runnable pauseRequested;
    private float scale = 1, offsetX, offsetY, touchX, touchY;
    private int pointerId = -1;
    private boolean foreground, paused, surfaceReady, redraw;
    private Thread renderThread;

    BaseGame(Context context, int difficulty, boolean hexMode, MySoundPool sounds, Consumer<Boolean> bossMusic,
             IntConsumer gameOver, Runnable pauseRequested, Runnable hexChoiceReady) {
        super(context);
        this.pauseRequested = pauseRequested;
        game = new Game(difficulty, new Game.Events() {
            @Override public void sound(String name) { onUi(() -> sounds.play(name)); }
            @Override public void bossMusic(boolean boss) { onUi(() -> bossMusic.accept(boss)); }
            @Override public void gameOver(int score) { onUi(() -> gameOver.accept(score)); }
            @Override public void hexChoiceReady() { onUi(hexChoiceReady); }
        }, hexMode);
        background = difficulty == 0 ? ImageManager.BACKGROUND_IMAGE
                : difficulty == 1 ? ImageManager.BACKGROUND_IMAGE_3 : ImageManager.BACKGROUND_IMAGE_5;
        setContentDescription("飞机大战：拖动手指移动飞机，自动射击。右上角暂停。");
        setFocusable(true);
        setKeepScreenOn(true);
        getHolder().addCallback(this);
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
            pauseGame();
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

    @Override public void run() {
        SurfaceHolder holder = getHolder();
        long nextTick = SystemClock.uptimeMillis() + Game.TICK_MS;
        try {
            while (true) {
                synchronized (stateLock) {
                    if (!surfaceReady) return;
                    boolean playing = foreground && !paused && !game.isOver() && !game.isChoosingHex();
                    long now = SystemClock.uptimeMillis();
                    if (!playing) nextTick = now + Game.TICK_MS;
                    if (playing && now >= nextTick) {
                        game.tick();
                        nextTick = Math.max(nextTick + Game.TICK_MS, now);
                        redraw = true;
                    }
                    if (!redraw) {
                        stateLock.wait(playing ? Math.max(1, nextTick - now) : 0);
                        continue;
                    }
                    redraw = false;
                }
                Canvas canvas = holder.lockCanvas();
                if (canvas == null) continue;
                try {
                    synchronized (stateLock) {
                        if (surfaceReady) drawFrame(canvas);
                    }
                } finally {
                    holder.unlockCanvasAndPost(canvas);
                }
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void drawFrame(Canvas canvas) {
        canvas.drawColor(Color.rgb(7, 14, 25));
        int saved = canvas.save();
        canvas.translate(offsetX, offsetY);
        canvas.scale(scale, scale);
        canvas.clipRect(0, 0, Main.WINDOW_WIDTH, Main.WINDOW_HEIGHT);
        int top = game.getBackgroundTop();
        destination.set(0, top - Main.WINDOW_HEIGHT, Main.WINDOW_WIDTH, top);
        canvas.drawBitmap(background, null, destination, paint);
        destination.offset(0, Main.WINDOW_HEIGHT);
        canvas.drawBitmap(background, null, destination, paint);
        drawObjects(canvas, game.getEnemyBullets());
        drawObjects(canvas, game.getHeroBullets());
        for (AbstractAircraft enemy : game.getEnemies()) drawObject(canvas, enemy, enemyImage(enemy));
        drawObjects(canvas, game.getProps());
        HeroAircraft hero = game.getHero();
        Bitmap heroImage = hero.getFireMode() == HeroAircraft.FIRE_MODE_SCATTER ? ImageManager.HERO_FIRE_IMAGE
                : hero.getFireMode() == HeroAircraft.FIRE_MODE_CIRCULAR ? ImageManager.HERO_SUPER_FIRE_IMAGE : ImageManager.HERO_IMAGE;
        drawObject(canvas, hero, heroImage);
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
        canvas.drawText("得分 " + game.getScore(), 14, 25, paint);
        paint.setFakeBoldText(false);
        paint.setTextSize(16);
        canvas.drawText("生命 " + hero.getHp() + " / 100", 14, 47, paint);
        if (game.getWaveNumber() > 0) {
            canvas.drawText("第 " + game.getWaveNumber() + " / 3 波 · " + game.getWaveSecondsLeft() + " 秒", 170, 25, paint);
            if (game.hasShield()) canvas.drawText(game.isShieldReady() ? "护盾就绪" : "护盾充能中", 170, 47, paint);
        }
        paint.setTextSize(20);
        canvas.drawText("暂停", 445, 35, paint);
        if ((paused || game.isChoosingHex()) && !game.isOver()) {
            paint.setColor(0x88000000);
            canvas.drawRect(0, 57, 512, 768, paint);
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
    private void drawObjects(Canvas canvas, Iterable<? extends AbstractFlyingObject> objects) {
        for (AbstractFlyingObject object : objects) drawObject(canvas, object, object.getImage());
    }
    private void drawObject(Canvas canvas, AbstractFlyingObject object, Bitmap image) {
        if (!object.notValid()) canvas.drawBitmap(image, object.getLocationX() - image.getWidth() / 2f,
                object.getLocationY() - image.getHeight() / 2f, paint);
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
