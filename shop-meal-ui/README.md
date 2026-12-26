# Shop Meal UI

Giao diện của hệ thống đặt đồ ăn nhanh `shop-meal`, gồm hai ứng dụng React + TypeScript + Vite độc lập.

| Ứng dụng | Dành cho | Cổng dev | Công nghệ chính |
|---|---|---|---|
| `web-app` | Khách hàng, nhân viên, quản trị | 5173 | React 18, MUI, Socket.IO |
| `shipment-app` | Shipper | 5174 | React 19, axios |

Mọi request API đi qua API Gateway tại `http://localhost:8888/api/v1`. Khi chạy dev, Vite proxy `/api/v1` sang địa chỉ này.

## Yêu cầu

- Node.js 22.12 trở lên và npm
- Backend đang chạy: hạ tầng (MySQL, Redis, Kafka...), discovery, API Gateway, identity-service và các service mà màn hình cần dùng

## Chạy ứng dụng

Mỗi ứng dụng có `node_modules` và `.env` riêng.

```bash
# web-app
cd web-app
npm install
cp .env.example .env
npm run dev        # http://localhost:5173

# shipment-app (mở terminal khác)
cd shipment-app
npm install
cp .env.example .env
npm run dev        # http://localhost:5174
```

## Biến môi trường

| Biến | Ý nghĩa |
|---|---|
| `VITE_API_BASE_URL` | Đường dẫn API. Giữ `/api/v1` để đi qua proxy của Vite |
| `VITE_SOCKET_URL` | Địa chỉ Socket.IO |
| `VITE_GOOGLE_CLIENT_ID` | Tùy chọn, dùng cho đăng nhập Google |
| `VITE_GOOGLE_REDIRECT_URI` | Tùy chọn, phải trùng cấu hình của identity-service |

Biến `VITE_*` được đóng gói vào mã chạy trên trình duyệt, nên không đặt mật khẩu hay secret vào đây.

## Lệnh

| Lệnh | web-app | shipment-app |
|---|---|---|
| `npm run dev` | Chạy dev | Chạy dev |
| `npm run build` | Kiểm tra kiểu và build | Kiểm tra kiểu và build |
| `npm run preview` | Xem bản build | Xem bản build |
| `npm run lint` | Không có | Kiểm tra bằng oxlint |

## web-app

Gồm thực đơn, giỏ hàng, đặt hàng (COD / PayOS), lịch sử đơn, chat và khu quản trị (`/admin`). Xem chi tiết tại [web-app/README.md](web-app/README.md).

## shipment-app

Một màn hình tại `/`:

1. Đăng nhập bằng tài khoản có vai trò `SHIPPER`.
2. Xem danh sách đơn đang chờ (tự cập nhật mỗi 5 giây) và nhận đơn.
3. Với đơn đã nhận: **Đã lấy hàng** hoặc **Trả đơn**; sau khi lấy hàng: **Đã giao** hoặc **Giao thất bại**.
4. Khi đang có đơn, ứng dụng gửi vị trí mỗi 10 giây.

| API (sau `/api/v1`) | Chức năng |
|---|---|
| `POST /identity/auth/login` | Đăng nhập |
| `GET /shipment/available` | Đơn đang chờ |
| `GET /shipment/my` | Đơn của tôi |
| `POST /shipment/{id}/accept` | Nhận đơn |
| `POST /shipment/{id}/release` | Trả đơn |
| `POST /shipment/{id}/picked-up` | Đã lấy hàng |
| `POST /shipment/{id}/delivered` | Đã giao |
| `POST /shipment/{id}/failed` | Giao thất bại |
| `PUT /shipment/location` | Gửi vị trí |

## Lỗi thường gặp

| Hiện tượng | Cách xử lý |
|---|---|
| Trang trắng, Console báo `does not provide an export named ...` | Kiểu TypeScript phải được import bằng `type`, ví dụ `import { type FormEvent } from 'react'` |
| Lỗi CORS ở shipment-app | Đặt `VITE_API_BASE_URL=/api/v1` rồi chạy lại `npm run dev` |
| 401 hoặc 403 | Đăng nhập lại; kiểm tra vai trò của tài khoản |
| 404 khi gọi `/shipment/...` | Kiểm tra route `shipment-service` ở API Gateway |
| Không lấy được vị trí | Cho phép quyền vị trí; truy cập qua `localhost` hoặc HTTPS |
| Cổng 5173/5174 đang bận | Tắt tiến trình đang dùng cổng (cấu hình bật `strictPort`) |