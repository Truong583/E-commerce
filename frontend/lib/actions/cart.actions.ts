'use server';

import { revalidatePath } from 'next/cache';
import {
  backendFetch,
  type BackendCartResponse,
} from '@/lib/backend-api';
import { getSession } from '@/lib/session';
import { formatError } from '@/lib/utils';
import { cartItemSchema } from '@/lib/validator';
import { Cart, CartItem } from '@/types';

function mapBackendCart(cart: BackendCartResponse): Cart {
  return {
    items: (cart.items ?? []).map((item) => ({
      itemId: String(item.itemId),
      productId: String(item.productId),
      name: item.productName,
      slug: item.productSlug,
      qty: item.quantity,
      image: item.imageUrl,
      price: Number(item.unitPrice).toFixed(2),
    })),
    itemsPrice: Number(cart.itemsPrice ?? 0).toFixed(2),
    shippingPrice: Number(cart.shippingPrice ?? 0).toFixed(2),
    taxPrice: Number(cart.taxPrice ?? 0).toFixed(2),
    totalPrice: Number(cart.totalPrice ?? 0).toFixed(2),
  };
}

// Add item to cart via Spring Boot REST API
export async function addItemToCart(data: CartItem) {
  try {
    const session = await getSession();
    if (!session?.user?.id) {
      return {
        success: false,
        message: 'Please sign in as a customer to add items to your cart',
      };
    }

    const item = cartItemSchema.parse(data);
    const numericProductId = Number(item.productId);
    if (!Number.isInteger(numericProductId) || numericProductId <= 0) {
      return {
        success: false,
        message: 'Product is not available for direct checkout right now',
      };
    }

    await backendFetch<BackendCartResponse>('/api/carts/me/items', {
      method: 'POST',
      auth: true,
      body: {
        productId: numericProductId,
        quantity: 1,
      },
    });

    revalidatePath('/cart');
    revalidatePath(`/product/${item.slug}`);

    return {
      success: true,
      message: `${item.name} added to cart`,
    };
  } catch (error) {
    return {
      success: false,
      message: formatError(error),
    };
  }
}

// Get current authenticated customer cart from Spring Boot REST API
export async function getMyCart(): Promise<Cart | undefined> {
  try {
    const session = await getSession();
    if (!session?.user?.id) return undefined;

    const cart = await backendFetch<BackendCartResponse>('/api/carts/me', {
      auth: true,
      cache: 'no-store',
    });

    if (!cart || !Array.isArray(cart.items) || cart.items.length === 0) {
      return undefined;
    }

    return mapBackendCart(cart);
  } catch {
    return undefined;
  }
}

// Remove (or decrement) item from cart via Spring Boot REST API
export async function removeItemFromCart(productId: string) {
  try {
    const session = await getSession();
    if (!session?.user?.id) {
      throw new Error('Please sign in to manage your cart');
    }

    const cart = await backendFetch<BackendCartResponse>('/api/carts/me', {
      auth: true,
      cache: 'no-store',
    });

    const exist = (cart.items ?? []).find(
      (x) => String(x.productId) === productId
    );
    if (!exist) throw new Error('Item not found');

    if (exist.quantity <= 1) {
      await backendFetch<BackendCartResponse>(
        `/api/carts/me/items/${exist.itemId}`,
        {
          method: 'DELETE',
          auth: true,
        }
      );
    } else {
      await backendFetch<BackendCartResponse>(
        `/api/carts/me/items/${exist.itemId}`,
        {
          method: 'PATCH',
          auth: true,
          body: { quantity: exist.quantity - 1 },
        }
      );
    }

    revalidatePath('/cart');
    revalidatePath(`/product/${exist.productSlug}`);

    return {
      success: true,
      message: `${exist.productName} was removed from cart`,
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}
