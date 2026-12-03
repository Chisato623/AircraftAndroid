package edu.hitsz.application;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import edu.hitsz.aircraft.HeroAircraft;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class HexModeTest {
    private int choiceEvents;
    private final Game.Events events = new Game.Events() {
        @Override public void sound(String name) { }
        @Override public void bossMusic(boolean boss) { }
        @Override public void gameOver(int score) { }
        @Override public void hexChoiceReady() { choiceEvents++; }
    };

    @Before public void loadImages() {
        ImageManager.initialize(InstrumentationRegistry.getInstrumentation().getTargetContext().getResources());
    }

    private Game playOpeningWave() {
        Game game = new Game(1, events, true);
        for (int i = 0; i < 12_000 / Game.TICK_MS; i++) {
            game.enemies.clear();
            game.enemyBullets.clear();
            game.tick();
        }
        assertTrue(game.isChoosingHex());
        assertEquals(3, game.getHexChoices().size());
        assertEquals(1, choiceEvents);
        return game;
    }

    @Test public void twinWingPausesForChoiceAndReturnsAfterTemporaryUpgrade() {
        Game game = playOpeningWave();
        int background = game.getBackgroundTop();
        game.tick();
        assertEquals(background, game.getBackgroundTop());
        assertTrue(game.chooseHex(HexUpgrade.TWIN_WING));
        assertFalse(game.chooseHex(HexUpgrade.RAPID_FIRE));
        assertEquals(2, game.getWaveNumber());

        HeroAircraft hero = game.getHero();
        List<BaseBullet> shots = hero.shoot();
        assertEquals(2, shots.size());
        int spread = shots.get(1).getLocationX() - shots.get(0).getLocationX();
        shots.forEach(BaseBullet::forward);
        assertTrue(shots.get(1).getLocationX() - shots.get(0).getLocationX() < spread);
        assertEquals(44, shots.get(0).getPower() + shots.get(1).getPower());

        hero.setFireMode(HeroAircraft.FIRE_MODE_CIRCULAR);
        assertTrue(hero.shoot().size() > 2);
        for (int i = 0; i < 250; i++) hero.decreaseFireModeCounter();
        assertEquals(2, hero.shoot().size());
        assertEquals(1, new Game(1, events, true).getHero().shoot().size());
    }

    @Test public void rapidFireFiresOnTickFifteen() {
        Game game = playOpeningWave();
        assertTrue(game.chooseHex(HexUpgrade.RAPID_FIRE));
        for (int i = 0; i < 14; i++) game.tick();
        assertTrue(game.getHeroBullets().isEmpty());
        game.tick();
        assertEquals(1, game.getHeroBullets().size());
        for (int i = 0; i < 36_000 / Game.TICK_MS - 15; i++) {
            game.enemies.clear();
            game.enemyBullets.clear();
            game.tick();
        }
        assertEquals(3, game.getWaveNumber());
        assertTrue(game.isHexRunCleared());
        assertEquals(1, choiceEvents);
    }

    @Test public void shieldBlocksThenRechargesAfterFifteenQuietSeconds() {
        Game game = playOpeningWave();
        assertTrue(game.chooseHex(HexUpgrade.RECHARGING_SHIELD));
        hitHero(game);
        assertEquals(100, game.getHero().getHp());
        hitHero(game);
        assertTrue(game.getHero().getHp() < 100);
        for (int i = 0; i < 15_000 / Game.TICK_MS; i++) {
            game.enemies.clear();
            game.enemyBullets.clear();
            game.tick();
        }
        assertTrue(game.isShieldReady());
        int hp = game.getHero().getHp();
        hitHero(game);
        assertEquals(hp, game.getHero().getHp());
        assertFalse(game.isShieldReady());
    }

    private void hitHero(Game game) {
        HeroAircraft hero = game.getHero();
        game.enemyBullets.add(new EnemyBullet(hero.getLocationX(), hero.getLocationY(), 0, 0, 10));
        game.collisions();
    }
}
