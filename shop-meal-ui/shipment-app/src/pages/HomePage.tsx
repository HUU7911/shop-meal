import { FormEvent, useCallback, useEffect, useState } from 'react';
import { api, AUTH_LOGOUT_EVENT, getErrorMessage, tokenStore, unwrap } from '../api/client';
import type { PageResponse } from '../api/types';

interface Delivery {
    id: number;
    orderCode: string;
    receiverName?: string;
    phone?: string;
    address: string;
    codAmount: number;
    status: string;
}

export default function HomePage() {
    const [loggedIn, setLoggedIn] = useState(!!tokenStore.get());
    const [available, setAvailable] = useState<Delivery[]>([]);
    const [current, setCurrent] = useState<Delivery>();
    const [error, setError] = useState('');

    const load = useCallback(async () => {
        try {
            const [open, mine] = await Promise.all([
                unwrap<PageResponse<Delivery>>(api.get('/shipment/available')),
                unwrap<PageResponse<Delivery>>(api.get('/shipment/my?size=50')),
            ]);
            setAvailable(open.data);
            setCurrent(mine.data.find((d) => ['ASSIGNED', 'PICKED_UP'].includes(d.status)));
        } catch (e) {
            setError(getErrorMessage(e));
        }
    }, []);

    useEffect(() => {
        const logout = () => setLoggedIn(false);
        window.addEventListener(AUTH_LOGOUT_EVENT, logout);
        return () => window.removeEventListener(AUTH_LOGOUT_EVENT, logout);
    }, []);

    useEffect(() => {
        if (!loggedIn) return;
        load();
        const timer = setInterval(load, 5000);
        return () => clearInterval(timer);
    }, [loggedIn, load]);

    // Chỉ gửi vị trí khi đang có đơn
    useEffect(() => {
        if (!loggedIn || !current) return;
        const send = () =>
            navigator.geolocation.getCurrentPosition(
                ({ coords }) =>
                    api.put('/shipment/location', { lat: coords.latitude, lng: coords.longitude })
                        .catch(() => {}),
                () => setError('Hãy cho phép trình duyệt truy cập vị trí.'),
            );
        send();
        const timer = setInterval(send, 10000);
        return () => clearInterval(timer);
    }, [loggedIn, current?.id]);

    async function login(event: FormEvent<HTMLFormElement>) {
        event.preventDefault();
        const form = Object.fromEntries(new FormData(event.currentTarget));
        try {
            const result = await unwrap<{ token: string }>(api.post('/identity/auth/login', form));
            tokenStore.set(result.token);
            setError('');
            setLoggedIn(true);
        } catch (e) {
            setError(getErrorMessage(e));
        }
    }

    async function act(id: number, action: string) {
        setError('');
        try {
            await api.post(`/shipment/${id}/${action}`);
        } catch (e) {
            setError(getErrorMessage(e));
        }
        await load();
    }

    if (!loggedIn) {
        return (
            <form onSubmit={login}>
                <h1>Đăng nhập shipper</h1>
                <input name="username" placeholder="Tài khoản" required />
                <input name="password" type="password" placeholder="Mật khẩu" required />
                <button>Đăng nhập</button>
                <p>{error}</p>
            </form>
        );
    }

    return (
        <main>
            {error && <p>{error}</p>}

            {current ? (
                <section>
                    <h2>Đơn đang giao: {current.orderCode}</h2>
                    <p>{current.receiverName} - {current.phone}</p>
                    <p>{current.address}</p>
                    <p>Thu hộ: {current.codAmount.toLocaleString('vi-VN')} đ</p>
                    {current.status === 'ASSIGNED' ? (
                        <>
                            <button onClick={() => act(current.id, 'picked-up')}>Đã lấy hàng</button>
                            <button onClick={() => act(current.id, 'release')}>Trả đơn</button>
                        </>
                    ) : (
                        <>
                            <button onClick={() => act(current.id, 'delivered')}>Đã giao</button>
                            <button onClick={() => act(current.id, 'failed')}>Giao thất bại</button>
                        </>
                    )}
                </section>
            ) : (
                <section>
                    <h2>Đơn đang chờ</h2>
                    {available.length === 0 && <p>Chưa có đơn nào.</p>}
                    {available.map((d) => (
                        <article key={d.id}>
                            <p><b>{d.orderCode}</b> - {d.address}</p>
                            <button onClick={() => act(d.id, 'accept')}>Nhận đơn</button>
                        </article>
                    ))}
                </section>
            )}
        </main>
    );
}