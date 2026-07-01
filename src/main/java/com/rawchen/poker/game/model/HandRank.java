package com.rawchen.poker.game.model;

import lombok.Data;

/**
 * 手牌排名（牌型）
 *
 * @author rawchen
 */
@Data
public class HandRank {

    /**
     * 牌型等级
     */
    private HandType handType;

    /**
     * 主要牌值
     */
    private int primaryValue;

    /**
     * 次要牌值
     */
    private int secondaryValue;

    /**
     * 第三牌值
     */
    private int thirdValue;

    /**
     * 第四牌值
     */
    private int fourthValue;

    /**
     * 第五牌值
     */
    private int fifthValue;

    /**
     * 牌型枚举
     */
    public enum HandType {
        HIGH_CARD(1, "高牌"),
        ONE_PAIR(2, "一对"),
        TWO_PAIR(3, "两对"),
        THREE_OF_A_KIND(4, "三条"),
        STRAIGHT(5, "顺子"),
        FLUSH(6, "同花"),
        FULL_HOUSE(7, "葫芦"),
        FOUR_OF_A_KIND(8, "四条"),
        STRAIGHT_FLUSH(9, "同花顺"),
        ROYAL_FLUSH(10, "皇家同花顺");

        private final int rank;
        private final String name;

        HandType(int rank, String name) {
            this.rank = rank;
            this.name = name;
        }

        public int getRank() {
            return rank;
        }

        public String getName() {
            return name;
        }
    }

    /**
     * 获取描述
     */
    public String getDescription() {
        return handType.getName();
    }

    /**
     * 比较大小
     */
    public int compareTo(HandRank other) {
        if (this.handType.getRank() != other.handType.getRank()) {
            return this.handType.getRank() - other.handType.getRank();
        }

        // 相同牌型比较牌值
        if (this.primaryValue != other.primaryValue) {
            return this.primaryValue - other.primaryValue;
        }
        if (this.secondaryValue != other.secondaryValue) {
            return this.secondaryValue - other.secondaryValue;
        }
        if (this.thirdValue != other.thirdValue) {
            return this.thirdValue - other.thirdValue;
        }
        if (this.fourthValue != other.fourthValue) {
            return this.fourthValue - other.fourthValue;
        }
        return this.fifthValue - other.fifthValue;
    }
}