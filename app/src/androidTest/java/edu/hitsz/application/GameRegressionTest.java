package edu.hitsz.application;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import edu.hitsz.aircraft.*;
import edu.hitsz.basic.BombProp;
import edu.hitsz.basic.HealthProp;
import edu.hitsz.bullet.HeroBullet;
import edu.hitsz.bullet.EnemyBullet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

@RunWith(AndroidJUnit4.class)
public class GameRegressionTest {
    private int gameOverEvents;
    private final List<AbstractAircraft> destroyed = new ArrayList<>();
    private final List<String> sounds = new ArrayList<>();
    private final Game.Events events = new Game.Events() {
        public void sound(String name) { sounds.add(name); }
        public void bossMusic(boolean boss) { }
        public void gameOver(int score) { gameOverEvents++; }
        public void enemyDestroyed(AbstractAircraft enemy) { destroyed.add(enemy); }
    };
    @Before public void loadImages() {
        ImageManager.initialize(InstrumentationRegistry.getInstrumentation().getTargetContext().getResources());
        gameOverEvents = 0;
    }
    @Test public void roomSeedReproducesEnemyWaves() {
        Game a = new Game(1, events, false, 9021);
        Game b = new Game(1, events, false, 9021);
        for (int tick = 0; tick < 120; tick++) {
            a.tick();
            b.tick();
            assertEquals(a.enemies.size(), b.enemies.size());
            for (int i = 0; i < a.enemies.size(); i++) {
                assertEquals(a.enemies.get(i).getClass(), b.enemies.get(i).getClass());
                assertEquals(a.enemies.get(i).getLocationX(), b.enemies.get(i).getLocationX());
            }
        }
        assertFalse(a.enemies.isEmpty());
    }

    @Test public void automaticFireDestroysEnemyAndScoresOnce() {
        Game game = new Game(0, events);
        game.enemySpawnCycle = Double.POSITIVE_INFINITY;
        HeroAircraft hero = game.getHero();
        game.enemies.add(new MobEnemy(hero.getLocationX(), hero.getLocationY() - 150, 0, 0, 30));

        for (int i = 0; i < 20; i++) game.tick();
        assertFalse(game.heroBullets.isEmpty());
        assertEquals(0, game.getScore());

        for (int i = 0; i < 40; i++) game.tick();
        assertTrue(game.getEnemies().isEmpty());
        assertEquals(10, game.getScore());
        assertEquals(1, destroyed.size());
        assertEquals(Collections.singletonList("bullet_hit"), sounds);
    }

    @Test public void tallFieldKeepsObjectsBeyondOriginalBottomUntilTheyExit() {
        Game game = new Game(0, events);
        game.resizeField(1138);
        assertEquals(1138 - game.getHero().getHeight(), game.getHero().getLocationY());
        game.enemies.add(new MobEnemy(80, 767, 0, 200, 30));
        // Base speed 100 gives the same 200-unit step as the enemy and prop.
        game.enemyBullets.add(new EnemyBullet(100, 767, 0, 100, 10));
        game.props.add(new HealthProp(120, 767, 0, 200));
        game.tick();
        assertEquals(1, game.enemies.size());
        assertEquals(1, game.enemyBullets.size());
        assertEquals(1, game.props.size());
        game.tick();
        assertTrue(game.enemies.isEmpty());
        assertTrue(game.enemyBullets.isEmpty());
        assertTrue(game.props.isEmpty());
        assertEquals(0, game.getScore());
    }

    @Test public void resizingKeepsRelativePositionsAndUsesNewTouchBounds() {
        Game game = new Game(0, events, true);
        game.resizeField(1100);
        game.moveHero(240, 900);
        game.enemies.add(new MobEnemy(120, 800, 0, 5, 30));
        game.resizeField(550);
        assertEquals(450, game.getHero().getLocationY());
        assertEquals(400, game.enemies.get(0).getLocationY());
        assertEquals(400f, game.enemies.get(0).renderY(0), 0f);
        game.moveHero(240, 1200);
        assertEquals((int) (550 - game.getHero().getHeight() / 2f), game.getHero().getLocationY());
    }

    @Test public void enemyLeavingTheBottomIsRemovedWithoutScoring() {
        Game game = new Game(0, events);
        game.enemies.add(new MobEnemy(100, Main.WINDOW_HEIGHT - 2, 0, 1, 30));

        game.tick();
        assertEquals(1, game.getEnemies().size());

        game.tick();
        assertTrue(game.getEnemies().isEmpty());
        assertEquals(0, game.getScore());
        assertTrue(destroyed.isEmpty());
    }

    @Test public void aircraftCollisionWorksWithoutHeroBullets() {
        Game game = new Game(0, events);
        game.enemies.add(new MobEnemy(game.getHero().getLocationX(), game.getHero().getLocationY(), 0, 0, 30));
        game.collisions();
        assertEquals(0, game.getHero().getHp());
    }
    @Test public void oneBulletOnlyDamagesOneOfTwoOverlappingEnemies() {
        Game game = new Game(0, events);
        game.enemies.add(new EliteEnemy(200, 100, 0, 0, 60));
        game.enemies.add(new EliteEnemy(200, 100, 0, 0, 60));
        game.heroBullets.add(new HeroBullet(200, 100, 0, 0, 30));
        game.collisions();
        assertEquals(30, game.enemies.get(0).getHp());
        assertTrue(destroyed.isEmpty());
        assertEquals(60, game.enemies.get(1).getHp());
    }
    @Test public void deadHeroCannotBeRevivedBySameFrameHealthPickup() {
        Game game = new Game(0, events);
        int x = game.getHero().getLocationX(), y = game.getHero().getLocationY();
        game.enemyBullets.add(new EnemyBullet(x, y, 0, 0, 100));
        game.props.add(new HealthProp(x, y, 0, 0));
        game.tick(); game.tick();
        assertTrue(game.isOver());
        assertEquals(0, game.getHero().getHp());
        assertEquals(1, gameOverEvents);
        assertEquals(Arrays.asList("bullet_hit", "game_over"), sounds);
    }

    @Test public void freezePausesEnemyFireAndResumesTheRemainingCooldown() {
        Game game = new Game(0, events);
        game.enemySpawnCycle = Double.POSITIVE_INFINITY;
        game.enemyShootCycle = 3;
        game.enemies.add(new EliteEnemy(80, 100, 0, 0, 60));
        game.tick();
        game.onFrozenCollected();
        for (int i = 0; i < 125; i++) {
            game.tick();
            assertTrue(game.enemyBullets.isEmpty());
        }
        assertEquals(0, game.getFreezeTicksLeft());
        game.tick();
        assertTrue(game.enemyBullets.isEmpty());
        game.tick();
        assertEquals(1, game.enemyBullets.size());
    }

    @Test public void frozenBulletStillDamagesHeroOnContact() {
        Game game = new Game(0, events);
        HeroAircraft hero = game.getHero();
        game.enemyBullets.add(new EnemyBullet(hero.getLocationX(), hero.getLocationY(), 0, 5, 10));
        game.onFrozenCollected();
        game.tick();
        assertEquals(90, hero.getHp());
        assertTrue(game.enemyBullets.isEmpty());
    }

    @Test public void bombAndOtherPickupsEmitDifferentSounds() {
        Game game = new Game(0, events);
        int x = game.getHero().getLocationX(), y = game.getHero().getLocationY();
        BombProp bomb = new BombProp(x, y, 0, 0);
        bomb.setObserver(game);
        game.props.add(new HealthProp(x, y, 0, 0));
        game.props.add(bomb);

        game.tick();

        assertEquals(Arrays.asList("get_supply", "bomb_explosion"), sounds);
    }
    @Test public void newGameResetsHeroAndPowerupState() {
        Game oldGame = new Game(0, events);
        oldGame.getHero().setFireMode(HeroAircraft.FIRE_MODE_CIRCULAR);
        oldGame.getHero().decreaseHp(100);
        Game fresh = new Game(1, events);
        assertEquals(100, fresh.getHero().getHp());
        assertFalse(fresh.getHero().notValid());
        assertEquals(HeroAircraft.FIRE_MODE_NORMAL, fresh.getHero().getFireMode());
        assertTrue(fresh.getEnemies().isEmpty());
        assertEquals(0, fresh.getScore());
    }
    @Test public void bombExemptsBossAndDamagesProWithoutAwardingScore() {
        Game game = new Game(2, events);
        game.enemies.add(new MobEnemy(100, 100, 0, 0, 30));
        game.enemies.add(new EliteEnemyPro(200, 100, 0, 4, 120));
        game.enemies.add(new BossEnemy(250, 100, 2, 0, 500));
        game.onBombCollected();
        assertTrue(game.enemies.get(0).notValid());
        assertEquals(20, game.enemies.get(1).getHp());
        assertEquals(500, game.enemies.get(2).getHp());
        assertEquals(Collections.singletonList(game.enemies.get(0)), destroyed);
        game.onBombCollected();
        assertEquals(Arrays.asList(game.enemies.get(0), game.enemies.get(1)), destroyed);
        assertEquals(0, game.getScore());
    }
    @Test public void touchMovementClampsWholeHeroInsidePlayfield() {
        Game game = new Game(0, events);
        game.moveHero(-10000, 10000);
        assertTrue(game.getHero().getLocationX() >= game.getHero().getWidth() / 2);
        assertTrue(game.getHero().getLocationY() <= Main.WINDOW_HEIGHT - game.getHero().getHeight() / 2);
    }
}
