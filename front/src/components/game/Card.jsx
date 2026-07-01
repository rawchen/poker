const SUIT_SYMBOLS = {
  HEARTS: '♥',
  DIAMONDS: '♦',
  CLUBS: '♣',
  SPADES: '♠'
}

const SUIT_COLORS = {
  HEARTS: 'text-poker-red',
  DIAMONDS: 'text-poker-red',
  CLUBS: 'text-poker-black',
  SPADES: 'text-poker-black'
}

export function Card({ card, className = '', style = {}, hidden = false }) {
  if (!card) return null

  if (hidden) {
    return (
      <div
        className={`poker-card-back ${className}`}
        style={style}
      >
        <span className="text-2xl">?</span>
      </div>
    )
  }

  const { rank, suit } = card
  const suitSymbol = SUIT_SYMBOLS[suit]
  const colorClass = SUIT_COLORS[suit]

  return (
    <div
      className={`bg-white rounded-lg shadow-lg w-16 h-24 flex flex-col items-center justify-center border-2 border-gray-200 ${className}`}
      style={style}
    >
      <span className={`font-gaming text-xl ${colorClass}`}>
        {rank}
      </span>
      <span className={`text-2xl ${colorClass}`}>
        {suitSymbol}
      </span>
    </div>
  )
}