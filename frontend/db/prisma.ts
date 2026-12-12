import { PrismaClient } from '@prisma/client';

const createPrismaClient = () =>
  new PrismaClient().$extends({
    result: {
      product: {
        price: {
          compute(product: { price: { toString(): string } }) {
            return product.price.toString();
          },
        },
        rating: {
          compute(product: { rating: { toString(): string } }) {
            return product.rating.toString();
          },
        },
      },
    },
  });

type ExtendedPrismaClient = ReturnType<typeof createPrismaClient>;

const globalForPrisma = globalThis as unknown as {
  prisma: ExtendedPrismaClient | undefined;
};

export const prisma = globalForPrisma.prisma ?? createPrismaClient();

if (process.env.NODE_ENV !== 'production') {
  globalForPrisma.prisma = prisma;
}

