package edu.hitsz.aircraft;

import edu.hitsz.strategy.EnemyScatterShootStrategy;

public class EliteEnemyPro extends AbstractAircraft {

    public EliteEnemyPro(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.destroyScore = 70;
        this.shootStrategy = new EnemyScatterShootStrategy();
    }


}
