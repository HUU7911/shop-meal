import type { Socket } from 'socket.io-client';
import { api, tokenStore } from '../api/client';

const CHAT_SOCKET_URL = import.meta.env.VITE_CHAT_SOCKET_URL ?? 'http://localhost:8100';

let token = '';
let socketPromise: Promise<Socket> | null = null;
let socket: Socket | null = null;
let retries = 0;
let stableTimer: ReturnType<typeof setTimeout> | undefined;

// Server chủ động ngắt thì socket.io không tự kết nối lại
function retry(client: Socket) {
    if (!token || retries >= 5) return;
    const delay = 1000 * 2 ** retries++;
    setTimeout(async () => {
        if (!token || client.active) return;
        try {
            await api.get('/profile/my-profile'); // 401 thì interceptor tự refresh token
        } catch {
            // bỏ qua, vẫn thử kết nối lại
        }
        if (!token || client.active) return;
        token = tokenStore.get() ?? '';
        if (!token) return;
        client.io.opts.query = { token };
        client.connect();
    }, delay);
}

export function getChatSocket(): Promise<Socket> {
    socketPromise ??= import('socket.io-client').then(({ io }) => {
        socket = io(CHAT_SOCKET_URL, {
            path: '/chat-socket.io',
            autoConnect: false,
            transports: ['websocket', 'polling'],
        });
        const client = socket;
        client.on('connect', () => {
            // chỉ reset số lần thử khi kết nối giữ được một lúc
            stableTimer = setTimeout(() => (retries = 0), 10000);
        });
        client.on('disconnect', (reason) => {
            clearTimeout(stableTimer);
            if (reason === 'io server disconnect') retry(client);
        });
        return client;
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
    retries = 0;
    socket?.disconnect();
}
