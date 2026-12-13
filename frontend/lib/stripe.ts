import Stripe from 'stripe';

/**
 * Lazily instantiate the Stripe client at request time so Next.js builds
 * (including Docker multi-stage builds without runtime secrets) never fail.
 */
export function getStripe(): Stripe {
  const apiKey = process.env.STRIPE_SECRET_KEY;
  if (!apiKey) {
    throw new Error('STRIPE_SECRET_KEY is not configured');
  }
  return new Stripe(apiKey);
}

