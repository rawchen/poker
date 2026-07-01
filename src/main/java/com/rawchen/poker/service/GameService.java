package com.rawchen.poker.service;

import com.rawchen.poker.game.model.GameRoom;
import com.rawchen.poker.game.model.GameStatus;
import com.rawchen.poker.game.model.Player;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 游戏服务类
 *
 * @author rawchen
 */
@Slf4j
@Service
public class GameService {

    private final ObjectMapper objectMapper;

    // WebSocket会话管理
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    // 玩家映射: sessionId -> Player
    private final Map<String, Player> playerMap = new ConcurrentHashMap<>();

    // 房间管理: roomId -> GameRoom
    private final Map<String, GameRoom> rooms = new ConcurrentHashMap<>();

    // 房间空闲时间追踪
    private final Map<String, Long> roomEmptySince = new ConcurrentHashMap<>();

    // 房间ID生成器
    private static int roomCounter = 1;

    // 定时任务执行器
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public GameService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        // 每30秒检查一次空闲房间
        scheduler.scheduleAtFixedRate(this::cleanupEmptyRooms, 30, 30, TimeUnit.SECONDS);
    }

    /**
     * 清理超过5分钟的空房间
     */
    private void cleanupEmptyRooms() {
        long now = System.currentTimeMillis();
        long timeout = 5 * 60 * 1000; // 5分钟

        roomEmptySince.forEach((roomId, emptySince) -> {
            if (now - emptySince > timeout) {
                GameRoom room = rooms.get(roomId);
                if (room != null && room.getPlayers().isEmpty()) {
                    rooms.remove(roomId);
                    roomEmptySince.remove(roomId);
                    log.info("清理空闲房间: {}", roomId);
                    broadcastRoomListUpdate();
                }
            }
        });
    }

    /**
     * 添加WebSocket会话
     */
    public void addSession(WebSocketSession session) {
        sessions.put(session.getId(), session);
        log.info("WebSocket连接: {}, 当前连接数: {}", session.getId(), sessions.size());
    }

    /**
     * 移除WebSocket会话
     */
    public void removeSession(WebSocketSession session) {
        String sessionId = session.getId();
        sessions.remove(sessionId);

        Player player = playerMap.remove(sessionId);
        if (player != null) {
            log.info("玩家断开连接: {}", player.getNickname());
            // 从所有房间移除玩家
            rooms.values().forEach(room -> {
                if (room.getPlayers().containsKey(player.getId())) {
                    removePlayerFromRoom(room, player);
                }
            });
        }
        log.info("WebSocket断开: {}, 当前连接数: {}", sessionId, sessions.size());
    }

    /**
     * 从房间移除玩家
     */
    private void removePlayerFromRoom(GameRoom room, Player player) {
        room.getPlayers().remove(player.getId());
        if (player.getSeatPosition() >= 0 && player.getSeatPosition() < room.getSeats().length) {
            room.getSeats()[player.getSeatPosition()] = null;
        }

        // 广播座位更新
        broadcastSeatsUpdate(room);

        // 记录房间开始空闲的时间
        if (room.getPlayers().isEmpty()) {
            roomEmptySince.put(room.getId(), System.currentTimeMillis());
            log.info("房间 {} 开始空闲", room.getId());
        }
    }

    /**
     * 获取会话
     */
    public WebSocketSession getSession(String sessionId) {
        return sessions.get(sessionId);
    }

    /**
     * 根据会话ID获取玩家
     */
    public Player getPlayerBySession(String sessionId) {
        return playerMap.get(sessionId);
    }

    /**
     * 添加玩家
     */
    public void addPlayer(WebSocketSession session, Player player) {
        playerMap.put(session.getId(), player);
        log.info("添加玩家: {} (sessionId: {})", player.getNickname(), session.getId());
    }

    /**
     * 创建房间
     */
    public GameRoom createRoom(String name, Player creator, int maxPlayers, int minBuyIn, int bigBlind, int smallBlind) {
        GameRoom room = new GameRoom();
        room.setId("room_" + roomCounter++);
        room.setName(name != null ? name : "Table " + roomCounter);
        room.setMaxPlayers(maxPlayers);
        room.setMinBuyIn(minBuyIn);
        room.setBigBlind(bigBlind);
        room.setSmallBlind(smallBlind);
        room.setStatus(GameStatus.WAITING);
        room.setDealerPosition(0);

        rooms.put(room.getId(), room);
        log.info("创建房间: {} - {}, 创建者: {}", room.getId(), room.getName(),
                 creator != null ? creator.getNickname() : "null");

        return room;
    }

    /**
     * 获取房间
     */
    public GameRoom getRoom(String roomId) {
        return rooms.get(roomId);
    }

    /**
     * 获取所有房间
     */
    public List<GameRoom> getAllRooms() {
        return new ArrayList<>(rooms.values());
    }

    /**
     * 加入房间
     */
    public GameRoom joinRoom(String roomId, Player player) {
        GameRoom room = rooms.get(roomId);
        if (room == null) {
            log.warn("房间不存在: {}", roomId);
            return null;
        }
        if (room.isFull()) {
            log.warn("房间已满: {}", roomId);
            return null;
        }

        room.getPlayers().put(player.getId(), player);
        // 如果房间之前是空闲的，现在移除空闲标记
        roomEmptySince.remove(roomId);

        log.info("玩家 {} 加入房间 {}", player.getNickname(), roomId);

        return room;
    }

    /**
     * 离开房间
     */
    public void leaveRoom(String roomId, Player player) {
        GameRoom room = rooms.get(roomId);
        if (room == null || player == null) return;

        removePlayerFromRoom(room, player);
        log.info("玩家 {} 离开房间 {}", player.getNickname(), roomId);
    }

    /**
     * 广播消息到房间
     */
    public void broadcastToRoom(String roomId, Object message) {
        GameRoom room = rooms.get(roomId);
        if (room == null) return;

        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.error("序列化消息失败", e);
            return;
        }

        TextMessage textMessage = new TextMessage(json);

        for (Player player : room.getPlayers().values()) {
            WebSocketSession session = sessions.get(player.getSessionId());
            if (session != null && session.isOpen()) {
                try {
                    session.sendMessage(textMessage);
                } catch (IOException e) {
                    log.error("发送消息失败: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * 广播消息到所有连接
     */
    public void broadcastToAll(Object message) {
        String json;
        try {
            json = objectMapper.writeValueAsString(message);
        } catch (Exception e) {
            log.error("序列化消息失败", e);
            return;
        }

        TextMessage textMessage = new TextMessage(json);

        for (WebSocketSession session : sessions.values()) {
            if (session.isOpen()) {
                try {
                    session.sendMessage(textMessage);
                } catch (IOException e) {
                    log.error("发送消息失败: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * 广播座位更新
     */
    public void broadcastSeatsUpdate(GameRoom room) {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "SEATS_UPDATE");
        Map<String, Object> payload = new HashMap<>();
        payload.put("seats", room.getSeats());
        msg.put("payload", payload);
        broadcastToRoom(room.getId(), msg);
    }

    /**
     * 广播房间列表更新
     */
    public void broadcastRoomListUpdate() {
        Map<String, Object> msg = new HashMap<>();
        msg.put("type", "ROOM_LIST_UPDATE");
        Map<String, Object> payload = new HashMap<>();
        payload.put("rooms", getAllRooms());
        msg.put("payload", payload);
        broadcastToAll(msg);
    }
}