import type { Socket } from 'socket.io-client';

const CHAT_SOCKET_URL = import.meta.env.VITE_CHAT_SOCKET_URL ?? 'http://localhost:8100';

let token = '';
let socketPromise: Promise<Socket> | null = null;
let socket: Socket | null = null;

export function getChatSocket(): Promise<Socket> {
    socketPromise ??= import('socket.io-client').then(({ io }) => {
        socket = io(CHAT_SOCKET_URL, {
            path: '/chat-socket.io',
            autoConnect: false,
            transports: ['websocket', 'polling'],
        });
        return socket;
    });
    return socketPromise;
}

export async function connectChatSocket(accessToken: string): Promise<void> {
    token = accessToken;
    const client = await getChatSocket();
    if (!token) return; // đã đăng xuất trong lúc đang tải
    client.io.opts.query = { token };
    if (!client.active) client.connect();
}

export function updateChatSocketToken(accessToken: string): void {
    token = accessToken;
    if (socket) socket.io.opts.query = { token };
}

export function disconnectChatSocket(): void {
    token = '';
    socket?.disconnect();
}
