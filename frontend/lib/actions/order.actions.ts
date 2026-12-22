'use server';

import { revalidatePath } from 'next/cache';
import { isRedirectError } from 'next/dist/client/components/redirect-error';
import {
  BackendApiError,
  backendFetch,
  type BackendOrderResponse,
  type BackendPageResponse,
  type BackendProductResponse,
  type BackendRevenueReportResponse,
  type BackendUserResponse,
} from '@/lib/backend-api';
import { requireAdmin, requireAuth, requireCurrentUser } from '@/lib/auth-guard';
import { PAGE_SIZE } from '@/lib/constants';
import { formatError } from '@/lib/utils';
import { Order, ShippingAddress } from '@/types';
import { getMyCart } from './cart.actions';

function mapBackendOrder(o: BackendOrderResponse): Order {
  const shippingAddress: ShippingAddress = o.shippingAddress
    ? {
        fullName: o.shippingAddress.fullName,
        streetAddress: o.shippingAddress.street,
        city: o.shippingAddress.city,
        postalCode: o.shippingAddress.postalCode,
        country: o.shippingAddress.country,
      }
    : {
        fullName: o.customerName ?? 'Customer',
        streetAddress: 'N/A',
        city: 'N/A',
        postalCode: '00000',
        country: 'N/A',
      };

  return {
    id: String(o.id),
    userId: '',
    paymentMethod: o.paymentMethod,
    itemsPrice: Number(o.itemsPrice).toFixed(2),
    shippingPrice: Number(o.shippingPrice).toFixed(2),
    taxPrice: Number(o.taxPrice).toFixed(2),
    totalPrice: Number(o.totalPrice).toFixed(2),
    isPaid: Boolean(o.isPaid),
    paidAt: o.paidAt ? new Date(o.paidAt) : null,
    isDelivered: Boolean(o.isDelivered),
    deliveredAt: o.deliveredAt ? new Date(o.deliveredAt) : null,
    createdAt: new Date(o.createdAt),
    shippingAddress,
    orderItems: (o.items ?? []).map((item) => ({
      productId: String(item.productId),
      slug: item.productSlug,
      image: item.imageUrl,
      name: item.productName,
      price: Number(item.unitPrice).toFixed(2),
      qty: item.quantity,
    })),
    user: {
      name: o.customerName ?? 'Customer',
      email: o.customerEmail ?? '',
    },
    paymentResult: null,
  };
}

// Create Order via Spring Boot atomic @Transactional endpoint
export async function createOrder() {
  try {
    await requireAuth();
    const [cart, user] = await Promise.all([
      getMyCart(),
      requireCurrentUser(),
    ]);

    if (!cart || cart.items.length === 0) {
      return {
        success: false,
        message: 'Your cart is empty',
        redirectTo: '/cart',
      };
    }

    if (!user.addressId) {
      return {
        success: false,
        message: 'No shipping address',
        redirectTo: '/shipping-address',
      };
    }

    if (!user.paymentMethod) {
      return {
        success: false,
        message: 'No payment method',
        redirectTo: '/payment-method',
      };
    }

    const created = await backendFetch<BackendOrderResponse>('/api/orders', {
      method: 'POST',
      auth: true,
      body: {
        shippingAddressId: Number(user.addressId),
        paymentMethod: user.paymentMethod,
      },
    });

    revalidatePath('/cart');
    revalidatePath('/user/orders');

    return {
      success: true,
      message: 'Order created successfully',
      redirectTo: `/order/${created.id}`,
    };
  } catch (error) {
    if (isRedirectError(error)) throw error;
    return { success: false, message: formatError(error) };
  }
}

// Get order by ID (Backend enforces OwnershipGuard anti-IDOR + Admin access)
export async function getOrderById(orderId: string): Promise<Order | null> {
  await requireAuth();
  try {
    const order = await backendFetch<BackendOrderResponse>(
      `/api/orders/${encodeURIComponent(orderId)}`,
      { auth: true, cache: 'no-store' }
    );
    return mapBackendOrder(order);
  } catch (error) {
    if (
      error instanceof BackendApiError &&
      (error.status === 403 || error.status === 404)
    ) {
      return null;
    }
    throw error;
  }
}

// Mark order as paid (owner or admin)
export async function payOrder(orderId: string) {
  try {
    await requireAuth();
    await backendFetch<BackendOrderResponse>(
      `/api/orders/${encodeURIComponent(orderId)}/pay`,
      { method: 'PUT', auth: true }
    );

    revalidatePath(`/order/${orderId}`);
    revalidatePath('/user/orders');

    return {
      success: true,
      message: 'Order marked as paid',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

type SalesDataType = {
  month: string;
  totalSales: number;
}[];

// Get sales data and order summary (Admin)
export async function getOrderSummary() {
  await requireAdmin();

  const [revenue, latestOrdersPage, productsPage, users] = await Promise.all([
    backendFetch<BackendRevenueReportResponse>('/api/admin/reports/revenue', {
      auth: true,
      cache: 'no-store',
    }),
    backendFetch<BackendPageResponse<BackendOrderResponse>>(
      '/api/admin/orders?page=0&size=6',
      { auth: true, cache: 'no-store' }
    ),
    backendFetch<BackendPageResponse<BackendProductResponse>>(
      '/api/products?page=0&size=1',
      { cache: 'no-store' }
    ),
    backendFetch<BackendUserResponse[]>('/api/admin/users', {
      auth: true,
      cache: 'no-store',
    }),
  ]);

  const salesData: SalesDataType = (revenue.dailyBreakdown ?? []).map((entry) => ({
    month: entry.date,
    totalSales: Number(entry.grossRevenue ?? 0),
  }));

  return {
    ordersCount: revenue.totalOrders,
    productsCount: productsPage.totalElements,
    usersCount: users.length,
    totalSales: { _sum: { totalPrice: revenue.grossRevenue ?? '0.00' } },
    latestOrders: (latestOrdersPage.content ?? []).map(mapBackendOrder),
    salesData,
  };
}

// Get All Orders (Admin)
export async function getAllOrders({
  limit = PAGE_SIZE,
  page,
}: {
  limit?: number;
  page: number;
}) {
  await requireAdmin();
  const res = await backendFetch<BackendPageResponse<BackendOrderResponse>>(
    `/api/admin/orders?page=${Math.max(0, page - 1)}&size=${limit}`,
    { auth: true, cache: 'no-store' }
  );

  return {
    data: (res.content ?? []).map(mapBackendOrder),
    totalPages: Math.max(1, res.totalPages),
  };
}

// Cancel Order (Admin — audit-preserving cancel + atomic stock restore)
export async function deleteOrder(id: string) {
  try {
    await requireAdmin();
    await backendFetch<BackendOrderResponse>(
      `/api/orders/${encodeURIComponent(id)}/cancel`,
      { method: 'POST', auth: true }
    );

    revalidatePath('/admin/orders');

    return {
      success: true,
      message: 'Order cancelled and stock restored',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Get current customer's orders
export async function getMyOrders({
  limit = PAGE_SIZE,
  page,
}: {
  limit?: number;
  page: number;
}) {
  await requireAuth();
  const allOrders = await backendFetch<BackendOrderResponse[]>(
    '/api/orders/me',
    { auth: true, cache: 'no-store' }
  );

  const mapped = (allOrders ?? []).map(mapBackendOrder);
  const currentPage = Math.max(1, page);
  const start = (currentPage - 1) * limit;

  return {
    data: mapped.slice(start, start + limit),
    totalPages: Math.max(1, Math.ceil(mapped.length / limit)),
  };
}
