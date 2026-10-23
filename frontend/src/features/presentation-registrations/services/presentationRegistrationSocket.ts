import { Client, type StompSubscription } from '@stomp/stompjs';

export interface PresentationRegistrationSocketMessage {
  type:
    | 'ATTENDANCE_RECORDED'
    | 'ATTENDANCE_CANCELLED'
    | 'REGISTRATION_CHANGED'
    | 'REGISTRATION_CREATED'
    | 'REGISTRATION_CANCELLED'
    | string;
  congressCode: string;
  sessionCode: string;
  registeredCount?: number;
  capacity?: number | null;
  registrationCode?: string | null;
  attendanceCode?: string | null;
  attendedAt?: string | null;
  occurredAt?: string;
}

const getWebSocketUrl = (): string => {
  if (typeof window !== 'undefined') {
    const isLocalhost =
      window.location.hostname === 'localhost' ||
      window.location.hostname === '127.0.0.1';
    if (isLocalhost) {
      return 'ws://localhost:8080/ws';
    }
    const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    return `${proto}//${window.location.host}/ws`;
  }
  return 'ws://localhost:8080/ws';
};

export const createRegistrationStompClient = (
  congressCode: string,
  onMessage: (event: PresentationRegistrationSocketMessage) => void,
  onConnectionChange?: (connected: boolean) => void
): { client: Client; disconnect: () => void } => {
  const token =
    localStorage.getItem('ucsm_access_token') ||
    sessionStorage.getItem('ucsm_access_token');

  let subscription: StompSubscription | null = null;

  const client = new Client({
    brokerURL: getWebSocketUrl(),
    connectHeaders: {
      Authorization: token ? `Bearer ${token}` : '',
    },
    reconnectDelay: 5000,
    heartbeatIncoming: 10000,
    heartbeatOutgoing: 10000,
    debug: (str) => {
      if (process.env.NODE_ENV !== 'production') {
        console.log('[STOMP]', str);
      }
    },
  });

  client.onConnect = () => {
    onConnectionChange?.(true);

    const destination = `/topic/congresses/${congressCode}/registrations`;
    subscription = client.subscribe(destination, (msg) => {
      try {
        const payload: PresentationRegistrationSocketMessage = JSON.parse(msg.body);
        onMessage(payload);
      } catch (err) {
        console.error('Error parseando mensaje WebSocket de inscripciones:', err);
      }
    });
  };

  client.onDisconnect = () => {
    onConnectionChange?.(false);
  };

  client.onWebSocketClose = () => {
    onConnectionChange?.(false);
  };

  client.onStompError = (frame) => {
    console.error('Error STOMP en inscripciones:', frame.headers['message']);
    onConnectionChange?.(false);
  };

  client.activate();

  return {
    client,
    disconnect: () => {
      try {
        subscription?.unsubscribe();
        client.deactivate();
      } catch (err) {
        console.error('Error desconectando STOMP:', err);
      }
    },
  };
};
