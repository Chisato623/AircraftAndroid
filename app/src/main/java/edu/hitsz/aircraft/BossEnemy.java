package edu.hitsz.aircraft;

import edu.hitsz.strategy.EnemyRingShootStrategy;


public class BossEnemy extends AbstractAircraft {

    public BossEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.destroyScore = 100;
        this.shootStrategy = new EnemyRingShootStrategy();
    }

    @Override
    public void forward() {
        super.forward();
    }

}