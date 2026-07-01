import { configureStore } from '@reduxjs/toolkit'
import gameSlice from './slices/gameSlice'
import playerSlice from './slices/playerSlice'
import roomSlice from './slices/roomSlice'

const store = configureStore({
  reducer: {
    game: gameSlice,
    player: playerSlice,
    room: roomSlice
  },
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: false
    })
})

export { store }
export default store