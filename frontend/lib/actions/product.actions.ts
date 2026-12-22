'use server';

import { revalidatePath } from 'next/cache';
import { z } from 'zod';
import {
  BackendApiError,
  backendFetch,
  type BackendCategoryResponse,
  type BackendPageResponse,
  type BackendProductResponse,
} from '@/lib/backend-api';
import { requireAdmin } from '@/lib/auth-guard';
import { LATEST_PRODUCTS_LIMIT, PAGE_SIZE } from '@/lib/constants';
import { formatError } from '@/lib/utils';
import { insertProductSchema, updateProductSchema } from '@/lib/validator';

export type MappedProduct = {
  id: string;
  categoryId?: number;
  category: string;
  productType?: string;
  name: string;
  slug: string;
  brand: string;
  description: string;
  price: string;
  stock: number;
  images: string[];
  rating: string;
  numReviews: number;
  isFeatured: boolean;
  banner: string | null;
  merchant?: string;
  affiliateUrl?: string;
  highlightTag?: string;
  createdAt: Date;
};

function mapBackendProduct(p: BackendProductResponse): MappedProduct {
  const images =
    Array.isArray(p.images) && p.images.length > 0
      ? p.images
      : p.imageUrl
        ? [p.imageUrl]
        : [];
  return {
    id: String(p.id),
    categoryId: p.categoryId,
    category: p.categoryName,
    productType: p.productType,
    name: p.name,
    slug: p.slug,
    brand: p.brand,
    description: p.description,
    price: Number(p.price).toFixed(2),
    stock: p.stockQuantity,
    images,
    rating: Number(p.rating ?? 0).toFixed(2),
    numReviews: p.numReviews ?? 0,
    isFeatured: Boolean(p.isFeatured),
    banner: null,
    merchant: p.merchant ?? undefined,
    affiliateUrl: p.affiliateUrl ?? undefined,
    highlightTag: p.highlightTag ?? undefined,
    createdAt: new Date(),
  };
}

function isOfflineNetworkError(error: unknown): boolean {
  if (error instanceof BackendApiError) return false;
  return true;
}

async function loadSampleProducts(): Promise<MappedProduct[]> {
  const sampleData = (await import('@/db/sample-data')).default;
  return sampleData.products.map((p) => ({
    ...p,
    id: `sample-${p.slug}`,
    price: Number(p.price).toFixed(2),
    rating: Number(p.rating).toFixed(2),
    banner: p.banner ?? null,
    createdAt: new Date(),
  }));
}

async function resolveCategoryId(categoryNameOrSlug: string): Promise<number> {
  const categories = await backendFetch<BackendCategoryResponse[]>(
    '/api/categories',
    { cache: 'no-store' }
  );
  if (categories.length === 0) {
    throw new Error('No product categories available in backend');
  }
  const normalized = categoryNameOrSlug.trim().toLowerCase();
  const matched = categories.find(
    (c) =>
      c.name.toLowerCase() === normalized || c.slug.toLowerCase() === normalized
  );
  return (matched ?? categories[0]).id;
}

// Get latest products
export async function getLatestProducts(): Promise<MappedProduct[]> {
  try {
    const res = await backendFetch<
      BackendPageResponse<BackendProductResponse>
    >(`/api/products?sort=newest&page=0&size=${LATEST_PRODUCTS_LIMIT}`, {
      revalidate: 60,
    });
    return res.content.map(mapBackendProduct);
  } catch {
    const samples = await loadSampleProducts();
    return samples.slice(0, LATEST_PRODUCTS_LIMIT);
  }
}

// Get single product by slug
export async function getProductBySlug(
  slug: string
): Promise<MappedProduct | null> {
  try {
    const product = await backendFetch<BackendProductResponse>(
      `/api/products/${encodeURIComponent(slug)}`,
      { cache: 'no-store' }
    );
    return mapBackendProduct(product);
  } catch (error) {
    if (error instanceof BackendApiError && error.status === 404) {
      return null;
    }
    if (!isOfflineNetworkError(error)) {
      return null;
    }
  }

  const samples = await loadSampleProducts();
  return samples.find((p) => p.slug === slug) ?? null;
}

// Get single product by id (Admin)
export async function getProductById(
  productId: string
): Promise<MappedProduct | null> {
  try {
    const product = await backendFetch<BackendProductResponse>(
      `/api/admin/products/${encodeURIComponent(productId)}`,
      { auth: true, cache: 'no-store' }
    );
    return mapBackendProduct(product);
  } catch (error) {
    if (error instanceof BackendApiError && error.status === 404) {
      return null;
    }
    throw error;
  }
}

// Get all products (Admin & Search)
export async function getAllProducts({
  query = '',
  limit = PAGE_SIZE,
  page = 1,
  category = '',
  price,
  rating,
  sort,
}: {
  query?: string;
  limit?: number;
  page?: number;
  category?: string;
  price?: string;
  rating?: string;
  sort?: string;
}): Promise<{ data: MappedProduct[]; totalPages: number }> {
  const params = new URLSearchParams();
  if (query && query !== 'all') {
    params.set('keyword', query);
  }
  if (category && category !== 'all') {
    params.set('category', category);
  }
  if (price && price !== 'all') {
    const [minStr, maxStr] = price.split('-');
    const minPrice = Number(minStr);
    const maxPrice = Number(maxStr);
    if (!Number.isNaN(minPrice)) params.set('minPrice', String(minPrice));
    if (!Number.isNaN(maxPrice)) params.set('maxPrice', String(maxPrice));
  }
  if (rating && rating !== 'all') {
    const minRating = Number(rating);
    if (!Number.isNaN(minRating)) params.set('minRating', String(minRating));
  }
  if (sort) {
    params.set('sort', sort);
  }
  params.set('page', String(Math.max(0, page - 1)));
  params.set('size', String(limit));

  try {
    const res = await backendFetch<
      BackendPageResponse<BackendProductResponse>
    >(`/api/products?${params.toString()}`, { cache: 'no-store' });

    return {
      data: res.content.map(mapBackendProduct),
      totalPages: Math.max(1, res.totalPages),
    };
  } catch (error) {
    if (!isOfflineNetworkError(error)) {
      throw error;
    }
  }

  let filtered = await loadSampleProducts();
  if (query && query !== 'all') {
    const qLower = query.toLowerCase();
    filtered = filtered.filter((p) => p.name.toLowerCase().includes(qLower));
  }
  if (category && category !== 'all') {
    const cLower = category.toLowerCase();
    filtered = filtered.filter((p) => p.category.toLowerCase() === cLower);
  }
  if (rating && rating !== 'all') {
    const minRating = Number(rating);
    if (!Number.isNaN(minRating)) {
      filtered = filtered.filter((p) => Number(p.rating) >= minRating);
    }
  }
  if (price && price !== 'all') {
    const [minStr, maxStr] = price.split('-');
    const minPrice = Number(minStr);
    const maxPrice = Number(maxStr);
    if (!Number.isNaN(minPrice) && !Number.isNaN(maxPrice)) {
      filtered = filtered.filter(
        (p) => Number(p.price) >= minPrice && Number(p.price) <= maxPrice
      );
    }
  }
  if (sort === 'lowest') {
    filtered.sort((a, b) => Number(a.price) - Number(b.price));
  } else if (sort === 'highest') {
    filtered.sort((a, b) => Number(b.price) - Number(a.price));
  } else if (sort === 'rating') {
    filtered.sort((a, b) => Number(b.rating) - Number(a.rating));
  }

  const totalPages = Math.max(1, Math.ceil(filtered.length / limit));
  const start = (Math.max(1, page) - 1) * limit;
  return {
    data: filtered.slice(start, start + limit),
    totalPages,
  };
}

// Create Product (Admin)
export async function createProduct(data: z.infer<typeof insertProductSchema>) {
  try {
    await requireAdmin();
    const product = insertProductSchema.parse(data);
    const categoryId = await resolveCategoryId(product.category);

    await backendFetch<BackendProductResponse>('/api/admin/products', {
      method: 'POST',
      auth: true,
      body: {
        categoryId,
        productType: 'DIRECT',
        name: product.name,
        slug: product.slug,
        brand: product.brand,
        description: product.description,
        price: Number(product.price),
        stockQuantity: product.stock,
        imageUrl: product.images[0],
        images: product.images,
        isFeatured: product.isFeatured,
        active: true,
      },
    });

    revalidatePath('/admin/products');
    revalidatePath('/');

    return {
      success: true,
      message: 'Product created successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Update Product (Admin)
export async function updateProduct(data: z.infer<typeof updateProductSchema>) {
  try {
    await requireAdmin();
    const product = updateProductSchema.parse(data);
    const categoryId = await resolveCategoryId(product.category);

    await backendFetch<BackendProductResponse>(
      `/api/admin/products/${encodeURIComponent(product.id)}`,
      {
        method: 'PUT',
        auth: true,
        body: {
          categoryId,
          productType: 'DIRECT',
          name: product.name,
          slug: product.slug,
          brand: product.brand,
          description: product.description,
          price: Number(product.price),
          stockQuantity: product.stock,
          imageUrl: product.images[0],
          images: product.images,
          isFeatured: product.isFeatured,
          active: true,
        },
      }
    );

    revalidatePath('/admin/products');
    revalidatePath('/');

    return {
      success: true,
      message: 'Product updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Delete Product (Admin)
export async function deleteProduct(id: string) {
  try {
    await requireAdmin();
    const res = await backendFetch<{ message?: string }>(
      `/api/admin/products/${encodeURIComponent(id)}`,
      {
        method: 'DELETE',
        auth: true,
      }
    );

    revalidatePath('/admin/products');
    revalidatePath('/');

    return {
      success: true,
      message: res?.message || 'Product deleted successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Get all categories
export async function getAllCategories(): Promise<
  Array<{ category: string; slug: string; _count: number }>
> {
  try {
    const categories = await backendFetch<BackendCategoryResponse[]>(
      '/api/categories',
      { revalidate: 60 }
    );
    if (categories.length > 0) {
      return categories.map((c) => ({
        category: c.name,
        slug: c.slug,
        _count: c.productCount,
      }));
    }
  } catch {
    // Fallback to sample categories when backend is offline
  }

  const sampleData = (await import('@/db/sample-data')).default;
  const counts = new Map<string, number>();
  for (const product of sampleData.products) {
    counts.set(product.category, (counts.get(product.category) ?? 0) + 1);
  }
  return Array.from(counts.entries()).map(([category, count]) => ({
    category,
    slug: category.toLowerCase().replace(/[^a-z0-9]+/g, '-'),
    _count: count,
  }));
}

// Get featured products
export async function getFeaturedProducts(): Promise<MappedProduct[]> {
  try {
    const res = await backendFetch<
      BackendPageResponse<BackendProductResponse>
    >('/api/products?featured=true&sort=newest&page=0&size=4', {
      revalidate: 60,
    });
    return res.content.map(mapBackendProduct);
  } catch {
    const samples = await loadSampleProducts();
    return samples.filter((p) => p.isFeatured).slice(0, 4);
  }
}
