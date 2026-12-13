import Image from 'next/image';
import Link from 'next/link';
import { APP_NAME } from '@/lib/constants';
import Menu from './menu';
import Search from './search';

const Header = () => {
  return (
    <header className='sticky top-0 z-40 w-full border-b border-border/70 bg-background/90 backdrop-blur-md supports-[backdrop-filter]:bg-background/75'>
      <div className='wrapper flex-between gap-3 py-3'>
        <div className='flex-start'>
          <Link
            href='/'
            className='flex-start gap-2.5 transition-opacity duration-200 hover:opacity-85'
          >
            <Image
              priority
              src='/images/logo.svg'
              width={36}
              height={36}
              alt={`${APP_NAME} logo`}
              className='h-9 w-9 shrink-0'
            />
            <span className='font-heading font-semibold text-xl sm:text-2xl tracking-tight text-foreground'>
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
