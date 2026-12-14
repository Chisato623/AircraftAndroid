package com.example.aircraftandroid;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.BitmapDrawable;
import android.os.SystemClock;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import edu.hitsz.application.ImageManager;

/** The menu stays over the new SurfaceView until its first background frame is ready. */
final class LaunchTransition extends View {
    private final FrameLayout root;
    private final View menuLayer;
    private final TitleMenu menu;
    private final ImageView plane;
    private final BaseGame battle;
    private final Bitmap titleImage, gameImage = ImageManager.HERO_IMAGE;
    private final Runnable completed;
    private static final int DURATION_MS = 1060;
    private final Runnable nextFrame = this::advance;
    private long elapsed, lastFrame;
    private final RectF start = new RectF(), target = new RectF(), sprite = new RectF();
    private final PathMeasure route = new PathMeasure();
    private final float[] position = new float[2];
    private final Paint ink = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint flame = new Paint();
    private final int menuLeft, menuTop;
    private int skyAlpha = 255;
    private float travel, blend, thrust;
    private boolean started, finished;

    LaunchTransition(FrameLayout root, TitleMenu menu, BaseGame battle, Runnable completed) {
        super(root.getContext());
        this.root = root;
        this.menu = menu;
        this.battle = battle;
        this.completed = completed;
        menuLayer = root.getChildAt(0);
        plane = menu.prepareDeparture();
        titleImage = ((BitmapDrawable) plane.getDrawable()).getBitmap();
        // Pin the menu to its old screen bounds when immersive mode removes the system bars.
        menuLeft = menuLayer.getLeft();
        menuTop = menuLayer.getTop();
        menuLayer.setLayoutParams(new FrameLayout.LayoutParams(menuLayer.getWidth(), menuLayer.getHeight()));
        menuLayer.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        setClickable(true);
        flame.setShader(new RadialGradient(0, 0, 1, new int[]{0xFFFFFFFF, 0xCC4CFFFF, 0x002F7DFF},
                new float[]{0, .32f, 1}, Shader.TileMode.CLAMP));
    }

    void attach() {
        battle.previewLaunch(0, this::begin);
        root.addView(battle, 0, new FrameLayout.LayoutParams(-1, -1));
        root.addView(this, new FrameLayout.LayoutParams(-1, -1));
        // A surface lost during creation must never strand the player behind the title.
        postDelayed(timeout, 3000);
    }

    void alignMenu(int left, int top) {
        menuLayer.setTranslationX(menuLeft - left);
        menuLayer.setTranslationY(menuTop - top);
        invalidate();
    }

    private void begin() {
        if (finished) return;
        removeCallbacks(timeout);
        int[] origin = new int[2], location = new int[2];
        getLocationInWindow(origin);
        plane.getLocationInWindow(location);
        start.set(plane.getDrawable().getBounds());
        plane.getImageMatrix().mapRect(start);
        start.offset(location[0] - origin[0], location[1] - origin[1]);
        battle.initialHeroBounds(target);
        float dx = target.centerX() - start.centerX();
        Path path = new Path();
        path.moveTo(start.centerX(), start.centerY());
        path.cubicTo(start.centerX() + dx * .46f, start.centerY() - start.height() * .28f,
                target.centerX(), target.centerY() + target.height() * .38f,
                target.centerX(), target.centerY());
        route.setPath(path, false);
        plane.setVisibility(INVISIBLE);
        started = true;
        lastFrame = SystemClock.uptimeMillis();
        animateFlight(0);
        postOnAnimation(nextFrame);
    }

    private void advance() {
        if (finished) return;
        long now = SystemClock.uptimeMillis();
        // Avoid skipping the flight when immersive layout stalls a frame.
        elapsed += Math.min(40, now - lastFrame);
        lastFrame = now;
        animateFlight(Math.min(1f, elapsed / (float) DURATION_MS));
        if (elapsed < DURATION_MS) {
            postOnAnimation(nextFrame);
        } else {
            battle.previewLaunch(1, this::finish);
            postDelayed(timeout, 1000);
        }
    }

    private final Runnable timeout = this::finish;

    private static float ease(float time, float from, float to) {
        float t = Math.max(0, Math.min(1, (time - from) / (to - from)));
        return t * t * (3 - 2 * t);
    }

    private void animateFlight(float t) {
        skyAlpha = Math.round(255 * (1 - ease(t, .16f, .73f)));
        menu.depart(ease(t, 0, .23f), ease(t, .03f, .57f), skyAlpha);
        travel = ease(t, .06f, .92f);
        blend = ease(t, .65f, .80f);
        thrust = ease(t, 0, .18f) * (1 - ease(t, .39f, .69f));
        route.getPosTan(travel * route.getLength(), position, null);
        // Only the animation end callback can request the frame with the real aircraft.
        if (t < 1) battle.previewLaunch(t, null);
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (finished) return;
        if (skyAlpha > 0) {
            // Extend the fading sky over space previously occupied by the system bars.
            ink.setColor(0xFF03051A);
            ink.setAlpha(skyAlpha);
            float top = menuLayer.getY() - getTop();
            c.drawRect(0, 0, getWidth(), top, ink);
            c.drawRect(0, top + menuLayer.getHeight(), getWidth(), getHeight(), ink);
            ink.setColor(0xFFFFFFFF);
        }
        if (!started) return;
        int save = c.save();
        c.translate(position[0], position[1]);
        float size = start.width() + (target.width() * 1.12f - start.width()) * travel;
        if (blend < 1) {
            int rotation = c.save();
            c.rotate(-34 * ease(travel, 0, .82f));
            if (thrust > 0) {
                jet(c, size, -.27f, .34f);
                jet(c, size, -.075f, .47f);
            }
            sprite.set(-size / 2, -size / 2, size / 2, size / 2);
            ink.setAlpha(Math.round(255 * (1 - blend)));
            c.drawBitmap(titleImage, null, sprite, ink);
            c.restoreToCount(rotation);
        }
        if (blend > 0) {
            float w = start.width() + (target.width() - start.width()) * travel;
            float h = w * target.height() / target.width();
            sprite.set(-w / 2, -h / 2, w / 2, h / 2);
            ink.setAlpha(Math.round(255 * blend));
            c.drawBitmap(gameImage, null, sprite, ink);
        }
        c.restoreToCount(save);
    }

    private void jet(Canvas c, float size, float x, float y) {
        int saved = c.save();
        c.translate(size * x, size * y);
        c.rotate(34);
        c.scale(size * .085f, size * (.13f + thrust * .11f));
        flame.setAlpha(Math.round(225 * thrust));
        c.drawCircle(0, 0, 1, flame);
        c.restoreToCount(saved);
    }

    void finish() {
        if (finished) return;
        finished = true;
        removeCallbacks(timeout);
        removeCallbacks(nextFrame);
        root.removeView(menuLayer);
        root.removeView(this);
        battle.previewLaunch(-1, null);
        completed.run();
    }
}
