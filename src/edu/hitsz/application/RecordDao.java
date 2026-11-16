package edu.hitsz.application;

import java.util.List;

/**
 * DAO 接口 —— 定义对 GameRecord 的数据访问契约
 * @author hitsz
 */
public interface RecordDao {

    /**
     * 新增一条游戏记录
     * 如果该 playerId 已存在，则只保留最高分
     */
    void addRecord(GameRecord record);

    /**
     * 获取所有记录（按分数降序排列）
     */
    List<GameRecord> getAllRecords();

    /**
     * 获取得分榜前 N 名
     * @param n 前 N 名
     */
    List<GameRecord> getTopN(int n);

    /**
     * 按玩家 ID 查找记录
     * @return 该玩家的记录，不存在则返回 null
     */
    GameRecord findByPlayerId(int playerId);

    /**
     * 删除指定记录
     */
    void deleteRecord(int playerId);

    /**
     * 打印得分榜（控制台输出）
     */
    void printScoreBoard();
}