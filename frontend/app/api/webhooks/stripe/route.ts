import crypto from 'node:crypto';
import { NextRequest, NextResponse } from 'next/server';
import { getBackendBaseUrl } from '@/lib/backend-api';
import { getStripe } from '@/lib/stripe';

export async function POST(req: NextRequest) {
  try {
    const signature = req.headers.get('stripe-signature');
    const webhookSecret = process.env.STRIPE_WEBHOOK_SECRET;
    const backendWebhookSecret = process.env.PAYMENT_WEBHOOK_SECRET;

    if (!signature || !webhookSecret) {
      return NextResponse.json(
        { error: 'Missing Stripe webhook signature or secret' },
        { status: 400 }
      );
    }

    if (!backendWebhookSecret) {
      return NextResponse.json(
        { error: 'Missing backend PAYMENT_WEBHOOK_SECRET configuration' },
        { status: 500 }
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
      const orderIdRaw = object.metadata?.orderId;
      const orderId = Number(orderIdRaw);
      if (!orderIdRaw || !Number.isInteger(orderId) || orderId <= 0) {
        return NextResponse.json(
          { error: 'Missing or invalid orderId in payment metadata' },
          { status: 400 }
        );
      }

      const payload = JSON.stringify({
        eventId: event.id,
        orderId,
        provider: 'Stripe',
        amount: (object.amount / 100).toFixed(2),
        paymentStatus: 'SUCCEEDED',
      });

      const hmac = crypto
        .createHmac('sha256', backendWebhookSecret)
        .update(payload, 'utf8')
        .digest('hex');

      const backendRes = await fetch(
        `${getBackendBaseUrl()}/api/payments/webhook`,
        {
          method: 'POST',
          headers: {
            'Content-Type': 'application/json',
            'X-Webhook-Signature': `sha256=${hmac}`,
          },
          body: payload,
          cache: 'no-store',
        }
      );

      if (!backendRes.ok) {
        return NextResponse.json(
          { error: 'Failed to forward payment event to backend' },
          { status: 502 }
        );
      }

      return NextResponse.json({
        message: 'Stripe payment event forwarded successfully',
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
