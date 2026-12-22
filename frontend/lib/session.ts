import { cookies, headers } from 'next/headers';
import {
  ACCESS_TOKEN_COOKIE,
  ACCESS_TOKEN_MAX_AGE_SECONDS,
  REFRESH_TOKEN_COOKIE,
  REFRESH_TOKEN_MAX_AGE_SECONDS,
  REFRESHED_ACCESS_TOKEN_HEADER,
  PAYMENT_METHOD_COOKIE,
  backendFetch,
  type BackendAuthResponse,
  type BackendUserResponse,
} from '@/lib/backend-api';

export type SessionUser = {
  id: string;
  email: string;
  name: string;
  firstName: string;
  lastName: string;
  phone?: string | null;
  role: 'admin' | 'user';
};

export type AppSession = {
  user: SessionUser;
};

export function normalizeRole(role?: string | null): 'admin' | 'user' {
  return role?.toUpperCase() === 'ADMIN' ? 'admin' : 'user';
}

export function formatFullName(
  firstName?: string | null,
  lastName?: string | null,
  email?: string | null
): string {
  const full = `${firstName ?? ''} ${lastName ?? ''}`.trim();
  if (full.length > 0) return full;
  if (email) return email.split('@')[0] || email;
  return 'Customer';
}

export function splitFullName(fullName: string): {
  firstName: string;
  lastName: string;
} {
  const parts = fullName.trim().split(/\s+/).filter(Boolean);
  if (parts.length === 0) {
    return { firstName: 'Customer', lastName: 'User' };
  }
  if (parts.length === 1) {
    return { firstName: parts[0], lastName: 'User' };
  }
  return {
    firstName: parts[0],
    lastName: parts.slice(1).join(' '),
  };
}

export async function setAuthCookies(
  authResponse: BackendAuthResponse
): Promise<void> {
  const cookieStore = await cookies();
  const isProd = process.env.NODE_ENV === 'production';

  cookieStore.set(ACCESS_TOKEN_COOKIE, authResponse.accessToken, {
    httpOnly: true,
    sameSite: 'lax',
    secure: isProd,
    path: '/',
    maxAge: authResponse.expiresIn || ACCESS_TOKEN_MAX_AGE_SECONDS,
  });

  cookieStore.set(REFRESH_TOKEN_COOKIE, authResponse.refreshToken, {
    httpOnly: true,
    sameSite: 'lax',
    secure: isProd,
    path: '/',
    maxAge: REFRESH_TOKEN_MAX_AGE_SECONDS,
  });
}

export async function clearAuthCookies(): Promise<void> {
  const cookieStore = await cookies();
  cookieStore.delete(ACCESS_TOKEN_COOKIE);
  cookieStore.delete(REFRESH_TOKEN_COOKIE);
  cookieStore.delete(PAYMENT_METHOD_COOKIE);
}

export async function getSession(): Promise<AppSession | null> {
  const [headerStore, cookieStore] = await Promise.all([
    headers(),
    cookies(),
  ]);

  const hasAccess = Boolean(
    headerStore.get(REFRESHED_ACCESS_TOKEN_HEADER) ||
      cookieStore.get(ACCESS_TOKEN_COOKIE)?.value
  );
  const hasRefresh = Boolean(cookieStore.get(REFRESH_TOKEN_COOKIE)?.value);

  if (!hasAccess && !hasRefresh) {
    return null;
  }

  try {
    const profile = await backendFetch<BackendUserResponse>('/api/users/me', {
      auth: true,
      cache: 'no-store',
    });

    return {
      user: {
        id: String(profile.id),
        email: profile.email,
        name: formatFullName(profile.firstName, profile.lastName, profile.email),
        firstName: profile.firstName,
        lastName: profile.lastName,
        phone: profile.phone,
        role: normalizeRole(profile.role),
      },
    };
  } catch {
    return null;
  }
}

