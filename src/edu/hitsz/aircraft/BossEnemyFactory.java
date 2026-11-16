package edu.hitsz.aircraft;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class BossEnemyFactory extends EnemyFactory {

    private final int hp;

    public BossEnemyFactory(int hp) {
        this.hp = hp;
    }

    @Override
    public AbstractAircraft createEnemy() {
        int locationX = (int) (Main.WINDOW_WIDTH * 0.5 - ImageManager.BOSS_ENEMY_IMAGE.getWidth() * 0.5);
        int locationY = (int) (Main.WINDOW_HEIGHT * 0.08);
        return new BossEnemy(locationX, locationY, 2, 0, hp);
    }
}