import { createSlice } from '@reduxjs/toolkit'

const initialState = {
  // 房间列表
  rooms: [],

  // 当前房间信息
  currentRoom: null,

  // 加载状态
  loading: false,

  // 错误信息
  error: null
}

const roomSlice = createSlice({
  name: 'room',
  initialState,
  reducers: {
    // 设置房间列表
    setRooms: (state, action) => {
      state.rooms = action.payload
    },

    // 添加房间
    addRoom: (state, action) => {
      state.rooms.push(action.payload)
    },

    // 更新房间
    updateRoom: (state, action) => {
      const index = state.rooms.findIndex(r => r.id === action.payload.id)
      if (index !== -1) {
        state.rooms[index] = action.payload
      }
    },

    // 删除房间
    removeRoom: (state, action) => {
      state.rooms = state.rooms.filter(r => r.id !== action.payload)
    },

    // 设置当前房间
    setCurrentRoom: (state, action) => {
      state.currentRoom = action.payload
    },

    // 清除当前房间
    clearCurrentRoom: (state) => {
      state.currentRoom = null
    },

    // 设置加载状态
    setLoading: (state, action) => {
      state.loading = action.payload
    },

    // 设置错误
    setError: (state, action) => {
      state.error = action.payload
    },

    // 清除错误
    clearError: (state) => {
      state.error = null
    },

    // 更新房间玩家数量
    updateRoomPlayers: (state, action) => {
      const { roomId, playerCount } = action.payload
      const room = state.rooms.find(r => r.id === roomId)
      if (room) {
        room.playerCount = playerCount
      }
      if (state.currentRoom && state.currentRoom.id === roomId) {
        state.currentRoom.playerCount = playerCount
      }
    }
  }
})

export const {
  setRooms,
  addRoom,
  updateRoom,
  removeRoom,
  setCurrentRoom,
  clearCurrentRoom,
  setLoading,
  setError,
  clearError,
  updateRoomPlayers
} = roomSlice.actions

export default roomSlice.reducer