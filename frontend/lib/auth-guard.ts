import { auth } from '@/auth';
import { prisma } from '@/db/prisma';

export async function requireAuth() {
  const session = await auth();
  if (!session?.user?.id) {
    throw new Error('User not authenticated');
  }
  return session;
}

export async function requireCurrentUser() {
  const session = await requireAuth();
  const currentUser = await prisma.user.findFirst({
    where: { id: session.user.id },
  });
  if (!currentUser) {
    throw new Error('User not found');
  }
  return currentUser;
}

export async function requireAdmin() {
  const session = await auth();
  if (session?.user?.role !== 'admin') {
    throw new Error('Admin permission required');
  }
  return session;
}

