import {
    Box,
    Button,
    Chip,
    List,
    ListItemButton,
    ListItemText,
    ListSubheader,
    Paper,
    Stack,
    Typography
} from '@mui/material';

import {
    useCallback,
    useEffect,
    useMemo,
    useState
} from 'react';

import { getErrorMessage } from '../../api/client';

import {
    supportApi,
    type Conversation
} from '../../api/support';

import { useAuth } from '../../auth/AuthContext';

import ChatPanel from '../../components/ChatPanel';
import { useChatSocket } from '../../hooks/useChatSocket';

export default function AdminChat() {

    const { isAdmin, info } = useAuth();

    const [waiting, setWaiting] =
        useState<Conversation[]>([]);

    const [mine, setMine] =
        useState<Conversation[]>([]);

    const [all, setAll] =
        useState<Conversation[]>([]);

    const [selectedId, setSelectedId] =
        useState('');

    const [error, setError] = useState('');

    const [loading, setLoading] = useState(false);

    const userId = info?.userId;

    // =====================================================
    // RELOAD CONVERSATIONS
    // =====================================================

    const reload = useCallback(async () => {

        setLoading(true);

        try {

            if (isAdmin) {

                const data = await supportApi.all();

                setAll(data);

            } else {

                const [waitingData, mineData] =
                    await Promise.all([
                        supportApi.waiting(),
                        supportApi.mine()
                    ]);

                setWaiting(waitingData);
                setMine(mineData);
            }

            setError('');

        } catch (e) {

            setError(getErrorMessage(e));

        } finally {

            setLoading(false);
        }

    }, [isAdmin]);

    useEffect(() => {
        void reload();
    }, [reload]);

    // Reconnect
    useChatSocket('connect', () => {
        void reload();
    });

    // Có conversation thay đổi
    useChatSocket('support:conversation', () => {
        void reload();
    });

    // Hàng đợi thay đổi
    useChatSocket('support:queue', () => {
        void reload();
    });

    // =====================================================
    // CONVERSATION LIST
    // =====================================================

    const conversations = isAdmin
        ? all
        : [...waiting, ...mine];

    const selected = useMemo(
        () => conversations.find(
            c => c.id === selectedId
        ),
        [conversations, selectedId]
    );

    const waitingList = isAdmin
        ? all.filter(c => c.status === 'WAITING')
        : waiting;

    const assignedList = isAdmin
        ? all.filter(c => c.status === 'ASSIGNED')
        : mine.filter(c => c.status === 'ASSIGNED');

    const closedList = isAdmin
        ? all.filter(c => c.status === 'CLOSED')
        : mine.filter(c => c.status === 'CLOSED');

    // =====================================================
    // ACTION
    // =====================================================

    const act = async (
        action: () => Promise<Conversation>
    ) => {

        try {

            const result = await action();

            setSelectedId(result.id);

            setError('');

        } catch (e) {

            setError(getErrorMessage(e));
        }

        await reload();
    };

    // =====================================================
    // RENDER SECTION
    // =====================================================

    const section = (
        title: string,
        items: Conversation[]
    ) => (

        <List
            dense
            subheader={
                <ListSubheader>
                    {title} ({items.length})
                </ListSubheader>
            }
        >

            {items.map(conversation => (

                <ListItemButton
                    key={conversation.id}
                    selected={
                        conversation.id === selectedId
                    }
                    onClick={() =>
                        setSelectedId(conversation.id)
                    }
                >

                    <ListItemText
                        primary={conversation.customerName}
                        secondary={
                            conversation.lastMessage ??
                            'Chưa có tin nhắn'
                        }
                        secondaryTypographyProps={{
                            noWrap: true
                        }}
                    />

                    <Chip
                        size="small"
                        label={conversation.status}
                        color={
                            conversation.status === 'WAITING'
                                ? 'warning'
                                : conversation.status === 'ASSIGNED'
                                    ? 'success'
                                    : 'default'
                        }
                    />

                </ListItemButton>

            ))}

            {items.length === 0 && (

                <Typography
                    variant="caption"
                    color="text.secondary"
                    px={2}
                >
                    Không có hội thoại
                </Typography>

            )}

        </List>
    );

    // =====================================================
    // PERMISSION
    // =====================================================

    const isMyConversation =
        selected?.staffId === userId;

    const canTakeover =
        isAdmin &&
        selected?.status === 'ASSIGNED' &&
        !isMyConversation;

    const canSend =
        selected?.status === 'ASSIGNED' &&
        isMyConversation;

    const canClose =
        !!selected &&
        selected.status !== 'CLOSED' &&
        (isAdmin || isMyConversation);

    // =====================================================
    // UI
    // =====================================================

    return (

        <Stack
            direction={{
                xs: 'column',
                md: 'row'
            }}
            spacing={2}
        >

            {/* CONVERSATION LIST */}

            <Paper
                variant="outlined"
                sx={{
                    width: {
                        md: 320
                    },
                    maxHeight: '75vh',
                    overflowY: 'auto'
                }}
            >

                {isAdmin ? (

                    <>
                        {section(
                            'Đang chờ',
                            waitingList
                        )}

                        {section(
                            'Đang xử lý',
                            assignedList
                        )}

                        {section(
                            'Đã kết thúc',
                            closedList
                        )}
                    </>

                ) : (

                    <>
                        {section(
                            'Đang chờ',
                            waitingList
                        )}

                        {section(
                            'Của tôi',
                            assignedList
                        )}

                        {section(
                            'Đã kết thúc',
                            closedList
                        )}
                    </>

                )}

            </Paper>

            {/* CHAT PANEL */}

            <Paper
                variant="outlined"
                sx={{
                    flex: 1,
                    height: '75vh',
                    display: 'flex',
                    flexDirection: 'column',
                    minWidth: 0
                }}
            >

                {error && (

                    <Typography
                        color="error"
                        p={1}
                    >
                        {error}
                    </Typography>

                )}

                {loading && (

                    <Typography
                        variant="caption"
                        color="text.secondary"
                        px={2}
                    >
                        Đang cập nhật...
                    </Typography>

                )}

                {!selected ? (

                    <Typography p={2}>
                        Chọn một cuộc trò chuyện
                    </Typography>

                ) : (

                    <>

                        <Stack
                            direction="row"
                            alignItems="center"
                            justifyContent="space-between"
                            flexWrap="wrap"
                            gap={1}
                            p={1.5}
                            borderBottom={1}
                            borderColor="divider"
                        >

                            <Box>

                                <Typography fontWeight={700}>
                                    {selected.customerName}
                                </Typography>

                                <Typography
                                    variant="caption"
                                    color="text.secondary"
                                >
                                    {selected.staffName
                                        ? `Phụ trách: ${selected.staffName}`
                                        : 'Chưa có nhân viên phụ trách'}
                                </Typography>

                            </Box>

                            <Stack
                                direction="row"
                                spacing={1}
                            >

                                {selected.status === 'WAITING' && (

                                    <Button
                                        variant="contained"
                                        onClick={() =>
                                            void act(() =>
                                                supportApi.claim(
                                                    selected.id
                                                )
                                            )
                                        }
                                    >
                                        Nhận
                                    </Button>

                                )}

                                {canTakeover && (

                                    <Button
                                        variant="contained"
                                        color="warning"
                                        onClick={() =>
                                            void act(() =>
                                                supportApi.takeover(
                                                    selected.id
                                                )
                                            )
                                        }
                                    >
                                        Tiếp quản
                                    </Button>

                                )}

                                {canClose && (

                                    <Button
                                        color="error"
                                        onClick={() =>
                                            void act(() =>
                                                supportApi.close(
                                                    selected.id
                                                )
                                            )
                                        }
                                    >
                                        Kết thúc
                                    </Button>

                                )}

                                {selected.status === 'CLOSED' && (

                                    <Chip
                                        label="Đã kết thúc"
                                    />

                                )}

                            </Stack>

                        </Stack>

                        <Box
                            sx={{
                                flex: 1,
                                minHeight: 0
                            }}
                        >

                            <ChatPanel
                                key={selected.id}
                                conversationId={selected.id}
                                canSend={canSend}
                            />

                        </Box>

                    </>

                )}

            </Paper>

        </Stack>
    );
}
