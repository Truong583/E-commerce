'use client';

import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Label } from '@/components/ui/label';
import { signUp } from '@/lib/actions/user.actions';
import { useActionState } from 'react';
import { useFormStatus } from 'react-dom';
import Link from 'next/link';
import { useSearchParams } from 'next/navigation';

function SignUpButton() {
  const { pending } = useFormStatus();
  return (
    <Button disabled={pending} className='w-full' variant='default'>
      {pending ? 'Submitting...' : 'Sign Up'}
    </Button>
  );
}

export default function SignUpForm() {
  const [data, action] = useActionState(signUp, {
    success: false,
    message: '',
  });

  const searchParams = useSearchParams();
  const callbackUrl = searchParams.get('callbackUrl') || '/';

  return (
    <form action={action}>
      <input type='hidden' name='callbackUrl' value={callbackUrl} />
      <div className='space-y-6'>
        {/* Name */}
        <div>
          <Label htmlFor='name'>Name</Label>
          <Input
            id='name'
            name='name'
            type='text'
            autoComplete='name'
            required
          />
        </div>

        {/* Email */}
        <div>
          <Label htmlFor='email'>Email</Label>
          <Input
            id='email'
            name='email'
            type='email'
            autoComplete='email'
            required
          />
        </div>

        {/* Password */}
        <div>
          <Label htmlFor='password'>Password</Label>
          <Input
            id='password'
            name='password'
            type='password'
            autoComplete='new-password'
            required
          />
        </div>

        {/* Confirm Password */}
        <div>
          <Label htmlFor='confirmPassword'>Confirm Password</Label>
          <Input
            id='confirmPassword'
            name='confirmPassword'
            type='password'
            autoComplete='new-password'
            required
          />
        </div>

        {/* Error / Success message */}
        {!data.success && data.message && (
          <div className='text-center text-destructive'>{data.message}</div>
        )}

        <SignUpButton />

        <div className='text-sm text-center text-muted-foreground'>
          Already have an account?{' '}
          <Link
            href='/sign-in'
            target='_self'
            className='text-primary font-medium underline underline-offset-4 hover:opacity-85'
          >
            Sign In
          </Link>
        </div>
      </div>
    </form>
  );
}

