'use server';

import { revalidatePath } from 'next/cache';
import { cookies } from 'next/headers';
import { redirect } from 'next/navigation';
import { isRedirectError } from 'next/dist/client/components/redirect-error';
import { z } from 'zod';
import {
  PAYMENT_METHOD_COOKIE,
  REFRESH_TOKEN_COOKIE,
  backendFetch,
  type BackendAddressResponse,
  type BackendAuthResponse,
  type BackendUserResponse,
} from '@/lib/backend-api';
import { requireAdmin, requireAuth, requireCurrentUser } from '@/lib/auth-guard';
import { PAGE_SIZE } from '@/lib/constants';
import {
  clearAuthCookies,
  formatFullName,
  normalizeRole,
  setAuthCookies,
  splitFullName,
} from '@/lib/session';
import { formatError, getSafeCallbackUrl } from '@/lib/utils';
import {
  paymentMethodSchema,
  shippingAddressSchema,
  signInFormSchema,
  signUpFormSchema,
  updateProfileSchema,
  updateUserSchema,
} from '@/lib/validator';
import { ShippingAddress } from '@/types';

// Update user's preferred payment method (stored in HttpOnly cookie until order placement)
export async function updateUserPaymentMethod(
  data: z.infer<typeof paymentMethodSchema>
) {
  try {
    await requireAuth();
    const paymentMethod = paymentMethodSchema.parse(data);
    const cookieStore = await cookies();
    cookieStore.set(PAYMENT_METHOD_COOKIE, paymentMethod.type, {
      httpOnly: true,
      sameSite: 'lax',
      secure: process.env.NODE_ENV === 'production',
      path: '/',
      maxAge: 60 * 60 * 24 * 30,
    });

    return {
      success: true,
      message: 'Payment method updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Update User Profile via Spring Boot REST API
export async function updateProfile(user: { name: string; email: string }) {
  try {
    await requireAuth();
    const parsedUser = updateProfileSchema.parse(user);
    const { firstName, lastName } = splitFullName(parsedUser.name);

    await backendFetch<BackendUserResponse>('/api/users/me', {
      method: 'PUT',
      auth: true,
      body: {
        firstName,
        lastName,
        phone: null,
      },
    });

    revalidatePath('/user/profile');

    return {
      success: true,
      message: 'User updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Save shipping address via Spring Boot REST API
export async function updateUserAddress(data: ShippingAddress) {
  try {
    await requireAuth();
    const address = shippingAddressSchema.parse(data);

    await backendFetch<BackendAddressResponse>('/api/users/me/addresses', {
      method: 'POST',
      auth: true,
      body: {
        fullName: address.fullName,
        street: address.streetAddress,
        city: address.city,
        postalCode: address.postalCode,
        country: address.country,
        isDefault: true,
      },
    });

    revalidatePath('/shipping-address');
    revalidatePath('/place-order');

    return {
      success: true,
      message: 'User address updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Get current authenticated user checkout state
export async function getCurrentUserCheckoutState() {
  return requireCurrentUser();
}

// Compatibility helper returning the current authenticated user state
export async function getUserById(_unusedUserId?: string) {
  void _unusedUserId;
  return requireCurrentUser();
}

// Get all users (Admin)
export async function getAllUsers({
  limit = PAGE_SIZE,
  page = 1,
}: {
  limit?: number;
  page?: number;
}) {
  await requireAdmin();
  const users = await backendFetch<BackendUserResponse[]>('/api/admin/users', {
    auth: true,
    cache: 'no-store',
  });

  const mapped = users.map((u) => ({
    id: String(u.id),
    name: formatFullName(u.firstName, u.lastName, u.email),
    email: u.email,
    role: normalizeRole(u.role),
    active: u.active,
    createdAt: new Date(u.createdAt),
  }));

  const currentPage = Math.max(1, page);
  const start = (currentPage - 1) * limit;
  return {
    data: mapped.slice(start, start + limit),
    totalPages: Math.max(1, Math.ceil(mapped.length / limit)),
  };
}

// Deactivate user (Admin — audit-preserving soft deactivation)
export async function deleteUser(id: string) {
  try {
    await requireAdmin();
    const users = await backendFetch<BackendUserResponse[]>(
      '/api/admin/users',
      { auth: true, cache: 'no-store' }
    );
    const target = users.find((u) => String(u.id) === id);
    if (!target) throw new Error('User not found');

    await backendFetch<BackendUserResponse>(
      `/api/admin/users/${encodeURIComponent(id)}/role`,
      {
        method: 'PATCH',
        auth: true,
        body: {
          role: target.role.toUpperCase() === 'ADMIN' ? 'ADMIN' : 'CUSTOMER',
          active: false,
        },
      }
    );

    revalidatePath('/admin/users');

    return {
      success: true,
      message: 'User deactivated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Update user role (Admin)
export async function updateUser(user: z.infer<typeof updateUserSchema>) {
  try {
    await requireAdmin();
    const parsedUser = updateUserSchema.parse(user);

    await backendFetch<BackendUserResponse>(
      `/api/admin/users/${encodeURIComponent(parsedUser.id)}/role`,
      {
        method: 'PATCH',
        auth: true,
        body: {
          role: parsedUser.role.toLowerCase() === 'admin' ? 'ADMIN' : 'CUSTOMER',
          active: true,
        },
      }
    );

    revalidatePath('/admin/users');

    return {
      success: true,
      message: 'User updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Sign In with email + password credentials via Spring Boot JWT Auth
export async function signInWithCredentials(
  prevState: unknown,
  formData: FormData
) {
  void prevState;
  try {
    const credentials = signInFormSchema.parse({
      email: formData.get('email'),
      password: formData.get('password'),
    });

    const authResponse = await backendFetch<BackendAuthResponse>(
      '/api/auth/login',
      {
        method: 'POST',
        body: credentials,
        cache: 'no-store',
      }
    );

    await setAuthCookies(authResponse);
    redirect(getSafeCallbackUrl(formData.get('callbackUrl')?.toString()));
  } catch (error) {
    if (isRedirectError(error)) throw error;

    return {
      success: false,
      message: formatError(error) || 'Invalid email or password',
    };
  }
}

// Sign Out via Spring Boot session revocation + clear HttpOnly cookies
export async function signOutUser() {
  try {
    const cookieStore = await cookies();
    const refreshToken = cookieStore.get(REFRESH_TOKEN_COOKIE)?.value;
    await backendFetch('/api/auth/logout', {
      method: 'POST',
      auth: true,
      body: refreshToken ? { refreshToken } : {},
    });
  } catch {
    // Best-effort backend session revoke; always clear local auth cookies
  } finally {
    await clearAuthCookies();
  }
  redirect('/');
}

// Sign Up via Spring Boot JWT Auth
export async function signUp(prevState: unknown, formData: FormData) {
  void prevState;
  try {
    const parsed = signUpFormSchema.parse({
      name: formData.get('name'),
      email: formData.get('email'),
      password: formData.get('password'),
      confirmPassword: formData.get('confirmPassword'),
    });

    const { firstName, lastName } = splitFullName(parsed.name);

    const authResponse = await backendFetch<BackendAuthResponse>(
      '/api/auth/register',
      {
        method: 'POST',
        body: {
          email: parsed.email,
          password: parsed.password,
          firstName,
          lastName,
        },
        cache: 'no-store',
      }
    );

    await setAuthCookies(authResponse);
    redirect(getSafeCallbackUrl(formData.get('callbackUrl')?.toString()));
  } catch (error) {
    if (isRedirectError(error)) throw error;

    return {
      success: false,
      message:
        formatError(error) ||
        'Failed to create account. Email may already be in use.',
    };
  }
}
