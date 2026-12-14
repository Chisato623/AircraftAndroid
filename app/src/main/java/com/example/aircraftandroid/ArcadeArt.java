package com.example.aircraftandroid;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.view.View;

/** Small unfiltered glyph masks keep the title and menu on the same pixel grid. */
final class ArcadeArt {
    private ArcadeArt() { }

    static Bitmap letters(String text, int size) {
        Paint ink = new Paint(0);
        ink.setTypeface(Typeface.DEFAULT_BOLD);
        ink.setTextSize(size);
        ink.setFakeBoldText(true);
        int advance = size + Math.max(1, size / 6 - 2);
        Bitmap mask = Bitmap.createBitmap(advance * text.length(), size + 2, Bitmap.Config.ALPHA_8);
        Canvas canvas = new Canvas(mask);
        float baseline = (mask.getHeight() - ink.ascent() - ink.descent()) / 2;
        for (int i = 0; i < text.length(); i++)
            canvas.drawText(text, i, i + 1, i * advance, baseline, ink);
        return mask;
    }

    static Bitmap logo() {
        Bitmap result = Bitmap.createBitmap(82, 82, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(result);
        Paint ink = new Paint(0);
        for (String line : new String[]{"飞机", "大战"}) {
            Bitmap mask = letters(line, 36);
            ink.setColor(0xFF760E1F);
            canvas.drawBitmap(mask, 5, 4, ink);
            ink.setColor(0xFFEE3022);
            canvas.drawBitmap(mask, 4, 3, ink);
            ink.setColor(0xFFFF9511);
            canvas.drawBitmap(mask, 2, 2, ink);
            ink.setColor(0xFFFFDF28);
            canvas.drawBitmap(mask, 2, 0, ink);
            canvas.save();
            canvas.clipRect(0, 0, result.getWidth(), 9);
            ink.setColor(0xFFFFF6A5);
            canvas.drawBitmap(mask, 2, 0, ink);
            canvas.restore();
            canvas.translate(0, 41);
        }
        return result;
    }

    // Each group has a count, progress from its own nose, lateral offset and spacing
    // in sprite widths. Fixed positions keep the artwork still across redraws.
    private static final float[][] HERO_ROWS = {
            {3, .08f, -.04f, .14f}, {4, .15f, .48f, .15f},
            {5, .24f, -.42f, .14f}, {3, .32f, .14f, .17f},
            {4, .41f, .66f, .13f}, {6, .49f, -.51f, .16f},
            {3, .60f, .15f, .15f}, {4, .75f, -.60f, .14f}
    };
    private static final float[][] BOSS_ROWS = {
            {4, .08f, .02f, .14f}, {3, .15f, -.68f, .17f},
            {5, .22f, .35f, .14f}, {6, .31f, -.51f, .15f},
            {3, .45f, .54f, .14f}, {4, .56f, -.02f, .16f},
            {4, .65f, -.75f, .13f}, {3, .76f, .71f, .16f}
    };

    private static final Bitmap CYAN = tracer(0x0088FF, 0x79FAFF);
    private static final Bitmap AMBER = tracer(0xFF370A, 0xFFCA57);
    private static final Paint LIGHT = new Paint(Paint.FILTER_BITMAP_FLAG);

    // Cache the glow, tapered wake and white-hot leading edge as a single sprite.
    // The head sits at (224, 32), travelling along positive X before rotation.
    private static Bitmap tracer(int tint, int tip) {
        Bitmap image = Bitmap.createBitmap(256, 64, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(image);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        canvas.translate(224, 32);
        p.setShader(new RadialGradient(0, 0, 32, new int[]{
                0xFF000000 | tint, 0x66000000 | tint, tint},
                new float[]{0, .35f, 1}, Shader.TileMode.CLAMP));
        canvas.save();
        canvas.scale(5, .65f);
        canvas.drawCircle(-26, 0, 32, p);
        canvas.restore();
        canvas.drawCircle(0, 0, 32, p);
        Path tail = new Path();
        tail.moveTo(-224, 0);
        tail.lineTo(-4, -6);
        tail.quadTo(10, 0, -4, 6);
        tail.close();
        p.setShader(new LinearGradient(-224, 0, 0, 0, new int[]{
                tint, 0x90000000 | tint, 0xFF000000 | tint, 0xFF000000 | tip},
                new float[]{0, .48f, .77f, 1}, Shader.TileMode.CLAMP));
        canvas.drawPath(tail, p);
        p.setShader(new LinearGradient(-128, 0, 0, 0, tip, 0xFFFFFFFF, Shader.TileMode.CLAMP));
        canvas.scale(1, .52f);
        canvas.drawPath(tail, p);
        return image;
    }

    static void drawShots(Canvas canvas, View hero, View boss, float opacity) {
        float hx = hero.getLeft() + .86f * hero.getWidth();
        float hy = hero.getTop() + .04f * hero.getHeight();
        float bx = boss.getLeft() + .33f * boss.getWidth();
        float by = boss.getTop() + .91f * boss.getHeight();
        float width = hero.getWidth();
        volley(canvas, hx, hy, bx, by, width, true, opacity);
        volley(canvas, bx, by, hx, hy, width, false, opacity);
    }

    private static void volley(Canvas canvas, float x, float y, float targetX,
                               float targetY, float width, boolean blue, float opacity) {
        float dx = targetX - x, dy = targetY - y;
        float length = Math.min(width * .32f, Math.abs(dy) * .21f);
        float angle = (float) Math.toDegrees(Math.atan2(dy, dx));
        for (float[] row : blue ? HERO_ROWS : BOSS_ROWS) {
            int count = (int) row[0];
            float centerX = x + row[1] * dx + row[2] * width;
            float centerY = y + row[1] * dy;
            float spacing = row[3] * width;
            for (int col = 0; col < count; col++) {
                float index = col - (count - 1) / 2f;
                float px = centerX + index * spacing;
                float py = centerY + index * spacing * (row[2] > 0 ? .11f : -.09f);
                // Uneven leading edges and lengths break up the grid without frame-to-frame jitter.
                int variant = (col * 7 + Math.round(row[1] * 100)) % 11;
                float depth = .56f + .05f * variant;
                int saved = canvas.save();
                canvas.translate(px, py);
                canvas.rotate(angle);
                canvas.translate((variant - 5) * length * .036f, 0);
                canvas.scale(length * depth / 224, width * depth / 620);
                LIGHT.setAlpha((int) (240 * depth * opacity));
                canvas.drawBitmap(blue ? CYAN : AMBER, -224, -32, LIGHT);
                canvas.restoreToCount(saved);
            }
        }
    }
}
