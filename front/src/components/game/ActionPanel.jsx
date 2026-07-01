import { useState, useMemo } from 'react'
import { Slider, Button, InputNumber } from 'antd'
import { useTimer } from '@/utils/useTimer'

export function ActionPanel({
  availableActions,
  currentBet,
  myBet,
  myChips,
  minRaise,
  remainingTime,
  onAction
}) {
  const [raiseAmount, setRaiseAmount] = useState(minRaise)

  // 计算可用操作
  const canFold = availableActions.includes('FOLD')
  const canCheck = availableActions.includes('CHECK')
  const canCall = availableActions.includes('CALL')
  const canRaise = availableActions.includes('RAISE')
  const canAllIn = availableActions.includes('ALL_IN')

  // 计算下注范围
  const callAmount = useMemo(() => currentBet - myBet, [currentBet, myBet])
  const maxRaise = useMemo(() => myChips, [myChips])
  const minRaiseAmount = useMemo(() => Math.max(minRaise, currentBet * 2), [minRaise, currentBet])

  // 计时器进度
  const timeProgress = remainingTime / 30 * 100

  return (
    <div className="glass-card neon-box p-4 fixed bottom-8 left-1/2 -translate-x-1/2 z-40 w-full max-w-2xl mx-4">
      {/* 计时器 */}
      <div className="mb-4">
        <div className="h-2 bg-white/10 rounded-full overflow-hidden">
          <div
            className="h-full bg-primary transition-all duration-100"
            style={{ width: `${timeProgress}%` }}
          />
        </div>
        <span className="text-xs text-text/50 mt-1">{remainingTime}s</span>
      </div>

      {/* 下注滑块 */}
      {canRaise && (
        <div className="mb-4 space-y-2">
          <Slider
            min={minRaiseAmount}
            max={maxRaise}
            value={raiseAmount}
            onChange={setRaiseAmount}
            className="w-full"
            trackStyle={{ backgroundColor: '#7C3AED' }}
            handleStyle={{ borderColor: '#7C3AED' }}
          />
          <InputNumber
            min={minRaiseAmount}
            max={maxRaise}
            value={raiseAmount}
            onChange={setRaiseAmount}
            className="w-full bg-white/5"
          />
        </div>
      )}

      {/* 操作按钮 */}
      <div className="flex flex-wrap gap-3 justify-center">
        {canFold && (
          <button
            onClick={() => onAction('FOLD')}
            className="btn-fold"
          >
            FOLD
          </button>
        )}

        {canCheck && (
          <button
            onClick={() => onAction('CHECK')}
            className="btn-check"
          >
            CHECK
          </button>
        )}

        {canCall && (
          <button
            onClick={() => onAction('CALL')}
            className="btn-call"
          >
            CALL {callAmount}
          </button>
        )}

        {canRaise && (
          <button
            onClick={() => onAction('RAISE', raiseAmount)}
            className="btn-raise"
          >
            RAISE TO {raiseAmount}
          </button>
        )}

        {canAllIn && (
          <button
            onClick={() => onAction('ALL_IN', myChips)}
            className="btn-allin"
          >
            ALL-IN {myChips}
          </button>
        )}
      </div>
    </div>
  )
}