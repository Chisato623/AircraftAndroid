package edu.hitsz.basic;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

import java.util.Random;

enum PropType
{
    BOMB,
    FIRE,
SUPERFIRE,
    FROZEN,
    HEALTH
}

public class PropFactory {
    private static final Random random = new Random();

    public static AbstractProp createProp(PropType type) {

        switch (type) {
            case BOMB:
                return new BombProp((int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.PROP_BOMB_IMAGE.getWidth())),
                        (int) (Math.random() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case FIRE:
                return new FireProp((int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.PROP_FIRE_IMAGE.getWidth())),
                        (int) (Math.random() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case SUPERFIRE:
                return new SuperFireProp((int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.PROP_SUPER_FIRE_IMAGE.getWidth())),
                        (int) (Math.random() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case FROZEN:
                return new FrozenProp((int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.PROP_FROZEN_IMAGE.getWidth())),
                        (int) (Math.random() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case HEALTH:
            default:
                return new HealthProp((int) (Math.random() * (Main.WINDOW_WIDTH - ImageManager.PROP_HEALTH_IMAGE.getWidth())),
                        (int) (Math.random() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
        }
    }

    public static AbstractProp createRandomProp() {
        double rand = random.nextDouble();
        if (rand < 0.2) return createProp(PropType.BOMB);
        if (rand < 0.4) return createProp(PropType.FIRE);
        if (rand < 0.6) return createProp(PropType.FROZEN);
        if(rand<0.8) return  createProp(PropType.SUPERFIRE);
        return createProp(PropType.HEALTH);
    }
}