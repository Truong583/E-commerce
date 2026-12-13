import { Card, CardContent } from '@/components/ui/card';
import { formatCurrency } from '@/lib/utils';

interface OrderSummaryCardProps {
  itemsPrice: string | number;
  taxPrice: string | number;
  shippingPrice: string | number;
  totalPrice: string | number;
  title?: string;
  children?: React.ReactNode;
}

export default function OrderSummaryCard({
  itemsPrice,
  taxPrice,
  shippingPrice,
  totalPrice,
  title,
  children,
}: OrderSummaryCardProps) {
  return (
    <Card>
      <CardContent className='p-4 gap-4 space-y-4'>
        {title && <h2 className='text-xl pb-4 font-semibold'>{title}</h2>}
        <div className='flex justify-between'>
          <div>Items</div>
          <div>{formatCurrency(itemsPrice)}</div>
        </div>
        <div className='flex justify-between'>
          <div>Tax</div>
          <div>{formatCurrency(taxPrice)}</div>
        </div>
        <div className='flex justify-between'>
          <div>Shipping</div>
          <div>{formatCurrency(shippingPrice)}</div>
        </div>
        <div className='flex justify-between font-bold text-lg'>
          <div>Total</div>
          <div>{formatCurrency(totalPrice)}</div>
        </div>
        {children}
      </CardContent>
    </Card>
  );
}

