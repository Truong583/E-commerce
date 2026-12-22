import {
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
} from '@/components/ui/card';
import { APP_NAME } from '@/lib/constants';
import Image from 'next/image';
import Link from 'next/link';
import { redirect } from 'next/navigation';
import { getSession } from '@/lib/session';
import { getSafeCallbackUrl } from '@/lib/utils';
import CredentialsSignInForm from './credentials-sign-in-form';

export default async function SignInPage(props: {
  searchParams: Promise<{
    callbackUrl: string;
  }>;
}) {
  const { callbackUrl } = await props.searchParams;

  // Nếu đã đăng nhập rồi → redirect về callbackUrl hoặc trang chủ
  const session = await getSession();
  if (session) redirect(getSafeCallbackUrl(callbackUrl));

  return (
    <div className='w-full max-w-md mx-auto'>
      <Card className='rounded-2xl border-border/70'>
        <CardHeader className='space-y-3'>
          <Link href='/' className='flex-center gap-2.5'>
            <Image
              src='/images/logo.svg'
              width={40}
              height={40}
              alt={`${APP_NAME} logo`}
              className='h-10 w-10'
            />
            <span className='font-heading text-2xl font-semibold tracking-tight text-foreground'>
              {APP_NAME}
            </span>
          </Link>
          <CardTitle className='text-center font-heading text-2xl'>Sign In</CardTitle>
          <CardDescription className='text-center'>
            Sign in to your account
          </CardDescription>
        </CardHeader>
        <CardContent className='space-y-4'>
          {/* Form đăng nhập — component Client để dùng useFormState */}
          <CredentialsSignInForm />
        </CardContent>
      </Card>
    </div>
  );
}

