package edu.hitsz.aircraft;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

public abstract class EnemyFactory {

    public abstract AbstractAircraft createEnemy();

    public static AbstractAircraft createRandomEnemy() {
        return createRandomEnemy(Math.random(), Math.random());
    }

    public static AbstractAircraft createRandomEnemy(double rand, double lane) {
        if (rand < 0.5) return new MobEnemyFactory().createEnemy(lane);
        if (rand < 0.8) return new EliteEnemyFactory().createEnemy(lane);
        if (rand < 0.95) return new EliteEnemyPlusFactory().createEnemy(lane);
        return new EliteEnemyProFactory().createEnemy(lane);
    }

    public static AbstractAircraft createBoss() {
        return new BossEnemyFactory(500).createEnemy();
    }

    public static AbstractAircraft createBoss(int hp) {
        return new BossEnemyFactory(hp).createEnemy();
    }
}
