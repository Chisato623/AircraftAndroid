package edu.hitsz.aircraft;

import org.junit.Test;
import static org.junit.Assert.*;

public class SlowEffectTest {
    @Test public void scaledEnemyCanBeSlowedAndRecovers() {
        EliteEnemyPro enemy = new EliteEnemyPro(100, 100, 0, 4, 120);
        enemy.scaleSpeed(1.5);
        enemy.setSlow(2, 0.5);
        assertEquals(3, enemy.getSpeedY());
        enemy.forward(); enemy.forward();
        assertEquals(6, enemy.getSpeedY());
        enemy.setSlow(2, 0.5);
        assertEquals(3, enemy.getSpeedY());
    }
    @Test public void refreshingSlowDoesNotCompoundSpeedReduction() {
        EliteEnemyPro enemy = new EliteEnemyPro(100, 100, 0, 4, 120);
        enemy.setSlow(2, 0.5);
        enemy.forward();
        enemy.setSlow(2, 0.5);
        assertEquals(2, enemy.getSpeedY());
        enemy.forward(); enemy.forward();
        assertEquals(4, enemy.getSpeedY());
    }
    @Test public void horizontalBounceIsPreservedWhenSlowExpires() {
        EliteEnemyPro enemy = new EliteEnemyPro(511, 100, 4, 0, 120);
        enemy.setSlow(1, 0.5);
        enemy.forward();
        int bouncedX = enemy.getLocationX();
        enemy.forward();
        assertTrue(enemy.getLocationX() < bouncedX);
    }
}
