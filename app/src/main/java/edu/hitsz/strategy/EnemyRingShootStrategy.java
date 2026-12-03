package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 敌机环射策略（BossEnemy使用）
 * 20发子弹360度均匀发射
 */
public class EnemyRingShootStrategy implements ShootStrategy {
    @Override
    public List<BaseBullet> shoot(int locationX, int locationY) {
        List<BaseBullet> res = new LinkedList<>();
        int speed = 4;
        int numBullets = 20;
        for (int i = 0; i < numBullets; i++) {
            double angle = 2 * Math.PI * i / numBullets;
            int sx = (int) Math.round(speed * Math.cos(angle));
            int sy = (int) Math.round(speed * Math.sin(angle));
            res.add(new EnemyBullet(locationX, locationY + 2, sx, sy, 20));
        }
        return res;
    }
}