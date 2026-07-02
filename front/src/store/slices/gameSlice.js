import { createSlice } from '@reduxjs/toolkit'

const initialState = {
  // 游戏状态
  status: 'WAITING', // WAITING, PLAYING, SHOWDOWN, FINISHED

  // 当前阶段
  phase: null, // PRE_FLOP, FLOP, TURN, RIVER, SHOWDOWN

  // 公共牌
  communityCards: [],

  // 当前操作玩家位置
  currentPlayerPosition: null,

  // 操作时限（秒）
  actionTimeout: 30,

  // 剩余时间
  remainingTime: 0,

  // 底池
  pot: {
    main: 0,
    side: []
  },

  // 当前回合下注额
  currentBet: 0,

  // 最小加注额
  minRaise: 0,

  // 大盲注
  bigBlind: 20,

  // 小盲注
  smallBlind: 10,

  // Dealer位置
  dealerPosition: 0,

  // 所有玩家座位信息
  seats: Array(9).fill(null),

  // 最后操作
  lastAction: null,

  // 获胜者
  winners: [],

  // 手牌排名
  handRanks: {},

  // 错误信息
  error: null,

  // 是否显示结果
  showResult: false
}

const gameSlice = createSlice({
  name: 'game',
  initialState,
  reducers: {
    // 游戏开始
    gameStart: (state, action) => {
      state.status = 'PLAYING'
      state.phase = 'PRE_FLOP'
      state.pot.main = action.payload?.pot || 0
      state.currentBet = state.bigBlind
      state.dealerPosition = action.payload?.dealerPosition || 0
      state.communityCards = []
      state.showResult = false
      state.winners = []
    },

    // 更新座位
    updateSeats: (state, action) => {
      state.seats = action.payload
    },

    // 发公共牌
    dealCommunityCards: (state, action) => {
      state.communityCards = action.payload.cards
      if (action.payload.phase) {
        state.phase = action.payload.phase
      }
    },

    // 更新底池
    updatePot: (state, action) => {
      if (action.payload.main !== undefined) {
        state.pot.main = action.payload.main
      }
      if (action.payload.side !== undefined) {
        state.pot.side = action.payload.side
      }
      if (action.payload.currentBet !== undefined) {
        state.currentBet = action.payload.currentBet
      }
      if (action.payload.minRaise !== undefined) {
        state.minRaise = action.payload.minRaise
      }
    },

    // 更新当前玩家
    setCurrentPlayer: (state, action) => {
      state.currentPlayerPosition = action.payload.position
      state.remainingTime = state.actionTimeout
    },

    // 更新剩余时间
    updateRemainingTime: (state, action) => {
      state.remainingTime = action.payload
    },

    // 更新当前下注
    updateCurrentBet: (state, action) => {
      state.currentBet = action.payload.bet
      state.minRaise = action.payload.minRaise || state.bigBlind
    },

    // 记录操作
    recordAction: (state, action) => {
      state.lastAction = action.payload
    },

    // 进入下一阶段
    nextPhase: (state, action) => {
      state.phase = action.payload
      state.currentBet = 0
    },

    // 游戏结束
    gameEnd: (state, action) => {
      state.status = 'SHOWDOWN'
      state.winners = action.payload.winners
      state.handRanks = action.payload.handRanks
      state.showResult = true
    },

    // 重置游戏
    resetGame: (state) => {
      return { ...initialState, bigBlind: state.bigBlind, smallBlind: state.smallBlind }
    },

    // 设置错误
    setError: (state, action) => {
      state.error = action.payload
    },

    // 清除错误
    clearError: (state) => {
      state.error = null
    },

    // 更新盲注
    updateBlinds: (state, action) => {
      state.smallBlind = action.payload.smallBlind
      state.bigBlind = action.payload.bigBlind
    },

    // 设置Dealer位置
    setDealerPosition: (state, action) => {
      state.dealerPosition = action.payload
    },

    // 设置游戏状态
    setStatus: (state, action) => {
      state.status = action.payload
    },

    // 关闭结果显示（用于点击 Play Again 后）
    hideResult: (state) => {
      state.showResult = false
    }
  }
})

export const {
  gameStart,
  updateSeats,
  dealCommunityCards,
  updatePot,
  setCurrentPlayer,
  updateRemainingTime,
  updateCurrentBet,
  recordAction,
  nextPhase,
  gameEnd,
  resetGame,
  setError,
  clearError,
  updateBlinds,
  setDealerPosition,
  hideResult
} = gameSlice.actions

export default gameSlice.reducer