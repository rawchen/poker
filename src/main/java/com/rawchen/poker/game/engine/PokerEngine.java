package com.rawchen.poker.game.engine;

import com.rawchen.poker.game.model.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 德州扑克游戏引擎
 *
 * @author rawchen
 */
@Component
public class PokerEngine {

    private static final String[] RANKS = {"A", "2", "3", "4", "5", "6", "7", "8", "9", "10", "J", "Q", "K"};

    /**
     * 初始化牌堆
     */
    public List<Card> createDeck() {
        List<Card> deck = new ArrayList<>();
        for (Suit suit : Suit.values()) {
            for (String rank : RANKS) {
                deck.add(new Card(rank, suit));
            }
        }
        return deck;
    }

    /**
     * 洗牌
     */
    public void shuffleDeck(List<Card> deck) {
        Collections.shuffle(deck);
    }

    /**
     * 发手牌
     */
    public void dealHoleCards(GameRoom room) {
        List<Card> deck = room.getDeck();
        for (Player player : room.getSeats()) {
            if (player != null && player.isInGame()) {
                player.getHandCards().add(deck.remove(0));
                player.getHandCards().add(deck.remove(0));
            }
        }
    }

    /**
     * 发公共牌
     */
    public void dealCommunityCards(GameRoom room, int count) {
        List<Card> deck = room.getDeck();
        List<Card> communityCards = room.getCommunityCards();
        for (int i = 0; i < count; i++) {
            communityCards.add(deck.remove(0));
        }
    }

    /**
     * 计算最佳手牌
     */
    public HandRank evaluateHand(Player player, List<Card> communityCards) {
        List<Card> allCards = new ArrayList<>();
        allCards.addAll(player.getHandCards());
        allCards.addAll(communityCards);

        // 生成所有可能的5张牌组合
        List<List<Card>> combinations = generateCombinations(allCards, 5);

        HandRank bestHand = null;
        for (List<Card> combo : combinations) {
            HandRank hand = evaluateFiveCards(combo);
            if (bestHand == null || hand.compareTo(bestHand) > 0) {
                bestHand = hand;
            }
        }
        return bestHand;
    }

    /**
     * 生成组合
     */
    private List<List<Card>> generateCombinations(List<Card> cards, int k) {
        List<List<Card>> result = new ArrayList<>();
        generateCombinations(cards, k, 0, new ArrayList<>(), result);
        return result;
    }

    private void generateCombinations(List<Card> cards, int k, int start,
                                      List<Card> current, List<List<Card>> result) {
        if (current.size() == k) {
            result.add(new ArrayList<>(current));
            return;
        }
        for (int i = start; i < cards.size(); i++) {
            current.add(cards.get(i));
            generateCombinations(cards, k, i + 1, current, result);
            current.remove(current.size() - 1);
        }
    }

    /**
     * 评估5张牌
     */
    private HandRank evaluateFiveCards(List<Card> cards) {
        // 排序
        cards.sort((a, b) -> b.getRankValue() - a.getRankValue());

        boolean isFlush = isFlush(cards);
        boolean isStraight = isStraight(cards);
        Map<Integer, Integer> rankCounts = getRankCounts(cards);

        HandRank handRank = new HandRank();

        if (isFlush && isStraight) {
            if (cards.get(0).getRankValue() == 14) {
                handRank.setHandType(HandRank.HandType.ROYAL_FLUSH);
            } else {
                handRank.setHandType(HandRank.HandType.STRAIGHT_FLUSH);
            }
            handRank.setPrimaryValue(cards.get(0).getRankValue());
        } else if (hasFourOfAKind(rankCounts)) {
            handRank.setHandType(HandRank.HandType.FOUR_OF_A_KIND);
            setRankValues(handRank, rankCounts, 4, 1);
        } else if (hasFullHouse(rankCounts)) {
            handRank.setHandType(HandRank.HandType.FULL_HOUSE);
            setRankValues(handRank, rankCounts, 3, 2);
        } else if (isFlush) {
            handRank.setHandType(HandRank.HandType.FLUSH);
            setAllRankValues(handRank, cards);
        } else if (isStraight) {
            handRank.setHandType(HandRank.HandType.STRAIGHT);
            handRank.setPrimaryValue(cards.get(0).getRankValue());
        } else if (hasThreeOfAKind(rankCounts)) {
            handRank.setHandType(HandRank.HandType.THREE_OF_A_KIND);
            setRankValues(handRank, rankCounts, 3, 1);
        } else if (hasTwoPair(rankCounts)) {
            handRank.setHandType(HandRank.HandType.TWO_PAIR);
            setTwoPairValues(handRank, rankCounts);
        } else if (hasOnePair(rankCounts)) {
            handRank.setHandType(HandRank.HandType.ONE_PAIR);
            setRankValues(handRank, rankCounts, 2, 1);
        } else {
            handRank.setHandType(HandRank.HandType.HIGH_CARD);
            setAllRankValues(handRank, cards);
        }

        return handRank;
    }

    private boolean isFlush(List<Card> cards) {
        Suit suit = cards.get(0).getSuit();
        return cards.stream().allMatch(c -> c.getSuit() == suit);
    }

    private boolean isStraight(List<Card> cards) {
        List<Integer> values = cards.stream()
                .map(Card::getRankValue)
                .sorted()
                .collect(Collectors.toList());

        // 检查A-2-3-4-5顺子
        if (values.equals(Arrays.asList(2, 3, 4, 5, 14))) {
            return true;
        }

        for (int i = 0; i < values.size() - 1; i++) {
            if (values.get(i + 1) - values.get(i) != 1) {
                return false;
            }
        }
        return true;
    }

    private Map<Integer, Integer> getRankCounts(List<Card> cards) {
        Map<Integer, Integer> counts = new HashMap<>();
        for (Card card : cards) {
            counts.merge(card.getRankValue(), 1, Integer::sum);
        }
        return counts;
    }

    private boolean hasFourOfAKind(Map<Integer, Integer> rankCounts) {
        return rankCounts.containsValue(4);
    }

    private boolean hasFullHouse(Map<Integer, Integer> rankCounts) {
        return rankCounts.containsValue(3) && rankCounts.containsValue(2);
    }

    private boolean hasThreeOfAKind(Map<Integer, Integer> rankCounts) {
        return rankCounts.containsValue(3) && !hasFullHouse(rankCounts);
    }

    private boolean hasTwoPair(Map<Integer, Integer> rankCounts) {
        return rankCounts.values().stream().filter(c -> c == 2).count() == 2;
    }

    private boolean hasOnePair(Map<Integer, Integer> rankCounts) {
        return rankCounts.containsValue(2) && !hasTwoPair(rankCounts);
    }

    private void setRankValues(HandRank handRank, Map<Integer, Integer> rankCounts, int primaryCount, int secondaryCount) {
        for (Map.Entry<Integer, Integer> entry : rankCounts.entrySet()) {
            if (entry.getValue() == primaryCount) {
                handRank.setPrimaryValue(entry.getKey());
            } else if (entry.getValue() == secondaryCount) {
                handRank.setSecondaryValue(entry.getKey());
            }
        }
    }

    private void setTwoPairValues(HandRank handRank, Map<Integer, Integer> rankCounts) {
        List<Integer> pairs = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : rankCounts.entrySet()) {
            if (entry.getValue() == 2) {
                pairs.add(entry.getKey());
            } else {
                handRank.setThirdValue(entry.getKey());
            }
        }
        pairs.sort(Collections.reverseOrder());
        handRank.setPrimaryValue(pairs.get(0));
        handRank.setSecondaryValue(pairs.get(1));
    }

    private void setAllRankValues(HandRank handRank, List<Card> cards) {
        for (int i = 0; i < cards.size(); i++) {
            switch (i) {
                case 0: handRank.setPrimaryValue(cards.get(i).getRankValue()); break;
                case 1: handRank.setSecondaryValue(cards.get(i).getRankValue()); break;
                case 2: handRank.setThirdValue(cards.get(i).getRankValue()); break;
                case 3: handRank.setFourthValue(cards.get(i).getRankValue()); break;
                case 4: handRank.setFifthValue(cards.get(i).getRankValue()); break;
            }
        }
    }

    /**
     * 判断赢家
     */
    public List<GameRoom.Winner> determineWinners(GameRoom room) {
        List<GameRoom.Winner> winners = new ArrayList<>();
        List<Player> activePlayers = Arrays.stream(room.getSeats())
                .filter(Objects::nonNull)
                .filter(p -> !p.isFolded())
                .collect(Collectors.toList());

        if (activePlayers.isEmpty()) {
            return winners;
        }

        // 如果只有一个玩家没弃牌，直接获胜
        if (activePlayers.size() == 1) {
            Player winner = activePlayers.get(0);
            GameRoom.Winner w = new GameRoom.Winner();
            w.setPlayerId(winner.getId());
            w.setNickname(winner.getNickname());
            w.setAmount(room.getPot());
            winners.add(w);
            return winners;
        }

        // 比较所有玩家的手牌
        Map<Player, HandRank> playerHands = new HashMap<>();
        for (Player player : activePlayers) {
            playerHands.put(player, evaluateHand(player, room.getCommunityCards()));
        }

        // 找出最佳手牌
        HandRank bestHand = playerHands.values().stream()
                .max(HandRank::compareTo)
                .orElse(null);

        if (bestHand == null) {
            return winners;
        }

        // 找出所有拥有最佳手牌的玩家（可能有平局）
        List<Player> bestPlayers = playerHands.entrySet().stream()
                .filter(e -> e.getValue().compareTo(bestHand) == 0)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());

        // 分配底池
        int winAmount = room.getPot() / bestPlayers.size();
        for (Player player : bestPlayers) {
            GameRoom.Winner w = new GameRoom.Winner();
            w.setPlayerId(player.getId());
            w.setNickname(player.getNickname());
            w.setAmount(winAmount);
            w.setHandRank(playerHands.get(player));
            winners.add(w);
        }

        return winners;
    }

    /**
     * 计算下一个需要操作的玩家
     */
    public int getNextPlayerPosition(GameRoom room, int currentPosition) {
        Player[] seats = room.getSeats();
        int nextPosition = currentPosition;

        for (int i = 0; i < seats.length; i++) {
            nextPosition = (nextPosition + 1) % seats.length;
            Player player = seats[nextPosition];
            if (player != null && player.isInGame() && !player.isFolded()) {
                return nextPosition;
            }
        }
        return -1;
    }

    /**
     * 检查当前回合是否结束
     * 回合结束的条件：
     * 1. 只剩一个未弃牌的玩家
     * 2. 所有活跃玩家都已行动完毕（轮回到了最后行动位置）且下注相等
     * 3. 所有活跃玩家都已全押（只剩一个可行动玩家）
     */
    public boolean isRoundComplete(GameRoom room) {
        Player[] seats = room.getSeats();
        int activeCount = 0;
        int allInCount = 0;

        for (Player player : seats) {
            if (player == null || player.isFolded()) continue;
            if (player.isAllIn()) {
                allInCount++;
            }
            activeCount++;
        }

        // 只剩一个玩家
        if (activeCount <= 1) return true;

        // 所有活跃玩家都已全押
        if (activeCount == allInCount + 1) return true;

        // 检查是否所有玩家都已行动且下注相等
        // 使用 lastRaisePosition 来判断是否所有人都已行动完毕
        int lastRaisePos = room.getLastRaisePosition();
        int currentPlayerPos = room.getCurrentPlayerPosition();

        // 如果没有人加注，检查是否轮回到了最后行动位置
        if (lastRaisePos < 0) {
            // PreFlop阶段，lastActionPosition是大盲位置
            // 其他阶段，lastActionPosition是庄家位置
            int lastActionPos = room.getLastActionPosition();
            // 如果当前玩家就是最后行动位置，且所有人的下注相等，则回合结束
            if (currentPlayerPos == lastActionPos) {
                for (Player player : seats) {
                    if (player == null || player.isFolded() || player.isAllIn()) continue;
                    if (player.getCurrentBet() != room.getCurrentBet()) {
                        return false;
                    }
                }
                return true;
            }
            return false;
        }

        // 有人加注，检查是否所有人都已跟注或弃牌
        for (Player player : seats) {
            if (player == null || player.isFolded() || player.isAllIn()) continue;
            if (player.getCurrentBet() != room.getCurrentBet()) {
                return false;
            }
        }
        // 还需要检查是否已经轮回到了加注者
        return currentPlayerPos == lastRaisePos;
    }
}