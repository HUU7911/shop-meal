import { Alert, Box, Button, Chip, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TableRow, Typography } from '@mui/material';
import { useCallback, useEffect, useState } from 'react';
import { Link as RouterLink } from 'react-router-dom';
import { getErrorMessage } from '../../api/client';
import { orderApi } from '../../api/services';
import type { Dashboard } from '../../api/types';
import OrderStatusChip from '../../components/OrderStatusChip';

const money = (v: number) => `${Number(v).toLocaleString('vi-VN')} ₫`;
const card = { p: 2, borderRadius: 4 } as const;
const ORANGE = '#E8833A';
const GREEN = '#3DA574';

function Chart({ hours }: { hours: Dashboard['hours'] }) {
    const x = (i: number) => 30 + (i * 940) / Math.max(1, hours.length - 1);
    const line = (values: number[], color: string, unit: (v: number) => string) => {
        const max = Math.max(1, ...values);
        const y = (v: number) => 230 - (v / max) * 200;
        return (
            <g fill={color}>
                <polyline fill="none" stroke={color} strokeWidth="3" points={values.map((v, i) => `${x(i)},${y(v)}`).join(' ')} />
                {values.map((v, i) => (
                    <circle key={i} cx={x(i)} cy={y(v)} r="5">
                        <title>{`${hours[i].hour}:00: ${unit(v)}`}</title>
                    </circle>
                ))}
            </g>
        );
    };
    return (
        <>
            <Box component="svg" viewBox="0 0 1000 270" role="img" aria-label="Doanh thu và đơn hàng theo giờ" sx={{ width: '100%', display: 'block' }}>
                {[30, 97, 164, 230].map((y) => (
                    <line key={y} x1="30" x2="970" y1={y} y2={y} stroke="#D8E0D6" strokeDasharray="6 6" />
                ))}
                {line(hours.map((h) => Number(h.revenue)), ORANGE, money)}
                {line(hours.map((h) => h.orders), GREEN, (v) => `${v} đơn`)}
                {hours.map((h, i) => i % 2 === 0 && (
                    <text key={h.hour} x={x(i)} y="260" textAnchor="middle" fontSize="14" fill="#52645B">{h.hour}:00</text>
                ))}
            </Box>
            <Stack direction="row" justifyContent="center" spacing={3}>
                <Typography variant="caption" color={ORANGE}>● Doanh thu đã thanh toán</Typography>
                <Typography variant="caption" color={GREEN}>● Số đơn hàng</Typography>
            </Stack>
        </>
    );
}

export default function AdminDashboard() {
    const [data, setData] = useState<Dashboard>();
    const [updatedAt, setUpdatedAt] = useState('');
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);

    const load = useCallback(async () => {
        setLoading(true);
        try {
            setData(await orderApi.adminDashboard());
            setUpdatedAt(new Date().toLocaleTimeString('vi-VN'));
            setError('');
        } catch (e) {
            setError(getErrorMessage(e));
        } finally {
            setLoading(false);
        }
    }, []);

    useEffect(() => {
        void load();
    }, [load]);

    const stats = data && [
        ['Doanh thu đã thanh toán hôm nay', money(data.paidRevenue), `${data.paidOrders} đơn đã thanh toán`],
        ['Đơn hàng hôm nay', `${data.todayOrders} đơn`, 'Tổng đơn được tạo hôm nay'],
        ['Đơn chờ xác nhận', `${data.pendingOrders} đơn`, 'Đang chờ nhân viên xử lý'],
        ['Đơn đã hoàn thành', `${data.completedOrders} đơn`, 'Tổng đơn hoàn thành toàn hệ thống'],
    ];

    return (
        <Stack spacing={2}>
            <Stack direction="row" justifyContent="space-between" alignItems="center" flexWrap="wrap" gap={2}>
                <Box>
                    <Typography variant="h5">Tổng quan cửa hàng</Typography>
                    <Typography variant="body2" color="text.secondary">Dữ liệu thống kê thực tế từ hệ thống Shop Meal</Typography>
                    {updatedAt && <Typography variant="caption" color="text.secondary">Cập nhật lần cuối: {updatedAt}</Typography>}
                </Box>
                <Button variant="outlined" disabled={loading} onClick={load}>{loading ? 'Đang tải…' : 'Làm mới dữ liệu'}</Button>
            </Stack>
            {error && <Alert severity="error">{error}</Alert>}
            {data && stats && (
                <>
                    <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', sm: '1fr 1fr', lg: 'repeat(4, 1fr)' } }}>
                        {stats.map(([label, value, note]) => (
                            <Paper key={label} variant="outlined" sx={card}>
                                <Typography variant="body2" color="text.secondary">{label}</Typography>
                                <Typography variant="h5" sx={{ my: 1 }}>{value}</Typography>
                                <Typography variant="caption" color="text.secondary">{note}</Typography>
                            </Paper>
                        ))}
                    </Box>
                    <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: 'minmax(0, 1fr)', lg: 'minmax(0, 2fr) minmax(0, 1fr)' } }}>
                        <Paper variant="outlined" sx={card}>
                            <Typography fontWeight={700} sx={{ mb: 2 }}>Doanh thu và đơn hàng theo giờ hôm nay</Typography>
                            <Chart hours={data.hours} />
                        </Paper>
                        <Paper variant="outlined" sx={card}>
                            <Typography fontWeight={700} sx={{ mb: 2 }}>Món bán chạy hôm nay</Typography>
                            {data.topItems.length === 0 && <Typography variant="body2" color="text.secondary">Chưa có dữ liệu bán hàng hôm nay.</Typography>}
                            {data.topItems.map((t) => (
                                <Stack key={t.productId} direction="row" justifyContent="space-between" gap={2} sx={{ py: 1 }}>
                                    <Typography variant="body2">{t.name}</Typography>
                                    <Typography variant="body2" fontWeight={700} noWrap>{t.quantity} phần</Typography>
                                </Stack>
                            ))}
                        </Paper>
                    </Box>
                    <Paper variant="outlined" sx={card}>
                        <Stack direction="row" justifyContent="space-between" alignItems="center">
                            <Typography fontWeight={700}>Đơn hàng mới nhất hôm nay</Typography>
                            <Button component={RouterLink} to="/admin/orders">Xem tất cả</Button>
                        </Stack>
                        <TableContainer>
                            <Table size="small">
                                <TableHead>
                                    <TableRow>
                                        {['Mã đơn', 'Người nhận', 'Thời gian', 'Tổng tiền', 'Thanh toán', 'Trạng thái'].map((h) => <TableCell key={h}>{h}</TableCell>)}
                                    </TableRow>
                                </TableHead>
                                <TableBody>
                                    {data.latestOrders.map((o) => (
                                        <TableRow key={o.id}>
                                            <TableCell>#{o.orderCode}</TableCell>
                                            <TableCell>{o.receiverName}<br />{o.phone}</TableCell>
                                            <TableCell>{new Date(o.createdAt).toLocaleString('vi-VN')}</TableCell>
                                            <TableCell>{money(o.totalAmount)}</TableCell>
                                            <TableCell>
                                                <Chip size="small" color={o.paymentStatus === 'PAID' ? 'success' : 'warning'} label={o.paymentStatus === 'PAID' ? 'Đã thanh toán' : 'Chưa thanh toán'} />
                                            </TableCell>
                                            <TableCell><OrderStatusChip status={o.status} /></TableCell>
                                        </TableRow>
                                    ))}
                                </TableBody>
                            </Table>
                        </TableContainer>
                        {data.latestOrders.length === 0 && <Typography variant="body2" color="text.secondary" sx={{ pt: 2 }}>Hôm nay chưa có đơn hàng.</Typography>}
                    </Paper>
                </>
            )}
        </Stack>
    );
}
