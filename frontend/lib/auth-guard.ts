import { cookies } from 'next/headers';
import {
  PAYMENT_METHOD_COOKIE,
  backendFetch,
  type BackendAddressResponse,
} from '@/lib/backend-api';
import { getSession, type AppSession } from '@/lib/session';
import type { ShippingAddress } from '@/types';

export type CurrentUserCheckoutState = {
  id: string;
  name: string;
  firstName: string;
  lastName: string;
  email: string;
  phone?: string | null;
  role: 'admin' | 'user';
  address: ShippingAddress | null;
  addressId: string | null;
  paymentMethod: string | null;
};

export async function requireAuth(): Promise<AppSession> {
  const session = await getSession();
  if (!session?.user?.id) {
    throw new Error('User not authenticated');
  }
  return session;
}

export async function requireCurrentUser(): Promise<CurrentUserCheckoutState> {
  const session = await requireAuth();
  const [addresses, cookieStore] = await Promise.all([
    backendFetch<BackendAddressResponse[]>('/api/users/me/addresses', {
      auth: true,
      cache: 'no-store',
    }).catch(() => [] as BackendAddressResponse[]),
    cookies(),
  ]);

  const preferredAddress =
    addresses.find((a) => a.isDefault) ?? addresses[0] ?? null;

  const address: ShippingAddress | null = preferredAddress
    ? {
        fullName: preferredAddress.fullName,
        streetAddress: preferredAddress.street,
        city: preferredAddress.city,
        postalCode: preferredAddress.postalCode,
        country: preferredAddress.country,
      }
    : null;

  const paymentMethod = cookieStore.get(PAYMENT_METHOD_COOKIE)?.value ?? null;

  return {
    id: session.user.id,
    name: session.user.name,
    firstName: session.user.firstName,
    lastName: session.user.lastName,
    email: session.user.email,
    phone: session.user.phone,
    role: session.user.role,
    address,
    addressId: preferredAddress ? String(preferredAddress.id) : null,
    paymentMethod,
  };
}

export async function requireAdmin(): Promise<AppSession> {
  const session = await getSession();
  if (session?.user?.role !== 'admin') {
    throw new Error('Admin permission required');
  }
  return session;
}
