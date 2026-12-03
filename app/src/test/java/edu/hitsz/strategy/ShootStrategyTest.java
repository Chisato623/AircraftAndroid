package edu.hitsz.strategy;

import org.junit.Test;
import static org.junit.Assert.*;

public class ShootStrategyTest {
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
