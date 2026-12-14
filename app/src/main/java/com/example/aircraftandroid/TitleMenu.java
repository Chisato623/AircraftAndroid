package com.example.aircraftandroid;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import java.util.Random;

/** The two end panels share spare height, while the controls keep their touch targets. */
final class TitleMenu extends LinearLayout {
    private static final int CYAN = 0xFF70E9FF;
    private final LinearLayout controls, title, volume;
    private final ImageView hero, boss;
    private final Paint sky = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint starPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean compact;
    private final Random stars = new Random();
    private final ObjectAnimator heroFloat, bossFloat;
    private boolean entered;

    TitleMenu(Context context, RadioGroup difficulty, LinearLayout volume, Button... modes) {
        super(context);
        this.volume = volume;
        compact = getResources().getConfiguration().screenHeightDp < 660;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL);
        setWillNotDraw(false);
        boss = plane(R.drawable.title_boss);
        hero = plane(R.drawable.title_hero);
        title = new LinearLayout(context);
        title.setOrientation(VERTICAL);
        title.setGravity(Gravity.CENTER);
        TextView name = new TextView(context);
        name.setText("飞机大战");
        name.setTextColor(Color.WHITE);
        int width = getResources().getConfiguration().screenWidthDp;
        name.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, Math.min(38, width * 0.099f));
        name.setGravity(Gravity.CENTER);
        name.setTypeface(Typeface.DEFAULT_BOLD);
        name.getPaint().setTextSkewX(-0.14f);
        name.setShadowLayer(dp(4), 0, dp(3), 0xFF126AD2);
        name.setPadding(dp(5), 0, dp(5), 0);
        title.addView(name, new LayoutParams(-1, -2));
        TextView subtitle = new TextView(context);
        subtitle.setText("AIRCRAFT");
        subtitle.setLetterSpacing(0.32f);
        subtitle.setTextSize(android.util.TypedValue.COMPLEX_UNIT_DIP, Math.min(15, width * 0.039f));
        subtitle.setGravity(Gravity.CENTER);
        subtitle.setTypeface(Typeface.DEFAULT_BOLD);
        subtitle.setTextColor(CYAN);
        title.addView(subtitle);
        addPanel(boss, title, true);

        controls = new LinearLayout(context);
        controls.setOrientation(VERTICAL);
        controls.setPadding(dp(26), 0, dp(26), 0);
        styleDifficulty(difficulty);
        controls.addView(difficulty, new LayoutParams(-1, -2));
        for (int i = 0; i < modes.length; i++) {
            Button button = modes[i];
            boolean primary = i == 0;
            button.setTextColor(primary ? 0xFF021831 : 0xFFEAF6FF);
            button.setTextSize(primary ? 19 : 16);
            button.setTypeface(Typeface.DEFAULT_BOLD);
            button.setMinHeight(dp(compact ? 48 : primary ? 56 : 50));
            button.setStateListAnimator(null);
            button.setElevation(0);
            button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x5570E9FF),
                    primary ? panel(0xFF85F6FF, 0xFF2CB9FF, CYAN)
                            : panel(0xF0183657, 0xF00A1C38, 0x99468EC0), null));
            button.setPadding(dp(12), dp(8), dp(12), dp(8));
            LayoutParams row = new LayoutParams(-1, -2);
            row.topMargin = dp(compact ? 4 : i == 0 ? 16 : 10);
            controls.addView(button, row);
        }
        addView(controls, new LayoutParams(-1, -2));
        addPanel(hero, volume, false);
        heroFloat = hover(hero, -1);
        bossFloat = hover(boss, 1);
    }

    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }

    private GradientDrawable panel(int left, int right, int border) {
        GradientDrawable shape = new GradientDrawable(GradientDrawable.Orientation.TL_BR, new int[]{left, right});
        shape.setCornerRadius(dp(12));
        shape.setStroke(dp(1), border);
        return shape;
    }

    private void styleDifficulty(RadioGroup group) {
        group.setBackground(panel(0xFF071326, 0xFF071326, 0xFF254667));
        group.setPadding(dp(4), dp(4), dp(4), dp(4));
        int checked = android.R.attr.state_checked;
        for (int i = 0; i < group.getChildCount(); i++) {
            RadioButton choice = (RadioButton) group.getChildAt(i);
            choice.setButtonDrawable(null);
            choice.setGravity(Gravity.CENTER);
            choice.setPadding(0, 0, 0, 0);
            choice.setMinHeight(dp(48));
            choice.setLayoutParams(new RadioGroup.LayoutParams(0, -2, 1));
            choice.setTextColor(new ColorStateList(new int[][]{{checked}, {}}, new int[]{CYAN, 0xFFABC1DB}));
            StateListDrawable tabs = new StateListDrawable();
            tabs.addState(new int[]{checked}, panel(0xFF154275, 0xFF103058, 0xFF37BEEE));
            choice.setBackground(tabs);
        }
    }

    private ImageView plane(int resource) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 2;
        ImageView image = new ImageView(getContext());
        image.setImageBitmap(BitmapFactory.decodeResource(getResources(), resource, options));
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }

    private void addPanel(ImageView plane, LinearLayout labels, boolean top) {
        LinearLayout row = new LinearLayout(getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(5), dp(8), dp(5));
        row.addView(labels, new LayoutParams(0, -2, 0.48f));
        row.addView(plane, top ? 1 : 0, new LayoutParams(0, -1, 0.52f));
        addView(row, new LayoutParams(-1, dp(compact ? 96 : 144), 1));
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        sky.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xFF071128, 0xFF123965, 0xFF061226, 0xFF0B3560, 0xFF061224},
                null, Shader.TileMode.CLAMP));
    }

    @Override protected void onDraw(Canvas canvas) {
        canvas.drawPaint(sky);
        stars.setSeed(42);
        Paint p = starPaint;
        for (int i = 0; i < 160; i++) {
            float x = stars.nextFloat() * getWidth(), y = stars.nextFloat() * getHeight();
            p.setColor(i % 5 == 0 ? 0xAAADDCFF : 0x557EB4E8);
            canvas.drawCircle(x, y, (0.25f + stars.nextFloat()) * dp(1), p);
            if (i % 11 == 0) canvas.drawLine(x, y, x + dp(22), y - dp(28), p);
        }
    }

    private ObjectAnimator hover(ImageView plane, int direction) {
        ObjectAnimator animation = ObjectAnimator.ofFloat(plane, TRANSLATION_Y, 0, direction * dp(6));
        animation.setDuration(1800);
        animation.setRepeatMode(ValueAnimator.REVERSE);
        animation.setRepeatCount(ValueAnimator.INFINITE);
        return animation;
    }

    private void fly(ImageView plane, int side, ObjectAnimator hover) {
        plane.setTranslationX(side * plane.getWidth());
        plane.setTranslationY(-side * plane.getHeight());
        plane.animate().translationX(0).translationY(0).setDuration(720)
                .setInterpolator(new OvershootInterpolator(1.15f)).withEndAction(hover::start).start();
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        if (entered || getWidth() == 0) return;
        entered = true;
        if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return;
        fly(hero, -1, heroFloat);
        fly(boss, 1, bossFloat);
        fade(title, 120);
        fade(controls, 220);
        fade(volume, 280);
    }

    private void fade(View view, long delay) {
        view.setAlpha(0);
        view.animate().alpha(1).setStartDelay(delay).setDuration(340).start();
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (!entered) return;
        if (visibility == VISIBLE) {
            heroFloat.resume();
            bossFloat.resume();
        } else {
            heroFloat.pause();
            bossFloat.pause();
        }
    }

    @Override protected void onDetachedFromWindow() {
        hero.animate().cancel();
        boss.animate().cancel();
        heroFloat.cancel();
        bossFloat.cancel();
        super.onDetachedFromWindow();
    }
}
