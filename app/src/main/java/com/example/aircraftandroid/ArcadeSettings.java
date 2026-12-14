package com.example.aircraftandroid;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import androidx.appcompat.widget.AppCompatSeekBar;
import androidx.appcompat.widget.AppCompatTextView;

final class ArcadeSettings {
    static final int GOLD = 0xFFFFD629;
    static final int IVORY = 0xFFFFF2D7;

    private ArcadeSettings() { }

    /** Rasterize once so the score has sharp pixel edges even on high-density screens. */
    static final class Score extends AppCompatTextView {
        private final Bitmap digits;
        private final Paint ink = new Paint(0);

        Score(Context context, int score) {
            super(context);
            String text = String.format(java.util.Locale.ROOT, "%06d", score);
            setText(text);
            setContentDescription("本局得分 " + score);
            Paint font = new Paint(0);
            font.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
            font.setTextSize(16);
            font.setFakeBoldText(true);
            digits = Bitmap.createBitmap((int) Math.ceil(font.measureText(text)) + 2, 18,
                    Bitmap.Config.ARGB_8888);
            Canvas pixels = new Canvas(digits);
            font.setColor(0xFF8F2919);
            pixels.drawText(text, 1, 16, font);
            font.setColor(0xFFF38B13);
            pixels.drawText(text, 0, 15, font);
            font.setColor(GOLD);
            pixels.drawText(text, 0, 13, font);
            pixels.clipRect(0, 0, digits.getWidth(), 5);
            font.setColor(0xFFFFF6A5);
            pixels.drawText(text, 0, 13, font);
        }

        @Override protected void onDraw(Canvas canvas) {
            float scale = Math.min(getWidth() / (float) digits.getWidth(), getHeight() / 18f);
            int save = canvas.save();
            canvas.translate((getWidth() - digits.getWidth() * scale) / 2,
                    (getHeight() - digits.getHeight() * scale) / 2);
            canvas.scale(scale, scale);
            canvas.drawBitmap(digits, 0, 0, ink);
            canvas.restoreToCount(save);
        }
    }

    /** Keep actual text available for accessibility, but render on the title's pixel grid. */
    static final class Label extends AppCompatTextView {
        private final Paint ink = new Paint(0);
        private final Bitmap caption;
        private final Bitmap value = Bitmap.createBitmap(60, 22, Bitmap.Config.ALPHA_8);
        private final Canvas buffer = new Canvas(value);
        private final Paint font = new Paint(0);
        private final String name;
        private final int color;
        private int length;

        Label(Context context, String name, int color) {
            super(context);
            this.name = name;
            this.color = color;
            caption = ArcadeArt.letters(name, 18);
            font.setTypeface(Typeface.DEFAULT_BOLD);
            font.setTextSize(18);
            font.setFakeBoldText(true);
            setText(name);
        }

        void setValue(String text) {
            setText(name + " " + text);
            value.eraseColor(0);
            length = Math.round(font.measureText(text));
            buffer.drawText(text, 0, (20 - font.ascent() - font.descent()) / 2, font);
            invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            float scale = Math.min(getWidth() / 110f, getHeight() / 26f);
            int save = canvas.save();
            canvas.translate(0, (getHeight() - 20 * scale) / 2);
            canvas.scale(scale, scale);
            ink.setColor(isPressed() || isFocused() ? GOLD : color);
            boolean centered = length == 0 && getTextAlignment() != TEXT_ALIGNMENT_VIEW_START;
            float x = centered ? (getWidth() / scale - caption.getWidth()) / 2 : getPaddingLeft() / scale;
            canvas.drawBitmap(caption, x, 0, ink);
            if (length > 0) {
                ink.setColor(isPressed() ? IVORY : GOLD);
                canvas.drawBitmap(value, getWidth() / scale - length, 0, ink);
            }
            canvas.restoreToCount(save);
        }
    }

    /** Native SeekBar handles touch, keyboard and accessibility over the full 0–100 range. */
    static final class Meter extends AppCompatSeekBar {
        private static final int CELLS = 10;
        private final Paint paint = new Paint(0);

        Meter(Context context) {
            super(context);
            setThumb(null);
            setProgressDrawable(null);
            setBackground(null);
            setPadding(0, 0, 0, 0);
        }

        @Override protected void onDraw(Canvas canvas) {
            float step = getWidth() / (float) CELLS;
            float edge = Math.min(step * .8f, getHeight() * .75f);
            float top = Math.round((getHeight() - edge) / 2);
            float level = CELLS * getProgress() / (float) getMax();
            for (int i = 0; i < CELLS; i++) {
                float left = Math.round(i * step + (step - edge) / 2);
                paint.setColor(0xFF3C455C);
                canvas.drawRect(left, top, left + edge, top + edge, paint);
                float fill = Math.min(1, level - i);
                if (fill <= 0) continue;
                float right = left + Math.max(1, Math.round(edge * fill));
                paint.setColor(GOLD);
                canvas.drawRect(left, top, right, top + edge, paint);
                paint.setColor(0xFFFFF3AA);
                canvas.drawRect(left, top, right, top + edge / 6, paint);
                paint.setColor(0xFFDA790A);
                canvas.drawRect(left, top + edge * 5 / 6, right, top + edge, paint);
            }
        }
    }
}
