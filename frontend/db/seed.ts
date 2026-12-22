import { PrismaClient } from '@prisma/client';
import sampleData from './sample-data';

async function main() {
  const isResetRequested =
    process.argv.includes('--reset') || process.env.RESET_DB === 'true';
  const isProduction = process.env.NODE_ENV === 'production';

  if (isResetRequested && isProduction && process.env.ALLOW_DESTRUCTIVE_SEED !== 'true') {
    throw new Error(
      'Refusing to run destructive seed (--reset) when NODE_ENV=production. Set ALLOW_DESTRUCTIVE_SEED=true only if you explicitly intend to wipe data.'
    );
  }

  const prisma = new PrismaClient();
  try {
    if (isResetRequested) {
      await prisma.product.deleteMany();
      await prisma.account.deleteMany();
      await prisma.session.deleteMany();
      await prisma.verificationToken.deleteMany();
      await prisma.user.deleteMany();
    }

    await prisma.product.createMany({
      data: sampleData.products,
      skipDuplicates: true,
    });
    await prisma.user.createMany({
      data: sampleData.users,
      skipDuplicates: true,
    });

    console.log(
      isResetRequested
        ? 'Database reset and seeded successfully'
        : 'Database seeded safely (skipDuplicates=true, no existing rows deleted)'
    );
  } finally {
    await prisma.$disconnect();
  }
}

main();
