package edu.hitsz.aircraft;

import edu.hitsz.strategy.NoShootStrategy;

/**
 * 普通敌机
 * 不可射击、不掉落道具
 * @author hitsz
 */
public class MobEnemy extends AbstractAircraft {

    public MobEnemy(int locationX, int locationY, int speedX, int speedY, int hp) {
        super(locationX, locationY, speedX, speedY, hp);
        this.destroyScore = 10;
        this.shootStrategy = new NoShootStrategy();
    }


}
