package edu.hitsz.strategy;

import edu.hitsz.bullet.BaseBullet;
import java.util.List;

/**
 * 弹道策略接口
 * 不同飞机的射击行为由具体的策略实现
 */
public interface ShootStrategy {
    /**
     * 执行射击
     * @param locationX 飞机X坐标
     * @param locationY 飞机Y坐标
     * @return 射击产生的子弹列表
     */
    List<BaseBullet> shoot(int locationX, int locationY);
}