package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.strategy.EnemyDoubleShootStrategy;

public class EliteEnemyPlus extends AbstractAircraft {

    public EliteEnemyPlus(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.destroyScore = 50;
        this.shootStrategy = new EnemyDoubleShootStrategy();
    }

    @Override
    public void forward() {
        super.forward();
        // 判定 y 轴向下飞行出界
        if (locationY >= Main.WINDOW_HEIGHT ) {
            vanish();
        }
    }

}