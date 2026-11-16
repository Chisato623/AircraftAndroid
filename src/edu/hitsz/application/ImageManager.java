package edu.hitsz.application;


import edu.hitsz.aircraft.*;
import edu.hitsz.basic.BombProp;
import edu.hitsz.basic.FireProp;
import edu.hitsz.basic.SuperFireProp;
import edu.hitsz.basic.FrozenProp;
import edu.hitsz.basic.HealthProp;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 综合管理图片的加载，访问
 * 提供图片的静态访问方法
 * @author hitsz
 */
public class ImageManager {

    /**
     * 类名-图片 映射，存储各基类的图片 <br>
     * 可使用 CLASSNAME_IMAGE_MAP.get( obj.getClass().getName() ) 获得 obj 所属基类对应的图片
     */
    private static final Map<String, BufferedImage> CLASSNAME_IMAGE_MAP = new HashMap<>();

    public static BufferedImage BACKGROUND_IMAGE;
    public static BufferedImage BACKGROUND_IMAGE_2;
    public static BufferedImage BACKGROUND_IMAGE_3;
    public static BufferedImage BACKGROUND_IMAGE_4;
    public static BufferedImage BACKGROUND_IMAGE_5;
    public static BufferedImage HERO_IMAGE;
    public static BufferedImage HERO_FIRE_IMAGE;
    public static BufferedImage HERO_SUPER_FIRE_IMAGE;
    public static BufferedImage HERO_BULLET_IMAGE;
    public static BufferedImage ENEMY_BULLET_IMAGE;
    public static BufferedImage MOB_ENEMY_IMAGE;
public static BufferedImage ELITE_ENEMY_IMAGE;
    public static BufferedImage ELITE_PLUS_ENEMY_IMAGE;
    public static BufferedImage ELITE_PRO_ENEMY_IMAGE;
    public static  BufferedImage PROP_HEALTH_IMAGE;
    public  static BufferedImage PROP_BOMB_IMAGE;
    public static  BufferedImage PROP_FROZEN_IMAGE;
    public  static BufferedImage PROP_FIRE_IMAGE;
    public  static BufferedImage PROP_SUPER_FIRE_IMAGE;
    public static BufferedImage BOSS_ENEMY_IMAGE;
    public static BufferedImage ELITE_ENEMY_FROZEN_IMAGE;
    public static BufferedImage ELITE_PLUS_ENEMY_FROZEN_IMAGE;
    public static BufferedImage ELITE_PRO_ENEMY_FROZEN_IMAGE;
    public static BufferedImage MOB_ENEMY_FROZEN_IMAGE;
    static {
        try {

            BACKGROUND_IMAGE = ImageIO.read(new FileInputStream("src/images/bg.jpg"));
            BACKGROUND_IMAGE_2 = ImageIO.read(new FileInputStream("src/images/bg2.jpg"));
            BACKGROUND_IMAGE_3 = ImageIO.read(new FileInputStream("src/images/bg3.jpg"));
            BACKGROUND_IMAGE_4 = ImageIO.read(new FileInputStream("src/images/bg4.jpg"));
            BACKGROUND_IMAGE_5 = ImageIO.read(new FileInputStream("src/images/bg5.jpg"));

            HERO_IMAGE = ImageIO.read(new FileInputStream("src/images/hero.png"));
            HERO_FIRE_IMAGE = ImageIO.read(new FileInputStream("src/images/heroFire.png"));
            HERO_SUPER_FIRE_IMAGE = ImageIO.read(new FileInputStream("src/images/heroSuperFire.png"));
            MOB_ENEMY_IMAGE = ImageIO.read(new FileInputStream("src/images/mob.png"));
            HERO_BULLET_IMAGE = ImageIO.read(new FileInputStream("src/images/bullet_hero.png"));
            ENEMY_BULLET_IMAGE = ImageIO.read(new FileInputStream("src/images/bullet_enemy.png"));
             ELITE_ENEMY_IMAGE=ImageIO.read(new FileInputStream("src/images/elite.png"));
            ELITE_PLUS_ENEMY_IMAGE=ImageIO.read(new FileInputStream("src/images/elitePlus.png"));
             ELITE_PRO_ENEMY_IMAGE=ImageIO.read(new FileInputStream("src/images/elitePro.png"));
            PROP_FIRE_IMAGE=ImageIO.read(new FileInputStream("src/images/fire.png"));
            PROP_SUPER_FIRE_IMAGE=ImageIO.read(new FileInputStream("src/images/superfire.png"));
            PROP_HEALTH_IMAGE=ImageIO.read(new FileInputStream("src/images/health.png"));
            PROP_BOMB_IMAGE=ImageIO.read(new FileInputStream("src/images/bomb.png"));
            PROP_FROZEN_IMAGE=ImageIO.read(new FileInputStream("src/images/frozen.png"));
            BOSS_ENEMY_IMAGE=ImageIO.read(new FileInputStream("src/images/boss.png"));
            ELITE_ENEMY_FROZEN_IMAGE=ImageIO.read(new FileInputStream("src/images/eliteFrozen.png"));
            ELITE_PLUS_ENEMY_FROZEN_IMAGE=ImageIO.read(new FileInputStream("src/images/elitePlusFrozen.png"));
            ELITE_PRO_ENEMY_FROZEN_IMAGE=ImageIO.read(new FileInputStream("src/images/eliteProFrozen.png"));
            MOB_ENEMY_FROZEN_IMAGE=ImageIO.read(new FileInputStream("src/images/mobFrozen.png"));
            CLASSNAME_IMAGE_MAP.put(HeroAircraft.class.getName(), HERO_IMAGE);
            CLASSNAME_IMAGE_MAP.put(MobEnemy.class.getName(), MOB_ENEMY_IMAGE);
            CLASSNAME_IMAGE_MAP.put(EliteEnemyPlus.class.getName(),ELITE_PLUS_ENEMY_IMAGE);
            CLASSNAME_IMAGE_MAP.put(EliteEnemyPro.class.getName(),ELITE_PRO_ENEMY_IMAGE);
            CLASSNAME_IMAGE_MAP.put(EliteEnemy.class.getName(),ELITE_ENEMY_IMAGE);
            CLASSNAME_IMAGE_MAP.put(HeroBullet.class.getName(), HERO_BULLET_IMAGE);
            CLASSNAME_IMAGE_MAP.put(EnemyBullet.class.getName(), ENEMY_BULLET_IMAGE);
            CLASSNAME_IMAGE_MAP.put(BombProp.class.getName(),PROP_BOMB_IMAGE);
            CLASSNAME_IMAGE_MAP.put(FireProp.class.getName(),PROP_FIRE_IMAGE);
            CLASSNAME_IMAGE_MAP.put(SuperFireProp.class.getName(),PROP_SUPER_FIRE_IMAGE);
            CLASSNAME_IMAGE_MAP.put(HealthProp.class.getName(), PROP_HEALTH_IMAGE);
            CLASSNAME_IMAGE_MAP.put(FrozenProp.class.getName(), PROP_FROZEN_IMAGE);
            CLASSNAME_IMAGE_MAP.put(BossEnemy.class.getName(), BOSS_ENEMY_IMAGE);

        } catch (IOException e) {
            e.printStackTrace();
            System.exit(-1);
        }
    }

    public static BufferedImage get(String className){
        return CLASSNAME_IMAGE_MAP.get(className);
    }

    public static BufferedImage get(Object obj){
        if (obj == null){
            return null;
        }
        return get(obj.getClass().getName());
    }}