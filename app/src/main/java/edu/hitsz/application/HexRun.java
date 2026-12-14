package edu.hitsz.application;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Wave progress and the one upgrade choice for the first trial run. */
final class HexRun {
    private enum Phase { FIGHTING, CHOOSING, CLEARED }

    private static final WavePlan[] WAVES = WavePlan.values();
    // TODO: For seeded challenges, split a run's SplittableRandom into separate
    // streams for enemy generation and Hex draws. Keep each draw fixed until chosen.
    private static final List<HexUpgrade> TRIAL_CHOICES =
            Collections.unmodifiableList(Arrays.asList(HexUpgrade.values()));
    private static final int SHIELD_RECHARGE_TICKS = 15_000 / Game.TICK_MS;
    private final int difficulty;
    private Phase phase = Phase.FIGHTING;
    private int waveIndex;
    private int elapsedTicks;
    private int enemyIndex;
    private int shieldQuietTicks;
    private HexUpgrade selected;

    HexRun(int difficulty) {
        this.difficulty = Math.max(0, Math.min(2, difficulty));
    }

    WavePlan plan() { return WAVES[waveIndex]; }
    int enemyShootInterval() { return plan().shootInterval + (1 - difficulty) * 2; }
    double damageFactor() { return plan().damageFactor * (0.9 + difficulty * 0.1); }
    int waveNumber() { return waveIndex + 1; }
    int waveCount() { return WAVES.length; }
    HexUpgrade selected() { return selected; }
    int secondsLeft() {
        int remainingMs = plan().seconds * 1000 - elapsedTicks * Game.TICK_MS;
        return (remainingMs + 999) / 1000;
    }
    int nextEnemyIndex() { return enemyIndex++; }
    boolean isChoosing() { return phase == Phase.CHOOSING; }
    boolean isCleared() { return phase == Phase.CLEARED; }
    boolean has(HexUpgrade upgrade) { return selected == upgrade; }

    List<HexUpgrade> choices() {
        return isChoosing() ? TRIAL_CHOICES : Collections.emptyList();
    }

    boolean choose(HexUpgrade upgrade) {
        if (!choices().contains(upgrade)) return false;
        selected = upgrade;
        if (shieldSelected()) shieldQuietTicks = SHIELD_RECHARGE_TICKS;
        nextWave();
        return true;
    }

    boolean finishTick() {
        if (++elapsedTicks * Game.TICK_MS < plan().seconds * 1000) return false;
        if (waveIndex == 0) phase = Phase.CHOOSING;
        else if (waveIndex == WAVES.length - 1) phase = Phase.CLEARED;
        else nextWave();
        return true;
    }

    private void nextWave() {
        waveIndex++;
        elapsedTicks = 0;
        enemyIndex = 0;
        phase = Phase.FIGHTING;
    }

    void tickShield() {
        if (shieldSelected() && shieldQuietTicks < SHIELD_RECHARGE_TICKS) shieldQuietTicks++;
    }

    boolean shieldSelected() { return has(HexUpgrade.RECHARGING_SHIELD); }

    boolean shieldReady() { return shieldSelected() && shieldQuietTicks == SHIELD_RECHARGE_TICKS; }

    boolean blockEnemyBullet() {
        boolean blocked = shieldReady();
        shieldQuietTicks = 0;
        return blocked;
    }
}
