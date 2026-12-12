import { compareSync } from 'bcrypt-ts-edge';
import type { NextAuthConfig } from 'next-auth';
import NextAuth from 'next-auth';
import CredentialsProvider from 'next-auth/providers/credentials';

import { prisma } from '@/db/prisma';
import { PrismaAdapter } from '@auth/prisma-adapter';
import type { PrismaClient } from '@prisma/client';

export const config = {
  trustHost: true,
  pages: {
    signIn: '/sign-in',
    error: '/sign-in',
  },
  session: {
    strategy: 'jwt',
    maxAge: 30 * 24 * 60 * 60, // 30 ngày
  },
  adapter: PrismaAdapter(prisma as unknown as PrismaClient),
  providers: [
    CredentialsProvider({
      credentials: {
        email: { type: 'email' },
        password: { type: 'password' },
      },
      async authorize(credentials) {
        if (!credentials) return null;

        // 1. Tìm tài khoản trong Database
        const user = await prisma.user.findFirst({
          where: {
            email: credentials.email as string,
          },
        });

        // 2. So sánh mật khẩu bằng thuật toán BCrypt chống rò rỉ
        if (user && user.password) {
          const isMatch = compareSync(
            credentials.password as string,
            user.password
          );

          // 3. Nếu mật khẩu khớp -> Trả về thông tin an toàn (không gửi password)
          if (isMatch) {
            return {
              id: user.id,
              name: user.name,
              email: user.email,
              role: user.role,
            };
          }
        }

        // Mật khẩu sai hoặc không tìm thấy user -> Từ chối đăng nhập
        return null;
      },
    }),
  ],
  callbacks: {
    async session({ session, user, trigger, token }) {
      // Set the user ID from the token
      if (token.sub) {
        session.user.id = token.sub;
      }
      session.user.role =
        typeof token.role === 'string' ? token.role : undefined;
      session.user.name = token.name;

      // If there is an update, set the user name
      if (trigger === 'update' && user?.name) {
        session.user.name = user.name;
      }

      return session;
    },
    async jwt({ token, user, trigger, session }) {
      // Assign user fields to token
      if (user) {
        token.id = user.id;
        token.role = user.role;

        // If user has no name, use email as default name
        if (user.name === 'NO_NAME' && user.email) {
          token.name = user.email.split('@')[0];

          // Update user in DB
          await prisma.user.update({
            where: { id: user.id },
            data: { name: token.name },
          });
        }
      }

      // Handle session updates (e.g. name change)
      const sessionObj = session as
        | { user?: { name?: string | null } }
        | undefined;
      if (sessionObj?.user?.name && trigger === 'update') {
        token.name = sessionObj.user.name;
      }

      return token;
    },
  },
} satisfies NextAuthConfig;

export const { handlers, auth, signIn, signOut } = NextAuth(config);

