import type { MetadataRoute } from 'next';
import { getAllProducts } from '@/lib/actions/product.actions';
import { SERVER_URL } from '@/lib/constants';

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
    const result = await getAllProducts({ page: 1, limit: 50 });
    if (result.data.length > 0) {
      return [
        ...baseEntries,
        ...result.data.map((product) => ({
          url: `${SERVER_URL}/product/${product.slug}`,
          lastModified: product.createdAt,
          changeFrequency: 'weekly' as const,
          priority: 0.7,
        })),
      ];
    }
  } catch {
    // Fallback to static sample catalog when backend is unavailable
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
