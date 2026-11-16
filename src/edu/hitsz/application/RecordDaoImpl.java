package edu.hitsz.application;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * DAO 实现类 —— 基于文件持久化存储游戏记录
 * 核心逻辑：同一 playerId 只保留最高分，数据存储在 scoreboard.dat 文件中
 * @author hitsz
 */
public class RecordDaoImpl implements RecordDao {

    private final List<GameRecord> records;
    private static final String SCOREBOARD_FILE = "scoreboard.dat";

    public RecordDaoImpl() {
        this.records = new ArrayList<>();
        loadFromFile();
    }

    // ==================== 文件读写 ====================

    /**
     * 从文件加载所有记录到内存
     */
    private void loadFromFile() {
        File file = new File(SCOREBOARD_FILE);
        if (!file.exists()) {
            System.out.println("[DAO] 得分榜文件不存在，将创建新文件: " + SCOREBOARD_FILE);
            return;
        }
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int count = 0;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;
                GameRecord record = parseLine(line);
                if (record != null) {
                    records.add(record);
                    count++;
                }
            }
            System.out.println("[DAO] 从文件加载了 " + count + " 条得分记录");
        } catch (IOException e) {
            System.err.println("[DAO] 读取得分榜文件失败: " + e.getMessage());
        }
    }

    /**
     * 将当前所有记录写入文件（覆盖写）
     */
    private void saveToFile() {
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(SCOREBOARD_FILE), StandardCharsets.UTF_8))) {
            for (GameRecord record : records) {
                writer.write(formatLine(record));
                writer.newLine();
            }
            writer.flush();
        } catch (IOException e) {
            System.err.println("[DAO] 写入得分榜文件失败: " + e.getMessage());
        }
    }

    /**
     * 解析一行数据为 GameRecord
     * 格式: playerId,playerName,score,recordTime
     */
    private GameRecord parseLine(String line) {
        String[] parts = line.split(",", 4);
        if (parts.length < 4) return null;
        try {
            int playerId = Integer.parseInt(parts[0].trim());
            String playerName = parts[1].trim();
            int score = Integer.parseInt(parts[2].trim());
            LocalDateTime time = LocalDateTime.parse(parts[3].trim());
            return new GameRecord(playerId, playerName, score, time);
        } catch (Exception e) {
            System.err.println("[DAO] 解析记录行失败: " + line + " | " + e.getMessage());
            return null;
        }
    }

    /**
     * 将 GameRecord 格式化为一行字符串
     */
    private String formatLine(GameRecord record) {
        return record.getPlayerId() + "," +
                record.getPlayerName() + "," +
                record.getScore() + "," +
                record.getRecordTime().toString();
    }

    // ==================== CRUD 操作 ====================

    /**
     * 新增记录：如果 playerId 已存在，只保留两者中更高的分数
     * 每次新增后自动保存到文件
     */
    @Override
    public void addRecord(GameRecord record) {
        GameRecord existing = findByPlayerId(record.getPlayerId());
        if (existing != null) {
            // ID 重复 → 保留最高分
            if (record.getScore() > existing.getScore()) {
                existing.setScore(record.getScore());
                existing.setPlayerName(record.getPlayerName());
                existing.setRecordTime(record.getRecordTime());
                saveToFile();
                System.out.println("[DAO] Player ID " + record.getPlayerId()
                        + " already exists. Updated to higher score: " + record.getScore());
            } else {
                System.out.println("[DAO] Player ID " + record.getPlayerId()
                        + " already exists. Current score " + record.getScore()
                        + " is not higher than existing " + existing.getScore() + ". Skipped.");
            }
        } else {
            records.add(record);
            saveToFile();
            System.out.println("[DAO] New record added: " + record);
        }
    }

    /**
     * 获取所有记录，按分数降序排列
     */
    @Override
    public List<GameRecord> getAllRecords() {
        records.sort(Comparator.comparingInt(GameRecord::getScore).reversed());
        return new ArrayList<>(records); // 返回副本，保护内部数据
    }

    /**
     * 获取得分榜前 N 名
     */
    @Override
    public List<GameRecord> getTopN(int n) {
        List<GameRecord> sorted = getAllRecords();
        if (n >= sorted.size()) {
            return sorted;
        }
        return sorted.subList(0, n);
    }

    @Override
    public GameRecord findByPlayerId(int playerId) {
        for (GameRecord record : records) {
            if (record.getPlayerId() == playerId) {
                return record;
            }
        }
        return null;
    }

    @Override
    public void deleteRecord(int playerId) {
        records.removeIf(record -> record.getPlayerId() == playerId);
        saveToFile();
    }

    /**
     * 打印得分榜到控制台
     */
    @Override
    public void printScoreBoard() {
        List<GameRecord> top10 = getTopN(10);
        System.out.println("**********************************************");
        System.out.println("                SCORE BOARD (Top 10)           ");
        System.out.println("**********************************************");
        if (top10.isEmpty()) {
            System.out.println("          No records yet.");
        } else {
            System.out.printf("%-6s %-12s %-10s %s%n", "Rank", "PlayerID", "Score", "Time");
            System.out.println("------------------------------------------------");
            int rank = 1;
            for (GameRecord record : top10) {
                System.out.printf("%-6d %-12d %-10d %s%n",
                        rank++,
                        record.getPlayerId(),
                        record.getScore(),
                        record.getRecordTime());
            }
        }
        System.out.println("**********************************************");
    }
}