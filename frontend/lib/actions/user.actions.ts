'use server';

import { signIn, signOut } from '@/auth';
import { requireAdmin, requireCurrentUser } from '@/lib/auth-guard';
import {
  signInFormSchema,
  signUpFormSchema,
  shippingAddressSchema,
  paymentMethodSchema,
  updateProfileSchema,
  updateUserSchema,
} from '@/lib/validator';
import { isRedirectError } from 'next/dist/client/components/redirect-error';
import { hashSync } from 'bcrypt-ts-edge';
import { prisma } from '@/db/prisma';
import { ShippingAddress } from '@/types';
import { formatError } from '@/lib/utils';
import { z } from 'zod';
import { PAGE_SIZE } from '@/lib/constants';
import { revalidatePath } from 'next/cache';

// ─────────────────────────────────────────────
// Update user's payment method
// ─────────────────────────────────────────────
export async function updateUserPaymentMethod(
  data: z.infer<typeof paymentMethodSchema>
) {
  try {
    const currentUser = await requireCurrentUser();

    const paymentMethod = paymentMethodSchema.parse(data);

    await prisma.user.update({
      where: { id: currentUser.id },
      data: { paymentMethod: paymentMethod.type },
    });

    return {
      success: true,
      message: 'Payment method updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Update User Profile
export async function updateProfile(user: { name: string; email: string }) {
  try {
    const currentUser = await requireCurrentUser();
    const parsedUser = updateProfileSchema.parse(user);

    await prisma.user.update({
      where: {
        id: currentUser.id,
      },
      data: {
        name: parsedUser.name,
      },
    });

    return {
      success: true,
      message: 'User updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// ─────────────────────────────────────────────
// Update user address
// ─────────────────────────────────────────────
export async function updateUserAddress(data: ShippingAddress) {
  try {
    const currentUser = await requireCurrentUser();

    const address = shippingAddressSchema.parse(data);

    await prisma.user.update({
      where: { id: currentUser.id },
      data: { address },
    });

    return {
      success: true,
      message: 'User address updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// ─────────────────────────────────────────────
// Get user by ID
// ─────────────────────────────────────────────
export async function getUserById(userId: string) {
  const user = await prisma.user.findFirst({
    where: { id: userId },
  });
  if (!user) throw new Error('User not found');
  return user;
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
  const data = await prisma.user.findMany({
    orderBy: { createdAt: 'desc' },
    take: limit,
    skip: (page - 1) * limit,
  });

  const dataCount = await prisma.user.count();

  return {
    data,
    totalPages: Math.ceil(dataCount / limit),
  };
}

// Delete user (Admin)
export async function deleteUser(id: string) {
  try {
    await requireAdmin();
    const userExists = await prisma.user.findFirst({
      where: { id },
    });

    if (!userExists) throw new Error('User not found');

    await prisma.user.delete({ where: { id } });

    revalidatePath('/admin/users');

    return {
      success: true,
      message: 'User deleted successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Update user (Admin)
export async function updateUser(user: z.infer<typeof updateUserSchema>) {
  try {
    await requireAdmin();
    const parsedUser = updateUserSchema.parse(user);
    await prisma.user.update({
      where: { id: parsedUser.id },
      data: {
        name: parsedUser.name,
        role: parsedUser.role,
      },
    });

    revalidatePath('/admin/users');

    return {
      success: true,
      message: 'User updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// ─────────────────────────────────────────────
// Sign In with email + password credentials
// ─────────────────────────────────────────────
export async function signInWithCredentials(
  prevState: unknown,
  formData: FormData
) {
  try {
    // 1. Lấy dữ liệu từ form
    const user = signInFormSchema.parse({
      email: formData.get('email'),
      password: formData.get('password'),
    });

    // 2. Gọi NextAuth signIn → so sánh password bằng bcrypt trong auth.ts
    await signIn('credentials', user);

    return { success: true, message: 'Signed in successfully' };
  } catch (error) {
    // next/navigation redirect ném lỗi đặc biệt — phải re-throw
    if (isRedirectError(error)) throw error;

    return {
      success: false,
      message: 'Invalid email or password',
    };
  }
}

// ─────────────────────────────────────────────
// Sign Out
// ─────────────────────────────────────────────
export async function signOutUser() {
  await signOut();
}

// ─────────────────────────────────────────────
// Sign Up (tạo tài khoản mới)
// ─────────────────────────────────────────────
export async function signUp(prevState: unknown, formData: FormData) {
  try {
    // 1. Validate bằng Zod (bao gồm refine kiểm tra password === confirmPassword)
    const user = signUpFormSchema.parse({
      name: formData.get('name'),
      email: formData.get('email'),
      password: formData.get('password'),
      confirmPassword: formData.get('confirmPassword'),
    });

    // 2. Hash password trước khi lưu DB — KHÔNG lưu plain text
    //    hashSync(password, 10): số 10 là "cost factor" — càng cao càng khó brute-force
    const hashedPassword = hashSync(user.password, 10);

    // 3. Lưu user mới vào DB
    await prisma.user.create({
      data: {
        name: user.name,
        email: user.email,
        password: hashedPassword,
      },
    });

    // 4. Tự động đăng nhập sau khi tạo xong
    await signIn('credentials', {
      email: user.email,
      password: user.password,
    });

    return { success: true, message: 'User created successfully' };
  } catch (error) {
    if (isRedirectError(error)) throw error;

    return {
      success: false,
      message: 'Failed to create account. Email may already be in use.',
    };
  }
}

