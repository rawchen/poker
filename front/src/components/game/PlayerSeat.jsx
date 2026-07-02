import { Card } from './Card'
import { Avatar, Badge, Progress } from 'antd'

const SEAT_POSITIONS = [
  { top: '85%', left: '50%', transform: 'translate(-50%, -50%)' },
  { top: '70%', left: '75%', transform: 'translate(-50%, -50%)' },
  { top: '30%', left: '85%', transform: 'translate(-50%, -50%)' },
  { top: '15%', left: '65%', transform: 'translate(-50%, -50%)' },
  { top: '15%', left: '35%', transform: 'translate(-50%, -50%)' },
  { top: '30%', left: '15%', transform: 'translate(-50%, -50%)' },
  { top: '70%', left: '25%', transform: 'translate(-50%, -50%)' },
  { top: '50%', left: '10%', transform: 'translate(-50%, -50%)' },
  { top: '50%', left: '90%', transform: 'translate(-50%, -50%)' },
]

export function PlayerSeat({
  position,
  seat,
  isCurrentPlayer,
  isDealer,
  isMe,
  myCards,
  onSitDown
}) {
  const posStyle = SEAT_POSITIONS[position]

  if (!seat) {
    // 空座位 - 点击可以就座
    return (
      <div
        className="absolute w-16 h-16 rounded-full glass-card flex items-center justify-center cursor-pointer hover:scale-110 hover:bg-primary/30 transition-all duration-200 neon-box-hover"
        style={posStyle}
        onClick={() => onSitDown && onSitDown(position)}
      >
        <span className="text-primary text-2xl font-gaming">+</span>
      </div>
    )
  }

  const { nickname, chips, status, currentBet, handCards, handRank, ready } = seat
  const cards = handCards  // 兼容后端字段名
  const isReady = ready && status !== 'PLAYING'
  const isFolded = status === 'FOLD'
  const isAllIn = status === 'ALL_IN'
  const showCards = isMe || status === 'SHOWING'

  return (
    <div
      className={`absolute flex flex-col items-center gap-1 transition-all duration-200 ${isFolded ? 'opacity-50' : ''}`}
      style={posStyle}
    >
      {isDealer && (
        <div className="absolute -top-6 left-1/2 -translate-x-1/2 w-6 h-6 rounded-full bg-poker-gold flex items-center justify-center text-black font-gaming text-xs shadow-lg">
          D
        </div>
      )}

      {isCurrentPlayer && !isFolded && (
        <div className="absolute -top-8 left-1/2 -translate-x-1/2 w-20">
          <Progress
            percent={100}
            showInfo={false}
            strokeColor="#7C3AED"
            trailColor="transparent"
            className="animate-pulse"
          />
        </div>
      )}

      <div className={`glass-card p-2 rounded-lg flex flex-col items-center gap-1 ${isCurrentPlayer ? 'neon-box animate-pulse-neon' : ''}`}>
        <Avatar
          size={40}
          className="bg-primary"
        >
          <span className="font-gaming text-white">{nickname?.charAt(0)?.toUpperCase() || '?'}</span>
        </Avatar>
        <span className="font-gaming text-sm text-white truncate max-w-[80px]">
          {nickname}
        </span>
        <span className="text-poker-gold text-xs font-gaming">
          {chips?.toLocaleString()}
        </span>

        {isFolded && (
          <span className="text-xs text-gray-400">FOLD</span>
        )}
        {isAllIn && (
          <span className="text-xs text-cta animate-pulse">ALL-IN</span>
        )}
        {isReady && (
          <span className="text-xs text-green-400">READY</span>
        )}
      </div>

      {currentBet > 0 && !isFolded && (
        <div className="glass-card px-2 py-1 rounded-full text-xs">
          <span className="text-poker-gold font-gaming">{currentBet}</span>
        </div>
      )}

      {(showCards || isAllIn) && cards?.length === 2 && (
        <div className="flex gap-1 mt-1">
          <Card card={cards[0]} className="w-10 h-14 text-sm" hidden={!showCards} />
          <Card card={cards[1]} className="w-10 h-14 text-sm" hidden={!showCards} />
        </div>
      )}

      {handRank && showCards && (
        <div className="glass-card px-2 py-1 rounded text-xs text-secondary">
          {handRank}
        </div>
      )}
    </div>
  )
}