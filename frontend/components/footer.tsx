import Link from 'next/link';
import { APP_NAME } from '@/lib/constants';
import { getServerI18n } from '@/lib/i18n-server';

const Footer = async () => {
  const { dict } = await getServerI18n();
  const currentYear = new Date().getFullYear();

  return (
    <footer className='border-t border-border/70 mt-12'>
      <div className='wrapper py-10 grid grid-cols-1 sm:grid-cols-3 gap-8 text-sm'>
        <div className='space-y-2'>
          <p className='font-heading text-lg font-semibold tracking-tight'>
            {APP_NAME}
          </p>
          <p className='text-muted-foreground max-w-[30ch] leading-relaxed'>
            {dict.footer.tagline}
          </p>
        </div>

        <div className='space-y-2'>
          <p className='font-medium text-foreground'>{dict.footer.shop}</p>
          <ul className='space-y-1.5 text-muted-foreground'>
            <li>
              <Link href='/search' className='hover:text-foreground transition-colors'>
                {dict.footer.allProducts}
              </Link>
            </li>
            <li>
              <Link href='/cart' className='hover:text-foreground transition-colors'>
                {dict.footer.shoppingBag}
              </Link>
            </li>
          </ul>
        </div>

        <div className='space-y-2'>
          <p className='font-medium text-foreground'>{dict.footer.account}</p>
          <ul className='space-y-1.5 text-muted-foreground'>
            <li>
              <Link href='/user/profile' className='hover:text-foreground transition-colors'>
                {dict.footer.profile}
              </Link>
            </li>
            <li>
              <Link href='/user/orders' className='hover:text-foreground transition-colors'>
                {dict.footer.orderHistory}
              </Link>
            </li>
          </ul>
        </div>
      </div>

      <div className='border-t border-border/60 py-5 text-center text-xs text-muted-foreground'>
        &copy; {currentYear} {APP_NAME}. {dict.footer.rights}
      </div>
    </footer>
  );
};

export default Footer;
