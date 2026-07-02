package com.rawchen.poker.game.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rawchen.poker.game.engine.PokerEngine;
import com.rawchen.poker.game.model.*;
import com.rawchen.poker.service.GameService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * WebSocket消息处理器
 *
 * @author rawchen
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PokerWebSocketHandler implements WebSocketHandler {

    private final ObjectMapper objectMapper;
    private final GameService gameService;
    private final PokerEngine pokerEngine;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket连接建立: {}", session.getId());
        gameService.addSession(session);
    }

    @Override
    public void handleMessage(WebSocketSession session, WebSocketMessage<?> message) throws Exception {
        String payload = message.getPayload().toString();
        log.debug("收到消息: {}", payload);

        Map<String, Object> data = objectMapper.readValue(payload, Map.class);
        String type = (String) data.get("type");

        Map<String, Object> response = new HashMap<>();

        try {
            switch (type) {
                case "SET_PLAYER":
                    handleSetPlayer(session, data, response);
                    break;
                case "JOIN_ROOM":
                    handleJoinRoom(session, data, response);
                    break;
                case "CREATE_ROOM":
                    handleCreateRoom(session, data, response);
                    break;
                case "GET_ROOMS":
                    handleGetRooms(session, response);
                    break;
                case "LEAVE_ROOM":
                    handleLeaveRoom(session, data, response);
                    break;
                case "SIT_DOWN":
                    handleSitDown(session, data, response);
                    break;
                case "STAND_UP":
                    handleStandUp(session, data, response);
                    break;
                case "PLAYER_ACTION":
                    handlePlayerAction(session, data, response);
                    break;
                case "PLAYER_READY":
                    handlePlayerReady(session, data, response);
                    break;
                case "READY_NEW_GAME":
                    handleReadyNewGame(session, data, response);
                    break;
                default:
                    response.put("type", "ERROR");
                    Map<String, Object> errorPayload = new HashMap<>();
                    errorPayload.put("message", "未知的消息类型: " + type);
                    response.put("payload", errorPayload);
            }
        } catch (Exception e) {
            log.error("处理消息异常: {}", e.getMessage(), e);
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", e.getMessage());
            response.put("payload", errorPayload);
        }

        sendMessage(session, response);
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket传输错误: {}", exception.getMessage());
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket连接关闭: {}, 状态: {}", session.getId(), status);
        gameService.removeSession(session);
    }

    @Override
    public boolean supportsPartialMessages() {
        return false;
    }

    /**
     * 设置/更新玩家信息
     */
    private void handleSetPlayer(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        Map<?, ?> payload = (Map<?, ?>) data.get("payload");

        Player player = gameService.getPlayerBySession(session.getId());
        if (player == null) {
            player = new Player();
            player.setId(payload.get("id") != null ? (String) payload.get("id") : "player_" + System.currentTimeMillis());
            player.setSessionId(session.getId());
            player.setSeatPosition(-1);
        }

        if (payload.get("nickname") != null) {
            player.setNickname((String) payload.get("nickname"));
        }
        if (payload.get("chips") != null) {
            player.setChips(getIntValue(payload, "chips", 10000));
        }

        gameService.addPlayer(session, player);

        response.put("type", "SET_PLAYER_SUCCESS");
        Map<String, Object> successPayload = new HashMap<>();
        successPayload.put("player", player);
        response.put("payload", successPayload);

        log.info("设置玩家信息: {} ({})", player.getNickname(), player.getId());
    }

    /**
     * 处理加入房间
     */
    private void handleJoinRoom(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        String roomId = (String) ((Map<?, ?>) data.get("payload")).get("roomId");
        Player player = gameService.getPlayerBySession(session.getId());
        if (player == null) {
            // 创建临时玩家
            player = new Player();
            player.setId("player_" + System.currentTimeMillis());
            player.setNickname("Player_" + session.getId().substring(0, 4));
            player.setChips(10000);
            player.setSessionId(session.getId());
            player.setSeatPosition(-1);
            gameService.addPlayer(session, player);
        }

        GameRoom room = gameService.joinRoom(roomId, player);
        if (room == null) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "房间不存在或已满");
            response.put("payload", errorPayload);
            return;
        }

        // 自动分配座位（如果玩家还没有座位且有空位）
        if (player.getSeatPosition() < 0) {
            int emptySeat = room.getEmptySeat();
            if (emptySeat >= 0) {
                player.setSeatPosition(emptySeat);
                player.setStatus(Player.PlayerStatus.WAITING);
                room.getSeats()[emptySeat] = player;
                log.info("玩家 {} 自动分配座位 {}", player.getNickname(), emptySeat);
            }
        }

        response.put("type", "JOIN_ROOM_SUCCESS");
        Map<String, Object> successPayload = new HashMap<>();
        successPayload.put("room", room);
        successPayload.put("player", player);
        response.put("payload", successPayload);

        // 广播座位更新
        broadcastSeatsUpdate(room);
    }

    /**
     * 处理创建房间
     */
    private void handleCreateRoom(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        Map<?, ?> payload = (Map<?, ?>) data.get("payload");
        Player player = gameService.getPlayerBySession(session.getId());

        // 如果玩家还不存在，自动创建（使用前端传来的昵称）
        if (player == null) {
            player = new Player();
            player.setId("player_" + System.currentTimeMillis());
            String nickname = (String) payload.get("playerNickname");
            player.setNickname(nickname != null ? nickname : "Player_" + session.getId().substring(0, 4));
            Object chipsObj = payload.get("playerChips");
            player.setChips(chipsObj != null ? getIntValue(payload, "playerChips", 10000) : 10000);
            player.setSessionId(session.getId());
            player.setSeatPosition(-1);
            gameService.addPlayer(session, player);
        }

        int maxPlayers = getIntValue(payload, "maxPlayers", 9);
        int minBuyIn = getIntValue(payload, "minBuyIn", 1000);
        int bigBlind = getIntValue(payload, "bigBlind", 20);
        int smallBlind = getIntValue(payload, "smallBlind", 10);

        GameRoom room = gameService.createRoom(
                (String) payload.get("name"),
                player,
                maxPlayers,
                minBuyIn,
                bigBlind,
                smallBlind
        );

        // 创建者自动加入房间并分配座位
        room.getPlayers().put(player.getId(), player);
        if (player.getSeatPosition() < 0) {
            int emptySeat = room.getEmptySeat();
            if (emptySeat >= 0) {
                player.setSeatPosition(emptySeat);
                player.setStatus(Player.PlayerStatus.WAITING);
                room.getSeats()[emptySeat] = player;
                log.info("创建者 {} 自动分配座位 {}", player.getNickname(), emptySeat);
            }
        }

        response.put("type", "CREATE_ROOM_SUCCESS");
        Map<String, Object> successPayload = new HashMap<>();
        successPayload.put("room", room);
        successPayload.put("player", player);
        response.put("payload", successPayload);

        log.info("创建房间: {} by {}", room.getName(), player.getNickname());

        // 广播座位更新
        broadcastSeatsUpdate(room);

        // 广播房间列表更新
        broadcastRoomListUpdate();
    }

    /**
     * 获取房间列表
     */
    private void handleGetRooms(WebSocketSession session, Map<String, Object> response) {
        List<GameRoom> rooms = gameService.getAllRooms();
        response.put("type", "ROOM_LIST");
        Map<String, Object> listPayload = new HashMap<>();
        listPayload.put("rooms", rooms);
        response.put("payload", listPayload);
    }

    /**
     * 离开房间
     */
    private void handleLeaveRoom(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        String roomId = (String) ((Map<?, ?>) data.get("payload")).get("roomId");
        Player player = gameService.getPlayerBySession(session.getId());

        gameService.leaveRoom(roomId, player);

        response.put("type", "LEAVE_ROOM_SUCCESS");
        broadcastRoomListUpdate();
    }

    /**
     * 玩家就座（支持换座位）
     */
    private void handleSitDown(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        Map<?, ?> payload = (Map<?, ?>) data.get("payload");
        String roomId = (String) payload.get("roomId");
        int position = getIntValue(payload, "position", 0);

        Player player = gameService.getPlayerBySession(session.getId());
        if (player == null) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "请先设置玩家信息");
            response.put("payload", errorPayload);
            return;
        }

        GameRoom room = gameService.getRoom(roomId);
        if (room == null) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "房间不存在");
            response.put("payload", errorPayload);
            return;
        }

        if (position < 0 || position >= room.getSeats().length) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "无效的座位位置");
            response.put("payload", errorPayload);
            return;
        }

        // 如果座位被其他玩家占用
        if (room.getSeats()[position] != null && !room.getSeats()[position].getId().equals(player.getId())) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "座位已被占用");
            response.put("payload", errorPayload);
            return;
        }

        // 如果玩家之前有座位，先清除旧座位
        int oldPosition = player.getSeatPosition();
        if (oldPosition >= 0 && oldPosition < room.getSeats().length) {
            room.getSeats()[oldPosition] = null;
        }

        // 分配新座位
        player.setSeatPosition(position);
        player.setStatus(Player.PlayerStatus.WAITING);
        room.getSeats()[position] = player;
        room.getPlayers().put(player.getId(), player);

        response.put("type", "SIT_DOWN_SUCCESS");
        Map<String, Object> successPayload = new HashMap<>();
        successPayload.put("position", position);
        successPayload.put("playerId", player.getId());
        response.put("payload", successPayload);

        log.info("玩家 {} 就座于房间 {} 座位 {}（原座位 {}）", player.getNickname(), roomId, position, oldPosition);

        broadcastSeatsUpdate(room);
    }

    /**
     * 玩家站起
     */
    private void handleStandUp(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        String roomId = (String) ((Map<?, ?>) data.get("payload")).get("roomId");
        Player player = gameService.getPlayerBySession(session.getId());
        GameRoom room = gameService.getRoom(roomId);

        if (player.getSeatPosition() >= 0) {
            room.getSeats()[player.getSeatPosition()] = null;
            player.setSeatPosition(-1);
        }

        response.put("type", "STAND_UP_SUCCESS");
        broadcastSeatsUpdate(room);
    }

    /**
     * 玩家准备
     */
    private void handlePlayerReady(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        String roomId = (String) ((Map<?, ?>) data.get("payload")).get("roomId");
        Player player = gameService.getPlayerBySession(session.getId());
        GameRoom room = gameService.getRoom(roomId);

        if (player == null || room == null) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "玩家或房间不存在");
            response.put("payload", errorPayload);
            return;
        }

        // 检查玩家是否在座位上
        if (player.getSeatPosition() < 0) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "请先就座");
            response.put("payload", errorPayload);
            return;
        }

        // 如果游戏正在进行，标记准备状态等待下一局
        if (room.getStatus() == GameStatus.PLAYING) {
            player.setReady(true);
            response.put("type", "READY_SUCCESS");
            Map<String, Object> successPayload = new HashMap<>();
            successPayload.put("playerId", player.getId());
            successPayload.put("ready", true);
            successPayload.put("waitingForNextRound", true);
            response.put("payload", successPayload);
            log.info("玩家 {} 准备等待下一局", player.getNickname());
        } else {
            // 游戏未开始，直接准备
            player.setReady(true);
            response.put("type", "READY_SUCCESS");
            Map<String, Object> successPayload = new HashMap<>();
            successPayload.put("playerId", player.getId());
            successPayload.put("ready", true);
            response.put("payload", successPayload);
            log.info("玩家 {} 准备", player.getNickname());

            // 广播座位更新（更新准备状态）
            broadcastSeatsUpdate(room);

            // 检查是否可以开始游戏
            if (room.canStartGame() && room.getStatus() == GameStatus.WAITING) {
                startNewGame(room);
            }
        }
    }

    /**
     * 处理玩家操作
     */
    private void handlePlayerAction(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        Map<?, ?> payload = (Map<?, ?>) data.get("payload");
        String roomId = (String) payload.get("roomId");
        PlayerAction action = PlayerAction.valueOf((String) payload.get("action"));
        int amount = payload.get("amount") != null ? getIntValue(payload, "amount", 0) : 0;

        Player player = gameService.getPlayerBySession(session.getId());
        GameRoom room = gameService.getRoom(roomId);

        // 验证是否轮到该玩家
        if (room.getCurrentPlayerPosition() != player.getSeatPosition()) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "不是你的回合");
            response.put("payload", errorPayload);
            return;
        }

        // 执行操作
        executePlayerAction(room, player, action, amount);

        // 广播操作和状态更新
        broadcastPlayerAction(room, player, action, amount);
        broadcastSeatsUpdate(room);
        broadcastPotUpdate(room);

        // 检查回合是否结束
        if (pokerEngine.isRoundComplete(room)) {
            moveToNextPhase(room);
        } else {
            // 移动到下一个玩家
            int nextPos = pokerEngine.getNextPlayerPosition(room, player.getSeatPosition());
            room.setCurrentPlayerPosition(nextPos);
            broadcastCurrentPlayer(room, nextPos);
        }
    }

    /**
     * 执行玩家操作
     */
    private void executePlayerAction(GameRoom room, Player player, PlayerAction action, int amount) {
        switch (action) {
            case FOLD:
                player.setStatus(Player.PlayerStatus.FOLD);
                break;
            case CHECK:
                // 不做任何操作
                break;
            case CALL:
                int callAmount = room.getCurrentBet() - player.getCurrentBet();
                player.bet(callAmount);
                room.setPot(room.getPot() + callAmount);
                break;
            case RAISE:
            case BET:
                int raiseAmount = amount - player.getCurrentBet();
                player.bet(raiseAmount);
                room.setPot(room.getPot() + raiseAmount);
                room.setCurrentBet(amount);
                room.setLastRaisePosition(player.getSeatPosition());
                break;
            case ALL_IN:
                player.bet(player.getChips());
                room.setPot(room.getPot() + player.getCurrentBet());
                if (player.getCurrentBet() > room.getCurrentBet()) {
                    room.setCurrentBet(player.getCurrentBet());
                    room.setLastRaisePosition(player.getSeatPosition());
                }
                break;
        }
    }

    /**
     * 进入下一阶段
     */
    private void moveToNextPhase(GameRoom room) {
        // 重置玩家当前下注
        for (Player p : room.getSeats()) {
            if (p != null) p.resetCurrentBet();
        }
        room.setCurrentBet(0);
        // 重置加注位置，新阶段没有人加注
        room.setLastRaisePosition(-1);

        switch (room.getPhase()) {
            case PRE_FLOP:
                room.setPhase(GamePhase.FLOP);
                pokerEngine.dealCommunityCards(room, 3);
                break;
            case FLOP:
                room.setPhase(GamePhase.TURN);
                pokerEngine.dealCommunityCards(room, 1);
                break;
            case TURN:
                room.setPhase(GamePhase.RIVER);
                pokerEngine.dealCommunityCards(room, 1);
                break;
            case RIVER:
                room.setPhase(GamePhase.SHOWDOWN);
                showDown(room);
                return;
        }

        broadcastPhaseChange(room);
        broadcastCommunityCards(room);

        // Flop/Turn/River 阶段，庄家是最后行动者
        // 找到庄家位置（如果庄家已弃牌或不在游戏中，找庄家前面最后一个可行动玩家）
        int lastActionPos = room.getDealerPosition();
        Player lastPlayer = room.getSeats()[lastActionPos];
        if (lastPlayer == null || lastPlayer.isFolded() || !lastPlayer.isInGame()) {
            // 逆时针找最后一个可行动玩家（从庄家位置向前找）
            for (int i = 1; i <= room.getSeats().length; i++) {
                int pos = (room.getDealerPosition() - i + room.getSeats().length) % room.getSeats().length;
                Player p = room.getSeats()[pos];
                if (p != null && !p.isFolded() && p.isInGame()) {
                    lastActionPos = pos;
                    break;
                }
            }
        }
        room.setLastActionPosition(lastActionPos);

        // 设置第一个行动玩家 (Dealer后第一个未弃牌的玩家)
        int firstPlayer = pokerEngine.getNextPlayerPosition(room, room.getDealerPosition());
        room.setCurrentPlayerPosition(firstPlayer);
        broadcastCurrentPlayer(room, firstPlayer);
    }

    /**
     * 比牌结算
     */
    private void showDown(GameRoom room) {
        log.info("开始比牌结算，房间: {}", room.getId());

        try {
            List<GameRoom.Winner> winners = pokerEngine.determineWinners(room);
            log.info("获胜者数量: {}, winners: {}", winners.size(), winners);

            room.setWinners(winners);
            room.setStatus(GameStatus.SHOWDOWN);

            // 发送筹码给赢家
            for (GameRoom.Winner winner : winners) {
                Player player = room.getPlayers().get(winner.getPlayerId());
                if (player != null) {
                    player.setChips(player.getChips() + winner.getAmount());
                    log.info("玩家 {} 获得 {} 筹码", winner.getNickname(), winner.getAmount());
                }
            }

            // 广播游戏结束结果
            log.info("广播游戏结束结果");
            broadcastGameEnd(room);

            // 重置参与玩家的准备状态，等待下一局准备
            for (Player p : room.getSeats()) {
                if (p != null && p.getStatus() != Player.PlayerStatus.SIT_OUT) {
                    p.setReady(false);
                    p.setStatus(Player.PlayerStatus.WAITING);
                }
            }

            // 房间状态设为等待，允许玩家准备下一局
            room.setStatus(GameStatus.WAITING);

            // 广播座位更新和游戏状态
            broadcastSeatsUpdate(room);
            broadcastGameState(room);
            log.info("比牌结算完成");
        } catch (Exception e) {
            log.error("比牌结算异常: {}", e.getMessage(), e);
        }
    }

    /**
     * 开始新游戏
     */
    private void startNewGame(GameRoom room) {
        // 重置游戏状态
        room.setDeck(pokerEngine.createDeck());
        pokerEngine.shuffleDeck(room.getDeck());
        room.setCommunityCards(new ArrayList<>());
        room.setPot(0);
        room.setCurrentBet(0);
        room.setPhase(GamePhase.PRE_FLOP);
        room.setStatus(GameStatus.PLAYING);
        room.setWinners(new ArrayList<>());

        // 重置玩家状态，只有准备的玩家才参与游戏
        for (Player p : room.getSeats()) {
            if (p != null) {
                if (p.isReady()) {
                    p.resetForNewRound();
                    p.setStatus(Player.PlayerStatus.PLAYING);
                } else {
                    // 未准备的玩家不参与这局游戏
                    p.setStatus(Player.PlayerStatus.SIT_OUT);
                }
            }
        }

        // 移动Dealer
        room.setDealerPosition((room.getDealerPosition() + 1) % 9);

        // 发手牌
        pokerEngine.dealHoleCards(room);

        // 收盲注
        collectBlinds(room);

        broadcastGameStart(room);
        broadcastSeatsUpdate(room);
        broadcastDealHand(room);
        broadcastPotUpdate(room);
        broadcastCurrentPlayer(room, room.getCurrentPlayerPosition());
    }

    /**
     * 收盲注
     */
    private void collectBlinds(GameRoom room) {
        int sbPos = pokerEngine.getNextPlayerPosition(room, room.getDealerPosition());
        int bbPos = pokerEngine.getNextPlayerPosition(room, sbPos);

        Player sbPlayer = room.getSeats()[sbPos];
        Player bbPlayer = room.getSeats()[bbPos];

        sbPlayer.bet(room.getSmallBlind());
        bbPlayer.bet(room.getBigBlind());

        room.setPot(room.getSmallBlind() + room.getBigBlind());
        room.setCurrentBet(room.getBigBlind());
        // PreFlop阶段，大盲是最后行动者
        room.setLastActionPosition(bbPos);
        // 没有人加注，lastRaisePosition设为-1
        room.setLastRaisePosition(-1);
        room.setCurrentPlayerPosition(pokerEngine.getNextPlayerPosition(room, bbPos));
    }

    /**
     * 准备新游戏（游戏结束后点击"再来一局"）
     */
    private void handleReadyNewGame(WebSocketSession session, Map<String, Object> data, Map<String, Object> response) {
        String roomId = (String) ((Map<?, ?>) data.get("payload")).get("roomId");
        Player player = gameService.getPlayerBySession(session.getId());
        GameRoom room = gameService.getRoom(roomId);

        if (player == null || room == null) {
            response.put("type", "ERROR");
            Map<String, Object> errorPayload = new HashMap<>();
            errorPayload.put("message", "玩家或房间不存在");
            response.put("payload", errorPayload);
            return;
        }

        // 设置玩家准备状态
        player.setReady(true);

        response.put("type", "READY_SUCCESS");
        Map<String, Object> successPayload = new HashMap<>();
        successPayload.put("playerId", player.getId());
        successPayload.put("ready", true);
        response.put("payload", successPayload);

        broadcastSeatsUpdate(room);

        // 检查是否可以开始新游戏
        if (room.canStartGame() && room.getStatus() == GameStatus.WAITING) {
            startNewGame(room);
        }
    }

    // ========== 工具方法 ==========

    /**
     * 从Map中获取int值
     */
    private int getIntValue(Map<?, ?> map, String key, int defaultValue) {
        Object value = map.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Integer) {
            return (Integer) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(value.toString());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /**
     * 创建包含一个元素的Map
     */
    private Map<String, Object> createMap(String key1, Object value1) {
        Map<String, Object> map = new HashMap<>();
        map.put(key1, value1);
        return map;
    }

    /**
     * 创建包含两个元素的Map
     */
    private Map<String, Object> createMap(String key1, Object value1, String key2, Object value2) {
        Map<String, Object> map = new HashMap<>();
        map.put(key1, value1);
        map.put(key2, value2);
        return map;
    }

    /**
     * 创建包含三个元素的Map
     */
    private Map<String, Object> createMap(String key1, Object value1, String key2, Object value2, String key3, Object value3) {
        Map<String, Object> map = new HashMap<>();
        map.put(key1, value1);
        map.put(key2, value2);
        map.put(key3, value3);
        return map;
    }

    // ========== 广播方法 ==========

    private void sendMessage(WebSocketSession session, Object message) {
        try {
            String json = objectMapper.writeValueAsString(message);
            session.sendMessage(new TextMessage(json));
        } catch (IOException e) {
            log.error("发送消息失败: {}", e.getMessage());
        }
    }

    private void broadcastToRoom(String roomId, Object message) {
        gameService.broadcastToRoom(roomId, message);
    }

    private void broadcastSeatsUpdate(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "SEATS_UPDATE");
        msg.put("payload", createMap("seats", room.getSeats()));
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastRoomListUpdate() {
        List<GameRoom> rooms = gameService.getAllRooms();
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "ROOM_LIST_UPDATE");
        msg.put("payload", createMap("rooms", rooms));
        gameService.broadcastToAll(msg);
    }

    private void broadcastCurrentPlayer(GameRoom room, int position) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "CURRENT_PLAYER");
        msg.put("payload", createMap("position", position, "playerId", room.getSeats()[position].getId()));
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastPlayerAction(GameRoom room, Player player, PlayerAction action, int amount) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "PLAYER_ACTION");
        msg.put("payload", createMap("playerId", player.getId(), "action", action.name(), "amount", amount));
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastPhaseChange(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "PHASE_CHANGE");
        msg.put("payload", createMap("phase", room.getPhase()));
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastCommunityCards(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "COMMUNITY_CARDS");
        msg.put("payload", createMap("cards", room.getCommunityCards(), "phase", room.getPhase()));
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastGameStart(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "GAME_START");
        msg.put("payload", createMap("dealerPosition", room.getDealerPosition(), "pot", room.getPot()));
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastPotUpdate(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "POT_UPDATE");
        Map<String, Object> potPayload = new HashMap<>();
        potPayload.put("main", room.getPot());
        potPayload.put("side", room.getSidePots());
        potPayload.put("currentBet", room.getCurrentBet());
        potPayload.put("minRaise", room.getBigBlind()); // 最小加注至少是大盲注
        msg.put("payload", potPayload);
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastDealHand(GameRoom room) {
        // 只给每个玩家发送他们自己的手牌
        for (Player player : room.getSeats()) {
            if (player == null || player.getSessionId() == null) continue;

            WebSocketSession session = gameService.getSession(player.getSessionId());
            if (session != null && session.isOpen()) {
                Map<String, Object> msg = new HashMap<>();
                msg.put("type", "DEAL_HAND");
                msg.put("payload", createMap("playerId", player.getId(), "cards", player.getHandCards()));
                sendMessage(session, msg);
            }
        }
    }

    private void broadcastGameEnd(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "GAME_END");
        msg.put("payload", createMap("winners", room.getWinners(), "pot", room.getPot()));
        broadcastToRoom(room.getId(), msg);
    }

    private void broadcastGameState(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "GAME_STATE");
        Map<String, Object> statePayload = new HashMap<>();
        statePayload.put("status", room.getStatus().name());
        statePayload.put("phase", room.getPhase() != null ? room.getPhase().name() : null);
        statePayload.put("currentBet", room.getCurrentBet());
        statePayload.put("pot", room.getPot());
        msg.put("payload", statePayload);
        broadcastToRoom(room.getId(), msg);
    }
}