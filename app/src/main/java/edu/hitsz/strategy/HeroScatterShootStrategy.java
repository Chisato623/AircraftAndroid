package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 英雄机散射策略
 * 5发子弹扇形向上发射
 */
public class HeroScatterShootStrategy implements ShootStrategy {
    private int power = 30;

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY) {
        List<BaseBullet> res = new LinkedList<>();
        int x = locationX;
        int y = locationY - 2;
        int speed = 6;
        double[] angles = {-40, -20, 0, 20, 40};
        for (double angle : angles) {
            double rad = Math.toRadians(angle);
            int sx = (int) Math.round(speed * Math.sin(rad));
            int sy = (int) -Math.round(speed * Math.cos(rad));
            res.add(new HeroBullet(x, y, sx, sy, power));
        }
        return res;
    }
}