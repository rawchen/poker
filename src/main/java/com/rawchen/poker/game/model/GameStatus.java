package com.rawchen.poker.game.model;

/**
 * 游戏状态
 *
 * @author rawchen
 */
public enum GameStatus {

    WAITING,    // 等待玩家
    PLAYING,    // 正在进行
    SHOWDOWN,   // 比牌阶段
    FINISHED    // 游戏结束
}