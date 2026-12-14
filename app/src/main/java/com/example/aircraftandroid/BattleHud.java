package com.example.aircraftandroid;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.Game;
import edu.hitsz.application.HexUpgrade;
import edu.hitsz.application.Main;

/** Drawn in the same 512-unit coordinate system as the playfield. */
final class BattleHud {
    static final int HEIGHT = 58;
    private static final int BUTTON_LEFT = Main.WINDOW_WIDTH - 68;
    private static final int GOLD = ArcadeSettings.GOLD, WHITE = ArcadeSettings.IVORY;
    private static final int CYAN = 0xFF72EBFF, RED = 0xFFFF5465, NAVY = 0xEE080D26;
    private static final String[] LEVELS = {"简单", "普通", "困难"};
    private static final String[] SECONDS = new String[11];
    static {
        for (int i = 0; i < SECONDS.length; i++) SECONDS[i] = i + "s";
    }

    private final Paint ink = new Paint(0);
    private final Rect source = new Rect(), dest = new Rect();
    private final Bitmap numbers = Bitmap.createBitmap(100, 16, Bitmap.Config.ALPHA_8);
    private final String level;
    private int lastHp = -1, lastSeconds = -1, lastWave = -1;
    private String hpText, waveText;
    private String opponent, clock;

    BattleHud(int difficulty) {
        level = LEVELS[difficulty];
        ink.setTypeface(Typeface.create(Typeface.MONOSPACE, Typeface.BOLD));
        ink.setTextSize(16);
        ink.setFakeBoldText(true);
        Canvas atlas = new Canvas(numbers);
        for (int i = 0; i < 10; i++) atlas.drawText(String.valueOf(i), i * 10, 14, ink);
        ink.setFakeBoldText(false);
    }

    static boolean hitsButton(float x, float y) {
        return x >= BUTTON_LEFT && x <= Main.WINDOW_WIDTH && y >= 0 && y <= HEIGHT;
    }

    void updateMatch(String rival, String time) {
        opponent = rival;
        clock = time;
    }

    void draw(Canvas c, Game game, BossEnemy boss, String fps, String ram, boolean stats) {
        box(c, 0, 0, 512, HEIGHT, NAVY);
        box(c, 0, HEIGHT - 2, 512, HEIGHT, 0xFF405581);
        text(c, "SCORE", 12, 24, 17, 55, GOLD);
        score(c, game.getScore());
        HeroAircraft hero = game.getHero();
        heart(c);
        int hp = hero.getHp();
        if (hp != lastHp) {
            lastHp = hp;
            hpText = Integer.toString(hp);
        }
        int health = hp * 4 <= hero.getMaxHp() ? RED : 0xFF55E69E;
        meter(c, 36, 36, 10, 11, hp, hero.getMaxHp(), health);
        text(c, hpText, 151, 48, 16, 32, WHITE);
        box(c, 189, 9, 191, 48, 0xFF34416A);
        if (opponent != null) {
            text(c, opponent, 201, 23, 16, 145, CYAN);
            text(c, clock, 201, 46, 16, 145, WHITE);
            if (boss != null) bossMeter(c, boss, 66);
        } else if (game.getWaveNumber() > 0) {
            wave(c, game);
        } else if (boss != null) {
            text(c, "BOSS", 201, 23, 19, 140, RED);
            meter(c, 201, 35, 16, 9, boss.getHp(), boss.getMaxHp(), RED);
        } else {
            text(c, "经典模式", 202, 24, 18, 140, WHITE);
            text(c, level, 202, 46, 16, 140, CYAN);
        }
        if (stats) {
            text(c, fps, 354, 23, 14, 90, WHITE);
            text(c, ram, 354, 44, 14, 90, 0xFFB9D0F8);
        }
        button(c, opponent != null);
        int y = HEIGHT + 6;
        if (hero.getFireMode() != HeroAircraft.FIRE_MODE_NORMAL) {
            effect(c, y, hero.getFireMode() == HeroAircraft.FIRE_MODE_SCATTER ? "散射" : "环射",
                    hero.getFireModeTicksLeft(), GOLD);
            y += 28;
        }
        if (game.getFreezeTicksLeft() > 0) effect(c, y, "冻结", game.getFreezeTicksLeft(), CYAN);
    }

    private void wave(Canvas c, Game game) {
        int wave = game.getWaveNumber(), seconds = game.getWaveSecondsLeft();
        if (wave != lastWave || seconds != lastSeconds) {
            lastWave = wave;
            lastSeconds = seconds;
            waveText = "第" + wave + "/" + game.getWaveCount() + "波  " + seconds + "s";
        }
        text(c, waveText, 201, 23, 17, 144, WHITE);
        HexUpgrade hex = game.getActiveHex();
        if (hex == null) {
            text(c, "海克斯", 201, 46, 16, 140, CYAN);
            return;
        }
        int color = hex == HexUpgrade.RECHARGING_SHIELD ? CYAN : GOLD;
        String name = hex.title;
        if (hex == HexUpgrade.RECHARGING_SHIELD) {
            name = game.isShieldReady() ? "护盾就绪" : "护盾充能中";
            box(c, 202, 33, 218, 43, color);
            box(c, 205, 43, 215, 46, color);
            box(c, 208, 46, 212, 49, color);
            box(c, 206, 36, 214, 41, NAVY);
        } else if (hex == HexUpgrade.TWIN_WING) {
            for (int i = 0; i < 3; i++) {
                box(c, 200 + 3*i, 33 + 4*i, 205 + 3*i, 37 + 4*i, color);
                box(c, 215 - 3*i, 33 + 4*i, 220 - 3*i, 37 + 4*i, color);
            }
        } else {
            box(c, 209, 31, 216, 37, color);
            box(c, 204, 36, 214, 42, color);
            box(c, 206, 42, 210, 48, color);
        }
        text(c, name, 226, 46, 16, 120, color);
    }

    private void effect(Canvas c, int y, String label, int ticks, int color) {
        int seconds = (ticks * Game.TICK_MS + 999) / 1000;
        box(c, 10, y, 96, y + 24, NAVY);
        box(c, 10, y, 14, y + 24, color);
        text(c, label, 19, y + 18, 16, 36, color);
        text(c, seconds < SECONDS.length ? SECONDS[seconds] : "10s+", 60, y + 18, 15, 34, WHITE);
    }

    private void bossMeter(Canvas c, BossEnemy boss, int y) {
        box(c, 304, y - 4, 504, y + 18, NAVY);
        text(c, "BOSS", 310, y + 13, 16, 44, RED);
        meter(c, 356, y, 16, 9, boss.getHp(), boss.getMaxHp(), RED);
    }

    private void meter(Canvas c, int x, int y, int count, int step, int value, int max, int color) {
        float cells = count * (float) value / Math.max(1, max);
        for (int i = 0; i < count; i++, x += step) {
            box(c, x, y, x + step - 2, y + 11, 0xFF34416A);
            if (cells <= i) continue;
            int width = Math.max(1, Math.round((step - 2) * Math.min(1, cells - i)));
            box(c, x, y, x + width, y + 11, color);
            box(c, x, y, x + width, y + 3, 0x77FFFFFF);
        }
    }

    private void score(Canvas c, int value) {
        int count = 6;
        for (int n = value; n >= 1000000; n /= 10) count++;
        int step = 116 / count;
        for (int i = count - 1; i >= 0; i--, value /= 10) {
            int x = 68 + i * step, u = value % 10 * 10;
            source.set(u, 0, u + 10, 16);
            dest.set(x, 4, x + step, 30);
            ink.setColor(WHITE);
            c.drawBitmap(numbers, source, dest, ink);
        }
    }

    private void heart(Canvas c) {
        box(c, 13, 34, 19, 37, RED);
        box(c, 22, 34, 28, 37, RED);
        for (int i = 0; i < 4; i++)
            box(c, 10 + 3*i, 37 + 3*i, 31 - 3*i, 40 + 3*i, RED);
        box(c, 13, 37, 16, 40, WHITE);
    }

    private void button(Canvas c, boolean online) {
        box(c, 456, 9, 498, 51, 0xFF994820);
        box(c, 456, 6, 498, 47, GOLD);
        box(c, 456, 6, 498, 10, 0xFFFFF6A5);
        if (online) {
            text(c, "退出", 460, 33, 17, 34, NAVY);
        } else {
            box(c, 467, 16, 474, 38, NAVY);
            box(c, 480, 16, 487, 38, NAVY);
        }
    }

    private void text(Canvas c, String s, int x, int y, int size, int maxWidth, int color) {
        ink.setColor(color);
        ink.setTextSize(size);
        float width = ink.measureText(s);
        if (width > maxWidth) ink.setTextScaleX(maxWidth / width);
        c.drawText(s, x, y, ink);
        ink.setTextScaleX(1);
    }

    private void box(Canvas c, int x, int y, int right, int bottom, int color) {
        ink.setColor(color);
        c.drawRect(x, y, right, bottom, ink);
    }
}
