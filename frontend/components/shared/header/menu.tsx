import { MenuIcon, SearchIcon, ShoppingCart, UserIcon } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import {
  Sheet,
  SheetContent,
  SheetTrigger,
  SheetTitle,
  SheetDescription,
} from '@/components/ui/sheet';
import Link from 'next/link';
import ModeToggle from './mode-toggle';
import LocaleToggle from './locale-toggle';
import { getSession } from '@/lib/session';
import UserButton from './user-button';
import { getServerI18n } from '@/lib/i18n-server';

const Menu = async () => {
  const [session, { locale, dict }] = await Promise.all([
    getSession(),
    getServerI18n(),
  ]);

  return (
    <div className='flex justify-end items-center gap-2'>
      {/* Desktop nav */}
      <nav className='md:flex hidden items-center gap-1.5'>
        <LocaleToggle locale={locale} />
        <ModeToggle />
        <Button asChild variant='ghost'>
          <Link href='/cart'>
            <ShoppingCart />
            {dict.nav.cart}
          </Link>
        </Button>
        {session ? (
          <UserButton user={session.user} />
        ) : (
          <Button asChild>
            <Link href='/sign-in'>
              <UserIcon />
              {dict.nav.signIn}
            </Link>
          </Button>
        )}
      </nav>

      {/* Mobile nav (Sheet drawer) */}
      <nav className='md:hidden flex items-center gap-1.5'>
        <LocaleToggle locale={locale} />
        <ModeToggle />
        <Sheet>
          <SheetTrigger
            aria-label={dict.nav.menu}
            className='inline-flex h-9 w-9 items-center justify-center rounded-md hover:bg-accent hover:text-accent-foreground focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring transition-colors'
          >
            <MenuIcon className='h-5 w-5' />
          </SheetTrigger>
          <SheetContent className='flex flex-col items-stretch gap-4 p-6'>
            <SheetTitle className='font-heading text-xl'>
              {dict.nav.menu}
            </SheetTitle>
            <form action='/search' method='GET' className='flex items-center gap-2'>
              <Input
                name='q'
                type='search'
                placeholder={dict.nav.searchPlaceholder}
                className='h-9 flex-1'
              />
              <Button type='submit' size='icon' className='h-9 w-9 shrink-0' aria-label='Search'>
                <SearchIcon className='h-4 w-4' />
              </Button>
            </form>
            <div className='flex flex-col gap-2 border-t border-border/70 pt-4'>
              <Button asChild variant='ghost' className='justify-start'>
                <Link href='/cart'>
                  <ShoppingCart className='h-4 w-4' />
                  {dict.nav.cart}
                </Link>
              </Button>
              {session ? (
                <div className='pt-1'>
                  <UserButton user={session.user} />
                </div>
              ) : (
                <Button asChild className='w-full rounded-full'>
                  <Link href='/sign-in'>
                    <UserIcon className='h-4 w-4' />
                    {dict.nav.signIn}
                  </Link>
                </Button>
              )}
            </div>
            <SheetDescription className='sr-only'>
              {dict.nav.menu}
            </SheetDescription>
          </SheetContent>
        </Sheet>
      </nav>
    </div>
  );
};

export default Menu;
