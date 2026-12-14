package edu.hitsz.basic;

import edu.hitsz.application.ImageManager;
import edu.hitsz.application.Main;

import java.util.SplittableRandom;

enum PropType
{
    BOMB,
    FIRE,
SUPERFIRE,
    FROZEN,
    HEALTH
}

public class PropFactory {


    public static AbstractProp createProp(PropType type) {
        return createProp(type, new SplittableRandom());
    }

    private static AbstractProp createProp(PropType type, SplittableRandom random) {

        switch (type) {
            case BOMB:
                return new BombProp((int) (random.nextDouble() * (Main.WINDOW_WIDTH - ImageManager.PROP_BOMB_IMAGE.getWidth())),
                        (int) (random.nextDouble() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case FIRE:
                return new FireProp((int) (random.nextDouble() * (Main.WINDOW_WIDTH - ImageManager.PROP_FIRE_IMAGE.getWidth())),
                        (int) (random.nextDouble() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case SUPERFIRE:
                return new SuperFireProp((int) (random.nextDouble() * (Main.WINDOW_WIDTH - ImageManager.PROP_SUPER_FIRE_IMAGE.getWidth())),
                        (int) (random.nextDouble() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case FROZEN:
                return new FrozenProp((int) (random.nextDouble() * (Main.WINDOW_WIDTH - ImageManager.PROP_FROZEN_IMAGE.getWidth())),
                        (int) (random.nextDouble() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
            case HEALTH:
            default:
                return new HealthProp((int) (random.nextDouble() * (Main.WINDOW_WIDTH - ImageManager.PROP_HEALTH_IMAGE.getWidth())),
                        (int) (random.nextDouble() * Main.WINDOW_HEIGHT * 0.050), 0, 5);
        }
    }

    public static AbstractProp createRandomProp() {
        return createRandomProp(new SplittableRandom());
    }

    public static AbstractProp createRandomProp(SplittableRandom random) {
        double rand = random.nextDouble();
        if (rand < 0.2) return createProp(PropType.BOMB, random);
        if (rand < 0.4) return createProp(PropType.FIRE, random);
        if (rand < 0.6) return createProp(PropType.FROZEN, random);
        if(rand<0.8) return  createProp(PropType.SUPERFIRE, random);
        return createProp(PropType.HEALTH, random);
    }
}
