package edu.hitsz.application;

/**
 * 困难难度 —— 模板方法模式具体子类
 * <p>
 * 特点：
 * <ul>
 *   <li>得分每超过 500 召唤 Boss，每次 Boss 血量 +250</li>
 *   <li>同时只能存在一个 Boss 机</li>
 *   <li>难度随时间递增：敌机生成周期、敌机速度、敌机血量、英雄机射击周期、敌机射击周期</li>
 * </ul>
 *
 * @author hitsz
 */
public class HardDifficulty extends AbstractDifficulty {

    /** Boss 每次血量增量 */
    private static final int BOSS_HP_INCREMENT = 250;

    /** 缩放间隔（tick 数，约每 5s 一次 = 125 ticks @ 40ms） */
    private static final int SCALE_INTERVAL = 125;

    /** 上一次缩放时的 tickCount */
    private int lastScaleTick = 0;

    public HardDifficulty() {
        this.bossHpIncrement = BOSS_HP_INCREMENT;
    }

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
     * 应用时间难度缩放（比普通模式多缩放英雄射击周期和敌机射击周期）
     */
    private void applyScaling(Game game) {
        // 敌机生成周期缩短（更快生成，不低于 5）
        double oldEnemySpawnCycle = game.enemySpawnCycle;
        game.enemySpawnCycle = Math.max(5, game.enemySpawnCycle * 0.95);

        // 敌机速度提升（上限 3.0x）
        double oldEnemySpeedFactor = game.enemySpeedFactor;
        game.enemySpeedFactor = Math.min(3.0, game.enemySpeedFactor * 1.04);

        // 敌机血量增加（上限 4.0x）
        double oldEnemyHpFactor = game.enemyHpFactor;
        game.enemyHpFactor = Math.min(4.0, game.enemyHpFactor * 1.03);

        // 英雄机射击周期缩短（射击更快，不低于 10）
        double oldShootCycle = game.shootCycle;
        game.shootCycle = Math.max(10, game.shootCycle * 0.98);

        // 敌机射击周期缩短（射击更频繁，不低于 12）
        int oldEnemyShootCycle = game.enemyShootCycle;
        game.enemyShootCycle = (int) Math.max(12, game.enemyShootCycle * 0.97);

        System.out.println("[HARD] Difficulty scaled at tick " + tickCount + ": "
                + "enemySpawnCycle " + String.format("%.2f", oldEnemySpawnCycle)
                + " -> " + String.format("%.2f", game.enemySpawnCycle)
                + ", enemySpeedFactor " + String.format("%.3f", oldEnemySpeedFactor)
                + " -> " + String.format("%.3f", game.enemySpeedFactor)
                + ", enemyHpFactor " + String.format("%.3f", oldEnemyHpFactor)
                + " -> " + String.format("%.3f", game.enemyHpFactor)
                + ", shootCycle " + String.format("%.2f", oldShootCycle)
                + " -> " + String.format("%.2f", game.shootCycle)
                + ", enemyShootCycle " + oldEnemyShootCycle
                + " -> " + game.enemyShootCycle);
    }

    @Override
    public void reset() {
        super.reset();
        lastScaleTick = 0;
    }

    @Override
    public String getDifficultyName() {
        return "HARD";
    }

    @Override
    public int getDifficultyIndex() {
        return 2;
    }
}