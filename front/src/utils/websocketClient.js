import { store } from '@/store'
import { setWsConnected, setConnectionError, setPlayerInfo, setCurrentRoom as setPlayerCurrentRoom, dealHandCards, clearHandCards, setSeat, setReady } from '@/store/slices/playerSlice'
import { setRooms, addRoom, setCurrentRoom, setLoading, setError } from '@/store/slices/roomSlice'
import { gameStart, updateSeats, dealCommunityCards, updatePot, setCurrentPlayer, recordAction, gameEnd, resetGame, nextPhase } from '@/store/slices/gameSlice'

class WebSocketClient {
  constructor() {
    this.ws = null
    this.connected = false
    this.reconnectTimeout = null
    this.messageQueue = []
    this.connecting = false  // 新增：标记是否正在连接中
  }

  connect() {
    // 如果已连接或正在连接中，跳过
    if (this.ws?.readyState === WebSocket.OPEN || this.connecting) {
      console.log('WebSocket已连接或正在连接中，跳过')
      return
    }

    const wsUrl = 'ws://localhost:8080/ws/poker'
    console.log('正在连接WebSocket:', wsUrl)

    try {
      this.connecting = true
      this.ws = new WebSocket(wsUrl)

      this.ws.onopen = () => {
        this.connected = true
        this.connecting = false
        store.dispatch(setWsConnected(true))
        store.dispatch(setConnectionError(null))
        console.log('WebSocket已连接')

        // 发送队列中的消息
        while (this.messageQueue.length > 0) {
          const msg = this.messageQueue.shift()
          this.send(msg)
        }

        // 获取房间列表
        this.send({ type: 'GET_ROOMS' })
      }

      this.ws.onclose = (event) => {
        this.connected = false
        this.connecting = false
        store.dispatch(setWsConnected(false))
        console.log('WebSocket已断开:', event.code, event.reason)

        if (this.reconnectTimeout) {
          clearTimeout(this.reconnectTimeout)
        }
        this.reconnectTimeout = setTimeout(() => {
          console.log('尝试重新连接...')
          this.connect()
        }, 3000)
      }

      this.ws.onerror = (error) => {
        this.connecting = false
        store.dispatch(setConnectionError('连接错误'))
        console.error('WebSocket错误:', error)
      }

      this.ws.onmessage = (event) => {
        this.handleMessage(event)
      }
    } catch (e) {
      this.connecting = false
      console.error('创建WebSocket失败:', e)
      store.dispatch(setConnectionError('无法连接服务器'))
    }
  }

  handleMessage(event) {
    try {
      const data = JSON.parse(event.data)
      console.log('收到WebSocket消息:', data)

      switch (data.type) {
        case 'ROOM_LIST':
        case 'ROOM_LIST_UPDATE':
          store.dispatch(setRooms(data.payload?.rooms || []))
          store.dispatch(setLoading(false))
          break

        case 'SET_PLAYER_SUCCESS':
          if (data.payload?.player) {
            store.dispatch(setPlayerInfo(data.payload.player))
          }
          break

        case 'CREATE_ROOM_SUCCESS':
          const newRoom = data.payload?.room
          const creatorPlayer = data.payload?.player
          if (newRoom) {
            store.dispatch(addRoom(newRoom))
            store.dispatch(setCurrentRoom(newRoom))
            store.dispatch(setPlayerCurrentRoom(newRoom.id))
          }
          if (creatorPlayer) {
            store.dispatch(setPlayerInfo(creatorPlayer))
            if (creatorPlayer.seatPosition !== undefined && creatorPlayer.seatPosition >= 0) {
              store.dispatch(setSeat({ position: creatorPlayer.seatPosition }))
            }
          }
          store.dispatch(setLoading(false))
          break

        case 'JOIN_ROOM_SUCCESS':
          const room = data.payload?.room
          const playerData = data.payload?.player
          if (room) {
            store.dispatch(setCurrentRoom(room))
            store.dispatch(setPlayerCurrentRoom(room.id))
          }
          if (playerData) {
            store.dispatch(setPlayerInfo(playerData))
            // 更新座位信息
            if (playerData.seatPosition !== undefined && playerData.seatPosition >= 0) {
              store.dispatch(setSeat({ position: playerData.seatPosition }))
            }
          }
          store.dispatch(setLoading(false))
          break

        case 'LEAVE_ROOM_SUCCESS':
          store.dispatch(setCurrentRoom(null))
          store.dispatch(setPlayerCurrentRoom(null))
          break

        case 'GAME_START':
          store.dispatch(gameStart(data.payload))
          break

        case 'SEATS_UPDATE':
          store.dispatch(updateSeats(data.payload.seats))
          break

        case 'SIT_DOWN_SUCCESS':
          store.dispatch(setSeat({ position: data.payload.position }))
          break

        case 'READY_SUCCESS':
          store.dispatch(setReady(true))
          break

        case 'DEAL_HAND':
          if (data.payload) {
            store.dispatch(dealHandCards(data.payload.cards || []))
          }
          break

        case 'COMMUNITY_CARDS':
          store.dispatch(dealCommunityCards(data.payload))
          break

        case 'POT_UPDATE':
          store.dispatch(updatePot(data.payload))
          break

        case 'CURRENT_PLAYER':
          store.dispatch(setCurrentPlayer(data.payload))
          break

        case 'PHASE_CHANGE':
          store.dispatch(nextPhase(data.payload.phase))
          break

        case 'PLAYER_ACTION':
          store.dispatch(recordAction(data.payload))
          break

        case 'GAME_END':
          store.dispatch(gameEnd(data.payload))
          store.dispatch(clearHandCards())
          // 重置玩家准备状态
          store.dispatch(setReady(false))
          break

        case 'GAME_STATE':
          if (data.payload.status) {
            store.dispatch({ type: 'game/setStatus', payload: data.payload.status })
          }
          break

        case 'NEW_GAME':
          store.dispatch(resetGame())
          break

        case 'ERROR':
          console.error('服务器错误:', data.payload?.message)
          store.dispatch(setError(data.payload?.message || 'Unknown error'))
          store.dispatch(setLoading(false))
          break

        default:
          console.log('未处理的消息类型:', data.type, data)
      }
    } catch (e) {
      console.error('解析WebSocket消息失败:', e)
    }
  }

  send(message) {
    if (this.ws?.readyState === WebSocket.OPEN) {
      console.log('发送消息:', message)
      this.ws.send(JSON.stringify(message))
    } else if (!this.connecting) {
      // 仅在未连接且未正在连接时才发起连接
      console.warn('WebSocket未连接，消息加入队列:', message)
      this.messageQueue.push(message)
      this.connect()
    } else {
      // 正在连接中，消息加入队列
      this.messageQueue.push(message)
    }
  }

  disconnect() {
    if (this.reconnectTimeout) {
      clearTimeout(this.reconnectTimeout)
      this.reconnectTimeout = null
    }
    if (this.ws) {
      this.ws.onclose = null  // 移除onclose监听，防止触发重连
      this.ws.close()
      this.ws = null
    }
    this.connected = false
    this.connecting = false
  }

  isConnected() {
    return this.connected
  }
}

// 全局单例
export const wsClient = new WebSocketClient()

// 简化的hook，使用全局单例
export function useWebSocket() {
  const connect = () => wsClient.connect()
  const sendMessage = (msg) => wsClient.send(msg)
  const joinRoom = (roomId) => wsClient.send({ type: 'JOIN_ROOM', payload: { roomId } })
  const createRoom = (data) => {
    store.dispatch(setLoading(true))
    wsClient.send({ type: 'CREATE_ROOM', payload: data })
  }
  const getRooms = () => wsClient.send({ type: 'GET_ROOMS' })
  const leaveRoom = (roomId) => wsClient.send({ type: 'LEAVE_ROOM', payload: { roomId } })
  const sitDown = (roomId, position) => wsClient.send({ type: 'SIT_DOWN', payload: { roomId, position } })
  const standUp = (roomId) => wsClient.send({ type: 'STAND_UP', payload: { roomId } })
  const sendReady = (roomId) => wsClient.send({ type: 'PLAYER_READY', payload: { roomId } })
  const readyNewGame = (roomId) => wsClient.send({ type: 'READY_NEW_GAME', payload: { roomId } })
  const sendGameAction = (roomId, action, amount = 0) => wsClient.send({ type: 'PLAYER_ACTION', payload: { roomId, action, amount } })

  return {
    connect,
    sendMessage,
    joinRoom,
    createRoom,
    getRooms,
    leaveRoom,
    sitDown,
    standUp,
    sendReady,
    readyNewGame,
    sendGameAction,
    connected: wsClient.isConnected()
  }
}