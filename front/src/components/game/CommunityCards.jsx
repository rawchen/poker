import { Card } from './Card'

export function CommunityCards({ cards }) {
  return (
    <div className="absolute top-[45%] left-1/2 -translate-x-1/2 -translate-y-1/2 flex gap-2">
      {cards.length === 0 ? (
        <div className="text-text/30 font-gaming text-sm">Waiting for cards...</div>
      ) : (
        cards.map((card, index) => (
          <Card
            key={index}
            card={card}
            className="animate-deal"
            style={{ animationDelay: `${index * 0.1}s` }}
          />
        ))
      )}
    </div>
  )
}