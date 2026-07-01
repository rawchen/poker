import { useMemo } from 'react'

export function PokerTable({ children }) {
  // 座位位置映射（相对于桌面中心）
  const seatPositions = useMemo(() => [
    { top: '85%', left: '50%' },      // 0: 底部中心
    { top: '70%', left: '75%' },      // 1: 右下
    { top: '30%', left: '85%' },      // 2: 右上
    { top: '15%', left: '65%' },      // 3: 上偏右
    { top: '15%', left: '35%' },      // 4: 上偏左
    { top: '30%', left: '15%' },      // 5: 左上
    { top: '70%', left: '25%' },      // 6: 左下
    { top: '50%', left: '10%' },      // 7: 左中
    { top: '50%', left: '90%' },      // 8: 右中
  ], [])

  return (
    <div className="relative w-full h-[500px] md:h-[600px] rounded-[200px] overflow-hidden">
      {/* 桌面背景 */}
      <div className="absolute inset-4 rounded-[180px] bg-poker-table shadow-inner">
        {/* 桌面边缘 */}
        <div className="absolute inset-0 rounded-[180px] border-[12px] border-[#2d1810] shadow-lg" />

        {/* 内部发光 */}
        <div className="absolute inset-8 rounded-[160px] bg-gradient-radial from-transparent via-transparent to-black/20" />

        {/* 内容区域 */}
        <div className="absolute inset-0 flex items-center justify-center">
          <div className="relative w-full h-full">
            {children}
          </div>
        </div>
      </div>

      {/* 桌面阴影 */}
      <div className="absolute inset-0 rounded-[200px] shadow-[0_0_50px_rgba(0,0,0,0.5),inset_0_0_30px_rgba(0,0,0,0.3)]" />
    </div>
  )
}