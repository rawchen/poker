import { useEffect } from 'react'
import { useSelector } from 'react-redux'
import { useParams } from 'react-router-dom'
import { PokerTable } from '@/components/game/PokerTable'
import { PlayerSeat } from '@/components/game/PlayerSeat'
import { ActionPanel } from '@/components/game/ActionPanel'
import { CommunityCards } from '@/components/game/CommunityCards'
import { PotDisplay } from '@/components/game/PotDisplay'
import { GameControls } from '@/components/game/GameControls'
import { useWebSocket } from '@/utils/useWebSocket'

export function GamePage() {
  const { roomId } = useParams()
  const game = useSelector(state => state.game)
  const player = useSelector(state => state.player)
  const room = useSelector(state => state.room.currentRoom)

  const { sendMessage, sitDown, sendGameAction } = useWebSocket()

  // 进入游戏页面时，发送玩家信息给后端关联
  useEffect(() => {
    if (player.id && player.nickname) {
      sendMessage({
        type: 'SET_PLAYER',
        payload: {
          id: player.id,
          nickname: player.nickname,
          chips: player.chips
        }
      })
    }
  }, [player.id])

  // 点击空座位就座
  const handleSitDown = (position) => {
    console.log('尝试就座:', roomId, position, 'playerId:', player.id)
    sitDown(roomId, position)
  }

  // 发送玩家操作
  const sendAction = (actionType, amount = 0) => {
    sendGameAction(roomId, actionType, amount)
  }

  // 渲染座位
  const renderSeats = () => {
    return game.seats.map((seat, index) => (
      <PlayerSeat
        key={index}
        position={index}
        seat={seat}
        isCurrentPlayer={game.currentPlayerPosition === index}
        isDealer={game.dealerPosition === index}
        isMe={player.seatPosition === index}
        myCards={player.handCards}
        onSitDown={handleSitDown}
      />
    ))
  }

  // 如果没有房间信息，显示加载中
  if (!room) {
    return (
      <div className="min-h-screen flex items-center justify-center">
        <div className="glass-card neon-box p-8 text-center">
          <h2 className="text-xl font-gaming neon-text mb-4">Loading...</h2>
          <p className="text-text/70">Connecting to game room</p>
          <p className="text-xs text-text/50 mt-2">Room ID: {roomId}</p>
        </div>
      </div>
    )
  }

  return (
    <div className="min-h-screen flex flex-col">
      {/* 游戏信息栏 */}
      <div className="glass-card p-4 mb-4 flex items-center justify-between">
        <div>
          <h2 className="font-gaming text-lg neon-text">{room?.name || 'Poker Table'}</h2>
          <span className="text-text/70">Room: {roomId}</span>
        </div>
        <GameControls />
      </div>

      {/* 游戏桌面 */}
      <div className="flex-1 relative">
        <PokerTable>
          {/* 公共牌 */}
          <CommunityCards cards={game.communityCards} />

          {/* 底池 */}
          <PotDisplay pot={game.pot} />

          {/* 座位 */}
          <div className="absolute inset-0">
            {renderSeats()}
          </div>
        </PokerTable>
      </div>

      {/* 操作面板 */}
      {player.isCurrentPlayer && game.status === 'PLAYING' && (
        <ActionPanel
          availableActions={player.availableActions}
          currentBet={game.currentBet}
          myBet={player.currentBet}
          myChips={player.chips}
          minRaise={game.minRaise}
          remainingTime={game.remainingTime}
          onAction={sendAction}
        />
      )}

      {/* 游戏结束结果显示 */}
      {game.showResult && (
        <div className="fixed inset-0 bg-black/80 flex items-center justify-center z-50">
          <div className="glass-card neon-box p-8 text-center max-w-lg">
            <h2 className="text-3xl font-gaming neon-text mb-4">GAME OVER</h2>
            <div className="space-y-4">
              {game.winners.map((winner, index) => (
                <div key={index} className="glass-card p-4">
                  <span className="font-gaming text-xl text-poker-gold">
                    {winner.nickname}
                  </span>
                  <span className="text-text/70 ml-2">
                    wins {winner.amount?.toLocaleString() || 0} chips
                  </span>
                  {winner.handRank && (
                    <div className="text-secondary mt-1">{winner.handRank}</div>
                  )}
                </div>
              ))}
            </div>
            <button
              onClick={() => sendMessage({ type: 'READY_NEW_GAME', payload: { roomId } })}
              className="btn-primary mt-6"
            >
              Play Again
            </button>
          </div>
        </div>
      )}
    </div>
  )
}