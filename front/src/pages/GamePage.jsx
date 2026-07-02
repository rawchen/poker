import { useEffect, useMemo } from 'react'
import { useSelector, useDispatch } from 'react-redux'
import { useParams } from 'react-router-dom'
import { Button } from 'antd'
import { PlayCircleOutlined } from '@ant-design/icons'
import { PokerTable } from '@/components/game/PokerTable'
import { PlayerSeat } from '@/components/game/PlayerSeat'
import { ActionPanel } from '@/components/game/ActionPanel'
import { CommunityCards } from '@/components/game/CommunityCards'
import { PotDisplay } from '@/components/game/PotDisplay'
import { GameControls } from '@/components/game/GameControls'
import { useWebSocket } from '@/utils/useWebSocket'
import { hideResult } from '@/store/slices/gameSlice'

export function GamePage() {
  const { roomId } = useParams()
  const dispatch = useDispatch()
  const game = useSelector(state => state.game)
  const player = useSelector(state => state.player)
  const room = useSelector(state => state.room.currentRoom)

  const { sendMessage, sitDown, sendReady, readyNewGame, sendGameAction } = useWebSocket()

  // 处理 "Play Again" 点击
  const handlePlayAgain = () => {
    dispatch(hideResult())
    readyNewGame(roomId)
  }

  // 计算可用操作
  const availableActions = useMemo(() => {
    const actions = []
    if (game.status !== 'PLAYING') return actions

    // Fold 始终可用
    actions.push('FOLD')

    // 计算需要跟注的金额
    const myCurrentBet = player.currentBet || 0
    const toCall = game.currentBet - myCurrentBet

    if (toCall === 0) {
      // 不需要跟注，可以 Check 和 Bet（使用 RAISE 表示下注操作）
      actions.push('CHECK')
      actions.push('RAISE')  // BET 和 RAISE 在后端都可以使用
    } else {
      // 需要跟注
      actions.push('CALL')
      // 如果筹码足够，可以加注
      if (player.chips > toCall) {
        actions.push('RAISE')
      }
    }

    // All-in 始终可用
    actions.push('ALL_IN')

    return actions
  }, [game.status, game.currentBet, player.currentBet, player.chips])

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
      {player.seatPosition === game.currentPlayerPosition && game.status === 'PLAYING' && (
        <ActionPanel
          availableActions={availableActions}
          currentBet={game.currentBet}
          myBet={player.currentBet}
          myChips={player.chips}
          minRaise={game.minRaise || game.bigBlind}
          remainingTime={game.remainingTime}
          onAction={sendAction}
        />
      )}

      {/* 游戏结束结果显示 */}
      {game.showResult && game.winners && (
        <div className="fixed inset-0 bg-black/80 flex items-center justify-center z-50">
          <div className="glass-card neon-box p-8 text-center max-w-lg">
            <h2 className="text-3xl font-gaming neon-text mb-4">GAME OVER</h2>
            <div className="space-y-4">
              {(game.winners || []).map((winner, index) => (
                <div key={index} className="glass-card p-4">
                  <span className="font-gaming text-xl text-poker-gold">
                    {winner?.nickname || 'Unknown'}
                  </span>
                  <span className="text-text/70 ml-2">
                    wins {(winner?.amount || 0).toLocaleString()} chips
                  </span>
                </div>
              ))}
            </div>
            <button
              onClick={handlePlayAgain}
              className="btn-primary mt-6"
            >
              Play Again
            </button>
          </div>
        </div>
      )}

      {/* 如果游戏出错或状态异常，显示等待状态 */}
      {player.seatPosition >= 0 && game.status === 'WAITING' && !game.showResult && (
        <div className="fixed bottom-8 left-1/2 -translate-x-1/2 z-40">
          {!player.ready ? (
            <Button
              type="primary"
              size="large"
              icon={<PlayCircleOutlined />}
              onClick={() => sendReady(roomId)}
              className="btn-cta text-lg px-8 py-6 h-auto"
            >
              Ready to Play
            </Button>
          ) : (
            <div className="glass-card px-6 py-4 text-center">
              <span className="text-green-400 font-gaming">READY</span>
              <span className="text-text/70 ml-2">Waiting for other players...</span>
            </div>
          )}
        </div>
      )}
    </div>
  )
}