package com.example.aircraftandroid;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Random;
import static com.example.aircraftandroid.ArcadeSettings.*;

/** Shared starfield, pixel headings and actions for full-screen game menus. */
final class ArcadePanel extends LinearLayout {
    private final Random stars = new Random(42);
    private final Paint ink = new Paint();

    ArcadePanel(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setWillNotDraw(false);
    }

    @Override protected void onDraw(Canvas canvas) {
        TitleMenu.drawStars(canvas, getWidth(), getHeight(), stars, ink);
    }

    int dp(int units) { return Math.round(units * getResources().getDisplayMetrics().density); }

    void heading(String title) {
        Bitmap letters = ArcadeArt.letters(title, 20);
        View heading = new View(getContext()) {
            @Override protected void onDraw(Canvas canvas) {
                int save = canvas.save();
                float scale = Math.min(getHeight() / 32f, getWidth() / (letters.getWidth() + 60f));
                canvas.translate(getWidth() / 2f, getHeight() / 2f);
                canvas.scale(scale, scale);
                int half = letters.getWidth() / 2;
                ink.setColor(0xFF942B1B);
                canvas.drawBitmap(letters, 1 - half, -8, ink);
                ink.setColor(0xFFFF871C);
                canvas.drawBitmap(letters, -half, -9, ink);
                ink.setColor(GOLD);
                canvas.drawBitmap(letters, -half, -11, ink);
                for (int side = 0; side < 2; side++) {
                    for (int i = 0; i < 3; i++) {
                        ink.setColor(i == 0 ? IVORY : i == 1 ? GOLD : 0xFFFF8B20);
                        canvas.drawRect(half + 5, -4 + i*4, half + 23 - i*5, -2 + i*4, ink);
                    }
                    canvas.scale(-1, 1);
                }
                canvas.restoreToCount(save);
            }
        };
        heading.setContentDescription(title);
        addView(heading, new LayoutParams(-1, dp(58)));
    }

    TextView note(String text) {
        TextView view = new TextView(getContext());
        view.setText(text);
        view.setTextSize(15);
        view.setGravity(Gravity.CENTER);
        view.setTextColor(0xFFBBD5FF);
        view.setPadding(0, dp(4), 0, dp(10));
        addView(view, new LayoutParams(-1, -2));
        return view;
    }

    Label action(String text, int color, OnClickListener listener) {
        Label label = new Label(getContext(), text, color);
        label.setOnClickListener(listener);
        label.setFocusable(true);
        addView(label, new LayoutParams(-1, dp(48)));
        return label;
    }
}
