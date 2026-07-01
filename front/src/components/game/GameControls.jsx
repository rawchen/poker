import { Button, Popconfirm } from 'antd'
import { LogoutOutlined, SettingOutlined } from '@ant-design/icons'

export function GameControls() {
  const handleLeave = () => {
    // 发送离开房间消息
    window.location.href = '/'
  }

  return (
    <div className="flex gap-2">
      <Popconfirm
        title="Leave the table?"
        description="You will lose your current bets if you leave during a game."
        onConfirm={handleLeave}
        okText="Leave"
        cancelText="Stay"
      >
        <Button
          icon={<LogoutOutlined />}
          danger
          className="btn-fold"
        >
          Leave
        </Button>
      </Popconfirm>

      <Button
        icon={<SettingOutlined />}
        className="glass-card"
      >
        Settings
      </Button>
    </div>
  )
}