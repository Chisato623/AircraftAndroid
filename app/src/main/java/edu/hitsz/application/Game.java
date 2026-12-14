package edu.hitsz.application;

import edu.hitsz.aircraft.*;
import edu.hitsz.basic.*;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.strategy.HeroTwinWingShootStrategy;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.SplittableRandom;

/** Fixed-step game model. Callers serialize simulation, input and rendering. */
public final class Game implements PropEffectObserver {
    public static final int TICK_MS = 40;
    public interface Events {
        void sound(String name);
        void bossMusic(boolean boss);
        void gameOver(int score);
        default void enemyDestroyed(AbstractAircraft enemy) { }
        default void hexChoiceReady() { }
    }

    public double enemySpawnCycle = 20;
    public double shootCycle = 20;
    public int enemyShootCycle = 17;
    public double enemySpeedFactor = 1;
    public double enemyHpFactor = 1;
    final List<AbstractAircraft> enemies = new ArrayList<>();
    final List<BaseBullet> heroBullets = new ArrayList<>();
    final List<BaseBullet> enemyBullets = new ArrayList<>();
    final List<AbstractProp> props = new ArrayList<>();
    private final List<AbstractAircraft> enemyView = Collections.unmodifiableList(enemies);
    private final List<BaseBullet> heroBulletView = Collections.unmodifiableList(heroBullets);
    private final List<BaseBullet> enemyBulletView = Collections.unmodifiableList(enemyBullets);
    private final List<AbstractProp> propView = Collections.unmodifiableList(props);
    private final HeroAircraft hero;
    private final AbstractDifficulty difficulty;
    private final Events events;
    private final HexRun hexRun;
    private final SplittableRandom spawns, supplyDrops;
    private int spawnCounter, shootCounter, enemyShootCounter, freezeCounter;
    private int score, nextBossScore = 500, backgroundTop;
    private boolean over;
    private int fieldHeight = Main.WINDOW_HEIGHT;

    public Game(int level, Events events) {
        this(level, events, false);
    }

    public Game(int level, Events events, boolean hexMode) {
        this(level, events, hexMode, new SplittableRandom().nextLong());
    }

    public Game(int level, Events events, boolean hexMode, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        spawns = random.split();
        supplyDrops = random.split();
        this.events = events;
        hexRun = hexMode ? new HexRun(level) : null;
        hero = HeroAircraft.newGame();
        difficulty = AbstractDifficulty.createDifficulty(level);
        difficulty.reset();
    }

    public void tick() {
        if (over || isChoosingHex()) return;
        if (hexRun == null) {
            updateClassicEnemies();
        } else {
            if (++spawnCounter >= hexRun.plan().spawnInterval) {
                spawnCounter = 0;
                if (enemies.size() < 5) enemies.add(hexRun.plan().createEnemy(hexRun.nextEnemyIndex()));
            }
            hexRun.tickShield();
        }
        hero.decreaseFireModeCounter();
        double shotInterval = hexRun != null && hexRun.has(HexUpgrade.RAPID_FIRE) ? shootCycle * 0.75 : shootCycle;
        if (++shootCounter >= shotInterval) {
            shootCounter = 0;
            heroBullets.addAll(hero.shoot());
        }
        boolean enemyFireActive = freezeCounter == 0;
        if (enemyFireActive && ++enemyShootCounter >= (hexRun == null ? enemyShootCycle : hexRun.enemyShootInterval())) {
            enemyShootCounter = 0;
            for (AbstractAircraft enemy : enemies) {
                if (!enemy.notValid()) enemyBullets.addAll(enemy.shoot());
            }
        }
        advanceObjects(heroBullets, true);
        advanceObjects(enemyBullets, enemyFireActive);
        if (freezeCounter > 0) freezeCounter--;
        advanceObjects(enemies, true);
        advanceObjects(props, true);
        collisions();
        enemies.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        props.removeIf(AbstractFlyingObject::notValid);
        backgroundTop = (backgroundTop + 1) % Main.WINDOW_HEIGHT;
        if (hero.getHp() <= 0) {
            over = true;
            events.sound("game_over");
            events.gameOver(score);
        } else if (hexRun != null && hexRun.finishTick()) {
            enemies.clear();
            heroBullets.clear();
            enemyBullets.clear();
            props.clear();
            spawnCounter = shootCounter = enemyShootCounter = freezeCounter = 0;
            if (hexRun.isCleared()) {
                over = true;
                events.gameOver(score);
            } else if (hexRun.isChoosing()) {
                events.hexChoiceReady();
            }
        }
    }

    public int getFieldHeight() { return fieldHeight; }

    public void resizeField(int height) {
        if (height <= 0 || height == fieldHeight) return;
        float ratio = (float) height / fieldHeight;
        resizeObjects(enemies, ratio);
        resizeObjects(heroBullets, ratio);
        resizeObjects(enemyBullets, ratio);
        resizeObjects(props, ratio);
        // Keep the starting position one aircraft height above the bottom.
        int oldY = hero.getLocationY();
        int y = oldY == fieldHeight - hero.getHeight()
                ? height - hero.getHeight() : Math.round(oldY * ratio);
        fieldHeight = height;
        placeHero(hero.getLocationX(), y);
        hero.rememberPosition();
    }

    private static void resizeObjects(List<? extends AbstractFlyingObject> objects, float ratio) {
        for (AbstractFlyingObject object : objects) {
            object.setLocation(object.getLocationX(), (int) (object.getLocationY() * ratio));
            object.rememberPosition();
        }
    }

    private void advanceObjects(List<? extends AbstractFlyingObject> objects, boolean move) {
        for (int i = 0; i < objects.size(); i++) {
            AbstractFlyingObject object = objects.get(i);
            object.rememberPosition();
            if (move) object.forward();
            if (object.getLocationY() >= fieldHeight) object.vanish();
        }
    }

    private void updateClassicEnemies() {
        difficulty.updateDifficulty(this);
        if (++spawnCounter >= enemySpawnCycle) {
            spawnCounter = 0;
            if (enemies.size() < 5) {
                AbstractAircraft enemy = EnemyFactory.createRandomEnemy(spawns.nextDouble(), spawns.nextDouble());
                enemy.scaleHp(enemyHpFactor);
                enemy.scaleSpeed(enemySpeedFactor);
                enemies.add(enemy);
            }
        }
        if (difficulty.canSpawnBoss() && score >= nextBossScore && !hasBoss()) {
            enemies.add(EnemyFactory.createBoss(difficulty.getBossHp()));
            difficulty.onBossSpawned();
            nextBossScore += AbstractDifficulty.BOSS_SCORE_THRESHOLD;
            events.bossMusic(true);
        }
    }

    private boolean hasBoss() {
        for (AbstractAircraft enemy : enemies) {
            if (enemy instanceof BossEnemy && !enemy.notValid()) return true;
        }
        return false;
    }

    // Package visibility permits regression checks without exposing mutable lists to the UI.
    void collisions() {
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) continue;
            if (bullet.crossesCircle(hero.getLocationX(), hero.getLocationY(), 5)) {
                events.sound("bullet_hit");
                if (hexRun == null || !hexRun.blockEnemyBullet()) {
                    double factor = hexRun == null ? 1.0 : hexRun.damageFactor();
                    hero.decreaseHp((int) Math.round(bullet.getPower() * factor));
                }
                bullet.vanish();
            }
        }
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) continue;
            for (AbstractAircraft enemy : enemies) {
                if (enemy.notValid() || !enemy.crash(bullet)) continue;
                events.sound("bullet_hit");
                enemy.decreaseHp(bullet.getPower());
                bullet.vanish();
                if (enemy.notValid()) destroyed(enemy);
                break;
            }
        }
        // Aircraft collision does not depend on whether the hero has fired a bullet.
        for (AbstractAircraft enemy : enemies) {
            if (!enemy.notValid() && enemy.crash(hero)) {
                enemy.vanish();
                hero.decreaseHp(hero.getHp());
            }
        }
        if (hero.getHp() <= 0) return;
        for (AbstractProp prop : props) {
            if (prop.notValid() || !hero.crash(prop)) continue;
            if (!(prop instanceof BombProp)) events.sound("get_supply");
            if (prop instanceof FireProp) hero.setFireMode(HeroAircraft.FIRE_MODE_SCATTER);
            else if (prop instanceof SuperFireProp) hero.setFireMode(HeroAircraft.FIRE_MODE_CIRCULAR);
            else if (prop instanceof HealthProp) hero.increaseHp(100);
            prop.effect();
            prop.vanish();
        }
    }

    private void destroyed(AbstractAircraft enemy) {
        events.enemyDestroyed(enemy);
        score += enemy.getDestroyScore();
        int drops = enemy instanceof BossEnemy ? 3 : (score % 50 == 0 ? 1 : 0);
        if (enemy instanceof BossEnemy) events.bossMusic(false);
        for (int i = 0; i < drops; i++) {
            AbstractProp prop = PropFactory.createRandomProp(supplyDrops);
            prop.setObserver(this);
            props.add(prop);
        }
    }

    @Override public void onBombCollected() {
        events.sound("bomb_explosion");
        for (BaseBullet bullet : enemyBullets) bullet.vanish();
        for (AbstractAircraft enemy : enemies) {
            if (enemy.notValid() || enemy instanceof BossEnemy) continue;
            if (enemy instanceof EliteEnemyPro) enemy.decreaseHp(100);
            else enemy.vanish();
            if (enemy.notValid()) events.enemyDestroyed(enemy);
        }
    }

    @Override public void onFrozenCollected() {
        freezeCounter = 125;
        for (AbstractAircraft enemy : enemies) {
            if (enemy.notValid() || enemy instanceof BossEnemy) continue;
            if (enemy instanceof MobEnemy) enemy.setPermanentlyFrozen(true);
            else if (enemy instanceof EliteEnemyPro) enemy.setSlow(125, 0.5);
            else if (enemy instanceof EliteEnemyPlus) enemy.setFrozenDuration(75);
            else enemy.setFrozenDuration(100);
        }
    }

    public void moveHero(float x, float y) {
        if (over || isChoosingHex()) return;
        placeHero(x, y);
    }

    private void placeHero(float x, float y) {
        float halfWidth = hero.getWidth() / 2f, halfHeight = hero.getHeight() / 2f;
        hero.setLocation(Math.max(halfWidth, Math.min(Main.WINDOW_WIDTH - halfWidth, x)),
                Math.max(halfHeight, Math.min(fieldHeight - halfHeight, y)));
    }
    public HeroAircraft getHero() { return hero; }
    public int getScore() { return score; }
    public int getBackgroundTop() { return backgroundTop; }
    public boolean isOver() { return over; }
    public boolean isChoosingHex() { return hexRun != null && hexRun.isChoosing(); }
    public boolean isHexRunCleared() { return hexRun != null && hexRun.isCleared(); }
    public List<HexUpgrade> getHexChoices() { return hexRun == null ? Collections.emptyList() : hexRun.choices(); }
    public boolean chooseHex(HexUpgrade upgrade) {
        if (hexRun == null || !hexRun.choose(upgrade)) return false;
        if (upgrade == HexUpgrade.TWIN_WING) hero.setBaseShootStrategy(new HeroTwinWingShootStrategy());
        return true;
    }
    public int getWaveNumber() { return hexRun == null ? 0 : hexRun.waveNumber(); }
    public int getWaveCount() { return hexRun == null ? 0 : hexRun.waveCount(); }
    public HexUpgrade getActiveHex() { return hexRun == null ? null : hexRun.selected(); }
    public int getFreezeTicksLeft() { return freezeCounter; }
    public int getWaveSecondsLeft() { return hexRun == null ? 0 : hexRun.secondsLeft(); }
    public boolean hasShield() { return hexRun != null && hexRun.shieldSelected(); }
    public boolean isShieldReady() { return hexRun != null && hexRun.shieldReady(); }
    public List<AbstractAircraft> getEnemies() { return enemyView; }
    public List<BaseBullet> getHeroBullets() { return heroBulletView; }
    public List<BaseBullet> getEnemyBullets() { return enemyBulletView; }
    public List<AbstractProp> getProps() { return propView; }
}
