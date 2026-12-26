import { api, unwrap } from './client';

export type ConversationStatus =
    | 'WAITING'
    | 'ASSIGNED'
    | 'CLOSED';

export interface Conversation {
    id: string;

    customerId: string;
    customerName: string;
    customerAvatar?: string;

    staffId?: string;
    staffName?: string;

    status: ConversationStatus;
    active: boolean;

    lastMessage?: string;

    createdDate: string;
    modifiedDate: string;
}

export interface SupportMessage {
    id: string;
    conversationId: string;

    senderId: string;
    senderName: string;

    senderRole: 'CUSTOMER' | 'STAFF' | 'ADMIN';

    message: string;
    createdDate: string;
}

const base = '/chat/support';

export const supportApi = {

    // CUSTOMER
    open: () =>
        unwrap<Conversation>(api.post(`${base}/conversations`)),

    // CUSTOMER: phiên đang mở (không tạo mới)
    current: () =>
        unwrap<Conversation | null>(api.get(`${base}/conversations/current`)),

    // STAFF / ADMIN
    waiting: () =>
        unwrap<Conversation[]>(api.get(`${base}/conversations/waiting`)),
    // STAFF: lịch sử các phiên đã phụ trách
    mine: () =>
        unwrap<Conversation[]>(api.get(`${base}/conversations/mine`)),

    // ADMIN: tất cả conversation
    all: () =>
        unwrap<Conversation[]>(api.get(`${base}/conversations/all`)),

    // STAFF / ADMIN
    claim: (id: string) =>
        unwrap<Conversation>(api.post(`${base}/conversations/${id}/claim`)),

    // ADMIN
    takeover: (id: string) =>
        unwrap<Conversation>(api.post(`${base}/conversations/${id}/takeover`)),

    // STAFF / ADMIN
    close: (id: string) =>
        unwrap<Conversation>(api.post(`${base}/conversations/${id}/close`)),

    // CUSTOMER / STAFF / ADMIN
    messages: (id: string) =>
        unwrap<SupportMessage[]>(api.get(`${base}/conversations/${id}/messages`)),

    // CUSTOMER / STAFF / ADMIN
    send: (conversationId: string, message: string) =>
        unwrap<SupportMessage>(api.post(`${base}/messages`, {conversationId, message}))
};
