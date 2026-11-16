package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import java.util.Collections;
import java.util.List;

/**
 * 不射击策略（普通敌机MobEnemy使用）
 */
public class NoShootStrategy implements ShootStrategy {
    @Override
    public List<BaseBullet> shoot(int locationX, int locationY) {
        return Collections.emptyList();
    }
}