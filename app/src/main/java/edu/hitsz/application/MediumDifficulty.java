package edu.hitsz.application;

/**
 * 普通难度 —— 模板方法模式具体子类
 * <p>
 * 特点：
 * <ul>
 *   <li>得分每超过 500 召唤 Boss（Boss 血量固定不变）</li>
 *   <li>同时只能存在一个 Boss 机</li>
 *   <li>难度随时间递增：敌机生成周期缩短、敌机速度提升、敌机血量增加</li>
 * </ul>
 *
 * @author hitsz
 */
public class MediumDifficulty extends AbstractDifficulty {

    /** 缩放间隔（tick 数，约每 5s 一次 = 125 ticks @ 40ms） */
    private static final int SCALE_INTERVAL = 125;

    /** 上一次缩放时的 tickCount */
    private int lastScaleTick = 0;

    @Override
    public boolean canSpawnBoss() {
        return true;
    }

    @Override
    public void updateDifficulty(Game game) {
        tickCount++;
        if (tickCount - lastScaleTick >= SCALE_INTERVAL) {
            lastScaleTick = tickCount;
            applyScaling(game);
        }
    }

    /**
     * 应用时间难度缩放
     */
    private void applyScaling(Game game) {
        // 敌机生成周期缩短（更快生成，不低于 8）
        double oldEnemySpawnCycle = game.enemySpawnCycle;
        game.enemySpawnCycle = Math.max(8, game.enemySpawnCycle * 0.97);

        // 敌机速度提升（上限 2.5x）
        double oldEnemySpeedFactor = game.enemySpeedFactor;
        game.enemySpeedFactor = Math.min(2.5, game.enemySpeedFactor * 1.03);

        // 敌机血量增加（上限 3.0x）
        double oldEnemyHpFactor = game.enemyHpFactor;
        game.enemyHpFactor = Math.min(3.0, game.enemyHpFactor * 1.02);

        System.out.println("[MEDIUM] Difficulty scaled at tick " + tickCount + ": "
                + "enemySpawnCycle " + String.format("%.2f", oldEnemySpawnCycle)
                + " -> " + String.format("%.2f", game.enemySpawnCycle)
                + ", enemySpeedFactor " + String.format("%.3f", oldEnemySpeedFactor)
                + " -> " + String.format("%.3f", game.enemySpeedFactor)
                + ", enemyHpFactor " + String.format("%.3f", oldEnemyHpFactor)
                + " -> " + String.format("%.3f", game.enemyHpFactor));
    }

    @Override
    public void reset() {
        super.reset();
        lastScaleTick = 0;
    }

    @Override
    public String getDifficultyName() {
        return "MEDIUM";
    }

    @Override
    public int getDifficultyIndex() {
        return 1;
    }
}