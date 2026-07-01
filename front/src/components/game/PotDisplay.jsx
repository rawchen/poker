export function PotDisplay({ pot }) {
  return (
    <div className="absolute top-[55%] left-1/2 -translate-x-1/2 flex flex-col items-center gap-1">
      <span className="text-poker-gold font-gaming text-2xl neon-text">
        {pot.main.toLocaleString()}
      </span>
      <span className="text-text/70 text-xs font-body">POT</span>

      {/* Side pots */}
      {pot.side?.length > 0 && (
        <div className="flex gap-2 mt-2">
          {pot.side.map((sidePot, index) => (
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