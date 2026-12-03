/** Native WebSocket + STOMP.js; no polling for real-time game state. */
export class RoomSocket {
  constructor(session, { onState, onAck, onStatus, onConnected, onError }) {
    this.session = session;
    this.callbacks = { onState, onAck, onStatus, onConnected, onError };
    this.connected = false;
    this.client = null;
  }

  connect() {
    const scheme = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const code = this.session.roomCode;
    this.client = new window.StompJs.Client({
      brokerURL: `${scheme}//${window.location.host}/ws`,
      connectHeaders: { roomCode: code, playerToken: this.session.playerToken },
      reconnectDelay: 1500,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      connectionTimeout: 10000,
      onConnect: () => {
        this.connected = true;
        this.callbacks.onStatus?.(true);
        this.client.subscribe('/user/queue/room', frame => {
          try {
            const payload = JSON.parse(frame.body);
            if (payload.type === 'ROOM_STATE') this.callbacks.onState?.(payload.state);
            else this.callbacks.onAck?.(payload);
          } catch (err) { this.callbacks.onError?.(err); }
        });
        this.client.subscribe('/user/queue/acks', frame => {
          try { this.callbacks.onAck?.(JSON.parse(frame.body)); }
          catch (err) { this.callbacks.onError?.(err); }
        });
        // Re-fetch after subscriptions are established to cover missed transitions.
        this.callbacks.onConnected?.();
      },
      onWebSocketClose: () => {
        this.connected = false;
        this.callbacks.onStatus?.(false);
      },
      onStompError: frame => {
        this.connected = false;
        this.callbacks.onStatus?.(false);
        this.callbacks.onError?.(new Error(frame.headers.message || 'STOMP broker error'));
      },
    });
    this.client.activate();
  }

  sendAnswer(roundId, option, requestId) {
    if (!this.connected || !this.client?.connected) throw new Error('WebSocket chưa kết nối.');
    this.client.publish({
      destination: `/app/rooms/${this.session.roomCode}/answer`,
      contentType: 'application/json',
      body: JSON.stringify({ roundId, option, requestId }),
    });
  }

  async disconnect() {
    this.connected = false;
    if (this.client) await this.client.deactivate();
    this.client = null;
  }
}
