import type { MetadataRoute } from 'next';
import { SERVER_URL } from '@/lib/constants';
import { prisma } from '@/db/prisma';

export const dynamic = 'force-dynamic';

export default async function sitemap(): Promise<MetadataRoute.Sitemap> {
  const baseEntries: MetadataRoute.Sitemap = [
    {
      url: `${SERVER_URL}/`,
      changeFrequency: 'daily',
      priority: 1,
    },
    {
      url: `${SERVER_URL}/search`,
      changeFrequency: 'daily',
      priority: 0.8,
    },
  ];

  try {
    const products = await prisma.product.findMany({
      select: { slug: true, createdAt: true },
      orderBy: { createdAt: 'desc' },
      take: 200,
    });

    if (products.length > 0) {
      return [
        ...baseEntries,
        ...products.map((product) => ({
          url: `${SERVER_URL}/product/${product.slug}`,
          lastModified: product.createdAt,
          changeFrequency: 'weekly' as const,
          priority: 0.7,
        })),
      ];
    }
  } catch {
    // Fallback to static sample catalog when DB is unavailable
  }

  const sampleData = (await import('@/db/sample-data')).default;
  return [
    ...baseEntries,
    ...sampleData.products.map((product) => ({
      url: `${SERVER_URL}/product/${product.slug}`,
      changeFrequency: 'weekly' as const,
      priority: 0.7,
    })),
  ];
}

