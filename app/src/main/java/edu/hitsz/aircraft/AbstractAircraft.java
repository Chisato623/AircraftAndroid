package edu.hitsz.aircraft;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.strategy.ShootStrategy;

import java.util.List;

/**
 * 所有种类飞机的抽象父类
 * @author hitsz
 */
public abstract class AbstractAircraft extends AbstractFlyingObject {

    //最大生命值
    protected int maxHp;
    protected int hp;

    //击毁得分
    protected int destroyScore = 0;

    //弹道策略
    protected ShootStrategy shootStrategy;

    // 冰冻状态相关
    /** 冰冻剩余周期数（0=未冰冻，>0=冰冻中） */
    protected int frozenDuration = 0;
    /** 是否被永久冰冻（MobEnemy 专用） */
    protected boolean permanentlyFrozen = false;
    /** 减速剩余周期数（0=未减速，>0=减速中） */
    protected int slowDuration = 0;
    /** 减速期间的速度倍率（默认1.0） */
    protected double slowSpeedFactor = 1.0;
    /** 原始速度（用于减速后恢复） */
    private int originalSpeedX;
    private int originalSpeedY;

    public AbstractAircraft(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY);
        this.hp = hp;
        this.maxHp = hp;
    }

    public void decreaseHp(int decrease){
        hp -= decrease;
        if(hp <= 0){
            hp=0;
            vanish();
        }
    }

    public void increaseHp(int increase){
        hp += increase;
        if(hp > maxHp){
            hp = maxHp;
        }
    }

    public int getMaxHp() { return maxHp; }

    public int getHp() {
        return hp;
    }

    /**
     * 按比例缩放血量（用于难度递进）
     */
    public void scaleHp(double factor) {
        this.hp = (int) (this.hp * factor);
        this.maxHp = this.hp;
    }

    /**
     * 按比例缩放速度（用于难度递进）
     */
    public void scaleSpeed(double factor) {
        this.speedX = (int) (this.speedX * factor);
        this.speedY = (int) (this.speedY * factor);
        this.originalSpeedX = this.speedX;
        this.originalSpeedY = this.speedY;
    }

    public int getDestroyScore() {
        return destroyScore;
    }

    /**
     * 设置弹道策略
     */
    public void setShootStrategy(ShootStrategy shootStrategy) {
        this.shootStrategy = shootStrategy;
    }

    /**
     * 飞机射击方法，委托给弹道策略
     * @return 射击出的子弹List
     */
    public List<BaseBullet> shoot() {
        return shootStrategy.shoot(getLocationX(), getLocationY());
    }

    // ==================== 冰冻状态方法 ====================

    /**
     * 设置冰冻持续周期数
     */
    public void setFrozenDuration(int duration) {
        this.frozenDuration = duration;
    }

    public int getFrozenDuration() {
        return frozenDuration;
    }

    /**
     * 设置永久冰冻
     */
    public void setPermanentlyFrozen(boolean frozen) {
        this.permanentlyFrozen = frozen;
    }

    public boolean isPermanentlyFrozen() {
        return permanentlyFrozen;
    }

    /**
     * 设置减速（速度变为原来的 factor 倍，持续 duration 个周期）
     */
    public void setSlow(int duration, double factor) {
        if (duration <= 0 || factor <= 0 || factor > 1) {
            throw new IllegalArgumentException("Invalid slow effect");
        }
        if (this.slowDuration == 0) {
            this.originalSpeedX = this.speedX;
            this.originalSpeedY = this.speedY;
        }
        this.slowDuration = duration;
        this.slowSpeedFactor = factor;
        this.speedX = slowedSpeed(originalSpeedX, factor);
        this.speedY = slowedSpeed(originalSpeedY, factor);
    }

    private static int slowedSpeed(int speed, double factor) {
        return speed == 0 ? 0 : (int) Math.copySign(Math.max(1, Math.round(Math.abs(speed) * factor)), speed);
    }

    /**
     * 是否处于冰冻/减速状态（用于绘制冰冻图片）
     */
    public boolean isFrozenOrSlowed() {
        return permanentlyFrozen || frozenDuration > 0 || slowDuration > 0;
    }

    /**
     * 重写 forward()，处理冰冻/减速逻辑
     */
    @Override
    public void forward() {
        // 永久冰冻：不移动
        if (permanentlyFrozen) {
            return;
        }

        // 冰冻中：不移动，倒计时
        if (frozenDuration > 0) {
            frozenDuration--;
            return;
        }

        // 减速中：移动（速度已被减半），倒计时，到期恢复
        if (slowDuration > 0) {
            int previousX = speedX;
            super.forward();
            if (speedX != previousX) originalSpeedX = -originalSpeedX;
            slowDuration--;
            if (slowDuration == 0) {
                // 恢复原始速度
                this.speedX = this.originalSpeedX;
                this.speedY = this.originalSpeedY;
                this.slowSpeedFactor = 1.0;
            }
            return;
        }

        // 正常移动
        super.forward();
    }

}


