'use client';

import { useMemo, useState } from 'react';
import Link from 'next/link';
import ProductCard, {
  type ProductCardItem,
} from '@/components/shared/product/product-card';
import { getDictionary, type Locale } from '@/lib/i18n';

export default function AffiliateCatalog({
  products,
  locale = 'en',
}: {
  products: ProductCardItem[];
  locale?: Locale;
}) {
  const dict = getDictionary(locale);
  const [selectedChapter, setSelectedChapter] = useState<string>('all');

  const chapters = useMemo(() => {
    const unique = new Set<string>();
    for (const p of products) {
      if (p.category) unique.add(p.category);
    }
    return Array.from(unique);
  }, [products]);

  const visibleProducts = useMemo(() => {
    if (selectedChapter === 'all') return products;
    return products.filter((p) => p.category === selectedChapter);
  }, [products, selectedChapter]);

  return (
    <section id='curated-drops' className='py-10 lg:py-14 scroll-mt-24'>
      <div className='flex flex-col md:flex-row md:items-end justify-between gap-4 mb-8'>
        <div className='space-y-1.5'>
          <h2 className='font-heading text-3xl sm:text-4xl font-semibold tracking-tight text-foreground'>
            {dict.home.curatedTitle}
          </h2>
          <p className='text-sm sm:text-base text-muted-foreground max-w-[54ch]'>
            {dict.home.curatedSubtitle}
          </p>
        </div>

        <Link
          href='/search'
          className='text-sm font-medium text-muted-foreground hover:text-foreground underline underline-offset-4 transition-colors shrink-0'
        >
          {dict.home.viewCatalog}
        </Link>
      </div>

      {/* Chapter Filter Pills */}
      <div
        className='flex flex-wrap items-center gap-2 mb-8'
        role='tablist'
        aria-label='Product chapters'
      >
        <button
          type='button'
          role='tab'
          aria-selected={selectedChapter === 'all'}
          onClick={() => setSelectedChapter('all')}
          className={`rounded-full px-4 py-2 text-xs sm:text-sm font-medium transition-all duration-300 ease-out cursor-pointer active:scale-[0.97] ${
            selectedChapter === 'all'
              ? 'bg-primary text-primary-foreground shadow-sm'
              : 'bg-secondary text-muted-foreground hover:text-foreground hover:bg-accent'
          }`}
        >
          {dict.home.allChapters}
        </button>

        {chapters.map((chapter) => {
          const isActive = selectedChapter === chapter;
          return (
            <button
              key={chapter}
              type='button'
              role='tab'
              aria-selected={isActive}
              onClick={() => setSelectedChapter(chapter)}
              className={`rounded-full px-4 py-2 text-xs sm:text-sm font-medium transition-all duration-300 ease-out cursor-pointer active:scale-[0.97] ${
                isActive
                  ? 'bg-primary text-primary-foreground shadow-sm'
                  : 'bg-secondary text-muted-foreground hover:text-foreground hover:bg-accent'
              }`}
            >
              {chapter}
            </button>
          );
        })}
      </div>

      {/* Cinematic Poster Grid */}
      {visibleProducts.length > 0 ? (
        <div className='grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-6 gap-y-10'>
          {visibleProducts.map((product, index) => (
            <ProductCard
              key={product.slug}
              product={product}
              priority={index < 3}
              locale={locale}
            />
          ))}
        </div>
      ) : (
        <div className='rounded-2xl border border-dashed border-border p-12 text-center'>
          <p className='text-muted-foreground text-sm'>
            {dict.product.noProducts}
          </p>
        </div>
      )}
    </section>
  );
}

