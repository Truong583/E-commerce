'use client';

import { useTransition } from 'react';
import { useRouter } from 'next/navigation';
import { useToast } from '@/hooks/use-toast';
import { addItemToCart, removeItemFromCart } from '@/lib/actions/cart.actions';
import { ArrowRight, Loader, Minus, Plus, ShoppingBag } from 'lucide-react';
import { Cart } from '@/types';
import Image from 'next/image';
import Link from 'next/link';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import {
  Table,
  TableBody,
  TableCell,
  TableHead,
  TableHeader,
  TableRow,
} from '@/components/ui/table';
import { formatCurrency } from '@/lib/utils';

const CartTable = ({ cart }: { cart?: Cart }) => {
  const router = useRouter();
  const { toast } = useToast();
  const [isPending, startTransition] = useTransition();

  return (
    <section className='py-4 space-y-6'>
      <h1 className='h2-bold'>Shopping Cart</h1>
      {!cart || cart.items.length === 0 ? (
        <div className='rounded-2xl border border-dashed border-border bg-card/50 p-10 sm:p-14 text-center space-y-4'>
          <div className='mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-secondary text-primary'>
            <ShoppingBag className='h-5 w-5' />
          </div>
          <div className='space-y-1.5'>
            <h2 className='font-heading text-xl font-semibold text-foreground'>
              Your shopping bag is empty
            </h2>
            <p className='text-sm text-muted-foreground max-w-[38ch] mx-auto'>
              Explore our curated collection and add your favorite pieces here.
            </p>
          </div>
          <Button asChild className='rounded-full px-6'>
            <Link href='/search'>Browse Catalog</Link>
          </Button>
        </div>
      ) : (
        <div className='grid grid-cols-1 md:grid-cols-4 gap-6 items-start'>
          <div className='overflow-x-auto rounded-2xl border border-border/70 bg-card md:col-span-3'>
            <Table>
              <TableHeader>
                <TableRow>
                  <TableHead>Item</TableHead>
                  <TableHead className='text-center'>Quantity</TableHead>
                  <TableHead className='text-right'>Price</TableHead>
                </TableRow>
              </TableHeader>
              <TableBody>
                {cart.items.map((item) => (
                  <TableRow key={item.slug}>
                    <TableCell>
                      <Link
                        href={`/product/${item.slug}`}
                        className='flex items-center gap-3 group'
                      >
                        <div className='relative h-16 w-12 shrink-0 overflow-hidden rounded-lg bg-secondary border border-border/60'>
                          <Image
                            src={item.image}
                            alt={item.name}
                            fill
                            sizes='48px'
                            className='object-cover object-center'
                          />
                        </div>
                        <span className='font-medium text-foreground group-hover:text-primary transition-colors line-clamp-2'>
                          {item.name}
                        </span>
                      </Link>
                    </TableCell>
                    <TableCell>
                      <div className='flex items-center justify-center gap-2'>
                        <Button
                          disabled={isPending}
                          variant='outline'
                          size='icon'
                          className='h-8 w-8 rounded-full'
                          aria-label={`Decrease quantity of ${item.name}`}
                          type='button'
                          onClick={() =>
                            startTransition(async () => {
                              const res = await removeItemFromCart(item.productId);
                              if (!res.success) {
                                toast({
                                  variant: 'destructive',
                                  description: res.message,
                                });
                              }
                            })
                          }
                        >
                          {isPending ? (
                            <Loader className='w-3.5 h-3.5 animate-spin' />
                          ) : (
                            <Minus className='w-3.5 h-3.5' />
                          )}
                        </Button>
                        <span className='w-6 text-center text-sm font-medium tabular-nums'>
                          {item.qty}
                        </span>
                        <Button
                          disabled={isPending}
                          variant='outline'
                          size='icon'
                          className='h-8 w-8 rounded-full'
                          aria-label={`Increase quantity of ${item.name}`}
                          type='button'
                          onClick={() =>
                            startTransition(async () => {
                              const res = await addItemToCart(item);
                              if (!res.success) {
                                toast({
                                  variant: 'destructive',
                                  description: res.message,
                                });
                              }
                            })
                          }
                        >
                          {isPending ? (
                            <Loader className='w-3.5 h-3.5 animate-spin' />
                          ) : (
                            <Plus className='w-3.5 h-3.5' />
                          )}
                        </Button>
                      </div>
                    </TableCell>
                    <TableCell className='text-right font-medium tabular-nums'>
                      {formatCurrency(item.price)}
                    </TableCell>
                  </TableRow>
                ))}
              </TableBody>
            </Table>
          </div>

          <div>
            <Card className='rounded-2xl border-border/70'>
              <CardContent className='p-5 space-y-4'>
                <h2 className='font-heading text-lg font-semibold'>
                  Order Summary
                </h2>
                <div className='flex items-center justify-between border-t border-border/60 pt-3 text-base'>
                  <span className='text-muted-foreground'>
                    Subtotal ({cart.items.reduce((a, c) => a + c.qty, 0)})
                  </span>
                  <span className='font-semibold tabular-nums text-foreground'>
                    {formatCurrency(cart.itemsPrice)}
                  </span>
                </div>
                <Button
                  onClick={() =>
                    startTransition(() => router.push('/shipping-address'))
                  }
                  className='w-full rounded-full h-11 font-semibold'
                  disabled={isPending}
                >
                  {isPending ? (
                    <Loader className='animate-spin w-4 h-4' />
                  ) : (
                    <ArrowRight className='w-4 h-4' />
                  )}
                  Proceed to Checkout
                </Button>
              </CardContent>
            </Card>
          </div>
        </div>
      )}
    </section>
  );
};

export default CartTable;

