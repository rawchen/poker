import { useState, useEffect } from 'react'
import { useSelector, useDispatch } from 'react-redux'
import { useNavigate } from 'react-router-dom'
import { Button, Input, Modal, Card, Badge, Empty } from 'antd'
import { UserOutlined, PlusOutlined, TeamOutlined, TrophyOutlined } from '@ant-design/icons'
import { setPlayerInfo, setCurrentRoom as setPlayerCurrentRoom } from '@/store/slices/playerSlice'
import { useWebSocket } from '@/utils/useWebSocket'
import { wsClient } from '@/utils/websocketClient'

export function LobbyPage() {
  const dispatch = useDispatch()
  const navigate = useNavigate()
  const { rooms } = useSelector(state => state.room)
  const player = useSelector(state => state.player)

  const [nickname, setNickname] = useState('')
  const [showJoinModal, setShowJoinModal] = useState(false)
  const [showCreateModal, setShowCreateModal] = useState(false)
  const [roomName, setRoomName] = useState('')
  const [selectedRoom, setSelectedRoom] = useState(null)

  const { joinRoom, createRoom, getRooms, connected } = useWebSocket()

  // 定期刷新房间列表
  useEffect(() => {
    getRooms()
    const interval = setInterval(() => getRooms(), 5000)
    return () => clearInterval(interval)
  }, [])

  // 处理加入游戏
  const handleJoin = () => {
    if (!nickname.trim()) return

    // 设置玩家信息
    dispatch(setPlayerInfo({
      id: `player_${Date.now()}`,
      nickname: nickname.trim(),
      avatar: '',
      chips: 10000
    }))
  }

  // 加入房间
  const handleJoinRoom = (room) => {
    setSelectedRoom(room)
    setShowJoinModal(true)
  }

  const confirmJoinRoom = () => {
    if (selectedRoom) {
      joinRoom(selectedRoom.id)
      // 监听导航，等待响应后导航
      setTimeout(() => {
        navigate(`/game/${selectedRoom.id}`)
      }, 500)
    }
    setShowJoinModal(false)
    setSelectedRoom(null)
  }

  // 创建房间
  const handleCreateRoom = () => {
    if (!roomName.trim()) return

    createRoom({
      name: roomName.trim(),
      maxPlayers: 9,
      minBuyIn: 1000,
      bigBlind: 20,
      smallBlind: 10,
      playerNickname: player.nickname || 'Player',
      playerChips: player.chips || 10000
    })

    setShowCreateModal(false)
    setRoomName('')
  }

  // 监听房间创建成功，自动导航
  useEffect(() => {
    if (player.currentRoom && player.nickname) {
      navigate(`/game/${player.currentRoom}`)
    }
  }, [player.currentRoom])

  if (!player.nickname) {
    return (
      <div className="min-h-[80vh] flex items-center justify-center">
        <Card className="glass-card neon-box w-full max-w-md p-8">
          <div className="text-center space-y-6">
            <div className="w-20 h-20 mx-auto rounded-xl bg-primary/20 flex items-center justify-center neon-box">
              <span className="text-4xl font-gaming text-primary">♠♥</span>
            </div>

            <h1 className="text-3xl font-gaming neon-text">TEXAS HOLD'EM</h1>
            <p className="text-text/70 font-body">Enter your nickname to start playing</p>

            <Input
              size="large"
              placeholder="Your nickname"
              prefix={<UserOutlined className="text-primary" />}
              value={nickname}
              onChange={(e) => setNickname(e.target.value)}
              className="nickname-input"
              style={{
                backgroundColor: 'rgba(124, 58, 237, 0.2)',
                border: '2px solid #7C3AED',
                color: '#E2E8F0',
                fontWeight: '600'
              }}
            />

            <button
              onClick={handleJoin}
              disabled={!nickname.trim()}
              className="btn-cta w-full text-lg py-4 disabled:opacity-50 disabled:cursor-not-allowed"
            >
              PLAY NOW
            </button>

            {/* 连接状态提示 */}
            <div className="text-sm">
              {connected ? (
                <span className="text-green-400 flex items-center justify-center gap-2">
                  <span className="w-2 h-2 rounded-full bg-green-400 animate-pulse" />
                  Connected to server
                </span>
              ) : (
                <span className="text-yellow-400 flex items-center justify-center gap-2">
                  <span className="w-2 h-2 rounded-full bg-yellow-400" />
                  Connecting...
                </span>
              )}
            </div>
          </div>
        </Card>
      </div>
    )
  }

  return (
    <div className="space-y-8">
      {/* Hero Section */}
      <section className="text-center py-12">
        <h1 className="text-5xl font-gaming neon-text mb-4">
          TEXAS HOLD'EM POKER
        </h1>
        <p className="text-xl text-text/70 font-body">
          Real-time multiplayer poker with WebSocket
        </p>
      </section>

      {/* Stats */}
      <section className="grid grid-cols-1 md:grid-cols-3 gap-4">
        <Card className="glass-card neon-box-hover text-center">
          <TeamOutlined className="text-4xl text-primary mb-2" />
          <h3 className="font-gaming text-2xl">{rooms.length}</h3>
          <p className="text-text/70">Active Tables</p>
        </Card>
        <Card className="glass-card neon-box-hover text-center">
          <UserOutlined className="text-4xl text-secondary mb-2" />
          <h3 className="font-gaming text-2xl">
            {rooms.reduce((acc, r) => acc + (r.playerCount || 0), 0)}
          </h3>
          <p className="text-text/70">Players Online</p>
        </Card>
        <Card className="glass-card neon-box-hover text-center">
          <TrophyOutlined className="text-4xl text-poker-gold mb-2" />
          <h3 className="font-gaming text-2xl">1M+</h3>
          <p className="text-text/70">Total Chips</p>
        </Card>
      </section>

      {/* Room List */}
      <section>
        <div className="flex items-center justify-between mb-6">
          <h2 className="text-2xl font-gaming neon-text">Available Tables</h2>
          <Button
            type="primary"
            icon={<PlusOutlined />}
            onClick={() => setShowCreateModal(true)}
            className="btn-primary"
          >
            Create Table
          </Button>
        </div>

        {rooms.length === 0 ? (
          <Empty
            description="No tables available - Create one to start playing!"
            className="glass-card py-12"
          />
        ) : (
          <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
            {rooms.map((room) => (
              <Card
                key={room.id}
                className="glass-card neon-box-hover cursor-pointer hover:scale-105 transition-all duration-200"
                onClick={() => handleJoinRoom(room)}
              >
                <div className="flex items-center justify-between">
                  <div>
                    <h3 className="font-gaming text-lg neon-text">{room.name}</h3>
                    <div className="flex items-center gap-2 mt-2">
                      <Badge color="#7C3AED" text={`${room.playerCount || 0}/${room.maxPlayers}`} />
                      <span className="text-text/50">•</span>
                      <span className="text-poker-gold">SB: {room.smallBlind}</span>
                      <span className="text-text/50">•</span>
                      <span className="text-poker-gold">BB: {room.bigBlind}</span>
                    </div>
                  </div>
                  <Button
                    type="primary"
                    size="small"
                    className="btn-cta"
                  >
                    JOIN
                  </Button>
                </div>
              </Card>
            ))}
          </div>
        )}
      </section>

      {/* Join Modal */}
      <Modal
        open={showJoinModal}
        onCancel={() => setShowJoinModal(false)}
        footer={null}
        className="poker-modal"
      >
        <div className="text-center space-y-4">
          <h3 className="font-gaming text-xl neon-text">{selectedRoom?.name}</h3>
          <p className="text-text/70">Join this table?</p>
          <div className="flex gap-4">
            <Button onClick={() => setShowJoinModal(false)} className="btn-fold">
              Cancel
            </Button>
            <Button type="primary" onClick={confirmJoinRoom} className="btn-cta">
              Join Table
            </Button>
          </div>
        </div>
      </Modal>

      {/* Create Modal */}
      <Modal
        open={showCreateModal}
        onCancel={() => setShowCreateModal(false)}
        footer={null}
        className="poker-modal"
      >
        <div className="space-y-4">
          <h3 className="font-gaming text-xl neon-text text-center">Create New Table</h3>
          <Input
            placeholder="Table name"
            value={roomName}
            onChange={(e) => setRoomName(e.target.value)}
            style={{
              backgroundColor: 'rgba(124, 58, 237, 0.2)',
              border: '2px solid #7C3AED',
              color: '#E2E8F0'
            }}
          />
          <div className="flex gap-4">
            <Button onClick={() => setShowCreateModal(false)} className="btn-fold">
              Cancel
            </Button>
            <Button type="primary" onClick={handleCreateRoom} className="btn-primary">
              Create
            </Button>
          </div>
        </div>
      </Modal>
    </div>
  )
}