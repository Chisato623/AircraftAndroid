package com.example.aircraftandroid;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;
import edu.hitsz.application.HexUpgrade;

/** One horizontal upgrade card. The badge and stepped metal frame share a pixel grid. */
final class HexCard extends LinearLayout {
    private static final String[] WINGS = {
        "W.............W",
        "WW.....W.....WW",
        "W##...WWW...##W",
        ".W##..W#W..##W.",
        ".W###.W#W.###W.",
        "..+###WWW###+..",
        "...+##W#W##+...",
        ".WWWW#####WWWW.",
        "..+###W#W###+..",
        "...++..#..++...",
        ".....#####.....",
        "....##...##....",
        "....+.....+...."
    };
    private static final String[] BOLT = {
        ".......WWWWW...",
        "......WW###....",
        ".....WW###.....",
        "....WW###......",
        "...WW###.......",
        "..WW#########..",
        ".W##########+..",
        ".+++++####++...",
        ".....####+.....",
        "....####+......",
        "...###+........",
        "..##+..........",
        ".#+............"
    };
    private static final String[] SHIELD = {
        "......WWW......",
        "...WWW###WWW...",
        ".WW#########WW.",
        ".W#...###...##.",
        ".W#...###...##.",
        ".W#.WWWWWWW.##.",
        ".##.#######.##.",
        "..##..###..##..",
        "..##..###..##..",
        "...##..#..##...",
        "....##...##....",
        ".....####+.....",
        "......+++......"
    };
    private final Paint ink = new Paint(0);
    private final int accent, shade;
    private final String[] icon;
    private final float density;
    private LinearGradient surface;

    HexCard(Context context, HexUpgrade upgrade) {
        super(context);
        density = getResources().getDisplayMetrics().density;
        switch (upgrade) {
            case TWIN_WING:
                icon = WINGS; accent = 0xFFFFBC54; shade = 0xFF713725; break;
            case RAPID_FIRE:
                icon = BOLT; accent = 0xFFD8A1FF; shade = 0xFF51307D; break;
            case RECHARGING_SHIELD:
                icon = SHIELD; accent = 0xFF63ECFF; shade = 0xFF13567D; break;
            default: throw new IllegalArgumentException("Unknown upgrade " + upgrade);
        }
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_VERTICAL);
        setWillNotDraw(false);
        setFocusable(true);
        setContentDescription(upgrade.title + "。" + upgrade.description);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        int widthDp = getResources().getConfiguration().screenWidthDp;
        int badge = Math.min(104, Math.max(72, widthDp / 4));
        setPadding(dp(badge), dp(13), dp(16), dp(13));
        setMinimumHeight(dp(Math.max(108, Math.min(145, getResources().getConfiguration().screenHeightDp / 6))));
        ArcadeSettings.Label name = new ArcadeSettings.Label(context, upgrade.title, accent);
        name.setTextAlignment(TEXT_ALIGNMENT_VIEW_START);
        name.setPadding(dp(6), 0, 0, 0);
        name.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        addView(name, new LayoutParams(-1, dp(33)));
        TextView detail = new TextView(context);
        detail.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        detail.setText(upgrade.description);
        detail.setTextSize(15);
        detail.setTextColor(0xFFE5EAFF);
        detail.setLineSpacing(dp(2), 1f);
        detail.setPadding(dp(6), dp(3), 0, 0);
        addView(detail, new LayoutParams(-1, -2));
    }

    private int dp(int value) { return Math.round(value * density); }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        surface = new LinearGradient(0, 0, w, h,
                new int[]{shade, 0xFF101634, 0xFF090F27}, new float[]{0, .46f, 1}, Shader.TileMode.CLAMP);
    }

    private void plate(Canvas c, int inset) {
        int x = getWidth() - inset, y = getHeight() - inset;
        int step = dp(5);
        c.drawRect(inset + step * 2, inset, x - step * 2, y, ink);
        c.drawRect(inset + step, inset + step, x - step, y - step, ink);
        c.drawRect(inset, inset + step * 2, x, y - step * 2, ink);
    }

    @Override protected void onDraw(Canvas c) {
        boolean active = isPressed() || isFocused();
        ink.setColor(active ? 0xFFFFF8D9 : accent);
        plate(c, 0);
        ink.setColor(0xFF0A0D25);
        ink.setShader(active ? null : surface);
        plate(c, dp(active ? 4 : 2));
        ink.setShader(null);
        int unit = dp(2);
        int mid = getWidth() / 2;
        for (int edge = 0; edge < 2; edge++) {
            int save = c.save();
            if (edge == 1) c.scale(1, -1, mid, getHeight() / 2f);
            ink.setColor(accent);
            c.drawRect(mid - 12*unit, 0, mid + 12*unit, 2*unit, ink);
            c.drawRect(mid - 3*unit, 0, mid + 3*unit, 3*unit, ink);
            c.drawRect(mid - unit, 3*unit, mid + unit, 4*unit, ink);
            c.restoreToCount(save);
        }
        int save = c.save();
        int pixel = Math.max(1, Math.min(getPaddingLeft() / 29, getHeight() / 28));
        c.translate(getPaddingLeft() / 2f, getHeight() / 2f);
        c.scale(pixel, pixel);
        for (int y = -12; y <= 12; y++) {
            int span = 12 - Math.abs(y);
            ink.setColor(shade);
            c.drawRect(-span, y, span + 1, y + 1, ink);
            ink.setColor(accent);
            c.drawRect(-span, y, 1 - span, y + 1, ink);
            c.drawRect(span, y, span + 1, y + 1, ink);
            if (span >= 2) {
                ink.setColor(0xFF0B112B);
                c.drawRect(2 - span, y, span - 1, y + 1, ink);
            }
        }
        for (int y = 0; y < icon.length; y++) {
            for (int x = 0; x < icon[y].length(); x++) {
                char dot = icon[y].charAt(x);
                if (dot == '.') continue;
                ink.setColor(dot == 'W' ? 0xFFFFFFFF : dot == '+' ? shade : accent);
                c.drawRect(x - 7, y - 6, x - 6, y - 5, ink);
            }
        }
        c.restoreToCount(save);
    }
}
