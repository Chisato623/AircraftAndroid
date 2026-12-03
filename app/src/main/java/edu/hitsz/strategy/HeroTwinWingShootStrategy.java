package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.HeroBullet;
import java.util.Arrays;
import java.util.List;

public final class HeroTwinWingShootStrategy implements ShootStrategy {
    @Override public List<BaseBullet> shoot(int x, int y) {
        return Arrays.asList(
                new HeroBullet(x - 18, y - 2, 1, -6, 22),
                new HeroBullet(x + 18, y - 2, -1, -6, 22)
        );
    }
}
