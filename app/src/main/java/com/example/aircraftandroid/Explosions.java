package com.example.aircraftandroid;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

import java.util.Random;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.MobEnemy;
import edu.hitsz.application.Game;

/** Visual effects use simulation time and never consume the match's random sequence. */
final class Explosions {
    private static final Bitmap[] FIRE = makeFrames();
    private final Burst[] pool = new Burst[24];
    private final Random random = new Random();
    private final Paint paint = new Paint();
    private final RectF bounds = new RectF();
    private int next;

    private static final class Burst {
        final float[] dx = new float[16], dy = new float[16];
        int age, duration, size, sparks;
        float x, y;
    }

    Explosions() {
        for (int i = 0; i < pool.length; i++) pool[i] = new Burst();
    }

    void spawn(AbstractAircraft enemy) {
        int x = enemy.getLocationX(), y = enemy.getLocationY();
        if (enemy instanceof BossEnemy) {
            burst(x - 80, y, 108, 0, 440);
            burst(x + 74, y - 18, 118, 100, 460);
            burst(x - 30, y + 38, 128, 200, 480);
            burst(x, y, 232, 310, 680);
        } else if (enemy instanceof MobEnemy) {
            burst(x, y, 78, 0, 360);
        } else if (enemy instanceof EliteEnemy) {
            burst(x, y, 112, 0, 460);
        } else {
            burst(x - 12, y, 120, 0, 480);
            burst(x + 22, y - 10, 82, 110, 380);
        }
    }

    private void burst(int x, int y, int size, int delay, int duration) {
        Burst b = pool[next];
        next = (next + 1) % pool.length;
        b.x = x;
        b.y = y;
        b.age = -delay;
        b.duration = duration;
        b.size = size;
        b.sparks = Math.min(b.dx.length, size / 9);
        for (int i = 0; i < b.sparks; i++) {
            double angle = (i + random.nextFloat()) * 2 * Math.PI / b.sparks;
            float distance = size * (.48f + random.nextFloat() * .45f);
            b.dx[i] = distance * (float) Math.cos(angle);
            b.dy[i] = distance * (float) Math.sin(angle);
        }
    }

    void tick() {
        for (Burst b : pool) {
            if (b.age < b.duration) b.age += Game.TICK_MS;
        }
    }

    void draw(Canvas canvas, float progress) {
        for (Burst b : pool) {
            float age = b.age + progress * Game.TICK_MS;
            if (age < 0 || age >= b.duration) continue;
            float t = age / b.duration;
            float spread = 1 - (1 - t) * (1 - t);
            if (b.size >= 100 && t < .6f) {
                paint.setStyle(Paint.Style.STROKE);
                paint.setStrokeWidth(4 - 5 * t);
                paint.setColor(0xFFFFDE91);
                paint.setAlpha((int) (180 * (1 - t / .6f)));
                canvas.drawCircle(b.x, b.y, b.size * .64f * spread, paint);
                paint.setStyle(Paint.Style.FILL);
            }
            int frame = (int) (t * FIRE.length / .85f);
            if (frame < FIRE.length) {
                float r = b.size * .5f;
                bounds.set(b.x - r, b.y - r, b.x + r, b.y + r);
                canvas.drawBitmap(FIRE[frame], null, bounds, null);
            }
            float tail = spread - .18f * (1 - t);
            float fall = b.size * .18f * t * t;
            paint.setStrokeWidth(1 + 2 * (1 - t));
            for (int i = 0; i < b.sparks; i++) {
                paint.setColor(i % 3 == 0 ? 0xFFFF7628 : 0xFFFFDE65);
                paint.setAlpha((int) (255 * (1 - t * t)));
                canvas.drawLine(b.x + b.dx[i] * tail, b.y + b.dy[i] * tail + fall,
                        b.x + b.dx[i] * spread, b.y + b.dy[i] * spread + fall, paint);
            }
        }
    }

    // Bake small pixel-art frames once. The hot core recedes first, leaving separate embers.
    private static Bitmap[] makeFrames() {
        Bitmap[] frames = new Bitmap[16];
        Paint p = new Paint();
        int[] colors = {0xFF942B26, 0xFFFF5719, 0xFFFFAD21, 0xFFFFEF80, 0xFFFFFFED};
        for (int f = 0; f < frames.length; f++) {
            frames[f] = Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888);
            Canvas c = new Canvas(frames[f]);
            c.translate(24, 24);
            float t = f / (frames.length - 1f);
            if (f < 2) {
                p.setColor(0xFFFFF8D6);
                c.drawRect(-22, -1, 22, 1, p);
                c.drawRect(-1, -18, 1, 18, p);
                c.drawCircle(0, 0, 7 + 4 * f, p);
                continue;
            }
            float expansion = 1 - (1 - t) * (1 - t);
            for (int layer = 0; layer < colors.length; layer++) {
                float radius = Math.min(11, 4 + 26 * t) * (1 - t * t) - 1.7f * layer;
                if (radius <= 0) break;
                p.setColor(colors[layer]);
                p.setAlpha((int) (255 * Math.min(1, (1 - t) * 3)));
                for (int i = 0; i < 9; i++) {
                    double angle = i * Math.PI * 2 / 9;
                    float d = (13 + i * 7 % 6) * expansion - layer;
                    c.drawCircle(d * (float) Math.cos(angle), d * (float) Math.sin(angle),
                            radius * (.8f + (i % 3) * .1f), p);
                }
                float core = 16 - 24 * t - layer;
                if (core > 0) c.drawCircle(0, 0, core, p);
            }
        }
        return frames;
    }
}
