import type { NextConfig } from 'next';

const securityHeaders = [
  { key: 'X-Content-Type-Options', value: 'nosniff' },
  { key: 'X-Frame-Options', value: 'SAMEORIGIN' },
  { key: 'Referrer-Policy', value: 'strict-origin-when-cross-origin' },
  {
    key: 'Permissions-Policy',
    value: 'camera=(), microphone=(), geolocation=()',
  },
  {
    key: 'Content-Security-Policy',
    value: [
      "default-src 'self'",
      "script-src 'self' 'unsafe-inline' 'unsafe-eval' https://js.stripe.com",
      "style-src 'self' 'unsafe-inline'",
      "img-src 'self' data: blob: https:",
      "font-src 'self' data: https:",
      "connect-src 'self' https://api.stripe.com https://api-m.sandbox.paypal.com",
      "frame-src 'self' https://js.stripe.com",
      "frame-ancestors 'self'",
      "base-uri 'self'",
      "form-action 'self'",
    ].join('; '),
  },
];

const nextConfig: NextConfig = {
  output: 'standalone',
  turbopack: {
    rules: {
      '*.css': {
        loaders: ['@tailwindcss/turbopack'],
        as: '*.css',
      },
    },
  },
  async headers() {
    return [
      {
        source: '/(.*)',
        headers: securityHeaders,
      },
    ];
  },
  async rewrites() {
    const rawBackendUrl = process.env.BACKEND_API_URL?.trim();
    if (!rawBackendUrl) {
      return [];
    }
    const backendUrl = rawBackendUrl.replace(/\/+$/, '');
    return {
      beforeFiles: [],
      afterFiles: [
        {
          source: '/api/products/:path*',
          destination: `${backendUrl}/api/products/:path*`,
        },
        {
          source: '/api/categories/:path*',
          destination: `${backendUrl}/api/categories/:path*`,
        },
        {
          source: '/api/carts/:path*',
          destination: `${backendUrl}/api/carts/:path*`,
        },
        {
          source: '/api/orders/:path*',
          destination: `${backendUrl}/api/orders/:path*`,
        },
        {
          source: '/api/addresses/:path*',
          destination: `${backendUrl}/api/addresses/:path*`,
        },
        {
          source: '/api/users/:path*',
          destination: `${backendUrl}/api/users/:path*`,
        },
        {
          source: '/api/admin/:path*',
          destination: `${backendUrl}/api/admin/:path*`,
        },
        {
          source: '/api/payments/:path*',
          destination: `${backendUrl}/api/payments/:path*`,
        },
        {
          source: '/api/uploads/:path*',
          destination: `${backendUrl}/api/uploads/:path*`,
        },
        {
          source: '/actuator/health',
          destination: `${backendUrl}/actuator/health`,
        },
      ],
      fallback: [],
    };
  },
};

export default nextConfig;
