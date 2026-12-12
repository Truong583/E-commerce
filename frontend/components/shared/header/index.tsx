import Image from 'next/image';
import Link from 'next/link';
import { APP_NAME } from '@/lib/constants';
import Menu from './menu';
import Search from './search';

const Header = () => {
  return (
    <header className='sticky top-0 z-40 w-full border-b border-border/70 bg-background/90 backdrop-blur-md supports-[backdrop-filter]:bg-background/75'>
      <div className='wrapper flex-between py-3'>
        <div className='flex-start'>
          <Link
            href='/'
            className='flex-start gap-3 transition-opacity duration-200 hover:opacity-85'
          >
            <Image
              priority
              src='/images/logo.svg'
              width={40}
              height={40}
              alt={`${APP_NAME} logo`}
            />
            <span className='hidden lg:block font-heading font-semibold text-2xl tracking-tight'>
              {APP_NAME}
            </span>
          </Link>
        </div>
        <div className='hidden md:block'>
          <Search />
        </div>
        <Menu />
      </div>
    </header>
  );
};

export default Header;
