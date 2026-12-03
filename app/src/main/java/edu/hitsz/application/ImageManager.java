package edu.hitsz.application;


import edu.hitsz.aircraft.*;
import edu.hitsz.basic.BombProp;
import edu.hitsz.basic.FireProp;
import edu.hitsz.basic.SuperFireProp;
import edu.hitsz.basic.FrozenProp;
import edu.hitsz.basic.HealthProp;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.bullet.HeroBullet;

import android.content.res.Resources;
import com.example.aircraftandroid.R;
import android.graphics.BitmapFactory;
import android.graphics.Bitmap;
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
    private static final Map<String, Bitmap> CLASSNAME_IMAGE_MAP = new HashMap<>();

    public static Bitmap BACKGROUND_IMAGE;
    public static Bitmap BACKGROUND_IMAGE_2;
    public static Bitmap BACKGROUND_IMAGE_3;
    public static Bitmap BACKGROUND_IMAGE_4;
    public static Bitmap BACKGROUND_IMAGE_5;
    public static Bitmap HERO_IMAGE;
    public static Bitmap HERO_FIRE_IMAGE;
    public static Bitmap HERO_SUPER_FIRE_IMAGE;
    public static Bitmap HERO_BULLET_IMAGE;
    public static Bitmap ENEMY_BULLET_IMAGE;
    public static Bitmap MOB_ENEMY_IMAGE;
public static Bitmap ELITE_ENEMY_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_IMAGE;
    public static Bitmap ELITE_PRO_ENEMY_IMAGE;
    public static  Bitmap PROP_HEALTH_IMAGE;
    public  static Bitmap PROP_BOMB_IMAGE;
    public static  Bitmap PROP_FROZEN_IMAGE;
    public  static Bitmap PROP_FIRE_IMAGE;
    public  static Bitmap PROP_SUPER_FIRE_IMAGE;
    public static Bitmap BOSS_ENEMY_IMAGE;
    public static Bitmap ELITE_ENEMY_FROZEN_IMAGE;
    public static Bitmap ELITE_PLUS_ENEMY_FROZEN_IMAGE;
    public static Bitmap ELITE_PRO_ENEMY_FROZEN_IMAGE;
    public static Bitmap MOB_ENEMY_FROZEN_IMAGE;
    private static boolean initialized;
    public static synchronized void initialize(Resources resources) {
        if (initialized) return;
        BACKGROUND_IMAGE = load(resources, R.drawable.bg);
        BACKGROUND_IMAGE_2 = load(resources, R.drawable.bg2);
        BACKGROUND_IMAGE_3 = load(resources, R.drawable.bg3);
        BACKGROUND_IMAGE_4 = load(resources, R.drawable.bg4);
        BACKGROUND_IMAGE_5 = load(resources, R.drawable.bg5);

        HERO_IMAGE = load(resources, R.drawable.hero);
        HERO_FIRE_IMAGE = load(resources, R.drawable.hero_fire);
        HERO_SUPER_FIRE_IMAGE = load(resources, R.drawable.hero_super_fire);
        MOB_ENEMY_IMAGE = load(resources, R.drawable.mob);
        HERO_BULLET_IMAGE = load(resources, R.drawable.bullet_hero);
        ENEMY_BULLET_IMAGE = load(resources, R.drawable.bullet_enemy);
        ELITE_ENEMY_IMAGE =load(resources, R.drawable.elite);
        ELITE_PLUS_ENEMY_IMAGE =load(resources, R.drawable.elite_plus);
        ELITE_PRO_ENEMY_IMAGE =load(resources, R.drawable.elite_pro);
        PROP_FIRE_IMAGE=load(resources, R.drawable.fire);
        PROP_SUPER_FIRE_IMAGE=load(resources, R.drawable.superfire);
        PROP_HEALTH_IMAGE=load(resources, R.drawable.health);
        PROP_BOMB_IMAGE=load(resources, R.drawable.bomb);
        PROP_FROZEN_IMAGE=load(resources, R.drawable.frozen);
        BOSS_ENEMY_IMAGE=load(resources, R.drawable.boss);
        ELITE_ENEMY_FROZEN_IMAGE=load(resources, R.drawable.elite_frozen);
        ELITE_PLUS_ENEMY_FROZEN_IMAGE=load(resources, R.drawable.elite_plus_frozen);
        ELITE_PRO_ENEMY_FROZEN_IMAGE=load(resources, R.drawable.elite_pro_frozen);
        MOB_ENEMY_FROZEN_IMAGE=load(resources, R.drawable.mob_frozen);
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
        initialized = true;
    }

    private static Bitmap load(Resources resources, int resourceId) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        // Game positions and collision sizes use the original image pixels.
        options.inScaled = false;
        Bitmap bitmap = BitmapFactory.decodeResource(resources, resourceId, options);
        if (bitmap == null) {
            throw new IllegalStateException("Cannot decode " + resources.getResourceName(resourceId));
        }
        return bitmap;
    }
    public static Bitmap get(String className){
        return CLASSNAME_IMAGE_MAP.get(className);
    }

    public static Bitmap get(Object obj){
        if (obj == null){
            return null;
        }
        return get(obj.getClass().getName());
    }}
