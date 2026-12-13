'use server';

import { prisma } from '@/db/prisma';
import { convertToPlainObject, formatError } from '@/lib/utils';
import { LATEST_PRODUCTS_LIMIT, PAGE_SIZE } from '@/lib/constants';
import { revalidatePath } from 'next/cache';
import { insertProductSchema, updateProductSchema } from '@/lib/validator';
import { requireAdmin } from '@/lib/auth-guard';
import { z } from 'zod';
import { Prisma } from '@prisma/client';

// Get latest products
export async function getLatestProducts() {
  const data = await prisma.product.findMany({
    take: LATEST_PRODUCTS_LIMIT,
    orderBy: { createdAt: 'desc' },
  });

  return convertToPlainObject(data);
}

// Get single product by slug
export async function getProductBySlug(slug: string) {
  try {
    const product = await prisma.product.findFirst({
      where: { slug },
    });
    if (product) return product;
  } catch {
    // Fallback to sample data when local DB is offline
  }

  const sampleData = (await import('@/db/sample-data')).default;
  const fallback = sampleData.products.find((p) => p.slug === slug);
  if (!fallback) return null;

  return {
    ...fallback,
    id: `sample-${fallback.slug}`,
    price: fallback.price.toString(),
    rating: fallback.rating.toString(),
    createdAt: new Date(),
  };
}

// Get single product by id
export async function getProductById(productId: string) {
  const data = await prisma.product.findFirst({
    where: { id: productId },
  });
  return convertToPlainObject(data);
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
}) {
  const queryFilter: Prisma.ProductWhereInput =
    query && query !== 'all'
      ? {
          name: {
            contains: query,
            mode: 'insensitive',
          } as Prisma.StringFilter,
        }
      : {};

  const categoryFilter = category && category !== 'all' ? { category } : {};

  const ratingFilter =
    rating && rating !== 'all'
      ? {
          rating: {
            gte: Number(rating),
          },
        }
      : {};

  const priceFilter: Prisma.ProductWhereInput =
    price && price !== 'all'
      ? {
          price: {
            gte: Number(price.split('-')[0]),
            lte: Number(price.split('-')[1]),
          },
        }
      : {};

  const where: Prisma.ProductWhereInput = {
    ...queryFilter,
    ...categoryFilter,
    ...priceFilter,
    ...ratingFilter,
  };

  try {
    const [data, dataCount] = await Promise.all([
      prisma.product.findMany({
        where,
        orderBy:
          sort === 'lowest'
            ? { price: 'asc' }
            : sort === 'highest'
            ? { price: 'desc' }
            : sort === 'rating'
            ? { rating: 'desc' }
            : { createdAt: 'desc' },
        skip: (page - 1) * limit,
        take: limit,
      }),
      prisma.product.count({ where }),
    ]);

    return {
      data,
      totalPages: Math.ceil(dataCount / limit),
    };
  } catch {
    const sampleData = (await import('@/db/sample-data')).default;
    let filtered = sampleData.products.map((p) => ({
      ...p,
      id: `sample-${p.slug}`,
      price: p.price.toString(),
      rating: p.rating.toString(),
      createdAt: new Date(),
    }));

    if (query && query !== 'all') {
      const qLower = query.toLowerCase();
      filtered = filtered.filter((p) => p.name.toLowerCase().includes(qLower));
    }

    if (category && category !== 'all') {
      filtered = filtered.filter((p) => p.category === category);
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
    const start = (page - 1) * limit;
    return {
      data: filtered.slice(start, start + limit),
      totalPages,
    };
  }
}

// Create Product
export async function createProduct(data: z.infer<typeof insertProductSchema>) {
  try {
    await requireAdmin();
    const product = insertProductSchema.parse(data);
    await prisma.product.create({ data: product });

    revalidatePath('/admin/products');

    return {
      success: true,
      message: 'Product created successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Update Product
export async function updateProduct(data: z.infer<typeof updateProductSchema>) {
  try {
    await requireAdmin();
    const product = updateProductSchema.parse(data);
    const productExists = await prisma.product.findFirst({
      where: { id: product.id },
    });

    if (!productExists) throw new Error('Product not found');

    await prisma.product.update({
      where: { id: product.id },
      data: product,
    });

    revalidatePath('/admin/products');

    return {
      success: true,
      message: 'Product updated successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Delete Product
export async function deleteProduct(id: string) {
  try {
    await requireAdmin();
    const productExists = await prisma.product.findFirst({
      where: { id },
    });

    if (!productExists) throw new Error('Product not found');

    await prisma.product.delete({ where: { id } });

    revalidatePath('/admin/products');

    return {
      success: true,
      message: 'Product deleted successfully',
    };
  } catch (error) {
    return { success: false, message: formatError(error) };
  }
}

// Get all categories
export async function getAllCategories() {
  try {
    const data = await prisma.product.groupBy({
      by: ['category'],
      _count: true,
    });
    if (data.length > 0) return data;
  } catch {
    // Fallback to sample categories when local DB is offline
  }

  const sampleData = (await import('@/db/sample-data')).default;
  const counts = new Map<string, number>();
  for (const product of sampleData.products) {
    counts.set(product.category, (counts.get(product.category) ?? 0) + 1);
  }
  return Array.from(counts.entries()).map(([category, count]) => ({
    category,
    _count: count,
  }));
}

// Get featured products
export async function getFeaturedProducts() {
  const data = await prisma.product.findMany({
    where: { isFeatured: true },
    orderBy: { createdAt: 'desc' },
    take: 4,
  });

  return convertToPlainObject(data);
}

