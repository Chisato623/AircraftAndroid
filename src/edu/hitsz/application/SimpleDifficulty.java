package edu.hitsz.application;

/**
 * 简单难度 —— 模板方法模式具体子类
 * <p>
 * 特点：
 * <ul>
 *   <li>不生成 Boss 敌机</li>
 *   <li>难度不随游戏时间变化，保持初始设定</li>
 * </ul>
 *
 * @author hitsz
 */
public class SimpleDifficulty extends AbstractDifficulty {

    @Override
    public boolean canSpawnBoss() {
        return false;
    }

    @Override
    public String getDifficultyName() {
        return "SIMPLE";
    }

    @Override
    public int getDifficultyIndex() {
        return 0;
    }
}