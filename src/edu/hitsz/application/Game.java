package edu.hitsz.application;

import edu.hitsz.aircraft.*;
import edu.hitsz.basic.AbstractProp;
import edu.hitsz.basic.BombProp;
import edu.hitsz.basic.FireProp;
import edu.hitsz.basic.FrozenProp;
import edu.hitsz.basic.HealthProp;
import edu.hitsz.basic.PropEffectObserver;
import edu.hitsz.basic.SuperFireProp;
import edu.hitsz.basic.PropFactory;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.basic.AbstractFlyingObject;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.Timer;
import java.util.concurrent.*;


/**
 * 游戏主面板，游戏启动
 * @author hitsz
 */
public class Game extends JPanel implements PropEffectObserver {

    /** 游戏状态 */
    private enum GameState { MENU, PLAYING }
    private GameState gameState = GameState.MENU;

    /** 难度选择：0=SIMPLE, 1=MEDIUM, 2=HARD */
    private int selectedDifficulty = 0;
    private static final String[] DIFFICULTY_NAMES = {"SIMPLE", "MEDIUM", "HARD"};
    private static final BufferedImage[] MENU_BACKGROUNDS = {
            ImageManager.BACKGROUND_IMAGE,     // SIMPLE → bg.jpg
            ImageManager.BACKGROUND_IMAGE_3,   // MEDIUM → bg3.jpg
            ImageManager.BACKGROUND_IMAGE_5    // HARD → bg5.jpg
    };

    /** 难度策略（模板方法模式） */
    private AbstractDifficulty difficulty;

    private int backGroundTop = 0;

    //调度器, 用于定时任务调度
    private final Timer timer;
    //时间间隔(ms)，控制刷新频率
    private final int timeInterval = 40;

    private final HeroAircraft heroAircraft;
    private final List<AbstractAircraft> enemyAircrafts;
    private final List<BaseBullet> heroBullets;
    private final List<BaseBullet> enemyBullets;
    private  final List<AbstractProp> dropProps;
    //屏幕中出现的敌机最大数量
    private final int enemyMaxNumber = 5;

    //敌机生成周期
    public double enemySpawnCycle  =  20;
    private int enemySpawnCounter = 0;

    //英雄机射击周期
    public double shootCycle = 20;
    private int shootCounter = 0;

    //敌机射击周期（1秒 = 1000ms / 40ms = 25个周期）
    public int enemyShootCycle = 25;
    private int enemyShootCounter = 0;

    // 难度缩放因子（由 AbstractDifficulty 子类控制）
    public double enemySpeedFactor = 1.0;
    public double enemyHpFactor = 1.0;

    //当前玩家分数
    private int score = 0;

    //Boss生成的下一个分数阈值（每超过500分触发一次）
    private int nextBossScoreThreshold = 500;

    //敌机子弹冰冻计时器（0=未冰冻，>0=冰冻中）
    private int enemyBulletFreezeCounter = 0;

    //游戏结束标志
    private boolean gameOverFlag = false;

    // DAO 实例 —— 用于管理得分榜
    private final RecordDao recordDao;

    public Game() {
        heroAircraft = HeroAircraft.getHeroAircraft();
        enemyAircrafts = new LinkedList<>();
        heroBullets = new LinkedList<>();
        enemyBullets = new LinkedList<>();
        dropProps = new LinkedList<>();
        recordDao = new RecordDaoImpl();

        this.timer = new Timer("game-action-timer", true);

        // 菜单键盘监听（↑↓切换难度，Enter确认开始）
        setFocusable(true);
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                if (gameState == GameState.MENU) {
                    int code = e.getKeyCode();
                    if (code == KeyEvent.VK_UP || code == KeyEvent.VK_KP_UP) {
                        selectedDifficulty = Math.max(0, selectedDifficulty - 1);
                        repaint();
                    } else if (code == KeyEvent.VK_DOWN || code == KeyEvent.VK_KP_DOWN) {
                        selectedDifficulty = Math.min(2, selectedDifficulty + 1);
                        repaint();
                    } else if (code == KeyEvent.VK_ENTER) {
                        startGame();
                    }
                }
            }
        });
    }

    /**
     * 难度选择完毕，开始游戏
     */
    private void startGame() {
        gameState = GameState.PLAYING;

        // 创建对应难度实例并重置
        difficulty = AbstractDifficulty.createDifficulty(selectedDifficulty);
        difficulty.reset();

        // 重置缩放因子到初始值
        enemySpeedFactor = 1.0;
        enemyHpFactor = 1.0;
        enemySpawnCycle = 20;
        shootCycle = 10;
        enemyShootCycle = 17;

        System.out.println("选择难度: " + difficulty.getDifficultyName()
                + " (Boss生成: " + (difficulty.canSpawnBoss() ? "是" : "否") + ")");

        // 播放普通 BGM
        AudioManager.playBgm(AudioManager.BGM);

        // 启动英雄机鼠标监听
        new HeroController(this, heroAircraft);

        action();
    }

    /**
     * 游戏启动入口，执行游戏逻辑
     */
    public void action() {

        // 定时任务：绘制、对象产生、碰撞判定、及结束判定
        TimerTask task = new TimerTask() {
            @Override
            public void run() {
                if (gameState != GameState.PLAYING) {
                    return;
                }

                // 模板方法：随时间更新难度参数
                difficulty.updateDifficulty(Game.this);

                enemySpawnCounter++;
                if (enemySpawnCounter >= enemySpawnCycle) {
                    enemySpawnCounter = 0;
                    // 产生随机敌机（带难度缩放因子）
                    if (enemyAircrafts.size() < enemyMaxNumber) {
                        AbstractAircraft newEnemy = EnemyFactory.createRandomEnemy();
                        applyDifficultyScaling(newEnemy);
                        enemyAircrafts.add(newEnemy);
                    }
                }

                // Boss生成：得分每超过500分，且难度允许，且当前无Boss
                if (difficulty.canSpawnBoss()
                        && score >= nextBossScoreThreshold
                        && !hasBossAlive()) {
                    int bossHp = difficulty.getBossHp();
                    System.out.println("召唤Boss! HP=" + bossHp + " (难度: " + difficulty.getDifficultyName() + ")");
                    enemyAircrafts.add(EnemyFactory.createBoss(bossHp));
                    difficulty.onBossSpawned();
                    nextBossScoreThreshold += AbstractDifficulty.BOSS_SCORE_THRESHOLD;
                    // 切换到Boss战BGM
                    AudioManager.playBgm(AudioManager.BGM_BOSS);
                }

                // 飞机发射子弹
                shootAction();
                // 子弹移动
                bulletsMoveAction();
                // 飞机移动
                aircraftsMoveAction();
                //道具移动
                propsMoveAction();
                // 撞击检测
                crashCheckAction();
                // 后处理
                postProcessAction();
                // 重绘界面
                repaint();
                // 游戏结束检查
                checkResultAction();
            }
        };
        // 以固定延迟时间进行执行：本次任务执行完成后，延迟 timeInterval 再执行下一次
        timer.schedule(task,0,timeInterval);

    }

    /**
     * 检查场上是否已有 Boss（同时只能存在一个）
     */
    private boolean hasBossAlive() {
        for (AbstractAircraft enemy : enemyAircrafts) {
            if (enemy instanceof BossEnemy && !enemy.notValid()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 对新建敌机应用难度缩放因子
     */
    private void applyDifficultyScaling(AbstractAircraft enemy) {
        if (enemyHpFactor != 1.0) {
            enemy.scaleHp(enemyHpFactor);
        }
        if (enemySpeedFactor != 1.0) {
            enemy.scaleSpeed(enemySpeedFactor);
        }
    }

    //***********************
    //      Action 各部分
    //***********************

    private void shootAction() {
        shootCounter++;
        enemyShootCounter++;
        // 英雄机火力模式倒计时
        heroAircraft.decreaseFireModeCounter();
        if (shootCounter >= shootCycle) {
            shootCounter = 0;
            //英雄机射击
            heroBullets.addAll(heroAircraft.shoot());
        }
        // 敌机射击
        if (enemyShootCounter >= enemyShootCycle) {
            enemyShootCounter = 0;
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (!enemyAircraft.notValid()) {
                    enemyBullets.addAll(enemyAircraft.shoot());
                }
            }
        }
    }

    private void bulletsMoveAction() {
        for (BaseBullet bullet : heroBullets) {
            bullet.forward();
        }
        // 敌机子弹冰冻倒计时
        if (enemyBulletFreezeCounter > 0) {
            enemyBulletFreezeCounter--;
        }
        // 冰冻期间敌机子弹停止移动
        if (enemyBulletFreezeCounter <= 0) {
            for (BaseBullet bullet : enemyBullets) {
                bullet.forward();
            }
        }
    }

    private void aircraftsMoveAction() {
        // per-enemy 冰冻/减速由 AbstractAircraft.forward() 自行处理
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            enemyAircraft.forward();
        }
    }
    private void propsMoveAction() {
        for (AbstractProp dropProp : dropProps) {
            dropProp.forward();
        }
    }

    /**
     * 碰撞检测：
     * 1. 敌机攻击英雄
     * 2. 英雄攻击/撞击敌机
     * 3. 英雄获得补给
     */
    private void crashCheckAction() {
        // 敌机子弹攻击英雄机（仅判定点击中才掉血）
        int heroCenterX = heroAircraft.getLocationX();
        int heroCenterY = heroAircraft.getLocationY();
        for (BaseBullet bullet : enemyBullets) {
            if (bullet.notValid()) {
                continue;
            }
            // 判定点为10*10的圆形区域，半径5
            int dx = bullet.getLocationX() - heroCenterX;
            int dy = bullet.getLocationY() - heroCenterY;
            if (dx * dx + dy * dy <= 25) {
                heroAircraft.decreaseHp(bullet.getPower());
                bullet.vanish();
            }
        }

        // 英雄子弹攻击敌机
        for (BaseBullet bullet : heroBullets) {
            if (bullet.notValid()) {
                continue;
            }
            for (AbstractAircraft enemyAircraft : enemyAircrafts) {
                if (enemyAircraft.notValid()) {
                    // 已被其他子弹击毁的敌机，不再检测
                    // 避免多个子弹重复击毁同一敌机的判定
                    continue;
                }
                if (enemyAircraft.crash(bullet)) {
                    // 播放子弹命中音效
                    AudioManager.playOnce(AudioManager.BULLET_HIT);
                    // 敌机撞击到英雄机子弹
                    // 敌机损失一定生命值
                    enemyAircraft.decreaseHp(bullet.getPower());
                    bullet.vanish();
                    if (enemyAircraft.notValid()) {
                        score += enemyAircraft.getDestroyScore();
                        // Boss被击毁时随机生成三个道具，并切换回普通 BGM
                        if (enemyAircraft instanceof BossEnemy) {
                            AudioManager.playBgm(AudioManager.BGM);
                            AbstractProp p1 = PropFactory.createRandomProp();
                            p1.setObserver(this);
                            dropProps.add(p1);
                            AbstractProp p2 = PropFactory.createRandomProp();
                            p2.setObserver(this);
                            dropProps.add(p2);
                            AbstractProp p3 = PropFactory.createRandomProp();
                            p3.setObserver(this);
                            dropProps.add(p3);
                        } else if (score % 50 == 0) {
                            AbstractProp p = PropFactory.createRandomProp();
                            p.setObserver(this);
                            dropProps.add(p);
                        }
                    }
                }
                // 英雄机 与 敌机 相撞，均损毁
                if (enemyAircraft.crash(heroAircraft) || heroAircraft.crash(enemyAircraft)) {
                    enemyAircraft.vanish();
                    heroAircraft.decreaseHp(Integer.MAX_VALUE);
                }
            }
        }
        for(AbstractProp dropProp : dropProps) {
            if (heroAircraft.crash(dropProp)||dropProp.crash(heroAircraft)) {
                // 播放道具获取音效
                AudioManager.playOnce(AudioManager.GET_SUPPLY);
                // Bomb道具：
                //   - 清除所有敌机子弹
                //   - EliteEnemyPro 掉 100 血（不掉道具、不加分）
                //   - BOSS 不受影响
                //   - 其余敌机全部消失（不掉道具、不加分）
                // Bomb 和 Frozen 的效果由观察者模式处理（见 onBombCollected / onFrozenCollected）
                // effect() 内部通过 observer 回调 Game 执行具体游戏逻辑
                if (dropProp instanceof FireProp) {
                    heroAircraft.setFireMode(HeroAircraft.FIRE_MODE_SCATTER);
                }
                if (dropProp instanceof SuperFireProp) {
                    heroAircraft.setFireMode(HeroAircraft.FIRE_MODE_CIRCULAR);
                }
                if (dropProp instanceof HealthProp) {
                    heroAircraft.increaseHp(100);
                }
                dropProp.effect();
                dropProp.vanish();
            }
        }
    }

    /**
     * 后处理：
     * 1. 删除无效的子弹
     * 2. 删除无效的敌机
     * 3. 删除无效的道具
     */
    private void postProcessAction() {
        enemyBullets.removeIf(AbstractFlyingObject::notValid);
        heroBullets.removeIf(AbstractFlyingObject::notValid);
        enemyAircrafts.removeIf(AbstractFlyingObject::notValid);
        dropProps.removeIf(AbstractFlyingObject::notValid);
    }

    /**
     * 检查游戏是否结束，若结束：关闭线程池
     */
    private void checkResultAction(){
        // 游戏结束检查英雄机是否存活
        if (heroAircraft.getHp() <= 0) {
            timer.cancel(); // 取消定时器并终止所有调度任务
            gameOverFlag = true;
            // 播放游戏结束音效并停止 BGM
            AudioManager.stopCurrentBgm();
            AudioManager.playOnce(AudioManager.GAME_OVER);
            System.out.println("Game Over!");

            // 在 EDT 线程中弹出对话框录入玩家 ID 并显示得分榜
            SwingUtilities.invokeLater(() -> handleGameOver());
        }
    };

    /**
     * 游戏结束处理：录入玩家 ID → 根据 ID 查重保留最高分 → 存入 DAO → 显示得分榜
     */
    private void handleGameOver() {
        // 1. 弹出输入框，要求玩家输入 ID
        String input = JOptionPane.showInputDialog(
                this,
                "游戏结束！请输入你的玩家 ID：\n最终得分: " + score,
                "得分记录",
                JOptionPane.PLAIN_MESSAGE
        );

        if (input != null && !input.trim().isEmpty()) {
            try {
                int playerId = Integer.parseInt(input.trim());
                String playerName = "Player " + playerId;

                // 2. 创建 GameRecord 并通过 DAO 存入（自动处理 ID 重复 → 保留最高分）
                GameRecord record = new GameRecord(playerId, playerName, score, java.time.LocalDateTime.now());
                recordDao.addRecord(record);

                // 3. 打印得分榜到控制台
                recordDao.printScoreBoard();

                // 4. 弹出消息框显示前十名得分榜
                showScoreBoardDialog();
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(
                        this,
                        "无效的 ID 输入，请输入数字。",
                        "输入错误",
                        JOptionPane.WARNING_MESSAGE
                );
            }
        } else {
            JOptionPane.showMessageDialog(
                    this,
                    "未输入 ID，本次得分不会被记录。",
                    "提示",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    // ==================== 观察者模式回调（PropEffectObserver） ====================

    /**
     * Bomb 道具被收集时的回调 —— 观察者模式
     * <p>
     * 执行炸弹清场效果：
     * 1. 播放炸弹爆炸音效
     * 2. 清除所有敌机子弹
     * 3. EliteEnemyPro 掉 100 血（可能被击毁，但不加分不掉道具）
     * 4. 其余敌机直接消失（Boss 不受影响，不加分不掉道具）
     */
    @Override
    public void onBombCollected() {
        AudioManager.playOnce(AudioManager.BOMB_EXPLOSION);
        for (BaseBullet bullet : enemyBullets) {
            bullet.vanish();
        }
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft.notValid()) continue;
            if (enemyAircraft instanceof BossEnemy) {
                continue;
            }
            if (enemyAircraft instanceof EliteEnemyPro) {
                enemyAircraft.decreaseHp(100);
            } else {
                enemyAircraft.vanish();
            }
        }
    }

    /**
     * Frozen 道具被收集时的回调 —— 观察者模式
     * <p>
     * 执行冰冻/减速效果：
     * - 敌机子弹：静止 5s（125 个周期）
     * - MobEnemy：永久静止
     * - EliteEnemy：静止 4s（100 个周期）
     * - EliteEnemyPlus：静止 3s（75 个周期）
     * - EliteEnemyPro：减速 50% 5s（125 个周期）
     * - BossEnemy：不受影响
     */
    @Override
    public void onFrozenCollected() {
        enemyBulletFreezeCounter = 125; // 5s
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (enemyAircraft.notValid()) continue;
            if (enemyAircraft instanceof BossEnemy) {
                continue;
            }
            if (enemyAircraft instanceof MobEnemy) {
                enemyAircraft.setPermanentlyFrozen(true);
            } else if (enemyAircraft instanceof EliteEnemyPro) {
                enemyAircraft.setSlow(125, 0.5); // 减速50%, 5s
            } else if (enemyAircraft instanceof EliteEnemyPlus) {
                enemyAircraft.setFrozenDuration(75); // 3s
            } else {
                enemyAircraft.setFrozenDuration(100); // 4s
            }
        }
    }

    /**
     * 弹出对话框显示得分榜前十名
     */
    private void showScoreBoardDialog() {
        List<GameRecord> top10 = recordDao.getTopN(10);
        StringBuilder sb = new StringBuilder();
        sb.append("═══════════ SCORE BOARD (Top 10) ═══════════\n\n");
        if (top10.isEmpty()) {
            sb.append("              无记录\n");
        } else {
            sb.append(String.format("%-6s %-8s %-10s %s\n", "Rank", "ID", "Score", "Time"));
            sb.append("────────────────────────────────────────────\n");
            int rank = 1;
            for (GameRecord record : top10) {
                sb.append(String.format("%-6d %-8d %-10d %s\n",
                        rank++,
                        record.getPlayerId(),
                        record.getScore(),
                        record.getRecordTime().toString().replace("T", " ")));
            }
        }
        sb.append("\n══════════════════════════════════════════");

        JOptionPane.showMessageDialog(
                this,
                sb.toString(),
                "得分排行榜",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    //***********************
    //      Paint 各部分
    //***********************
    /**
     * 重写 paint方法
     * 通过重复调用paint方法，实现游戏动画
     */
    @Override
    public void paint(Graphics g) {
        super.paint(g);

        if (gameState == GameState.MENU) {
            paintMenu(g);
        } else {
            paintGame(g);
        }
    }

    /**
     * 绘制难度选择菜单
     */
    private void paintMenu(Graphics g) {
        Graphics2D g2d = (Graphics2D) g;
        int w = getWidth();
        int h = getHeight();

        // 绘制当前难度对应的背景图片（铺满整个面板）
        BufferedImage bg = MENU_BACKGROUNDS[selectedDifficulty];
        if (bg != null) {
            g2d.drawImage(bg, 0, 0, w, h, null);
        }

        // 半透明深色遮罩，让文字更清晰
        g2d.setColor(new Color(0, 0, 0, 120));
        g2d.fillRect(0, 0, w, h);

        // 大标题
        g2d.setFont(new Font("SansSerif", Font.BOLD, 48));
        g2d.setColor(Color.WHITE);
        String title = "AIRCRAFT HITSZ";
        FontMetrics fm = g2d.getFontMetrics();
        int titleX = (w - fm.stringWidth(title)) / 2;
        g2d.drawString(title, titleX, 180);

        // 副标题
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 16));
        g2d.setColor(new Color(200, 200, 200));
        String subtitle = "SELECT DIFFICULTY";
        fm = g2d.getFontMetrics();
        int subX = (w - fm.stringWidth(subtitle)) / 2;
        g2d.drawString(subtitle, subX, 215);

        // 难度选项
        int startY = 300;
        int itemHeight = 60;
        int itemWidth = 320;
        int itemX = (w - itemWidth) / 2;

        for (int i = 0; i < DIFFICULTY_NAMES.length; i++) {
            int y = startY + i * (itemHeight + 15);
            boolean selected = (i == selectedDifficulty);

            // 选项背景
            if (selected) {
                g2d.setColor(new Color(255, 255, 255, 180));
            } else {
                g2d.setColor(new Color(255, 255, 255, 40));
            }
            g2d.fillRoundRect(itemX, y, itemWidth, itemHeight, 10, 10);

            // 选项边框
            if (selected) {
                g2d.setColor(Color.WHITE);
                g2d.setStroke(new BasicStroke(2.5f));
            } else {
                g2d.setColor(new Color(255, 255, 255, 60));
                g2d.setStroke(new BasicStroke(1f));
            }
            g2d.drawRoundRect(itemX, y, itemWidth, itemHeight, 10, 10);

            // 选项文字
            g2d.setFont(new Font("SansSerif", Font.BOLD, 26));
            if (selected) {
                g2d.setColor(new Color(30, 30, 30));
            } else {
                g2d.setColor(new Color(255, 255, 255, 180));
            }
            String label = "◀  " + DIFFICULTY_NAMES[i] + "  ▶";
            fm = g2d.getFontMetrics();
            int labelX = (w - fm.stringWidth(label)) / 2;
            int labelY = y + itemHeight / 2 + fm.getAscent() / 2 - 3;
            g2d.drawString(label, labelX, labelY);
        }

        // 底部提示
        g2d.setFont(new Font("SansSerif", Font.PLAIN, 14));
        g2d.setColor(new Color(180, 180, 180));
        String hint = "↑ ↓  切换难度    |    ENTER  开始游戏";
        fm = g2d.getFontMetrics();
        int hintX = (w - fm.stringWidth(hint)) / 2;
        g2d.drawString(hint, hintX, h - 40);
    }

    /**
     * 绘制游戏画面（原有逻辑）
     */
    private void paintGame(Graphics g) {
        // 根据难度选择背景图片
        BufferedImage gameBg = MENU_BACKGROUNDS[selectedDifficulty];
        // 绘制背景,图片滚动
        g.drawImage(gameBg, 0, this.backGroundTop - Main.WINDOW_HEIGHT, null);
        g.drawImage(gameBg, 0, this.backGroundTop, null);
        this.backGroundTop += 1;
        if (this.backGroundTop == Main.WINDOW_HEIGHT) {
            this.backGroundTop = 0;
        }

        // 先绘制子弹，后绘制飞机
        // 这样子弹显示在飞机的下层
        paintImageWithPositionRevised(g, enemyBullets);
        paintImageWithPositionRevised(g, heroBullets);
        paintImageWithPositionRevised(g, enemyAircrafts);

        // 冰冻特效：处于冰冻/减速状态的敌机替换为冰冻图片
        for (AbstractAircraft enemyAircraft : enemyAircrafts) {
            if (!enemyAircraft.notValid()
                    && !(enemyAircraft instanceof BossEnemy)
                    && enemyAircraft.isFrozenOrSlowed()) {
                BufferedImage frozenImage = null;
                if (enemyAircraft instanceof MobEnemy) {
                    frozenImage = ImageManager.MOB_ENEMY_FROZEN_IMAGE;
                } else if (enemyAircraft instanceof EliteEnemyPlus) {
                    frozenImage = ImageManager.ELITE_PLUS_ENEMY_FROZEN_IMAGE;
                } else if (enemyAircraft instanceof EliteEnemyPro) {
                    frozenImage = ImageManager.ELITE_PRO_ENEMY_FROZEN_IMAGE;
                } else if (enemyAircraft instanceof EliteEnemy) {
                    frozenImage = ImageManager.ELITE_ENEMY_FROZEN_IMAGE;
                }
                if (frozenImage != null) {
                    g.drawImage(frozenImage,
                            enemyAircraft.getLocationX() - frozenImage.getWidth() / 2,
                            enemyAircraft.getLocationY() - frozenImage.getHeight() / 2,
                            null);
                }
            }
        }

        paintImageWithPositionRevised(g,dropProps);

        // 根据火力模式选择英雄机图片
        BufferedImage heroImage;
        int heroFireMode = heroAircraft.getFireMode();
        if (heroFireMode == HeroAircraft.FIRE_MODE_SCATTER) {
            heroImage = ImageManager.HERO_FIRE_IMAGE;
        } else if (heroFireMode == HeroAircraft.FIRE_MODE_CIRCULAR) {
            heroImage = ImageManager.HERO_SUPER_FIRE_IMAGE;
        } else {
            heroImage = ImageManager.HERO_IMAGE;
        }
        g.drawImage(heroImage, heroAircraft.getLocationX() - heroImage.getWidth() / 2,
                heroAircraft.getLocationY() - heroImage.getHeight() / 2, null);

        // 绘制英雄机判定点（10*10黄色圆点）
        g.setColor(Color.YELLOW);
        g.fillOval(heroAircraft.getLocationX() - 5, heroAircraft.getLocationY() - 5, 10, 10);

        //绘制得分和生命值
        paintScoreAndLife(g);
    }

    private void paintImageWithPositionRevised(Graphics g, List<? extends AbstractFlyingObject> objects) {
        if (objects.isEmpty()) {
            return;
        }

        for (AbstractFlyingObject object : objects) {
            BufferedImage image = object.getImage();
            assert image != null : objects.getClass().getName() + " has no image! ";
            g.drawImage(image, object.getLocationX() - image.getWidth() / 2,
                    object.getLocationY() - image.getHeight() / 2, null);
        }
    }

    private void paintScoreAndLife(Graphics g) {
        int x = 10;
        int y = 25;
        g.setColor(Color.RED);
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("SCORE: " + this.score, x, y);
        y = y + 20;
        g.drawString("LIFE: " + this.heroAircraft.getHp(), x, y);
    }

}