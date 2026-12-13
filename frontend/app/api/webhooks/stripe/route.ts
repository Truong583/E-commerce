import { NextRequest, NextResponse } from 'next/server';
import { getStripe } from '@/lib/stripe';
import { updateOrderToPaid } from '@/lib/actions/order.actions';

export async function POST(req: NextRequest) {
  try {
    const signature = req.headers.get('stripe-signature');
    const webhookSecret = process.env.STRIPE_WEBHOOK_SECRET;
    if (!signature || !webhookSecret) {
      return NextResponse.json(
        { error: 'Missing Stripe webhook signature or secret' },
        { status: 400 }
      );
    }

    const stripe = getStripe();
    const event = stripe.webhooks.constructEvent(
      await req.text(),
      signature,
      webhookSecret
    );

    if (event.type === 'charge.succeeded') {
      const { object } = event.data;
      const orderId = object.metadata?.orderId;
      if (!orderId) {
        return NextResponse.json(
          { error: 'Missing orderId in payment metadata' },
          { status: 400 }
        );
      }

      await updateOrderToPaid({
        orderId,
        paymentResult: {
          id: object.id,
          status: 'COMPLETED',
          email_address: object.billing_details.email ?? '',
          pricePaid: (object.amount / 100).toFixed(),
        },
      });

      return NextResponse.json({
        message: 'updateOrderToPaid was successful',
      });
    }

    return NextResponse.json({
      message: 'Event is not charge.succeeded',
    });
  } catch {
    return NextResponse.json(
      { error: 'Webhook processing failed' },
      { status: 400 }
    );
  }
}

