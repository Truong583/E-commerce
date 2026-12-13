'use client';

import { createOrder } from '@/lib/actions/order.actions';
import { useTransition } from 'react';
import { useRouter } from 'next/navigation';
import { Button } from '@/components/ui/button';
import { useToast } from '@/hooks/use-toast';
import { Check, Loader } from 'lucide-react';

export default function PlaceOrderForm() {
  const router = useRouter();
  const { toast } = useToast();
  const [isPending, startTransition] = useTransition();

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();

    startTransition(async () => {
      const res = await createOrder();

      if (res.redirectTo) {
        router.push(res.redirectTo);
      } else if (!res.success) {
        toast({
          variant: 'destructive',
          description: res.message,
        });
      }
    });
  };

  return (
    <form onSubmit={handleSubmit} className='w-full'>
      <Button disabled={isPending} className='w-full'>
        {isPending ? (
          <Loader className='w-4 h-4 animate-spin' />
        ) : (
          <Check className='w-4 h-4' />
        )}{' '}
        Place Order
      </Button>
    </form>
  );
}

