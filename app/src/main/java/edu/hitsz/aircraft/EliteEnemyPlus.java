package edu.hitsz.aircraft;

import edu.hitsz.strategy.EnemyDoubleShootStrategy;

public class EliteEnemyPlus extends AbstractAircraft {

    public EliteEnemyPlus(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.destroyScore = 50;
        this.shootStrategy = new EnemyDoubleShootStrategy();
    }


}
