package edu.hitsz.application;

import edu.hitsz.aircraft.AbstractAircraft;
import edu.hitsz.aircraft.EliteEnemy;
import edu.hitsz.aircraft.EliteEnemyPlus;
import edu.hitsz.aircraft.MobEnemy;

enum WavePlan {
    PATROL(12, 24, 22, 1.0, 0, 0, 120, 355, 252, 315),
    CROSS_FIRE(16, 21, 18, 1.15, 3, 70, 100, 404, 160, 352),
    ESCORT(20, 18, 15, 1.30, 2, 90, 144, 368, 252, 100, 410);

    final int seconds;
    final int spawnInterval;
    final int shootInterval;
    final double damageFactor;
    private final int eliteInterval;
    private final int eliteHp;
    private final int[] lanes;

    WavePlan(int seconds, int spawnInterval, int shootInterval, double damageFactor,
             int eliteInterval, int eliteHp, int... lanes) {
        this.seconds = seconds;
        this.spawnInterval = spawnInterval;
        this.shootInterval = shootInterval;
        this.damageFactor = damageFactor;
        this.eliteInterval = eliteInterval;
        this.eliteHp = eliteHp;
        this.lanes = lanes;
    }

    AbstractAircraft createEnemy(int index) {
        int x = lanes[index % lanes.length];
        int y = 35;
        if (eliteInterval != 0 && (index + 1) % eliteInterval == 0) {
            if (this == ESCORT) return new EliteEnemyPlus(x, y, 0, 4, eliteHp);
            return new EliteEnemy(x, y, 0, 4, eliteHp);
        }
        return new MobEnemy(x, y, 0, 5, 30);
    }
}
