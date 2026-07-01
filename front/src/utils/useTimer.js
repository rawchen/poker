import { useState, useEffect, useRef } from 'react'

export function useTimer(initialTime, onComplete) {
  const [time, setTime] = useState(initialTime)
  const timerRef = useRef(null)

  useEffect(() => {
    setTime(initialTime)
  }, [initialTime])

  useEffect(() => {
    if (time <= 0) {
      if (onComplete) onComplete()
      return
    }

    timerRef.current = setInterval(() => {
      setTime(prev => prev - 1)
    }, 1000)

    return () => {
      if (timerRef.current) clearInterval(timerRef.current)
    }
  }, [time, onComplete])

  const reset = (newTime) => {
    setTime(newTime)
  }

  return { time, reset }
}