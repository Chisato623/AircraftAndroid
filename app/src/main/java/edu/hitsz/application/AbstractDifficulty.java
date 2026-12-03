package edu.hitsz.application;

/**
 * 难度抽象类 —— 模板方法模式
 * <p>
 * 定义难度递进的算法骨架，子类实现具体难度逻辑。
 * 三种难度模式：
 * <ul>
 *   <li>简单（Simple）：不生成Boss，难度不随时间变化</li>
 *   <li>普通（Medium）：Boss血量固定，敌机生成周期、速度、血量随时间递增</li>
 *   <li>困难（Hard）：Boss血量每次+250，敌机生成周期、速度、血量、英雄射击周期、敌机射击周期均随时间递增</li>
 * </ul>
 *
 * @author hitsz
 */
public abstract class AbstractDifficulty {

    /** Boss 生成分数阈值（每超过此分数触发一次） */
    public static final int BOSS_SCORE_THRESHOLD = 500;

    /** Boss HP 每次递增的增量（仅困难模式使用） */
    protected int bossHpIncrement = 0;

    /** 当前 Boss 血量 */
    protected int currentBossHp = 500;

    /** 游戏运行时累计 tick 计数 */
    protected int tickCount = 0;

    /**
     * 模板方法：每帧更新难度参数（子类可覆写）
     * <p>
     * 简单难度：不做任何缩放（默认实现）
     * 普通难度：缩放敌机生成周期、速度、血量
     * 困难难度：缩放敌机生成周期、速度、血量、英雄射击周期、敌机射击周期
     *
     * @param game 游戏主对象，用于读取/修改游戏参数
     */
    public void updateDifficulty(Game game) {
        tickCount++;
        // 默认空实现（简单难度）
    }

    /**
     * 判断是否允许生成 Boss
     *
     * @return true 允许生成 Boss；false 不允许
     */
    public abstract boolean canSpawnBoss();

    /**
     * 获取当前 Boss 的血量
     *
     * @return Boss 血量
     */
    public int getBossHp() {
        return currentBossHp;
    }

    /**
     * Boss 生成后的回调（钩子方法）
     * <p>
     * 困难难度在此处递增 Boss 血量
     */
    public void onBossSpawned() {
        currentBossHp += bossHpIncrement;
    }

    /**
     * 重置难度状态（游戏重新开始时调用）
     */
    public void reset() {
        tickCount = 0;
        currentBossHp = 500;
    }

    /**
     * 获取难度名称
     *
     * @return 难度名称字符串
     */
    public abstract String getDifficultyName();

    /**
     * 获取难度编号（0=SIMPLE, 1=MEDIUM, 2=HARD）
     *
     * @return 难度编号
     */
    public abstract int getDifficultyIndex();

    /**
     * 根据编号创建对应的难度实例（工厂方法）
     *
     * @param index 难度编号：0=简单, 1=普通, 2=困难
     * @return 对应的难度实例
     */
    public static AbstractDifficulty createDifficulty(int index) {
        switch (index) {
            case 0:
                return new SimpleDifficulty();
            case 1:
                return new MediumDifficulty();
            case 2:
                return new HardDifficulty();
            default:
                return new MediumDifficulty();
        }
    }
}