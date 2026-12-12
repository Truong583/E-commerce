import { EllipsisVertical, ShoppingCart, UserIcon } from 'lucide-react';
import { Button } from '@/components/ui/button';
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
import { auth } from '@/auth';
import UserButton from './user-button';
import { getServerI18n } from '@/lib/i18n-server';

const Menu = async () => {
  const [session, { locale, dict }] = await Promise.all([
    auth(),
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
      <nav className='md:hidden flex items-center gap-2'>
        <LocaleToggle locale={locale} />
        <Sheet>
          <SheetTrigger className='align-middle'>
            <EllipsisVertical />
          </SheetTrigger>
          <SheetContent className='flex flex-col items-start gap-3'>
            <SheetTitle>{dict.nav.menu}</SheetTitle>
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
            <SheetDescription></SheetDescription>
          </SheetContent>
        </Sheet>
      </nav>
    </div>
  );
};

export default Menu;
