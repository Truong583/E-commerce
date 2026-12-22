import { cookies, headers } from 'next/headers';

export const ACCESS_TOKEN_COOKIE = 'prostore_access_token';
export const REFRESH_TOKEN_COOKIE = 'prostore_refresh_token';
export const PAYMENT_METHOD_COOKIE = 'prostore_payment_method';
export const REFRESHED_ACCESS_TOKEN_HEADER = 'x-refreshed-access-token';

export const ACCESS_TOKEN_MAX_AGE_SECONDS = 900;
export const REFRESH_TOKEN_MAX_AGE_SECONDS = 60 * 60 * 24 * 7;

export function getBackendBaseUrl(): string {
  const raw =
    process.env.BACKEND_API_URL ||
    process.env.NEXT_PUBLIC_BACKEND_API_URL ||
    'http://127.0.0.1:8080';
  return raw.replace(/\/+$/, '');
}

export interface ApiErrorPayload {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  fieldErrors?: Record<string, string> | null;
}

export class BackendApiError extends Error {
  status: number;
  fieldErrors: Record<string, string> | null;
  path?: string;

  constructor(
    message: string,
    status: number,
    fieldErrors: Record<string, string> | null = null,
    path?: string
  ) {
    super(message);
    this.name = 'BackendApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.path = path;
  }
}

export interface BackendAuthUser {
  id: number;
  email: string;
  firstName: string;
  lastName: string;
  role: 'CUSTOMER' | 'ADMIN' | string;
}

export interface BackendAuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresIn: number;
  user: BackendAuthUser;
}

export interface BackendUserResponse {
  id: number;
  firstName: string;
  lastName: string;
  email: string;
  phone: string | null;
  role: 'CUSTOMER' | 'ADMIN' | string;
  active: boolean;
  createdAt: string;
}

export interface BackendAddressResponse {
  id: number;
  userId: number;
  fullName: string;
  street: string;
  city: string;
  postalCode: string;
  country: string;
  isDefault: boolean;
  createdAt: string;
}

export interface BackendCategoryResponse {
  id: number;
  name: string;
  slug: string;
  description: string | null;
  productCount: number;
}

export interface BackendProductResponse {
  id: number;
  categoryId: number;
  categoryName: string;
  productType: 'DIRECT' | 'AFFILIATE' | string;
  name: string;
  slug: string;
  brand: string;
  description: string;
  price: number | string;
  stockQuantity: number;
  imageUrl: string;
  images: string[] | null;
  rating: number | string | null;
  numReviews: number;
  isFeatured: boolean;
  merchant: string | null;
  affiliateUrl: string | null;
  highlightTag: string | null;
  active: boolean;
}

export interface BackendPageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface BackendCartItemResponse {
  itemId: number;
  productId: number;
  productName: string;
  productSlug: string;
  imageUrl: string;
  quantity: number;
  unitPrice: number | string;
  subtotal: number | string;
}

export interface BackendCartResponse {
  cartId: number | null;
  items: BackendCartItemResponse[];
  itemsPrice: number | string;
  shippingPrice: number | string;
  taxPrice: number | string;
  totalPrice: number | string;
}

export interface BackendOrderItemResponse {
  id: number;
  productId: number;
  productName: string;
  productSlug: string;
  imageUrl: string;
  quantity: number;
  unitPrice: number | string;
  subtotal: number | string;
}

export interface BackendOrderResponse {
  id: number;
  status: string;
  paymentMethod: string;
  itemsPrice: number | string;
  shippingPrice: number | string;
  taxPrice: number | string;
  totalPrice: number | string;
  isPaid: boolean;
  paidAt: string | null;
  isDelivered: boolean;
  deliveredAt: string | null;
  createdAt: string;
  items: BackendOrderItemResponse[];
  customerName: string | null;
  customerEmail: string | null;
  shippingAddress: BackendAddressResponse | null;
}

export interface BackendDailyRevenueItem {
  date: string;
  orderCount: number;
  paidOrderCount: number;
  grossRevenue: number | string;
  paidRevenue: number | string;
}

export interface BackendRevenueReportResponse {
  from: string;
  to: string;
  totalOrders: number;
  paidOrders: number;
  grossRevenue: number | string;
  paidRevenue: number | string;
  averageOrderValue: number | string;
  dailyBreakdown: BackendDailyRevenueItem[];
}

export interface BackendFetchOptions {
  method?: string;
  body?: unknown;
  auth?: boolean;
  accessTokenOverride?: string;
  cache?: RequestCache;
  revalidate?: number;
  headers?: Record<string, string>;
}

async function tryRefreshTokens(
  refreshToken: string
): Promise<BackendAuthResponse | null> {
  try {
    const res = await fetch(`${getBackendBaseUrl()}/api/auth/refresh`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ refreshToken }),
      cache: 'no-store',
    });
    if (!res.ok) return null;
    const data = (await res.json()) as BackendAuthResponse;
    if (!data?.accessToken || !data?.refreshToken) return null;
    return data;
  } catch {
    return null;
  }
}

async function persistRefreshedCookies(auth: BackendAuthResponse): Promise<void> {
  try {
    const cookieStore = await cookies();
    const isProd = process.env.NODE_ENV === 'production';
    cookieStore.set(ACCESS_TOKEN_COOKIE, auth.accessToken, {
      httpOnly: true,
      sameSite: 'lax',
      secure: isProd,
      path: '/',
      maxAge: auth.expiresIn || ACCESS_TOKEN_MAX_AGE_SECONDS,
    });
    cookieStore.set(REFRESH_TOKEN_COOKIE, auth.refreshToken, {
      httpOnly: true,
      sameSite: 'lax',
      secure: isProd,
      path: '/',
      maxAge: REFRESH_TOKEN_MAX_AGE_SECONDS,
    });
  } catch {
    // Next.js Server Components cannot mutate cookies; middleware handles rotation on navigation.
  }
}

async function parseErrorResponse(res: Response, path: string): Promise<BackendApiError> {
  let payload: ApiErrorPayload | null = null;
  try {
    payload = (await res.json()) as ApiErrorPayload;
  } catch {
    payload = null;
  }
  const message =
    payload?.message ||
    payload?.error ||
    `Request failed with status ${res.status}`;
  return new BackendApiError(
    message,
    res.status,
    payload?.fieldErrors ?? null,
    payload?.path ?? path
  );
}

export async function backendFetch<T>(
  path: string,
  options: BackendFetchOptions = {}
): Promise<T> {
  const {
    method = 'GET',
    body,
    auth = false,
    accessTokenOverride,
    cache,
    revalidate,
    headers: extraHeaders,
  } = options;

  const url = `${getBackendBaseUrl()}${path.startsWith('/') ? path : `/${path}`}`;
  let accessToken = accessTokenOverride;
  let refreshToken: string | undefined;

  if (auth) {
    const [headerStore, cookieStore] = await Promise.all([
      headers(),
      cookies(),
    ]);
    accessToken =
      accessToken ||
      headerStore.get(REFRESHED_ACCESS_TOKEN_HEADER) ||
      cookieStore.get(ACCESS_TOKEN_COOKIE)?.value;
    refreshToken = cookieStore.get(REFRESH_TOKEN_COOKIE)?.value;

    if (!accessToken && refreshToken) {
      const refreshed = await tryRefreshTokens(refreshToken);
      if (refreshed) {
        accessToken = refreshed.accessToken;
        refreshToken = refreshed.refreshToken;
        await persistRefreshedCookies(refreshed);
      }
    }

    if (!accessToken) {
      throw new BackendApiError('User not authenticated', 401, null, path);
    }
  }

  const doRequest = (token?: string) => {
    const reqHeaders: Record<string, string> = {
      Accept: 'application/json',
      ...(extraHeaders ?? {}),
    };
    if (body !== undefined) {
      reqHeaders['Content-Type'] = 'application/json';
    }
    if (token) {
      reqHeaders.Authorization = `Bearer ${token}`;
    }

    const fetchInit: RequestInit & { next?: { revalidate: number } } = {
      method,
      headers: reqHeaders,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    };

    if (cache) {
      fetchInit.cache = cache;
    } else if (auth) {
      fetchInit.cache = 'no-store';
    } else if (revalidate !== undefined) {
      fetchInit.next = { revalidate };
    } else {
      fetchInit.cache = 'no-store';
    }

    return fetch(url, fetchInit);
  };

  let res = await doRequest(accessToken);

  if (auth && res.status === 401 && refreshToken && !accessTokenOverride) {
    const refreshed = await tryRefreshTokens(refreshToken);
    if (refreshed) {
      await persistRefreshedCookies(refreshed);
      res = await doRequest(refreshed.accessToken);
    }
  }

  if (!res.ok) {
    throw await parseErrorResponse(res, path);
  }

  if (res.status === 204) {
    return undefined as T;
  }

  const text = await res.text();
  if (!text) {
    return undefined as T;
  }
  return JSON.parse(text) as T;
}

