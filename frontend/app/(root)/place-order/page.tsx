import { Metadata } from 'next';
import Link from 'next/link';
import { redirect } from 'next/navigation';
import CheckoutSteps from '@/components/shared/checkout-steps';
import OrderItemsTable from '@/components/shared/order-items-table';
import OrderSummaryCard from '@/components/shared/order-summary-card';
import { Button } from '@/components/ui/button';
import { Card, CardContent } from '@/components/ui/card';
import { getMyCart } from '@/lib/actions/cart.actions';
import { requireCurrentUser } from '@/lib/auth-guard';
import { getSession } from '@/lib/session';
import PlaceOrderForm from './place-order-form';

export const metadata: Metadata = {
  title: 'Place Order',
};

const PlaceOrderPage = async () => {
  const cart = await getMyCart();
  if (!cart || cart.items.length === 0) redirect('/cart');

  const session = await getSession();
  if (!session?.user?.id) {
    redirect('/sign-in?callbackUrl=/place-order');
  }

  const user = await requireCurrentUser();

  if (!user.address) redirect('/shipping-address');
  if (!user.paymentMethod) redirect('/payment-method');

  const userAddress = user.address;

  return (
    <>
      <CheckoutSteps current={3} />
      <h1 className='py-4 h2-bold'>Place Order</h1>

      <div className='grid md:grid-cols-3 md:gap-5'>
        <div className='md:col-span-2 overflow-x-auto space-y-4'>
          {/* Shipping Address Card */}
          <Card>
            <CardContent className='p-4 gap-4'>
              <h2 className='text-xl pb-4 font-semibold'>Shipping Address</h2>
              <p>{userAddress.fullName}</p>
              <p>
                {userAddress.streetAddress}, {userAddress.city}{' '}
                {userAddress.postalCode}, {userAddress.country}
              </p>
              <div className='mt-3'>
                <Link href='/shipping-address'>
                  <Button variant='outline'>Edit</Button>
                </Link>
              </div>
            </CardContent>
          </Card>

          {/* Payment Method Card */}
          <Card>
            <CardContent className='p-4 gap-4'>
              <h2 className='text-xl pb-4 font-semibold'>Payment Method</h2>
              <p>{user.paymentMethod}</p>
              <div className='mt-3'>
                <Link href='/payment-method'>
                  <Button variant='outline'>Edit</Button>
                </Link>
              </div>
            </CardContent>
          </Card>

          {/* Order Items Table */}
          <OrderItemsTable items={cart.items} />
        </div>

        {/* Order Summary Column */}
        <div>
          <OrderSummaryCard
            itemsPrice={cart.itemsPrice}
            taxPrice={cart.taxPrice}
            shippingPrice={cart.shippingPrice}
            totalPrice={cart.totalPrice}
          >
            <PlaceOrderForm />
          </OrderSummaryCard>
        </div>
      </div>
    </>
  );
};

export default PlaceOrderPage;
