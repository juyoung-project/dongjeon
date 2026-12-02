export interface ApiResponseBody<T> {
  timestamp: string;
  status: string;
  code?: string;
  message?: string;
  data?: T;
}

export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}
