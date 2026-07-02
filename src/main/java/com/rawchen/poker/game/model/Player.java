package com.rawchen.poker.game.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 玩家信息
 *
 * @author rawchen
 */
@Data
public class Player {

    /**
     * 玩家ID
     */
    private String id;

    /**
     * 昵称
     */
    private String nickname;

    /**
     * 头像
     */
    private String avatar;

    /**
     * 筹码数量
     */
    private int chips;

    /**
     * 座位位置 (0-8)
     */
    private int seatPosition;

    /**
     * 手牌
     */
    private List<Card> handCards = new ArrayList<>();

    /**
     * 当前回合下注
     */
    private int currentBet;

    /**
     * 总下注
     */
    private int totalBet;

    /**
     * 玩家状态
     */
    private PlayerStatus status = PlayerStatus.WAITING;

    /**
     * WebSocket会话ID
     */
    private String sessionId;

    /**
     * 是否已准备
     */
    private boolean ready = false;

    /**
     * 玩家状态枚举
     */
    public enum PlayerStatus {
        WAITING,     // 等待游戏开始
        PLAYING,     // 正在游戏中
        FOLD,        // 已弃牌
        ALL_IN,      // 已全押
        SIT_OUT      // 暂时离开
    }

    /**
     * 重置玩家回合数据
     */
    public void resetForNewRound() {
        this.handCards.clear();
        this.currentBet = 0;
        this.totalBet = 0;
        this.status = PlayerStatus.WAITING;
        this.ready = false;
    }

    /**
     * 重置当前回合下注
     */
    public void resetCurrentBet() {
        this.currentBet = 0;
    }

    /**
     * 下注
     */
    public void bet(int amount) {
        if (amount >= chips) {
            // All-in
            currentBet += chips;
            totalBet += chips;
            chips = 0;
            status = PlayerStatus.ALL_IN;
        } else {
            currentBet += amount;
            totalBet += amount;
            chips -= amount;
        }
    }

    /**
     * 是否已弃牌
     */
    public boolean isFolded() {
        return status == PlayerStatus.FOLD;
    }

    /**
     * 是否全押
     */
    public boolean isAllIn() {
        return status == PlayerStatus.ALL_IN;
    }

    /**
     * 是否在游戏中
     */
    public boolean isInGame() {
        return status == PlayerStatus.PLAYING || status == PlayerStatus.ALL_IN;
    }
}