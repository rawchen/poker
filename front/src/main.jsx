import React from 'react'
import ReactDOM from 'react-dom/client'
import { Provider } from 'react-redux'
import { BrowserRouter } from 'react-router-dom'
import { ConfigProvider } from 'antd'
import App from './App'
import store from './store'
import { wsClient } from './utils/websocketClient'
import './index.css'

const theme = {
  token: {
    colorPrimary: '#7C3AED',
    colorBgContainer: '#1a1a2e',
    colorBgElevated: '#1a1a2e',
    colorText: '#E2E8F0',
    colorTextSecondary: '#A78BFA',
    borderRadius: 8,
    fontFamily: '"Chakra Petch", sans-serif',
  }
}

// 启动时连接WebSocket
wsClient.connect()

ReactDOM.createRoot(document.getElementById('root')).render(
  <React.StrictMode>
    <Provider store={store}>
      <ConfigProvider theme={theme}>
        <BrowserRouter>
          <App />
        </BrowserRouter>
      </ConfigProvider>
    </Provider>
  </React.StrictMode>
)
