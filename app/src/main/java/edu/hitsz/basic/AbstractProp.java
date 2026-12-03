package edu.hitsz.basic;

/**
 * 道具抽象类 —— 观察者模式中的主题角色
 * <p>
 * 维护一个 PropEffectObserver 引用，当英雄机收集道具并调用 {@link #effect()} 时，
 * 由子类负责通知观察者执行对应的游戏效果。
 *
 * @author hitsz
 */
public class AbstractProp extends AbstractFlyingObject {

    /** 道具效果观察者（由 Game 在创建道具时注入） */
    protected PropEffectObserver observer;

    public void effect() {
        // 默认空实现，子类覆写
    }

    /**
     * 设置道具效果观察者
     *
     * @param observer 观察者实例
     */
    public void setObserver(PropEffectObserver observer) {
        this.observer = observer;
    }

    public AbstractProp(int locationX, int locationY, int speedX, int speedY) {
        super(locationX, locationY, speedX, speedY);
    }

}
