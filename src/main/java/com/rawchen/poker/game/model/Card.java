package com.rawchen.poker.game.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 扑克牌
 *
 * @author rawchen
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Card {

    /**
     * 牌面值: A, 2-10, J, Q, K
     */
    private String rank;

    /**
     * 花色: HEARTS, DIAMONDS, CLUBS, SPADES
     */
    private Suit suit;

    /**
     * 获取牌面数值（用于计算）
     */
    public int getRankValue() {
        switch (rank) {
            case "A": return 14;
            case "K": return 13;
            case "Q": return 12;
            case "J": return 11;
            default: return Integer.parseInt(rank);
        }
    }

    @Override
    public String toString() {
        return rank + suit.getSymbol();
    }
}