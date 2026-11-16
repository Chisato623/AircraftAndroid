package edu.hitsz.aircraft;

import edu.hitsz.application.Main;
import edu.hitsz.strategy.EnemyScatterShootStrategy;

public class EliteEnemyPro extends AbstractAircraft {

    public EliteEnemyPro(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.destroyScore = 70;
        this.shootStrategy = new EnemyScatterShootStrategy();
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