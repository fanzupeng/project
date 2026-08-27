/**
 * 统一 WebSocket 客户端工具类
 * - 自动心跳：应用层 ping（浏览器无法发协议级 ping，服务端回 pong）
 * - 断线自动重连（指数退避，最多 maxReconnect 次）
 * - JSON 帧解析：透传除 ping/pong 外的业务帧
 */
export class WsClient {
  constructor({
    url,
    onFrame,
    onStatus,
    heartbeatInterval = 20000,
    reconnectInterval = 3000,
    maxReconnect = 5
  }) {
    this.url = url
    this.onFrame = onFrame || (() => {})
    this.onStatus = onStatus || (() => {})
    this.heartbeatInterval = heartbeatInterval
    this.reconnectInterval = reconnectInterval
    this.maxReconnect = maxReconnect

    this.ws = null
    this.connected = false
    this.closedByUser = false
    this.reconnectAttempts = 0
    this.heartbeatTimer = null
  }

  connect() {
    this.closedByUser = false
    this.ws = new WebSocket(this.url)
    this.ws.onopen = () => {
      this.connected = true
      this.reconnectAttempts = 0
      this._startHeartbeat()
      this.onStatus(true)
    }
    this.ws.onmessage = (event) => this._handleMessage(event.data)
    this.ws.onclose = () => {
      this._teardown()
      this.onStatus(false)
      this._maybeReconnect()
    }
    this.ws.onerror = () => {}
  }

  /** 发送业务帧（自动 JSON 序列化） */
  send(payload) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(payload))
    }
  }

  /** 主动关闭（不再自动重连） */
  close() {
    this.closedByUser = true
    this._teardown()
    if (this.ws) {
      this.ws.onclose = null
      this.ws.close()
    }
    this.connected = false
  }

  _handleMessage(raw) {
    let frame
    try {
      frame = JSON.parse(raw)
    } catch {
      return
    }
    // 心跳应答 / 服务端心跳请求不进入业务
    if (frame.type === 'pong') return
    if (frame.type === 'ping') {
      this.send({ type: 'pong' })
      return
    }
    this.onFrame(frame)
  }

  _startHeartbeat() {
    this._stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      if (this.ws && this.ws.readyState === WebSocket.OPEN) {
        this.ws.send(JSON.stringify({ type: 'ping' }))
      }
    }, this.heartbeatInterval)
  }

  _stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  _teardown() {
    this.connected = false
    this._stopHeartbeat()
  }

  _maybeReconnect() {
    if (this.closedByUser) return
    if (this.reconnectAttempts >= this.maxReconnect) {
      this.onStatus(false, '连接已断开，请刷新页面重试')
      return
    }
    this.reconnectAttempts += 1
    const delay = this.reconnectInterval * Math.pow(1.5, this.reconnectAttempts - 1)
    setTimeout(() => this.connect(), delay)
  }
}

export function createWsClient(options) {
  return new WsClient(options)
}
