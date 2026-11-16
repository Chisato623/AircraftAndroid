package edu.hitsz.application;

import java.time.LocalDateTime;

/**
 * 游戏记录 VO（Value Object）
 * 存储一次游戏结束后的得分记录
 * @author hitsz
 */
public class GameRecord {
    private int playerId;
    private String playerName;
    private int score;
    private LocalDateTime recordTime;

    public GameRecord(int playerId, String playerName, int score, LocalDateTime recordTime) {
        this.playerId = playerId;
        this.playerName = playerName;
        this.score = score;
        this.recordTime = recordTime;
    }

    public int getPlayerId() {
        return playerId;
    }

    public void setPlayerId(int playerId) {
        this.playerId = playerId;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public LocalDateTime getRecordTime() {
        return recordTime;
    }

    public void setRecordTime(LocalDateTime recordTime) {
        this.recordTime = recordTime;
    }

    @Override
    public String toString() {
        return "PlayerID: " + playerId +
                " | Name: " + playerName +
                " | Score: " + score +
                " | Time: " + recordTime;
    }
}