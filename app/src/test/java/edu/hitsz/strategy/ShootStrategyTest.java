package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import org.junit.Test;
import static org.junit.Assert.*;

public class ShootStrategyTest {
    @Test public void bulletSpeedDoublesOnceAndPreservesDirection() {
        BaseBullet hero = new HeroNormalShootStrategy().shoot(256, 600).get(0);
        assertEquals(-10, hero.getSpeedY());
        BaseBullet wing = new HeroTwinWingShootStrategy().shoot(256, 600).get(0);
        int x = wing.getLocationX(), y = wing.getLocationY();
        wing.forward();
        wing.forward();
        assertEquals(x + 4, wing.getLocationX());
        assertEquals(y - 24, wing.getLocationY());
    }

    @Test public void enemyShotCanClipHitCircleBetweenTicks() {
        BaseBullet shot = new EnemySingleShootStrategy().shoot(256, 100).get(0);
        int y = shot.getLocationY();
        assertEquals(10, shot.getSpeedY());
        assertFalse(shot.crossesCircle(260, y + 5, 5));
        shot.forward();
        assertTrue(shot.crossesCircle(260, y + 5, 5));
        assertFalse(shot.crossesCircle(262, y + 5, 5));
        assertFalse(shot.crossesCircle(256, y + 16, 5));
    }

    @Test public void heroModesPreserveOriginalBulletCounts() {
        assertEquals(1, new HeroNormalShootStrategy().shoot(256, 600).size());
        assertEquals(5, new HeroScatterShootStrategy().shoot(256, 600).size());
        assertEquals(20, new HeroCircularShootStrategy().shoot(256, 600).size());
    }
    @Test public void enemyTypesPreserveOriginalBulletCounts() {
        assertTrue(new NoShootStrategy().shoot(256, 100).isEmpty());
        assertEquals(1, new EnemySingleShootStrategy().shoot(256, 100).size());
        assertEquals(2, new EnemyDoubleShootStrategy().shoot(256, 100).size());
        assertEquals(5, new EnemyScatterShootStrategy().shoot(256, 100).size());
        assertEquals(20, new EnemyRingShootStrategy().shoot(256, 100).size());
    }
}
