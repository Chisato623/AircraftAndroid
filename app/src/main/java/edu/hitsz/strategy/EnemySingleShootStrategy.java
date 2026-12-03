package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 敌机单排直射策略（EliteEnemy使用）
 * 1发子弹向下
 */
public class EnemySingleShootStrategy implements ShootStrategy {
    @Override
    public List<BaseBullet> shoot(int locationX, int locationY) {
        List<BaseBullet> res = new LinkedList<>();
        res.add(new EnemyBullet(locationX, locationY + 2, 0, 5, 10));
        return res;
    }
}