
import {
    Box,
    Button,
    Stack,
    TextField,
    Typography
} from '@mui/material';

import {
    useCallback,
    useEffect,
    useRef,
    useState
} from 'react';

import { getErrorMessage } from '../api/client';

import {
    supportApi,
    type SupportMessage
} from '../api/support';

import { useAuth } from '../auth/AuthContext';
import { useChatSocket } from '../hooks/useChatSocket';

const mergeMessages = (
    current: SupportMessage[],
    incoming: SupportMessage[]
): SupportMessage[] => {

    const map = new Map<string, SupportMessage>();

    [...current, ...incoming].forEach(message => {
        map.set(message.id, message);
    });

    return Array.from(map.values()).sort(
        (a, b) =>
            Date.parse(a.createdDate) -
            Date.parse(b.createdDate)
    );
};

export default function ChatPanel({
                                      conversationId,
                                      canSend
                                  }: {
    conversationId: string;
    canSend: boolean;
}) {

    const { info } = useAuth();

    const [messages, setMessages] =
        useState<SupportMessage[]>([]);

    const [text, setText] = useState('');

    const [error, setError] = useState('');

    const [sending, setSending] = useState(false);

    const bottomRef = useRef<HTMLDivElement>(null);

    const load = useCallback(async () => {

        try {

            const data = await supportApi.messages(
                conversationId
            );

            setMessages(old =>
                mergeMessages(old, data)
            );

            setError('');

        } catch (e) {

            setError(getErrorMessage(e));
        }

    }, [conversationId]);

    useEffect(() => {
        void load();
    }, [load]);

    // Reconnect: tải bù tin nhắn bị mất.
    useChatSocket('connect', () => {
        void load();
    });

    // Nhận tin nhắn mới.
    useChatSocket<SupportMessage>(
        'support:message',
        (message) => {

            if (
                message.conversationId !== conversationId
            ) {
                return;
            }

            setMessages(old =>
                mergeMessages(old, [message])
            );
        }
    );

    useEffect(() => {

        bottomRef.current?.scrollIntoView({
            behavior: 'smooth',
            block: 'nearest'
        });

    }, [messages]);

    const send = async () => {

        const value = text.trim();

        if (
            !value ||
            sending ||
            !canSend ||
            value.length > 2000
        ) {
            return;
        }

        setSending(true);

        try {

            const saved = await supportApi.send(
                conversationId,
                value
            );

            setMessages(old =>
                mergeMessages(old, [saved])
            );

            setText('');
            setError('');

        } catch (e) {

            setError(getErrorMessage(e));

        } finally {

            setSending(false);
        }
    };

    return (

        <Stack
            sx={{
                height: '100%',
                minHeight: 0
            }}
        >

            <Stack
                spacing={1}
                sx={{
                    flex: 1,
                    overflowY: 'auto',
                    p: 1.5
                }}
            >

                {messages.map(message => {

                    const me =
                        message.senderId === info?.userId;

                    return (

                        <Box
                            key={message.id}
                            sx={{
                                alignSelf: me
                                    ? 'flex-end'
                                    : 'flex-start',
                                maxWidth: '80%'
                            }}
                        >

                            {!me && (

                                <Typography variant="caption">
                                    {message.senderName}
                                    {message.senderRole === 'ADMIN'
                                        ? ' (ADMIN)'
                                        : message.senderRole === 'STAFF'
                                            ? ' (STAFF)'
                                            : ''}
                                </Typography>

                            )}

                            <Typography
                                variant="body2"
                                sx={{
                                    px: 1.5,
                                    py: 1,
                                    borderRadius: 2,
                                    whiteSpace: 'pre-wrap',
                                    wordBreak: 'break-word',
                                    bgcolor: me
                                        ? 'primary.main'
                                        : 'action.hover',
                                    color: me
                                        ? 'primary.contrastText'
                                        : 'text.primary'
                                }}
                            >
                                {message.message}
                            </Typography>

                        </Box>
                    );
                })}

                <div ref={bottomRef} />

            </Stack>

            {error && (

                <Typography
                    variant="caption"
                    color="error"
                    px={1.5}
                >
                    {error}
                </Typography>

            )}

            {canSend ? (

                <Stack
                    direction="row"
                    spacing={1}
                    sx={{
                        p: 1,
                        borderTop: 1,
                        borderColor: 'divider'
                    }}
                >

                    <TextField
                        fullWidth
                        size="small"
                        placeholder="Nhập tin nhắn..."
                        value={text}
                        inputProps={{
                            maxLength: 2000
                        }}
                        onChange={e =>
                            setText(e.target.value)
                        }
                        onKeyDown={e => {

                            if (
                                e.key === 'Enter' &&
                                !e.nativeEvent.isComposing
                            ) {
                                e.preventDefault();
                                void send();
                            }
                        }}
                    />

                    <Button
                        variant="contained"
                        disabled={
                            sending ||
                            !text.trim()
                        }
                        onClick={() => void send()}
                    >
                        Gửi
                    </Button>

                </Stack>

            ) : (

                <Typography
                    variant="caption"
                    textAlign="center"
                    color="text.secondary"
                    p={1.5}
                >
                    Hội thoại đã kết thúc.
                </Typography>

            )}

        </Stack>
    );
}
