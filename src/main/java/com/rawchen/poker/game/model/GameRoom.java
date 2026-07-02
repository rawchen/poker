package com.rawchen.poker.game.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 游戏房间
 *
 * @author rawchen
 */
@Data
public class GameRoom {

    /**
     * 房间ID
     */
    private String id;

    /**
     * 房间名称
     */
    private String name;

    /**
     * 最大玩家数
     */
    private int maxPlayers = 9;

    /**
     * 最小买入
     */
    private int minBuyIn = 1000;

    /**
     * 大盲注
     */
    private int bigBlind = 20;

    /**
     * 小盲注
     */
    private int smallBlind = 10;

    /**
     * 座位上的玩家 (最多9个座位)
     */
    private Player[] seats = new Player[9];

    /**
     * 房间内所有玩家（包括观战）
     */
    private Map<String, Player> players = new ConcurrentHashMap<>();

    /**
     * 游戏状态
     */
    private GameStatus status = GameStatus.WAITING;

    /**
     * 当前游戏阶段
     */
    private GamePhase phase;

    /**
     * 公共牌
     */
    private List<Card> communityCards = new ArrayList<>();

    /**
     * 底池
     */
    private int pot;

    /**
     * 边池
     */
    private List<SidePot> sidePots = new ArrayList<>();

    /**
     * 当前下注额
     */
    private int currentBet;

    /**
     * 最小加注额
     */
    private int minRaise;

    /**
     * Dealer位置
     */
    private int dealerPosition;

    /**
     * 当前操作玩家位置
     */
    private int currentPlayerPosition;

    /**
     * 最后一个加注的玩家位置
     */
    private int lastRaisePosition;

    /**
     * 本轮最后行动位置（PreFlop是大盲，其他阶段是庄家）
     */
    private int lastActionPosition;

    /**
     * 牌堆
     */
    private List<Card> deck = new ArrayList<>();

    /**
     * 获胜者列表
     */
    private List<Winner> winners = new ArrayList<>();

    /**
     * 玩家数量
     */
    public int getPlayerCount() {
        return (int) players.values().stream()
                .filter(p -> p.getSeatPosition() >= 0)
                .count();
    }

    /**
     * 是否满员
     */
    public boolean isFull() {
        return getPlayerCount() >= maxPlayers;
    }

    /**
     * 是否可以开始游戏
     */
    public boolean canStartGame() {
        return getReadyPlayerCount() >= 2;
    }

    /**
     * 获取已准备玩家数量
     */
    public int getReadyPlayerCount() {
        int count = 0;
        for (Player p : seats) {
            if (p != null && p.isReady()) {
                count++;
            }
        }
        return count;
    }

    /**
     * 获取就座玩家数量（用于显示）
     */
    public int getSeatedPlayerCount() {
        int count = 0;
        for (Player p : seats) {
            if (p != null) {
                count++;
            }
        }
        return count;
    }

    /**
     * 获取空座位位置
     */
    public int getEmptySeat() {
        for (int i = 0; i < seats.length; i++) {
            if (seats[i] == null) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 边池
     */
    @Data
    public static class SidePot {
        private int amount;
        private List<String> eligiblePlayerIds;
    }

    /**
     * 获胜者
     */
    @Data
    public static class Winner {
        private String playerId;
        private String nickname;
        private int amount;
        private HandRank handRank;
    }
}