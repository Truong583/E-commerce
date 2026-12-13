// Layout cho các trang auth: sign-in, sign-up
// Căn giữa màn hình, không có header/footer của trang chính
export default function AuthLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <div className='flex-center min-h-screen w-full px-4 py-8'>
      {children}
    </div>
  );
}

