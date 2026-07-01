package com.rawchen.poker.game.model;

/**
 * 游戏阶段
 *
 * @author rawchen
 */
public enum GamePhase {

    PRE_FLOP,   // 发手牌前
    FLOP,       // 发三张公共牌
    TURN,       // 发第四张公共牌
    RIVER,      // 发第五张公共牌
    SHOWDOWN    // 比牌
}