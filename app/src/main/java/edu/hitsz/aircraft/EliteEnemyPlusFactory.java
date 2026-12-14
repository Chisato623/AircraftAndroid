package edu.hitsz.aircraft;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public class EliteEnemyPlusFactory extends EnemyFactory {

    @Override
    public AbstractAircraft createEnemy() { return createEnemy(Math.random()); }

    AbstractAircraft createEnemy(double lane) {
        int locationX = (int) (lane * (Main.WINDOW_WIDTH - ImageManager.ELITE_PLUS_ENEMY_IMAGE.getWidth()));
        int locationY = (int) (Main.WINDOW_HEIGHT * 0.05);
        return new EliteEnemyPlus(locationX, locationY, 0, 5, 60);
    }
}
