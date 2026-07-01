# Texas Hold'em Poker WebSocket API 文档

## WebSocket 连接

### 连接地址
```
ws://{host}/ws/poker
```

## 消息格式

所有消息均为 JSON 格式，包含以下结构：
```json
{
  "type": "消息类型",
  "payload": { ... }
}
```

---

## 客户端发送消息

### 1. 创建房间
```json
{
  "type": "CREATE_ROOM",
  "payload": {
    "name": "房间名称",
    "maxPlayers": 9,
    "minBuyIn": 1000,
    "bigBlind": 20,
    "smallBlind": 10
  }
}
```

### 2. 获取房间列表
```json
{
  "type": "GET_ROOMS"
}
```

### 3. 加入房间
```json
{
  "type": "JOIN_ROOM",
  "payload": {
    "roomId": "房间ID"
  }
}
```

### 4. 离开房间
```json
{
  "type": "LEAVE_ROOM",
  "payload": {
    "roomId": "房间ID"
  }
}
```

### 5. 就座
```json
{
  "type": "SIT_DOWN",
  "payload": {
    "roomId": "房间ID",
    "position": 0
  }
}
```

### 6. 站起
```json
{
  "type": "STAND_UP",
  "payload": {
    "roomId": "房间ID"
  }
}
```

### 7. 玩家操作
```json
{
  "type": "PLAYER_ACTION",
  "payload": {
    "roomId": "房间ID",
    "action": "FOLD|CHECK|CALL|RAISE|ALL_IN",
    "amount": 100
  }
}
```

### 8. 准备新游戏
```json
{
  "type": "READY_NEW_GAME",
  "payload": {
    "roomId": "房间ID"
  }
}
```

---

## 服务端返回消息

### 1. 房间列表
```json
{
  "type": "ROOM_LIST",
  "payload": {
    "rooms": [...]
  }
}
```

### 2. 加入房间成功
```json
{
  "type": "JOIN_ROOM_SUCCESS",
  "payload": {
    "room": {...},
    "player": {...}
  }
}
```

### 3. 创建房间成功
```json
{
  "type": "CREATE_ROOM_SUCCESS",
  "payload": {
    "room": {...}
  }
}
```

### 4. 座位更新
```json
{
  "type": "SEATS_UPDATE",
  "payload": {
    "seats": [...]
  }
}
```

### 5. 发手牌
```json
{
  "type": "DEAL_HAND",
  "payload": {
    "playerId": "玩家ID",
    "cards": [
      {"rank": "A", "suit": "HEARTS"},
      {"rank": "K", "suit": "SPADES"}
    ]
  }
}
```

### 6. 发公共牌
```json
{
  "type": "COMMUNITY_CARDS",
  "payload": {
    "cards": [...],
    "phase": "FLOP|TURN|RIVER"
  }
}
```

### 7. 当前玩家
```json
{
  "type": "CURRENT_PLAYER",
  "payload": {
    "position": 0,
    "playerId": "玩家ID"
  }
}
```

### 8. 玩家操作
```json
{
  "type": "PLAYER_ACTION",
  "payload": {
    "playerId": "玩家ID",
    "action": "FOLD|CHECK|CALL|RAISE|ALL_IN",
    "amount": 100
  }
}
```

### 9. 游戏结束
```json
{
  "type": "GAME_END",
  "payload": {
    "winners": [
      {
        "playerId": "玩家ID",
        "nickname": "昵称",
        "amount": 1000,
        "handRank": {...}
      }
    ],
    "pot": 1000
  }
}
```

### 10. 错误消息
```json
{
  "type": "ERROR",
  "payload": {
    "message": "错误信息"
  }
}
```

---

## 游戏流程

1. **连接WebSocket**
2. **获取房间列表** 或 **创建房间**
3. **加入房间**
4. **就座 (SIT_DOWN)**
5. 等待其他玩家就座（至少2人）
6. **游戏自动开始**
7. 收到 **DEAL_HAND** 消息（获取手牌）
8. 收到 **CURRENT_PLAYER** 消息（轮到操作时）
9. 发送 **PLAYER_ACTION** 进行操作
10. 收到 **COMMUNITY_CARDS** 消息（公共牌）
11. 收到 **GAME_END** 消息（游戏结束）
12. 发送 **READY_NEW_GAME** 开始新游戏

---

## 牌型说明

| 牌型 | 等级 | 名称 |
|------|------|------|
| HIGH_CARD | 1 | 高牌 |
| ONE_PAIR | 2 | 一对 |
| TWO_PAIR | 3 | 两对 |
| THREE_OF_A_KIND | 4 | 三条 |
| STRAIGHT | 5 | 顺子 |
| FLUSH | 6 | 同花 |
| FULL_HOUSE | 7 | 葫芦 |
| FOUR_OF_A_KIND | 8 | 四条 |
| STRAIGHT_FLUSH | 9 | 同花顺 |
| ROYAL_FLUSH | 10 | 皇家同花顺 |