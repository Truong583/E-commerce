'use client';

import { Badge } from '@/components/ui/badge';
import { Card, CardContent } from '@/components/ui/card';
import OrderItemsTable from '@/components/shared/order-items-table';
import OrderSummaryCard from '@/components/shared/order-summary-card';
import { formatDateTime, formatId } from '@/lib/utils';
import { Order } from '@/types';

const OrderDetailsTable = ({ order }: { order: Order }) => {
  const {
    id,
    shippingAddress,
    orderItems,
    itemsPrice,
    shippingPrice,
    taxPrice,
    totalPrice,
    paymentMethod,
    isPaid,
    paidAt,
    isDelivered,
    deliveredAt,
  } = order;

  const address = shippingAddress;

  return (
    <>
      <h1 className='py-4 text-2xl font-bold'>Order {formatId(id)}</h1>
      <div className='grid md:grid-cols-3 md:gap-5'>
        <div className='overflow-x-auto md:col-span-2 space-y-4'>
          {/* Payment Method Card */}
          <Card>
            <CardContent className='p-4 gap-4'>
              <h2 className='text-xl pb-4 font-semibold'>Payment Method</h2>
              <p className='mb-2'>{paymentMethod}</p>
              {isPaid ? (
                <Badge variant='secondary'>
                  Paid at {formatDateTime(paidAt!).dateTime}
                </Badge>
              ) : (
                <Badge variant='destructive'>Not paid</Badge>
              )}
            </CardContent>
          </Card>

          {/* Shipping Address Card */}
          <Card>
            <CardContent className='p-4 gap-4'>
              <h2 className='text-xl pb-4 font-semibold'>Shipping Address</h2>
              <p>{address.fullName}</p>
              <p className='mb-2'>
                {address.streetAddress}, {address.city} {address.postalCode},{' '}
                {address.country}
              </p>
              {isDelivered ? (
                <Badge variant='secondary'>
                  Delivered at {formatDateTime(deliveredAt!).dateTime}
                </Badge>
              ) : (
                <Badge variant='destructive'>Not delivered</Badge>
              )}
            </CardContent>
          </Card>

          {/* Order Items Card */}
          <OrderItemsTable items={orderItems} />
        </div>

        {/* Order Summary */}
        <div>
          <OrderSummaryCard
            title='Order Summary'
            itemsPrice={itemsPrice}
            taxPrice={taxPrice}
            shippingPrice={shippingPrice}
            totalPrice={totalPrice}
          />
        </div>
      </div>
    </>
  );
};

export default OrderDetailsTable;

