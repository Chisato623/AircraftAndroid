package edu.hitsz.basic;

import edu.hitsz.application.Main;

/**
 * 炸弹道具 —— 观察者模式中的具体主题
 * <p>
 * 被英雄机收集后，通过 observer 通知 Game 执行清场操作（清除所有敌机子弹，
 * EliteEnemyPro 掉血 100，其他敌机直接消失）。
 *
 * @author hitsz
 */
public class BombProp extends AbstractProp {

    public BombProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= Main.WINDOW_HEIGHT) {
            vanish();
        }
    }

    @Override
    public void effect() {
        System.out.println("Bomb prop take effect!\n");
        // 通过观察者通知 Game 执行炸弹效果
        if (observer != null) {
            observer.onBombCollected();
        }
    }

}
