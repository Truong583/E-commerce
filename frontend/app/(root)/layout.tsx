import Header from '@/components/shared/header';
import Footer from '@/components/footer';

export default function StoreLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <div className='flex min-h-screen flex-col overflow-x-clip'>
      <a
        href='#main-content'
        className='sr-only focus:not-sr-only focus:fixed focus:top-3 focus:left-3 focus:z-[70] focus:rounded-md focus:bg-primary focus:px-4 focus:py-2 focus:text-sm focus:font-medium focus:text-primary-foreground focus:shadow-lg'
      >
        Skip to main content
      </a>
      <Header />
      <main id='main-content' className='flex-1 wrapper'>
        {children}
      </main>
      <Footer />
    </div>
  );
}
