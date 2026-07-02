import { createSlice } from '@reduxjs/toolkit'

const initialState = {
  // 当前玩家信息
  id: null,
  nickname: '',
  avatar: '',
  chips: 0,

  // 当前座位位置 (0-8)
  seatPosition: null,

  // 手牌（只有自己可见）
  handCards: [],

  // 本轮下注额
  currentBet: 0,

  // 总下注额
  totalBet: 0,

  // 玩家状态
  status: 'WAITING', // WAITING, PLAYING, FOLD, ALL_IN, SIT_OUT

  // 是否已准备
  ready: false,

  // 是否是当前操作玩家
  isCurrentPlayer: false,

  // 可用操作
  availableActions: [],

  // 手牌排名（Showdown时显示）
  handRank: null,

  // 是否已连接WebSocket
  wsConnected: false,

  // 当前所在房间
  currentRoom: null,

  // 连接错误
  connectionError: null
}

const playerSlice = createSlice({
  name: 'player',
  initialState,
  reducers: {
    // 设置玩家信息
    setPlayerInfo: (state, action) => {
      state.id = action.payload.id
      state.nickname = action.payload.nickname
      state.avatar = action.payload.avatar
      state.chips = action.payload.chips
    },

    // 设置座位
    setSeat: (state, action) => {
      state.seatPosition = action.payload.position
      state.status = 'WAITING'
    },

    // 离开座位
    leaveSeat: (state) => {
      state.seatPosition = null
      state.handCards = []
      state.currentBet = 0
      state.totalBet = 0
      state.status = 'SIT_OUT'
    },

    // 发手牌
    dealHandCards: (state, action) => {
      state.handCards = action.payload
      state.status = 'PLAYING'
    },

    // 清除手牌
    clearHandCards: (state) => {
      state.handCards = []
    },

    // 更新筹码
    updateChips: (state, action) => {
      state.chips = action.payload
    },

    // 更新下注
    updateBet: (state, action) => {
      state.currentBet = action.payload.currentBet
      state.totalBet = action.payload.totalBet
    },

    // 设置玩家状态
    setPlayerStatus: (state, action) => {
      state.status = action.payload
    },

    // 设置当前操作玩家
    setIsCurrentPlayer: (state, action) => {
      state.isCurrentPlayer = action.payload
    },

    // 设置可用操作
    setAvailableActions: (state, action) => {
      state.availableActions = action.payload
    },

    // 执行Fold
    fold: (state) => {
      state.status = 'FOLD'
      state.handCards = []
    },

    // 执行All-In
    allIn: (state, action) => {
      state.status = 'ALL_IN'
      state.currentBet = state.chips
      state.totalBet += state.chips
      state.chips = 0
    },

    // 设置手牌排名
    setHandRank: (state, action) => {
      state.handRank = action.payload
    },

    // WebSocket连接状态
    setWsConnected: (state, action) => {
      state.wsConnected = action.payload
    },

    // 设置当前房间
    setCurrentRoom: (state, action) => {
      state.currentRoom = action.payload
    },

    // 设置准备状态
    setReady: (state, action) => {
      state.ready = action.payload
    },

    // 设置连接错误
    setConnectionError: (state, action) => {
      state.connectionError = action.payload
    },

    // 重置玩家状态
    resetPlayer: () => initialState
  }
})

export const {
  setPlayerInfo,
  setSeat,
  leaveSeat,
  dealHandCards,
  clearHandCards,
  updateChips,
  updateBet,
  setPlayerStatus,
  setIsCurrentPlayer,
  setAvailableActions,
  fold,
  allIn,
  setHandRank,
  setWsConnected,
  setCurrentRoom,
  setReady,
  setConnectionError,
  resetPlayer
} = playerSlice.actions

export default playerSlice.reducer