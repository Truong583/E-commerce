import { auth } from './auth';
import { NextResponse } from 'next/server';

// Danh sách các route cần bảo vệ (phải đăng nhập mới vào được)
const PROTECTED_PATHS = [
  '/shipping-address',
  '/payment-method',
  '/place-order',
  '/profile',
  '/user',
  '/order',
  '/admin',
];

// Các route chỉ dành cho CHƯA đăng nhập
const AUTH_PATHS = ['/sign-in', '/sign-up'];

export default auth((req) => {
  const { pathname } = req.nextUrl;
  const session = req.auth;

  // ─── 0. Đảm bảo sessionCartId cookie luôn tồn tại cho cả khách vãng lai & user ───
  let response: NextResponse | null = null;
  if (!req.cookies.get('sessionCartId')) {
    const sessionCartId = crypto.randomUUID();
    const newRequestHeaders = new Headers(req.headers);
    response = NextResponse.next({
      request: {
        headers: newRequestHeaders,
      },
    });
    response.cookies.set('sessionCartId', sessionCartId, {
      httpOnly: true,
      sameSite: 'lax',
      secure: process.env.NODE_ENV === 'production',
    });
  }

  // ─── 1. CHƯA đăng nhập mà vào protected route → redirect sign-in ───
  const isProtected = PROTECTED_PATHS.some(
    (path) => pathname === path || pathname.startsWith(`${path}/`)
  );
  if (!session && isProtected) {
    const signInUrl = new URL('/sign-in', req.url);
    // Lưu lại URL gốc để sau khi login xong redirect về đúng chỗ
    signInUrl.searchParams.set('callbackUrl', pathname);
    return NextResponse.redirect(signInUrl);
  }

  // ─── 2. ĐÃ đăng nhập mà vào /sign-in hoặc /sign-up → redirect home ───
  const isAuthPage = AUTH_PATHS.some((path) => pathname.startsWith(path));
  if (session && isAuthPage) {
    return NextResponse.redirect(new URL('/', req.url));
  }

  return response || NextResponse.next();
});

// Chỉ chạy middleware cho các route này, bỏ qua static files, api/auth
export const config = {
  matcher: [
    /*
     * Khớp tất cả các path TRỪ:
     * - _next/static (static files)
     * - _next/image  (image optimization)
     * - favicon.ico
     * - api/auth (NextAuth internal routes)
     * - api/health (container healthcheck)
     * - images/ (public folder)
     */
    '/((?!_next/static|_next/image|favicon.ico|api/auth|api/health|images/).*)',
  ],
};

