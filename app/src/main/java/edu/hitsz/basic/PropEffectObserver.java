package edu.hitsz.basic;

/**
 * 道具效果观察者接口 —— 观察者模式
 * <p>
 * 当 BombProp 或 FrozenProp 被英雄机收集时，通知注册的观察者执行对应游戏效果。
 * Game 作为具体观察者实现此接口（利用自身的内部字段），避免在碰撞检测中大量使用
 * {@code instanceof} 判断和硬编码的游戏逻辑。
 *
 * @author hitsz
 */
public interface PropEffectObserver {

    /**
     * Bomb 道具被收集时的回调
     * <p>
     * 实现者（Game）应在此方法内执行：清除所有敌机子弹、
     * EliteEnemyPro 掉血 100、其他敌机直接消失。
     */
    void onBombCollected();

    /**
     * Frozen 道具被收集时的回调
     * <p>
     * 实现者（Game）应在此方法内执行：冻结敌机子弹 5s、
     * 对不同敌机类型施加不同冰冻/减速效果。
     */
    void onFrozenCollected();
}
