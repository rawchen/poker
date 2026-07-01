package com.rawchen.poker.game.model;

/**
 * 花色枚举
 *
 * @author rawchen
 */
public enum Suit {

    HEARTS("♥"),
    DIAMONDS("♦"),
    CLUBS("♣"),
    SPADES("♠");

    private final String symbol;

    Suit(String symbol) {
        this.symbol = symbol;
    }

    public String getSymbol() {
        return symbol;
    }

    public boolean isRed() {
        return this == HEARTS || this == DIAMONDS;
    }

    public boolean isBlack() {
        return this == CLUBS || this == SPADES;
    }
}