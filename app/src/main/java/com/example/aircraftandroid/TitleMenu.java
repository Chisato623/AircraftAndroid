package com.example.aircraftandroid;

import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.os.Build;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import androidx.appcompat.widget.AppCompatButton;
import java.util.Random;

/** Static starfield and tracers beneath the animated aircraft. */
final class TitleMenu extends ViewGroup {
    private static final int GOLD = 0xFFFFD629, IVORY = 0xFFFFF2D7;
    private final Paint paint = new Paint(0);
    private final Random stars = new Random();
    private final ImageView hero, boss, logo;
    private final ImageView[] escorts = new ImageView[3];
    private final LinearLayout modes, settings;
    private final AnimatorSet flight = new AnimatorSet();
    private boolean entered;
    private float shotOpacity = 1f;
    private int skyAlpha = 255;
    private float fleetX, fleetY, logoOpacity, menuOpacity, settingsOpacity;

    TitleMenu(Context context, LinearLayout settings, Option... choices) {
        super(context);
        this.settings = settings;
        setWillNotDraw(false);
        logo = sprite(ArcadeArt.logo());
        logo.setContentDescription("飞机大战");
        hero = plane(R.drawable.title_hero);
        Bitmap escort = BitmapFactory.decodeResource(getResources(), R.drawable.mob);
        for (int i = 0; i < escorts.length; i++) {
            escorts[i] = sprite(escort);
            escorts[i].setRotation(24f);
        }
        boss = plane(R.drawable.title_boss);
        modes = new LinearLayout(context);
        modes.setOrientation(LinearLayout.VERTICAL);
        for (Option choice : choices) {
            modes.addView(choice, new LinearLayout.LayoutParams(-1, 0, 1));
        }
        addView(modes);
        addView(settings);
    }

    private ImageView plane(int resource) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 8;
        return sprite(BitmapFactory.decodeResource(getResources(), resource, options));
    }

    private ImageView sprite(Bitmap bitmap) {
        ImageView image = new ImageView(getContext());
        BitmapDrawable drawable = new BitmapDrawable(getResources(), bitmap);
        drawable.setFilterBitmap(false);
        image.setImageDrawable(drawable);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        addView(image);
        return image;
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }

    private static int exact(int pixels) { return MeasureSpec.makeMeasureSpec(pixels, MeasureSpec.EXACTLY); }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int w = MeasureSpec.getSize(widthSpec);
        int h = Math.max(MeasureSpec.getSize(heightSpec), Math.max(dp(540), Math.round(w * 1.48f)));
        setMeasuredDimension(w, resolveSize(h, heightSpec));
        h = getMeasuredHeight();
        int size = Math.min((int) (w * .45f), (int) (h * .29f));
        hero.measure(exact(size), exact(size));
        int bossSize = (int) (w * .535f);
        boss.measure(exact(bossSize), exact(bossSize));
        int escortSize = (int) (w * .145f);
        for (ImageView escort : escorts) escort.measure(exact(escortSize), exact(escortSize));
        logo.measure(exact((int) (w * .44f)), exact((int) (h * .27f)));
        modes.measure(exact((int) (w * .555f)), exact(Math.max(dp(48) * 4, (int) (h * .27f))));
        settings.measure(exact((int) (w * .45f)), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED));
    }

    private static void place(View child, int x, int y) {
        child.layout(x, y, x + child.getMeasuredWidth(), y + child.getMeasuredHeight());
    }

    @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = getWidth(), h = getHeight();
        place(logo, (int) (.019f * w), (int) (.04f * h));
        place(boss, w - boss.getMeasuredWidth() - (int) (.012f * w), (int) (.115f * h));
        // A shallow V behind the boss, with enough clearance for the tilted wings.
        place(escorts[0], (int) (.475f * w), (int) (.082f * h));
        place(escorts[1], (int) (.62f * w), (int) (.012f * h));
        place(escorts[2], (int) (.817f * w), (int) (.03f * h));
        place(hero, (int) (.018f * w), (int) (.925f * h) - hero.getMeasuredHeight());
        place(modes, (int) (.015f * w), (int) (.33f * h));
        place(settings, (int) (.525f * w), (int) (.785f * h) - settings.getMeasuredHeight() / 2);
        if (entered || w == 0) return;
        entered = true;
        if (Build.VERSION.SDK_INT >= 26 && !ValueAnimator.areAnimatorsEnabled()) return;
        startFlight();
        fade(logo, 120);
        fade(modes, 220);
        fade(settings, 280);
    }

    @Override protected void onDraw(Canvas canvas) {
        if (skyAlpha > 0) drawStars(canvas, getWidth(), getHeight(), stars, paint, skyAlpha);
        // Children are drawn after this background, so shots never cover a menu label.
        if (shotOpacity > 0) ArcadeArt.drawShots(canvas, hero, boss, shotOpacity);
    }

    ImageView prepareDeparture() {
        flight.cancel();
        logo.animate().cancel();
        modes.animate().cancel();
        settings.animate().cancel();
        logoOpacity = logo.getAlpha();
        menuOpacity = modes.getAlpha();
        settingsOpacity = settings.getAlpha();
        fleetX = boss.getTranslationX();
        fleetY = boss.getTranslationY();
        return hero;
    }

    void depart(float fade, float retreat, int skyAlpha) {
        this.skyAlpha = skyAlpha;
        logo.setAlpha(logoOpacity * (1 - fade));
        modes.setAlpha(menuOpacity * (1 - fade));
        settings.setAlpha(settingsOpacity * (1 - fade));
        shotOpacity = 1 - fade;
        float x = fleetX + retreat * getWidth() * .65f;
        float y = fleetY - retreat * getHeight() * .42f;
        boss.setTranslationX(x);
        boss.setTranslationY(y);
        boss.setAlpha(1 - retreat);
        for (ImageView escort : escorts) {
            escort.setAlpha(1 - retreat);
            escort.setTranslationX(x);
            escort.setTranslationY(y);
        }
        invalidate();
    }

    static void drawStars(Canvas canvas, int width, int height, Random stars, Paint paint) {
        drawStars(canvas, width, height, stars, paint, 255);
    }

    private static void drawStars(Canvas canvas, int width, int height, Random stars, Paint paint, int alpha) {
        if (width <= 0 || height <= 0) return;
        canvas.drawARGB(alpha, 3, 5, 26);
        stars.setSeed(42);
        int unit = Math.max(1, width / 200);
        for (int i = 0; i < 165; i++) {
            int x = stars.nextInt(width), y = stars.nextInt(height);
            paint.setColor(i % 4 == 0 ? 0xFF95BCF3 : 0xFF394874);
            paint.setAlpha(alpha);
            canvas.drawRect(x, y, x + unit, y + unit, paint);
            if (i % 13 == 0) {
                paint.setColor(i % 3 == 0 ? GOLD : i % 3 == 1 ? 0xFFFF698F : 0xFF86F4FF);
                paint.setAlpha(alpha);
                canvas.drawRect(x - 2 * unit, y, x + 3 * unit, y + unit, paint);
                canvas.drawRect(x, y - 2 * unit, x + unit, y + 3 * unit, paint);
            }
        }
    }

    private void startFlight() {
        // Drive all five planes from the same clock. Only their translations change.
        ValueAnimator entry = ValueAnimator.ofFloat(0, 1);
        entry.setDuration(720);
        entry.setInterpolator(new OvershootInterpolator(1.15f));
        entry.addUpdateListener(a -> {
            float remaining = 1 - a.getAnimatedFraction();
            positionFleet(getWidth() * .6f * remaining, -getHeight() * .4f * remaining);
        });
        ValueAnimator hover = ValueAnimator.ofFloat(0, 1);
        hover.setDuration(1700);
        hover.setRepeatCount(ValueAnimator.INFINITE);
        hover.setRepeatMode(ValueAnimator.REVERSE);
        int amplitude = dp(6);
        hover.addUpdateListener(a -> positionFleet(0, amplitude * a.getAnimatedFraction()));
        flight.playSequentially(entry, hover);
        flight.start();
        if (getWindowVisibility() != VISIBLE) flight.pause();
    }

    private void positionFleet(float x, float y) {
        hero.setTranslationX(-x);
        hero.setTranslationY(-y);
        boss.setTranslationX(x);
        boss.setTranslationY(y);
        for (ImageView escort : escorts) {
            escort.setTranslationX(x);
            escort.setTranslationY(y);
        }
    }

    @Override protected void onWindowVisibilityChanged(int visibility) {
        super.onWindowVisibilityChanged(visibility);
        if (!entered) return;
        if (visibility == VISIBLE) flight.resume();
        else flight.pause();
    }

    private void fade(View view, long delay) {
        view.setAlpha(0);
        view.animate().alpha(1).setStartDelay(delay).setDuration(340).start();
    }

    @Override protected void onDetachedFromWindow() {
        flight.cancel();
        entered = false;
        super.onDetachedFromWindow();
    }

    /** Real buttons retain their accessible text and click behavior. */
    static final class Option extends AppCompatButton {
        private final Paint ink = new Paint(0);
        private final Bitmap label;

        Option(Context context, String text) {
            super(context);
            setText(text);
            setBackground(null);
            setStateListAnimator(null);
            setElevation(0);
            label = ArcadeArt.letters(text, 18);
        }

        @Override protected void onDraw(Canvas canvas) {
            float scale = Math.min(getWidth() / 111f, getHeight() / 24f);
            canvas.translate(0, (getHeight() - label.getHeight() * scale) / 2);
            canvas.scale(scale, scale);
            ink.setColor(Color.BLACK);
            int y = isPressed() ? 1 : 0;
            // One pixel of outline keeps the text legible over bright projectiles.
            canvas.drawBitmap(label, 8, y, ink);
            canvas.drawBitmap(label, 10, y, ink);
            canvas.drawBitmap(label, 9, y - 1, ink);
            canvas.drawBitmap(label, 9, y + 1, ink);
            ink.setColor(isPressed() || isFocused() ? GOLD : IVORY);
            canvas.drawBitmap(label, 9, y, ink);
        }
    }
}
