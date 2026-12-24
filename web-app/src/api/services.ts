import { api, unwrap } from './client';
import type {
	AddToCartRequest,
	AuthenticationResponse,
	Advertisement,
	Dashboard,
	Banner,
	BuyNowRequest,
	Cart,
	Category,
	CreateOrderRequest,
	Order,
	OrderStatus,
	PageResponse,
	PostArticle,
	PostForProduct,
	Product,
	ProductType,
	Profile,
	ProfileUpdateRequest,
	User,
	UserCreationRequest,
} from './types';

// ---------------- identity-service ----------------
export const authApi = {
	login: (username: string, password: string) =>
		unwrap<AuthenticationResponse>(api.post('/identity/auth/login', { username, password })),
	logout: (token: string) => api.post('/identity/auth/logout', { token }),
	googleExchange: (code: string) =>
		unwrap<AuthenticationResponse>(api.post('/identity/auth/outbound/identity', null, { params: { code } })),
	forgotPassword: (email: string) => api.post('/identity/auth/forgot-password', { email }),
	verifyOtp: (email: string, otp: string) =>
		unwrap<{ resetToken: string }>(api.post('/identity/auth/verify-otp', { email, otp })),
	resetPassword: (resetToken: string, newPassword: string) =>
		api.post('/identity/auth/reset-password', { resetToken, newPassword }),
	register: (body: UserCreationRequest) => unwrap<User>(api.post('/identity/users/create', body)),
};

export const userApi = {
	list: (page = 1, size = 10) =>
		unwrap<PageResponse<User>>(api.get('/identity/users', { params: { page, size } })),
	createStaff: (body: UserCreationRequest) =>
		unwrap<User>(api.post('/identity/internal/users/create', body)),
};

// ---------------- profile-service ----------------
export const profileApi = {
	me: () => unwrap<Profile>(api.get('/profile/my-profile')),
	update: (body: ProfileUpdateRequest) => unwrap<Profile>(api.put('/profile/update', body)),
	uploadAvatar: (file: File) => {
		const form = new FormData();
		form.append('file', file);
		return unwrap<Profile>(api.post('/profile/update/avatar', form));
	},
};

// ---------------- product-service ----------------
export interface FoodPayload {
	name: string;
	size: string[];
	price: number[];
	type: ProductType;
	position?: string;
	timeWork?: string;
	categories: string[];
}

// Danh mục ít thay đổi và được nhiều component cùng cần (sidebar, trang chủ):
// dùng chung một request đang chạy + cache ngắn hạn để tránh gọi trùng.
const CATEGORIES_TTL_MS = 60_000;
let categoriesCache: { at: number; promise: Promise<Category[]> } | null = null;

const fetchCategories = (): Promise<Category[]> => {
	const now = Date.now();
	if (categoriesCache && now - categoriesCache.at < CATEGORIES_TTL_MS) return categoriesCache.promise;
	const entry = { at: now, promise: unwrap<Category[]>(api.get('/product/category')) };
	categoriesCache = entry;
	// Lỗi (ví dụ khách chưa đăng nhập bị 401) không được giữ lại trong cache
	entry.promise.catch(() => {
		if (categoriesCache === entry) categoriesCache = null;
	});
	return entry.promise;
};

export const invalidateCategories = () => {
	categoriesCache = null;
};

/** Dự phòng khi không gọi được chi tiết một món: duyệt danh sách công khai để tìm theo id. */
const findProductInCatalog = async (id: string): Promise<Product | null> => {
	for (let page = 1; page <= 10; page++) {
		const res = await unwrap<PageResponse<Product>>(api.get('/product/food', { params: { page, size: 100 } }));
		const hit = res.data.find((p) => p.id === id);
		if (hit) return hit;
		if (page >= res.totalPage) break;
	}
	return null;
};

export const productApi = {
	get: async (id: string): Promise<Product | null> => {
		try {
			const p = await unwrap<Product>(api.get(`/product/food/${encodeURIComponent(id)}`));
			if (p && p.id) return p;
		} catch {
			/* chuyển sang tìm trong danh sách */
		}
		return findProductInCatalog(id);
	},
	list: (page: number, size: number) =>
		unwrap<PageResponse<Product>>(api.get('/product/food', { params: { page, size } })),
	categories: fetchCategories,
	createCategory: (body: Category) =>
		unwrap<Category>(api.post('/product/category/create', body)).finally(invalidateCategories),
	deleteCategory: (name: string) =>
		api.delete(`/product/category/delete/${encodeURIComponent(name)}`).finally(invalidateCategories),
	/**
	 * Gửi multipart gồm 2 phần: `food` (JSON) và `file` (ảnh).
	 * Backend cần nhận bằng @RequestPart("food") FoodRequest + @RequestPart("file") MultipartFile.
	 */
	createFood: (
		food: FoodPayload,
		file: File,
	) => {
		const form = new FormData();
		form.append('food', new Blob([JSON.stringify(food)], { type: 'application/json' }));
		form.append('file', file);
		return unwrap<Product>(api.post('/product/food/create', form));
	},
	deleteFood: (id: string) => api.delete(`/product/food/delete/${id}`),
	/**
	 * PUT /food/update/{id} (multipart: `food` JSON + `file`).
	 * product-service luôn upload lại ảnh khi cập nhật (file không thể bỏ trống dù khai báo required=false),
	 * và FoodUpdateRequest ghi đè mọi trường -> phải gửi đủ tên, giá, loại, vị trí, giờ bán, danh mục.
	 */
	updateFood: (
		id: string,
		food: FoodPayload,
		file: File,
	) => {
		const form = new FormData();
		form.append('food', new Blob([JSON.stringify(food)], { type: 'application/json' }));
		form.append('file', file);
		return unwrap<Product>(api.put(`/product/food/update/${id}`, form));
	},
};

// ---------------- post-service (banner) ----------------
// Gateway chỉ cho khách xem /post/** khi có token, nên banner chỉ tải được sau khi đăng nhập.
export interface CreatePostRequest {
	postTitle: string;
	postContent: string;
}

/** Khớp PostUpdateRequest của backend (cùng các field với PostRequest). */
export interface UpdatePostRequest extends CreatePostRequest {
	imageUrl?: string;
}

export const postApi = {
	/** GET /post/my-posts — bài viết của chính người dùng đăng nhập. */
	myPosts: (page = 1, size = 5) =>
		unwrap<PageResponse<PostArticle>>(api.get('/post/my-posts', { params: { page, size } })),

	/** PUT /post/update/my-post/{id} — sửa bài viết của chính mình (JSON). */
	update: (id: string, request: UpdatePostRequest) =>
		unwrap<PostArticle>(api.put(`/post/update/my-post/${id}`, request)),

	list: (page = 1, size = 9) =>
		unwrap<PageResponse<PostArticle>>(
			api.get('/post/getAllPost', { params: { page, size } })
		),

	/**
	 * POST /post/create (multipart): phần `request` (JSON) + phần `file` (ảnh, bắt buộc).
	 * post-service upload ảnh qua file-service rồi lưu imageUrl vào bài viết.
	 */
	create: (request: CreatePostRequest, file: File) => {
		const form = new FormData();
		form.append('request', new Blob([JSON.stringify(request)], { type: 'application/json' }));
		form.append('file', file);
		return unwrap<PostArticle>(api.post('/post/create', form));
	},

	/** POST /post/product/create?Id={productId} — bài viết gắn với món ăn (JSON, không có ảnh). */
	createForProduct: (productId: string, request: CreatePostRequest) =>
		unwrap<PostForProduct>(api.post('/post/product/create', request, { params: { Id: productId } })),

	/** GET /post/getPostForProduct — backend trả về bài của mọi món, nên lọc theo productId ở client. */
	listForProduct: async (productId?: string) => {
		const res = await unwrap<PageResponse<PostForProduct>>(
			api.get('/post/getPostForProduct', { params: { productId, page: 1, size: 50 } }),
		);
		return res?.data ?? [];
	},
};

export const bannerApi = {
	list: () => unwrap<Banner[]>(api.get('/post/banner/getAll')),
	/** STAFF/ADMIN: gửi multipart với phần `file`. */
	create: (file: File) => {
		const form = new FormData();
		form.append('file', file);
		return unwrap<Banner>(api.post('/post/banner/create', form));
	},
	/** Chỉ ADMIN (BannerService.deleteBanner có @PreAuthorize). */
	remove: (id: string) => api.delete(`/post/banner/delete/${id}`),
};

// ---------------- advertisement (post-service) ----------------
export const adApi = {
	list: (page = 1, size = 10) =>
		unwrap<PageResponse<Advertisement>>(api.get('/post/advertisements', { params: { page, size } })),
	create: (file: File) => {
		const form = new FormData();
		form.append('file', file);
		return unwrap<Advertisement>(api.post('/post/advertisements', form));
	},
	/** Chỉ ADMIN. */
	remove: (id: string) => api.delete(`/post/advertisements/${id}`),
	/** STAFF/ADMIN xoá quảng cáo do chính mình tải lên. */
	removeMine: (id: string) => api.delete(`/post/advertisements/my/${id}`),
};

// ---------------- search-service ----------------
export type SortOption = 'RELEVANCE' | 'PRICE_ASC' | 'PRICE_DESC';

export interface SearchParams {
	keyword?: string;
	category?: string;
	type?: ProductType;
	minPrice?: number;
	maxPrice?: number;
	sort?: SortOption;
	page: number; // 0-based
	size: number;
}

export const searchApi = {
	products: (params: SearchParams) =>
		unwrap<PageResponse<Product>>(api.get('/search/product', { params })),
};

// ---------------- cart-service ----------------
export const cartApi = {
	get: () => unwrap<Cart>(api.get('/cart/my-cart')),
	add: (body: AddToCartRequest) => unwrap<Cart>(api.post('/cart/add', body)),
	increase: (itemId: string) => unwrap<Cart>(api.patch(`/cart/items/${itemId}/increase`)),
	decrease: (itemId: string) => unwrap<Cart>(api.patch(`/cart/items/${itemId}/decrease`)),
	remove: (itemId: string) => unwrap<Cart>(api.delete(`/cart/items/${itemId}`)),
	clear: () => unwrap<void>(api.delete('/cart/clear-my-cart')),
};

// ---------------- order-service ----------------
export const orderApi = {
	create: (body: CreateOrderRequest) => unwrap<Order>(api.post('/order/create', body)),
	buyNow: (body: BuyNowRequest) => unwrap<Order>(api.post('/order/buyNow/create', body)),
	mine: (page: number, size: number) =>
		unwrap<PageResponse<Order>>(api.get('/order/my-orders', { params: { page, size } })),
	get: (id: string) => unwrap<Order>(api.get(`/order/${id}`)),
	cancel: (id: string) => unwrap<Order>(api.patch(`/order/${id}/cancel`)),
	adminDashboard: () => unwrap<Dashboard>(api.get('/order/admin/dashboard')),
	adminList: (page: number, size: number, status?: OrderStatus) =>
		unwrap<PageResponse<Order>>(api.get('/order/admin', { params: { page, size, status } })),
	adminUpdateStatus: (id: string, status: OrderStatus) =>
		unwrap<Order>(api.patch(`/order/admin/${id}/status`, { status })),
	adminConfirmPayment: (id: string) => unwrap<Order>(api.patch(`/order/admin/${id}/confirm-payment`)),
};