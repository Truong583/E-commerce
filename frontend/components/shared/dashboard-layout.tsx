import { APP_NAME } from '@/lib/constants';
import Image from 'next/image';
import Link from 'next/link';
import Menu from '@/components/shared/header/menu';
import DashboardNav, { type NavLink } from '@/components/shared/dashboard-nav';

interface DashboardLayoutProps {
  links: NavLink[];
  children: React.ReactNode;
}

export default function DashboardLayout({
  links,
  children,
}: DashboardLayoutProps) {
  return (
    <div className='flex flex-col'>
      <div className='border-b container mx-auto'>
        <div className='flex h-16 items-center px-4'>
          <Link href='/' className='w-22 mr-6'>
            <Image
              src='/images/logo.svg'
              width={48}
              height={48}
              alt={`${APP_NAME} logo`}
            />
          </Link>
          <DashboardNav links={links} />
          <div className='ml-auto flex items-center space-x-4'>
            <Menu />
          </div>
        </div>
      </div>
      <div className='flex-1 space-y-4 p-8 pt-6 container mx-auto'>
        {children}
      </div>
    </div>
  );
}

