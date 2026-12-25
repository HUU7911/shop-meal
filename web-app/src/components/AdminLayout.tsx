import ArticleIcon from '@mui/icons-material/Article';
import CampaignIcon from '@mui/icons-material/Campaign';
import ChatIcon from '@mui/icons-material/Chat';
import CategoryIcon from '@mui/icons-material/Category';
import DashboardIcon from '@mui/icons-material/Dashboard';
import GroupIcon from '@mui/icons-material/Group';
import ImageIcon from '@mui/icons-material/Image';
import LunchDiningIcon from '@mui/icons-material/LunchDining';
import ReceiptLongIcon from '@mui/icons-material/ReceiptLong';
import StorefrontIcon from '@mui/icons-material/Storefront';
import { Avatar, Box, Button, ButtonBase, Typography } from '@mui/material';
import { Link as RouterLink, Outlet, useLocation } from 'react-router-dom';
import { useAuth } from '../auth/AuthContext';
import AuthImage from './AuthImage';

export default function AdminLayout() {
    const { isAdmin, profile } = useAuth();
    const { pathname } = useLocation();
    const name = [profile?.firstName, profile?.lastName].filter(Boolean).join(' ') || profile?.username || 'Tài khoản';

    const items = [
        { to: '/admin/dashboard', label: 'Tổng quan', icon: <DashboardIcon /> },
        { to: '/admin/orders', label: 'Đơn hàng', icon: <ReceiptLongIcon /> },
        { to: '/admin/chat', label: 'Chat hỗ trợ', icon: <ChatIcon /> },
        { to: '/admin/products', label: 'Thực đơn & Món ăn', icon: <LunchDiningIcon /> },
        { to: '/admin/categories', label: 'Danh mục', icon: <CategoryIcon /> },
        { to: '/admin/banners', label: 'Banner', icon: <ImageIcon /> },
        { to: '/admin/advertisements', label: 'Quảng cáo', icon: <CampaignIcon /> },
        ...(isAdmin
            ? [
                { to: '/admin/posts', label: 'Bài viết', icon: <ArticleIcon /> },
                { to: '/admin/users', label: 'Người dùng', icon: <GroupIcon /> },
            ]
            : []),
    ];

    return (
        <Box sx={{ display: 'flex', flexDirection: { xs: 'column', md: 'row' }, minHeight: '100vh', bgcolor: 'background.default' }}>
            <Box sx={{ width: { md: 224 }, flexShrink: 0, borderRight: { md: 1 }, borderColor: { md: 'divider' } }}>
                <Box component={RouterLink} to="/" sx={{ display: { xs: 'none', md: 'block' }, p: 1.5, borderBottom: 1, borderColor: 'divider' }}>
                    <Box component="img" src="/shop-meal-logo.webp" alt="Shop Meal" sx={{ width: '100%', height: 48, objectFit: 'contain' }} />
                </Box>
                <Box component="nav" aria-label="Quản lý cửa hàng" sx={{ display: 'flex', flexDirection: { md: 'column' }, gap: 0.5, p: 1.5, overflowX: 'auto' }}>
                    {items.map((item) => {
                        const active = pathname.startsWith(item.to);
                        return (
                            <ButtonBase
                                key={item.to}
                                component={RouterLink}
                                to={item.to}
                                aria-current={active ? 'page' : undefined}
                                sx={{
                                    justifyContent: 'flex-start', gap: 1.5, px: 1.5, py: 1.25, borderRadius: 2, flexShrink: 0,
                                    color: active ? 'primary.main' : 'text.secondary',
                                    bgcolor: active ? 'action.selected' : 'transparent',
                                    borderLeft: 3, borderColor: active ? 'secondary.main' : 'transparent',
                                    '&:hover, &.Mui-focusVisible': { bgcolor: 'action.hover' },
                                }}
                            >
                                {item.icon}
                                <Typography variant="body2" fontWeight={active ? 700 : 500} noWrap>{item.label}</Typography>
                            </ButtonBase>
                        );
                    })}
                </Box>
            </Box>
            <Box sx={{ flexGrow: 1, minWidth: 0 }}>
                <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, px: 3, py: 1.25, bgcolor: 'background.paper', borderBottom: 1, borderColor: 'divider' }}>
                    <Box sx={{ flexGrow: 1 }}>
                        <Typography fontWeight={700}>Quản trị cửa hàng</Typography>
                        <Typography variant="caption" color="text.secondary">Hệ thống quản lý Shop Meal</Typography>
                    </Box>
                    <Button component={RouterLink} to="/" variant="outlined" size="small" startIcon={<StorefrontIcon />}>Về trang bán hàng</Button>
                    <ButtonBase
                        component={RouterLink}
                        to="/profile"
                        aria-label={`Xem hồ sơ của ${name}`}
                        sx={{
                            gap: 1.5, px: 1, py: 0.5, borderRadius: 1, textAlign: 'left',
                            '&:hover, &.Mui-focusVisible': { bgcolor: 'action.hover' },
                        }}
                    >
                        <Avatar sx={{ bgcolor: 'primary.main' }}>
                            {profile?.avatar ? <AuthImage src={profile.avatar} alt={name} sx={{ width: '100%', height: '100%' }} /> : name.charAt(0).toUpperCase()}
                        </Avatar>
                        <Box sx={{ display: { xs: 'none', sm: 'block' } }}>
                            <Typography variant="body2" fontWeight={700}>{name}</Typography>
                            <Typography variant="caption" color="text.secondary">{isAdmin ? 'Quản trị viên' : 'Nhân viên'}</Typography>
                        </Box>
                    </ButtonBase>
                </Box>
                <Box component="main" sx={{ p: { xs: 1.5, sm: 3 } }}>
                    <Outlet />
                </Box>
            </Box>
        </Box>
    );
}