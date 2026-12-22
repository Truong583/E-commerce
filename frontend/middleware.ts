import { NextRequest, NextResponse } from 'next/server';

const ACCESS_TOKEN_COOKIE = 'prostore_access_token';
const REFRESH_TOKEN_COOKIE = 'prostore_refresh_token';
const REFRESHED_ACCESS_TOKEN_HEADER = 'x-refreshed-access-token';
const ACCESS_TOKEN_MAX_AGE_SECONDS = 900;
const REFRESH_TOKEN_MAX_AGE_SECONDS = 60 * 60 * 24 * 7;

const PROTECTED_PATHS = [
  '/shipping-address',
  '/payment-method',
  '/place-order',
  '/profile',
  '/user',
  '/order',
  '/admin',
];

const AUTH_PATHS = ['/sign-in', '/sign-up'];

type JwtPayload = {
  sub?: string;
  role?: string;
  exp?: number;
};

type RefreshResponse = {
  accessToken: string;
  refreshToken: string;
  expiresIn?: number;
};

function getBackendBaseUrl(): string {
  const raw =
    process.env.BACKEND_API_URL ||
    process.env.NEXT_PUBLIC_BACKEND_API_URL ||
    'http://127.0.0.1:8080';
  return raw.replace(/\/+$/, '');
}

function decodeJwtPayload(token?: string): JwtPayload | null {
  if (!token) return null;
  const parts = token.split('.');
  if (parts.length !== 3) return null;
  try {
    const base64 = parts[1].replace(/-/g, '+').replace(/_/g, '/');
    const padded = base64 + '='.repeat((4 - (base64.length % 4)) % 4);
    const json = atob(padded);
    return JSON.parse(json) as JwtPayload;
  } catch {
    return null;
  }
}

function isTokenExpiringSoon(payload: JwtPayload | null, bufferSeconds = 60): boolean {
  if (!payload?.exp) return true;
  const nowSeconds = Math.floor(Date.now() / 1000);
  return payload.exp <= nowSeconds + bufferSeconds;
}

export async function middleware(req: NextRequest) {
  const { pathname } = req.nextUrl;
  const isProd = process.env.NODE_ENV === 'production';

  let accessToken = req.cookies.get(ACCESS_TOKEN_COOKIE)?.value;
  const refreshToken = req.cookies.get(REFRESH_TOKEN_COOKIE)?.value;
  let payload = decodeJwtPayload(accessToken);

  let refreshedTokens: RefreshResponse | null = null;
  let shouldClearCookies = false;

  if ((!accessToken || isTokenExpiringSoon(payload)) && refreshToken) {
    try {
      const refreshRes = await fetch(`${getBackendBaseUrl()}/api/auth/refresh`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken }),
        cache: 'no-store',
      });
      if (refreshRes.ok) {
        const data = (await refreshRes.json()) as RefreshResponse;
        if (data?.accessToken && data?.refreshToken) {
          refreshedTokens = data;
          accessToken = data.accessToken;
          payload = decodeJwtPayload(accessToken);
        } else {
          shouldClearCookies = true;
          accessToken = undefined;
          payload = null;
        }
      } else {
        shouldClearCookies = true;
        accessToken = undefined;
        payload = null;
      }
    } catch {
      // Backend temporarily unreachable; keep existing token check behavior
    }
  }

  const isAuthenticated = Boolean(payload && !isTokenExpiringSoon(payload, 0));
  const isAdmin = payload?.role?.toUpperCase() === 'ADMIN';

  const applyCookies = (res: NextResponse) => {
    if (refreshedTokens) {
      res.cookies.set(ACCESS_TOKEN_COOKIE, refreshedTokens.accessToken, {
        httpOnly: true,
        sameSite: 'lax',
        secure: isProd,
        path: '/',
        maxAge: refreshedTokens.expiresIn || ACCESS_TOKEN_MAX_AGE_SECONDS,
      });
      res.cookies.set(REFRESH_TOKEN_COOKIE, refreshedTokens.refreshToken, {
        httpOnly: true,
        sameSite: 'lax',
        secure: isProd,
        path: '/',
        maxAge: REFRESH_TOKEN_MAX_AGE_SECONDS,
      });
    } else if (shouldClearCookies) {
      res.cookies.delete(ACCESS_TOKEN_COOKIE);
      res.cookies.delete(REFRESH_TOKEN_COOKIE);
    }
    return res;
  };

  const isProtected = PROTECTED_PATHS.some(
    (path) => pathname === path || pathname.startsWith(`${path}/`)
  );
  if (!isAuthenticated && isProtected) {
    const signInUrl = new URL('/sign-in', req.url);
    signInUrl.searchParams.set('callbackUrl', pathname);
    return applyCookies(NextResponse.redirect(signInUrl));
  }

  const isAdminPath = pathname === '/admin' || pathname.startsWith('/admin/');
  if (isAdminPath && !isAdmin) {
    return applyCookies(NextResponse.redirect(new URL('/', req.url)));
  }

  const isAuthPage = AUTH_PATHS.some((path) => pathname.startsWith(path));
  if (isAuthenticated && isAuthPage) {
    return applyCookies(NextResponse.redirect(new URL('/', req.url)));
  }

  if (refreshedTokens) {
    const requestHeaders = new Headers(req.headers);
    requestHeaders.set(REFRESHED_ACCESS_TOKEN_HEADER, refreshedTokens.accessToken);
    return applyCookies(
      NextResponse.next({
        request: { headers: requestHeaders },
      })
    );
  }

  return applyCookies(NextResponse.next());
}

export const config = {
  matcher: [
    '/((?!_next/static|_next/image|favicon.ico|api/|images/).*)',
  ],
};
