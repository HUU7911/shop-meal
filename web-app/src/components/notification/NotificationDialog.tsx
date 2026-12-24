import NotificationsNoneIcon from '@mui/icons-material/NotificationsNone';
import ShoppingBagOutlinedIcon from '@mui/icons-material/ShoppingBagOutlined';
import PersonOutlineIcon from '@mui/icons-material/PersonOutline';
import PaymentsOutlinedIcon from '@mui/icons-material/PaymentsOutlined';
import LocalOfferOutlinedIcon from '@mui/icons-material/LocalOfferOutlined';
import CampaignOutlinedIcon from '@mui/icons-material/CampaignOutlined';
import DoneAllIcon from '@mui/icons-material/DoneAll';
import CloseIcon from '@mui/icons-material/Close';

import {
    Alert,
    Badge,
    Box,
    Button,
    CircularProgress,
    Dialog,
    DialogContent,
    DialogTitle,
    Divider,
    IconButton,
    List,
    ListItemButton,
    ListItemIcon,
    ListItemText,
    Snackbar,
    Stack,
    Typography,
} from '@mui/material';

import {
    useCallback,
    useEffect,
    useRef,
    useState,
} from 'react';

import { useNavigate } from 'react-router-dom';

import { notificationApi } from '../../api/services';
import type {
    AppNotification,
    NotificationType,
} from '../../api/types';

import { getErrorMessage } from '../../api/client';
import { useAuth } from '../../auth/AuthContext';

// Thời gian đồng bộ thông báo: 15 giây
const POLLING_INTERVAL = 15000;

// Icon tương ứng với loại thông báo
function NotificationTypeIcon({
                                  type,
                              }: {
    type: NotificationType;
}) {
    const common = { fontSize: 'small' as const };

    switch (type) {
        case 'ORDER':
            return (
                <ShoppingBagOutlinedIcon
                    {...common}
                    color="primary"
                />
            );

        case 'ACCOUNT':
            return (
                <PersonOutlineIcon
                    {...common}
                    color="success"
                />
            );

        case 'PAYMENT':
            return (
                <PaymentsOutlinedIcon
                    {...common}
                    color="success"
                />
            );

        case 'PROMOTION':
            return (
                <LocalOfferOutlinedIcon
                    {...common}
                    color="secondary"
                />
            );

        default:
            return (
                <CampaignOutlinedIcon
                    {...common}
                    color="info"
                />
            );
    }
}

// Format ngày giờ theo tiếng Việt
function formatNotificationDate(value: string): string {
    if (!value) return '';

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return '';
    }

    return new Intl.DateTimeFormat('vi-VN', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
    }).format(date);
}

interface LoadOptions {
    showLoading?: boolean;
    showError?: boolean;
    detectNew?: boolean;
}

export default function NotificationDialog() {
    const { isAuthenticated } = useAuth();
    const navigate = useNavigate();

    const [open, setOpen] = useState(false);

    const [items, setItems] = useState<AppNotification[]>([]);
    const [unreadCount, setUnreadCount] = useState(0);

    const [loading, setLoading] = useState(false);
    const [updatingId, setUpdatingId] = useState<string | null>(null);

    const [markingAll, setMarkingAll] = useState(false);
    const [error, setError] = useState('');

    // Thông báo mới dùng để hiển thị Snackbar
    const [newNotification, setNewNotification] =
        useState<AppNotification | null>(null);

    // Lưu ID các thông báo đã biết để phát hiện thông báo mới
    const knownNotificationIds = useRef<Set<string> | null>(null);

    // Ngăn nhiều lần tải danh sách cùng lúc
    const requestInProgress = useRef(false);

    /**
     * Tải danh sách và số lượng thông báo chưa đọc.
     *
     * detectNew:
     * - Lần đầu tải: chỉ ghi nhận ID, không hiện Snackbar.
     * - Những lần tiếp theo: phát hiện thông báo mới và hiện Snackbar.
     */
    const loadNotifications = useCallback(
        async (options: LoadOptions = {}) => {
            const {
                showLoading = true,
                showError = true,
                detectNew = true,
            } = options;

            if (!isAuthenticated || requestInProgress.current) {
                return;
            }

            requestInProgress.current = true;

            if (showLoading) {
                setLoading(true);
            }

            if (showError) {
                setError('');
            }

            try {
                const [notificationData, count] = await Promise.all([
                    notificationApi.list(),
                    notificationApi.unreadCount(),
                ]);

                const notifications = Array.isArray(notificationData)
                    ? notificationData
                    : [];

                // Phát hiện thông báo mới
                const currentIds = new Set(
                    notifications.map((item) => item.id)
                );

                if (knownNotificationIds.current === null) {
                    // Khởi tạo dữ liệu ban đầu, không hiện Snackbar
                    knownNotificationIds.current = currentIds;
                } else if (detectNew) {
                    const previousIds = knownNotificationIds.current;

                    const newestNotification = notifications.find(
                        (item) => !previousIds.has(item.id)
                    );

                    if (newestNotification) {
                        setNewNotification(newestNotification);
                    }

                    knownNotificationIds.current = currentIds;
                } else {
                    knownNotificationIds.current = currentIds;
                }

                setItems(notifications);

                setUnreadCount(
                    Number.isFinite(count)
                        ? Math.max(0, count)
                        : notifications.filter((item) => !item.read).length
                );
            } catch (e) {
                console.error('Không thể đồng bộ thông báo:', e);

                if (showError) {
                    setError(
                        getErrorMessage(
                            e,
                            'Không thể tải danh sách thông báo.'
                        )
                    );
                }
            } finally {
                requestInProgress.current = false;

                if (showLoading) {
                    setLoading(false);
                }
            }
        },
        [isAuthenticated]
    );

    /**
     * Tự động đồng bộ thông báo khi người dùng đăng nhập.
     * Hoạt động trên mọi trang có AppLayout.
     */
    useEffect(() => {
        if (!isAuthenticated) {
            setItems([]);
            setUnreadCount(0);
            setOpen(false);
            setLoading(false);
            setError('');
            setNewNotification(null);

            knownNotificationIds.current = null;
            requestInProgress.current = false;

            return;
        }

        // Tải dữ liệu ban đầu
        void loadNotifications({
            showLoading: false,
            showError: false,
            detectNew: true,
        });

        // Tự động kiểm tra thông báo mới
        const timer = window.setInterval(() => {
            void loadNotifications({
                showLoading: false,
                showError: false,
                detectNew: true,
            });
        }, POLLING_INTERVAL);

        return () => {
            window.clearInterval(timer);
        };
    }, [isAuthenticated, loadNotifications]);

    // Mở Dialog
    const handleOpen = () => {
        setOpen(true);

        void loadNotifications({
            showLoading: true,
            showError: true,
            detectNew: false,
        });
    };

    // Đóng Dialog
    const handleClose = () => {
        setOpen(false);
    };

    // Đóng Snackbar
    const handleCloseSnackbar = () => {
        setNewNotification(null);
    };

    // Nhấn vào Snackbar để mở danh sách thông báo
    const handleSnackbarClick = () => {
        setNewNotification(null);
        setOpen(true);

        void loadNotifications({
            showLoading: false,
            showError: true,
            detectNew: false,
        });
    };

    // Kiểm tra URL nội bộ trước khi điều hướng
    const navigateToAction = (actionUrl?: string | null) => {
        if (
            actionUrl &&
            actionUrl.startsWith('/') &&
            !actionUrl.startsWith('//')
        ) {
            navigate(actionUrl);
        }
    };

    // Nhấn vào một thông báo
    const handleNotificationClick = async (
        item: AppNotification
    ) => {
        if (updatingId) return;

        if (!item.read) {
            setUpdatingId(item.id);
            setError('');

            try {
                await notificationApi.markAsRead(item.id);

                setItems((current) =>
                    current.map((notification) =>
                        notification.id === item.id
                            ? { ...notification, read: true }
                            : notification
                    )
                );

                setUnreadCount((count) => Math.max(0, count - 1));
            } catch (e) {
                setError(
                    getErrorMessage(
                        e,
                        'Không thể cập nhật trạng thái thông báo.'
                    )
                );

                setUpdatingId(null);
                return;
            }

            setUpdatingId(null);
        }

        setOpen(false);
        navigateToAction(item.actionUrl);
    };

    // Đánh dấu tất cả thông báo đã đọc
    const handleMarkAllAsRead = async () => {
        if (unreadCount === 0 || markingAll) {
            return;
        }

        setMarkingAll(true);
        setError('');

        try {
            await notificationApi.markAllAsRead();

            setItems((current) =>
                current.map((item) => ({
                    ...item,
                    read: true,
                }))
            );

            setUnreadCount(0);
        } catch (e) {
            setError(
                getErrorMessage(
                    e,
                    'Không thể đánh dấu tất cả đã đọc.'
                )
            );
        } finally {
            setMarkingAll(false);
        }
    };

    // Thử tải lại dữ liệu
    const handleRetry = () => {
        void loadNotifications({
            showLoading: true,
            showError: true,
            detectNew: false,
        });
    };

    // Không hiển thị khi chưa đăng nhập
    if (!isAuthenticated) {
        return null;
    }

    return (
        <>
            {/* ================= ICON THÔNG BÁO ================= */}
            <IconButton
                onClick={handleOpen}
                aria-label="Thông báo"
                aria-haspopup="dialog"
                sx={{
                    position: 'relative',
                    color: 'inherit',
                }}
            >
                <Badge
                    badgeContent={unreadCount}
                    color="error"
                    max={99}
                    overlap="circular"
                    invisible={unreadCount === 0}
                >
                    <NotificationsNoneIcon />
                </Badge>
            </IconButton>

            {/* ================= NOTIFICATION DIALOG ================= */}
            <Dialog
                open={open}
                onClose={handleClose}
                fullWidth
                maxWidth="sm"
                scroll="paper"
                aria-labelledby="notification-dialog-title"
                slotProps={{
                    paper: {
                        sx: {
                            borderRadius: {
                                xs: 2,
                                sm: 3,
                            },
                            minHeight: 300,
                            maxHeight: 'min(680px, calc(100% - 32px))',
                        },
                    },
                }}
            >
                {/* Header */}
                <DialogTitle
                    id="notification-dialog-title"
                    sx={{
                        display: 'flex',
                        alignItems: 'center',
                        justifyContent: 'space-between',
                        gap: 2,
                        pb: 1.5,
                    }}
                >
                    <Box>
                        <Typography
                            variant="h6"
                            fontWeight={700}
                        >
                            Thông báo
                        </Typography>

                        <Typography
                            variant="caption"
                            color="text.secondary"
                        >
                            Bạn có {unreadCount} thông báo chưa đọc
                        </Typography>
                    </Box>

                    <Button
                        size="small"
                        startIcon={<DoneAllIcon />}
                        onClick={() => void handleMarkAllAsRead()}
                        disabled={
                            unreadCount === 0 ||
                            markingAll ||
                            loading
                        }
                        sx={{
                            whiteSpace: 'nowrap',
                        }}
                    >
                        {markingAll
                            ? 'Đang cập nhật...'
                            : 'Đọc tất cả'}
                    </Button>
                </DialogTitle>

                <Divider />

                {/* Nội dung */}
                <DialogContent
                    sx={{
                        p: 0,
                        minHeight: 200,
                    }}
                >
                    {/* Lỗi API */}
                    {error && (
                        <Alert
                            severity="error"
                            sx={{
                                m: 2,
                            }}
                            action={
                                <Button
                                    color="inherit"
                                    size="small"
                                    onClick={handleRetry}
                                >
                                    Thử lại
                                </Button>
                            }
                        >
                            {error}
                        </Alert>
                    )}

                    {/* Loading */}
                    {loading ? (
                        <Stack
                            alignItems="center"
                            justifyContent="center"
                            spacing={1.5}
                            sx={{
                                py: 7,
                            }}
                        >
                            <CircularProgress size={28} />

                            <Typography
                                variant="body2"
                                color="text.secondary"
                            >
                                Đang tải thông báo...
                            </Typography>
                        </Stack>
                    ) : items.length === 0 ? (
                        /* Không có thông báo */
                        <Stack
                            alignItems="center"
                            justifyContent="center"
                            spacing={1.5}
                            sx={{
                                py: 7,
                                px: 3,
                            }}
                        >
                            <Box
                                sx={{
                                    width: 64,
                                    height: 64,
                                    borderRadius: '50%',
                                    bgcolor: 'action.hover',
                                    display: 'grid',
                                    placeItems: 'center',
                                }}
                            >
                                <NotificationsNoneIcon
                                    sx={{
                                        fontSize: 32,
                                        color: 'text.secondary',
                                    }}
                                />
                            </Box>

                            <Typography fontWeight={600}>
                                Bạn chưa có thông báo
                            </Typography>

                            <Typography
                                variant="body2"
                                color="text.secondary"
                                textAlign="center"
                            >
                                Những cập nhật về đơn hàng và tài khoản
                                sẽ xuất hiện tại đây.
                            </Typography>
                        </Stack>
                    ) : (
                        /* Danh sách thông báo */
                        <List disablePadding>
                            {items.map((item, index) => (
                                <Box key={item.id}>
                                    <ListItemButton
                                        onClick={() =>
                                            void handleNotificationClick(item)
                                        }
                                        disabled={
                                            updatingId !== null
                                        }
                                        alignItems="flex-start"
                                        sx={{
                                            px: 2.5,
                                            py: 2,
                                            gap: 1,

                                            bgcolor: item.read
                                                ? 'background.paper'
                                                : 'action.selected',

                                            '&:hover': {
                                                bgcolor: item.read
                                                    ? 'action.hover'
                                                    : 'action.selected',
                                            },
                                        }}
                                    >
                                        {/* Icon loại thông báo */}
                                        <ListItemIcon
                                            sx={{
                                                minWidth: 38,
                                                mt: 0.4,
                                            }}
                                        >
                                            <Box
                                                sx={{
                                                    width: 34,
                                                    height: 34,
                                                    borderRadius: '50%',
                                                    bgcolor: 'background.default',
                                                    display: 'grid',
                                                    placeItems: 'center',
                                                }}
                                            >
                                                <NotificationTypeIcon
                                                    type={item.type}
                                                />
                                            </Box>
                                        </ListItemIcon>

                                        {/* Nội dung */}
                                        <ListItemText
                                            primary={
                                                <Stack
                                                    direction="row"
                                                    alignItems="center"
                                                    spacing={1}
                                                >
                                                    <Typography
                                                        variant="subtitle2"
                                                        fontWeight={
                                                            item.read ? 500 : 700
                                                        }
                                                        sx={{
                                                            flex: 1,
                                                            minWidth: 0,
                                                            overflowWrap: 'anywhere',
                                                        }}
                                                    >
                                                        {item.title}
                                                    </Typography>

                                                    {!item.read && (
                                                        <Box
                                                            aria-label="Chưa đọc"
                                                            sx={{
                                                                width: 8,
                                                                height: 8,
                                                                flexShrink: 0,
                                                                borderRadius: '50%',
                                                                bgcolor: 'primary.main',
                                                            }}
                                                        />
                                                    )}
                                                </Stack>
                                            }
                                            secondary={
                                                <Box component="span">
                                                    <Typography
                                                        component="span"
                                                        variant="body2"
                                                        color="text.secondary"
                                                        sx={{
                                                            display: 'block',
                                                            mt: 0.5,
                                                            lineHeight: 1.5,
                                                            overflowWrap: 'anywhere',
                                                        }}
                                                    >
                                                        {item.content}
                                                    </Typography>

                                                    <Typography
                                                        component="span"
                                                        variant="caption"
                                                        color="text.disabled"
                                                        sx={{
                                                            display: 'block',
                                                            mt: 0.75,
                                                        }}
                                                    >
                                                        {formatNotificationDate(
                                                            item.createdAt
                                                        )}
                                                    </Typography>
                                                </Box>
                                            }
                                        />
                                    </ListItemButton>

                                    {index < items.length - 1 && (
                                        <Divider component="li" />
                                    )}
                                </Box>
                            ))}
                        </List>
                    )}
                </DialogContent>
            </Dialog>

            {/* ================= THÔNG BÁO MỚI (SNACKBAR) ================= */}
            <Snackbar
                open={Boolean(newNotification)}
                autoHideDuration={5000}
                anchorOrigin={{
                    vertical: 'top',
                    horizontal: 'right',
                }}
                onClose={handleCloseSnackbar}
                sx={{
                    mt: {
                        xs: 6,
                        sm: 7,
                    },
                    mx: {
                        xs: 1,
                        sm: 2,
                    },
                }}
            >
                <Alert
                    severity="info"
                    variant="filled"
                    onClick={handleSnackbarClick}
                    sx={{
                        width: '100%',
                        minWidth: {
                            xs: 'auto',
                            sm: 320,
                        },
                        maxWidth: 420,
                        cursor: 'pointer',
                        alignItems: 'flex-start',
                        boxShadow: 4,
                    }}
                    action={
                        <IconButton
                            size="small"
                            color="inherit"
                            aria-label="Đóng thông báo"
                            onClick={(event) => {
                                event.stopPropagation();
                                handleCloseSnackbar();
                            }}
                        >
                            <CloseIcon fontSize="small" />
                        </IconButton>
                    }
                >
                    <Typography
                        variant="subtitle2"
                        fontWeight={700}
                    >
                        {newNotification?.title}
                    </Typography>

                    <Typography
                        variant="body2"
                        sx={{
                            mt: 0.5,
                            overflowWrap: 'anywhere',
                        }}
                    >
                        {newNotification?.content}
                    </Typography>

                    <Typography
                        variant="caption"
                        sx={{
                            display: 'block',
                            mt: 0.75,
                            opacity: 0.8,
                        }}
                    >
                        Nhấn để xem thông báo
                    </Typography>
                </Alert>
            </Snackbar>
        </>
    );
}
