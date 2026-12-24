import {
    Box,
    Button,
    Fab,
    Paper,
    Stack,
    Typography
} from '@mui/material';
import { useRef, useState } from 'react';
import {useLocation, useNavigate} from 'react-router-dom';
import { getErrorMessage } from '../api/client';
import {supportApi, type Conversation, type SupportMessage} from '../api/support';
import { useAuth } from '../auth/AuthContext';
import { useChatSocket } from '../hooks/useChatSocket';
import ChatPanel from './ChatPanel';

function Widget() {

    const navigate = useNavigate();

    const { isAuthenticated, info } = useAuth();

    const [unread, setUnread] = useState(0);

    const [open, setOpen] = useState(false);

    const [conversation, setConversation] =
        useState<Conversation | null>(null);

    const [error, setError] = useState('');

    const [loading, setLoading] = useState(false);

    const openingRef = useRef(false);

    const start = async () => {

        if (!isAuthenticated) {
            navigate('/login');
            return;
        }

        setOpen(true);
        setUnread(0);

        // Đang có conversation hoạt động thì sử dụng lại.
        if (
            conversation &&
            conversation.status !== 'CLOSED'
        ) {
            return;
        }

        // Chặn nhiều request đồng thời.
        if (openingRef.current) {
            return;
        }

        openingRef.current = true;
        setLoading(true);

        try {

            const result = await supportApi.open();

            setConversation(result);

            setError('');

        } catch (e) {

            setError(getErrorMessage(e));

        } finally {

            openingRef.current = false;
            setLoading(false);
        }
    };

    useChatSocket<Conversation>(
        'support:conversation',
        (incoming) => {

            setConversation(old =>
                old?.id === incoming.id
                    ? { ...old, ...incoming }
                    : old
            );
        }
    );

    useChatSocket<SupportMessage>('support:message', (message) => {
        if (!open && message.senderId !== info?.userId) {
            setUnread(n => n + 1);
        }
    });

    // Mất mạng rồi kết nối lại: đồng bộ trạng thái phiên
    useChatSocket('connect', () => {
        if (!conversation || conversation.status === 'CLOSED') return;
        const id = conversation.id;
        supportApi.current()
            .then(current => setConversation(old => {
                if (old?.id !== id) return old;
                return current?.id === id ? current : { ...old, status: 'CLOSED', active: false };
            }))
            .catch(e => setError(getErrorMessage(e)));
    });

    if (!open) {

        return (
            <Fab
                variant="extended"
                color="primary"
                onClick={() => void start()}
                sx={{
                    position: 'fixed',
                    right: 16,
                    bottom: 16,
                    zIndex: 1300
                }}
            >
                Chat với shop{unread > 0 ? ` (${unread} tin mới)` : ''}
            </Fab>
        );
    }

    const status = !conversation
        ? 'Đang kết nối...'
        : conversation.status === 'WAITING'
            ? 'Đang chờ nhân viên...'
            : conversation.status === 'CLOSED'
                ? 'Phiên đã kết thúc'
                : `Đang chat với ${conversation.staffName}`;

    return (
        <Paper
            elevation={8}
            sx={{
                position: 'fixed',
                right: 16,
                bottom: 16,
                zIndex: 1300,
                width: 'min(360px, calc(100vw - 32px))',
                height: 'min(500px, calc(100vh - 32px))',
                display: 'flex',
                flexDirection: 'column'
            }}
        >

            <Stack
                direction="row"
                alignItems="center"
                justifyContent="space-between"
                sx={{
                    p: 1.5,
                    borderBottom: 1,
                    borderColor: 'divider'
                }}
            >

                <Typography
                    variant="body2"
                    fontWeight={700}
                >
                    {status}
                </Typography>

                <Button
                    size="small"
                    onClick={() => setOpen(false)}
                >
                    Thu nhỏ
                </Button>

            </Stack>

            {error && (
                <Typography color="error" p={1.5}>
                    {error}
                </Typography>
            )}

            {loading && (
                <Typography
                    variant="caption"
                    color="text.secondary"
                    p={1}
                >
                    Đang kết nối...
                </Typography>
            )}

            <Box sx={{ flex: 1, minHeight: 0 }}>

                {conversation && (
                    <ChatPanel
                        key={conversation.id}
                        conversationId={conversation.id}
                        canSend={conversation.status !== 'CLOSED'}
                    />
                )}

            </Box>

            {conversation?.status === 'CLOSED' && (

                <Button
                    onClick={() => void start()}
                >
                    Bắt đầu phiên mới
                </Button>

            )}

        </Paper>
    );
}

export default function ChatWidget() {

    const { isStaff, info } = useAuth();

    const { pathname } = useLocation();

    if (
        isStaff ||
        pathname.startsWith('/admin')
    ) {
        return null;
    }

    return (
        <Widget key={info?.userId ?? 'guest'} />
    );
}
