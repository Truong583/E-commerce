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
import { auth } from '@/auth';
import { getSafeCallbackUrl } from '@/lib/utils';
import CredentialsSignInForm from './credentials-sign-in-form';

export default async function SignInPage(props: {
  searchParams: Promise<{
    callbackUrl: string;
  }>;
}) {
  const { callbackUrl } = await props.searchParams;

  // Nếu đã đăng nhập rồi → redirect về callbackUrl hoặc trang chủ
  const session = await auth();
  if (session) redirect(getSafeCallbackUrl(callbackUrl));

  return (
    <div className='w-full max-w-md mx-auto'>
      <Card>
        <CardHeader className='space-y-4'>
          <Link href='/' className='flex-center'>
            <Image
              src='/images/logo.svg'
              width={100}
              height={100}
              alt={`${APP_NAME} logo`}
            />
          </Link>
          <CardTitle className='text-center'>Sign In</CardTitle>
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

