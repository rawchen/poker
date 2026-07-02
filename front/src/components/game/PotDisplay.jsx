export function PotDisplay({ pot }) {
  // 兼容 pot 为数字或对象的情况
  const mainPot = typeof pot === 'number' ? pot : (pot?.main || 0)
  const sidePots = pot?.side || []

  return (
    <div className="absolute top-[55%] left-1/2 -translate-x-1/2 flex flex-col items-center gap-1">
      <span className="text-poker-gold font-gaming text-2xl neon-text">
        {mainPot.toLocaleString()}
      </span>
      <span className="text-text/70 text-xs font-body">POT</span>

      {/* Side pots */}
      {sidePots.length > 0 && (
        <div className="flex gap-2 mt-2">
          {sidePots.map((sidePot, index) => (
            <div key={index} className="glass-card px-2 py-1 text-xs">
              <span className="text-poker-gold">{sidePot.amount}</span>
              <span className="text-text/50 ml-1">Side {index + 1}</span>
            </div>
          ))}
        </div>
      )}
    </div>
  )
}