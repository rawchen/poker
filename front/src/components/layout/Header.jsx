import { useSelector } from 'react-redux'
import { Link } from 'react-router-dom'

export function Header() {
  const player = useSelector(state => state.player)

  return (
    <header className="sticky top-4 z-40 mx-4">
      <nav className="glass-card px-6 py-4 flex items-center justify-between">
        <Link to="/" className="flex items-center gap-3 cursor-pointer hover:opacity-80 transition-opacity">
          <div className="w-10 h-10 rounded-lg bg-primary flex items-center justify-center neon-box">
            <span className="text-2xl font-gaming">♠</span>
          </div>
          <span className="text-xl font-gaming neon-text">POKER</span>
        </Link>

        <div className="flex items-center gap-6">
          {player.wsConnected ? (
            <span className="flex items-center gap-2 text-green-400">
              <span className="w-2 h-2 rounded-full bg-green-400 animate-pulse" />
              Connected
            </span>
          ) : (
            <span className="flex items-center gap-2 text-red-400">
              <span className="w-2 h-2 rounded-full bg-red-400" />
              Disconnected
            </span>
          )}

          {player.nickname && (
            <div className="flex items-center gap-3 glass-card px-4 py-2 neon-box">
              <span className="font-gaming text-white font-bold">{player.nickname}</span>
              <span className="text-poker-gold font-gaming font-bold">{player.chips.toLocaleString()}</span>
            </div>
          )}
        </div>
      </nav>
    </header>
  )
}