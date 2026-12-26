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