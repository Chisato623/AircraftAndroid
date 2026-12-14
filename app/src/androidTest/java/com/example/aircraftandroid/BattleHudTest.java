package com.example.aircraftandroid;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import androidx.test.platform.app.InstrumentationRegistry;
import edu.hitsz.aircraft.BossEnemy;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.application.Game;
import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;
import org.junit.Test;
import static org.junit.Assert.*;

public class BattleHudTest {
    @Test public void pauseTargetExcludesStatsAndPlayfield() {
        assertTrue(BattleHud.hitsButton(477, 27));
        assertFalse(BattleHud.hitsButton(425, 27));
        assertFalse(BattleHud.hitsButton(477, BattleHud.HEIGHT + 1));
    }

    @Test public void bossHealthAndEffectTimersFollowGameState() {
        ImageManager.initialize(InstrumentationRegistry.getInstrumentation().getTargetContext().getResources());
        Game game = new Game(1, new Game.Events() {
            public void sound(String name) { }
            public void bossMusic(boolean boss) { }
            public void gameOver(int score) { }
        });
        BattleHud hud = new BattleHud(1);
        Bitmap frame = Bitmap.createBitmap(Main.WINDOW_WIDTH, 128, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(frame);
        BossEnemy boss = new BossEnemy(256, 60, 2, 0, 800);
        hud.draw(canvas, game, boss, "FPS: 60", "RAM: 80 MB", true);
        int full = frame.getPixel(205, 42);
        assertEquals(full, frame.getPixel(340, 42));
        boss.decreaseHp(400);
        game.getHero().setFireMode(HeroAircraft.FIRE_MODE_SCATTER);
        game.onFrozenCollected();
        int fire = game.getHero().getFireModeTicksLeft();
        int freeze = game.getFreezeTicksLeft();
        game.tick();
        hud.draw(canvas, game, boss, "", "", false);
        assertEquals(full, frame.getPixel(205, 42));
        assertNotEquals(full, frame.getPixel(340, 42));
        assertEquals(fire - 1, game.getHero().getFireModeTicksLeft());
        assertEquals(freeze - 1, game.getFreezeTicksLeft());
    }
}
