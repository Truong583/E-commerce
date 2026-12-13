import DashboardLayout from '@/components/shared/dashboard-layout';
import type { NavLink } from '@/components/shared/dashboard-nav';

const adminLinks: NavLink[] = [
  { title: 'Overview', href: '/admin/overview' },
  { title: 'Products', href: '/admin/products' },
  { title: 'Orders', href: '/admin/orders' },
  { title: 'Users', href: '/admin/users' },
];

export default function AdminLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return <DashboardLayout links={adminLinks}>{children}</DashboardLayout>;
}

