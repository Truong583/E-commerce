import DashboardLayout from '@/components/shared/dashboard-layout';
import type { NavLink } from '@/components/shared/dashboard-nav';

const userLinks: NavLink[] = [
  { title: 'Profile', href: '/user/profile' },
  { title: 'Orders', href: '/user/orders' },
];

export default function UserLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return <DashboardLayout links={userLinks}>{children}</DashboardLayout>;
}

