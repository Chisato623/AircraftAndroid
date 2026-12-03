package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.HeroBullet;

import java.util.LinkedList;
import java.util.List;

/**
 * 英雄机环射策略
 * 20发子弹360度均匀发射
 */
public class HeroCircularShootStrategy implements ShootStrategy {
    private int power = 30;

    @Override
    public List<BaseBullet> shoot(int locationX, int locationY) {
        List<BaseBullet> res = new LinkedList<>();
        int x = locationX;
        int y = locationY - 2;
        int speed = 5;
        int numBullets = 20;
        for (int i = 0; i < numBullets; i++) {
            double angle = 2 * Math.PI * i / numBullets;
            int sx = (int) Math.round(speed * Math.cos(angle));
            int sy = (int) Math.round(speed * Math.sin(angle));
            res.add(new HeroBullet(x, y, sx, sy, power));
        }
        return res;
    }
}