export interface ApiResponse<T> {
  code: number;
  message?: string;
  results?: T;
}

export interface PageResponse<T> {
  currentPage: number;
  totalPage: number;
  pageSize: number;
  totalElements: number;
  data: T[];
}

export type ProductType = 'FOOD' | 'DRINK';

export interface Category {
  name: string;
  description?: string;
}

export interface Product {
  id: string;
  name: string;
  size: string[];
  price: number[];
  images: string[];
  type: ProductType;
  position?: string;
  timeWork?: string;
  description?: string;
  categories?: Category[];
}

/** Một lựa chọn size của món: `size[i]` đi cùng `price[i]` ở backend (product-service). */
export interface SizeOption {
  size: string;
  price: number;
}

/** Khớp AddProductToCartRequest ở cart-service (POST /cart/add). */
export interface AddToCartRequest {
  productId: string;
  size: string;
  quantity?: number;
}

export interface AuthenticationResponse {
  token: string;
  authenticated: boolean;
}

export interface Profile {
  id: string;
  userId: string;
  username?: string;
  firstName?: string;
  lastName?: string;
  phoneNumber?: string;
  email?: string;
  address?: string;
  avatar?: string;
  dob?: string | null; // yyyy-MM-dd
}

export interface ProfileUpdateRequest {
  username?: string;
  firstName?: string;
  lastName?: string;
  phoneNumber?: string;
  email?: string;
  address?: string;
  avatar?: string;
  dob?: string | null;
}

export interface Role {
  name: string;
  description?: string;
}

export interface User {
  id: string;
  username: string;
  firstName?: string;
  lastName?: string;
  email?: string;
  birthday?: string | null;
  roles?: Role[];
}

export interface UserCreationRequest {
  username: string;
  password: string;
  firstName: string;
  lastName: string;
  email: string;
  birthday?: string | null;
}

export interface CartItem {
  id: string;
  productId: string;
  productName: string;
  size?: string;
  price: number;
  image?: string;
  quantity: number;
}

export interface Cart {
  id?: string | null;
  userId: string;
  items: CartItem[];
  totalPrice: number;
}

export type OrderStatus = 'PENDING' | 'CONFIRMED' | 'PROCESSING' | 'COMPLETED' | 'CANCELLED';
export type PaymentMethod = 'COD' | 'PAYOS';
export type PaymentStatus = 'UNPAID' | 'PAID';

export interface OrderItem {
  id: string;
  productId: string;
  productName: string;
  image?: string;
  unitPrice: number;
  quantity: number;
  subTotal: number;
}

export interface Order {
  id: string;
  orderCode: string;
  userId: string;
  receiverName: string;
  phone: string;
  address: string;
  note?: string;
  status: OrderStatus;
  paymentMethod: PaymentMethod;
  paymentStatus: PaymentStatus;
  totalAmount: number;
  createdAt: string;
  items: OrderItem[];
  checkoutUrl?: string;
}

export interface Dashboard {
  paidRevenue: number;
  paidOrders: number;
  todayOrders: number;
  pendingOrders: number;
  completedOrders: number;
  hours: { hour: number; orders: number; revenue: number }[];
  topItems: { productId: string; name: string; quantity: number }[];
  latestOrders: Order[];
}

export interface CreateOrderRequest {
  receiverName: string;
  phone: string;
  address: string;
  note?: string;
  paymentMethod: PaymentMethod;
}

/** Món cần mua ngay (khớp FoodOrderRequest ở order-service). Giá chỉ để server đối chiếu, tổng tiền do server tính. */
export interface FoodOrderRequest {
  productId: string;
  quantity: number;
  size: string;
  price?: number;
  images?: string;
}

/** Body của POST /order/buyNow/create: một request duy nhất gồm thông tin giao hàng + món mua. */
export interface BuyNowRequest {
  receiverName: string;
  phone: string;
  address: string;
  note?: string;
  paymentMethod: PaymentMethod;
  foodRequest: FoodOrderRequest;
}

/** post-service: GET /banner/getAll. `url` là ảnh do file-service phục vụ (cần Bearer token). */
export interface Advertisement {
  id: string;
  userId: string;
  url: string;
}

export interface Banner {
  id: string;
  url: string;
}

export interface PostArticle {
  id: string;
  userId: string;
  userName?: string;
  postTitle: string;
  postContent: string;
  imageUrl?: string;
  created?: string;
  createdDate?: string;
  modifiedDate?: string;
}

export interface PostForProduct {
  id: string;
  userId: string;
  productId: string;
  productName?: string;
  postTitle: string;
  postContent: string;
  createdDate?: string;
  modifiedDate?: string;
}
