package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 敌机散射策略（EliteEnemyPro使用）
 * 5发子弹扇形向下发射
 */
public class EnemyScatterShootStrategy implements ShootStrategy {
    @Override
    public List<BaseBullet> shoot(int locationX, int locationY) {
        List<BaseBullet> res = new LinkedList<>();
        int speed = 5;
        double[] angles = {-40, -20, 0, 20, 40};
        for (double angle : angles) {
            double rad = Math.toRadians(angle);
            int sx = (int) Math.round(speed * Math.sin(rad));
            int sy = (int) Math.round(speed * Math.cos(rad));
            res.add(new EnemyBullet(locationX, locationY + 2, sx, sy, 20));
        }
        return res;
    }
}