import type { MetadataRoute } from 'next';
import { SERVER_URL } from '@/lib/constants';

export default function robots(): MetadataRoute.Robots {
  return {
    rules: [
      {
        userAgent: '*',
        allow: ['/', '/search', '/product/'],
        disallow: [
          '/admin',
          '/user',
          '/api',
          '/cart',
          '/shipping-address',
          '/payment-method',
          '/place-order',
          '/order',
        ],
      },
    ],
    sitemap: `${SERVER_URL}/sitemap.xml`,
  };
}

