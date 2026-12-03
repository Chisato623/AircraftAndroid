package edu.hitsz.basic;

import edu.hitsz.application.Main;

/**
 * 冰冻道具 —— 观察者模式中的具体主题
 * <p>
 * 被英雄机收集后，通过 observer 通知 Game 执行冰冻/减速操作（敌机子弹冻结 5s，
 * 不同敌机类型施加不同冰冻/减速效果）。
 *
 * @author hitsz
 */
public class FrozenProp extends AbstractProp {
    public FrozenProp(int locationX, int locationY, int speedX, int speedY) {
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
        System.out.println("Frozen prop take effect!\n");
        // 通过观察者通知 Game 执行冰冻/减速效果
        if (observer != null) {
            observer.onFrozenCollected();
        }
    }
}
