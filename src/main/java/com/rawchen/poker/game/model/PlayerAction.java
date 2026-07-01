package com.rawchen.poker.game.model;

/**
 * 玩家操作类型
 *
 * @author rawchen
 */
public enum PlayerAction {

    FOLD,       // 弃牌
    CHECK,      // 过牌
    CALL,       // 跟注
    RAISE,      // 加注
    ALL_IN,     // 全押
    BET         // 下注
}