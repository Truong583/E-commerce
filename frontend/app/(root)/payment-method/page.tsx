import { Metadata } from 'next';
import { redirect } from 'next/navigation';
import { requireCurrentUser } from '@/lib/auth-guard';
import { getSession } from '@/lib/session';
import PaymentMethodForm from './payment-method-form';

export const metadata: Metadata = {
  title: 'Select Payment Method',
};

const PaymentMethodPage = async () => {
  const session = await getSession();
  if (!session?.user?.id) {
    redirect('/sign-in?callbackUrl=/payment-method');
  }

  const user = await requireCurrentUser();

  return (
    <>
      <PaymentMethodForm preferredPaymentMethod={user.paymentMethod} />
    </>
  );
};

export default PaymentMethodPage;
