import { Alert, Box, Button, Pagination, Paper, Stack, Typography } from '@mui/material';
import { useCallback, useEffect, useRef, useState } from 'react';
import { getErrorMessage } from '../../api/client';
import { adApi } from '../../api/services';
import type { Advertisement } from '../../api/types';
import { useAuth } from '../../auth/AuthContext';
import AuthImage from '../../components/AuthImage';
import { useNotify } from '../../context/NotifyContext';

// STAFF xoá được quảng cáo của mình, ADMIN xoá được mọi quảng cáo.
export default function AdminAdvertisements() {
    const { isAdmin, info } = useAuth();
    const notify = useNotify();
    const fileRef = useRef<HTMLInputElement>(null);
    const [ads, setAds] = useState<Advertisement[]>([]);
    const [page, setPage] = useState(1);
    const [totalPage, setTotalPage] = useState(1);
    const [error, setError] = useState('');
    const [busy, setBusy] = useState(false);

    const load = useCallback(async () => {
        try {
            setError('');
            const res = await adApi.list(page, 12);
            // Vừa xoá mục cuối của trang cuối thì lùi một trang
            if (page > 1 && res.data.length === 0) return setPage(page - 1);
            setAds(res.data);
            setTotalPage(res.totalPage);
        } catch (e) {
            setError(getErrorMessage(e));
        }
    }, [page]);

    useEffect(() => {
        void load();
    }, [load]);

    const run = async (action: () => Promise<unknown>, done: string) => {
        setBusy(true);
        try {
            await action();
            notify(done);
            await load();
        } catch (e) {
            notify(getErrorMessage(e), 'error');
        } finally {
            setBusy(false);
        }
    };

    const remove = (ad: Advertisement) => {
        if (!window.confirm('Xoá quảng cáo này?')) return;
        const mine = ad.userId === info?.userId;
        void run(() => (mine ? adApi.removeMine(ad.id) : adApi.remove(ad.id)), 'Đã xoá quảng cáo.');
    };

    return (
        <Box>
            <Stack direction="row" justifyContent="space-between" alignItems="center" sx={{ mb: 2 }}>
                <Typography variant="h5">Quảng cáo</Typography>
                <Button variant="contained" disabled={busy} onClick={() => fileRef.current?.click()}>
                    {busy ? 'Đang xử lý…' : 'Tải quảng cáo lên'}
                </Button>
                <input
                    ref={fileRef}
                    type="file"
                    accept="image/*"
                    hidden
                    onChange={(e) => {
                        const file = e.target.files?.[0];
                        e.target.value = '';
                        if (file) void run(() => adApi.create(file), 'Đã tải quảng cáo lên.');
                    }}
                />
            </Stack>
            <Typography variant="body2" color="text.secondary" sx={{ mb: 2 }}>
                Hiển thị bên cạnh banner ở trang chủ. Nên dùng ảnh dọc, tỉ lệ 3:4 (ví dụ 720 × 960).
            </Typography>
            {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
            <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: 'repeat(auto-fill, minmax(200px, 1fr))' }}>
                {ads.map((ad) => (
                    <Paper key={ad.id} variant="outlined" sx={{ overflow: 'hidden' }}>
                        <AuthImage src={ad.url} alt="Quảng cáo" sx={{ width: '100%', aspectRatio: '3 / 4' }} />
                        {(isAdmin || ad.userId === info?.userId) && (
                            <Button fullWidth color="error" disabled={busy} onClick={() => remove(ad)}>
                                Xoá
                            </Button>
                        )}
                    </Paper>
                ))}
            </Box>
            {!error && ads.length === 0 && (
                <Typography color="text.secondary" align="center" sx={{ py: 6 }}>Chưa có quảng cáo nào.</Typography>
            )}
            {totalPage > 1 && (
                <Stack alignItems="center" sx={{ mt: 3 }}>
                    <Pagination count={totalPage} page={page} onChange={(_, v) => setPage(v)} />
                </Stack>
            )}
        </Box>
    );
}
