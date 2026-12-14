package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.strategy.HeroNormalShootStrategy;
import edu.hitsz.strategy.HeroScatterShootStrategy;
import edu.hitsz.strategy.HeroCircularShootStrategy;
import edu.hitsz.strategy.ShootStrategy;

/**
 * 英雄飞机，游戏玩家操控
 * @author hitsz
 */
public class HeroAircraft extends AbstractAircraft {
    private static final int SPRITE_SIZE = 90;
    private volatile static HeroAircraft heroAircraft;
    private HeroAircraft() {
        super(Main.WINDOW_WIDTH / 2, Main.WINDOW_HEIGHT - SPRITE_SIZE, 0, 0, 100);
        // The square sprite has transparent margins on both sides of its wings.
        width = 74;
        height = SPRITE_SIZE;
        this.shootStrategy = baseShootStrategy;
    }
    public static HeroAircraft newGame() {
        heroAircraft = new HeroAircraft();
        return heroAircraft;
    }
    public static HeroAircraft getHeroAircraft() {
        if (heroAircraft == null) {
            synchronized (HeroAircraft.class) {
                if (heroAircraft == null) {
                    heroAircraft = new HeroAircraft();
                }
            }
        }
        return heroAircraft;
    }

    //火力模式: 0=普通, 1=散射, 2=环射
    public static final int FIRE_MODE_NORMAL = 0;
    public static final int FIRE_MODE_SCATTER = 1;
    public static final int FIRE_MODE_CIRCULAR = 2;

    private int fireMode = FIRE_MODE_NORMAL;
    private ShootStrategy baseShootStrategy = new HeroNormalShootStrategy();
    //火力模式持续时间（tick），10秒 = 10000ms / 40ms = 250 tick
    private int fireModeCounter = 0;

    public void setFireMode(int mode) {
        this.fireMode = mode;
        this.fireModeCounter = 250; // 10秒
        // 策略模式：根据火力模式切换弹道策略
        switch (mode) {
            case FIRE_MODE_SCATTER:
                this.shootStrategy = new HeroScatterShootStrategy();
                break;
            case FIRE_MODE_CIRCULAR:
                this.shootStrategy = new HeroCircularShootStrategy();
                break;
            default:
                this.shootStrategy = baseShootStrategy;
                break;
        }
    }

    public int getFireModeTicksLeft() { return fireModeCounter; }

    public int getFireMode() {
        return fireMode;
    }

    public void setBaseShootStrategy(ShootStrategy strategy) {
        baseShootStrategy = strategy;
        if (fireMode == FIRE_MODE_NORMAL) shootStrategy = strategy;
    }

    /**
     * 每tick减少火力模式计时器
     */
    public void decreaseFireModeCounter() {
        if (fireModeCounter > 0) {
            fireModeCounter--;
            if (fireModeCounter <= 0) {
                fireMode = FIRE_MODE_NORMAL;
                this.shootStrategy = baseShootStrategy;
            }
        }
    }

    @Override
    public void forward() {
        // 英雄机由鼠标控制，不通过forward函数移动
    }

}
