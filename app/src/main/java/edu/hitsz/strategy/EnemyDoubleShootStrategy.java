package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 敌机双排直射策略（EliteEnemyPlus使用）
 * 2发子弹平行向下
 */
public class EnemyDoubleShootStrategy implements ShootStrategy {
    @Override
    public List<BaseBullet> shoot(int locationX, int locationY) {
        List<BaseBullet> res = new LinkedList<>();
        res.add(new EnemyBullet(locationX - 10, locationY + 2, 0, 5, 15));
        res.add(new EnemyBullet(locationX + 10, locationY + 2, 0, 5, 15));
        return res;
    }
}