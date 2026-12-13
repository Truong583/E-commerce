import Image from 'next/image';
import Link from 'next/link';
import { ArrowUpRight, Star } from 'lucide-react';
import ProductPrice from './product-price';
import { getDictionary, type Locale } from '@/lib/i18n';

export type ProductCardItem = {
  slug: string;
  name: string;
  brand: string;
  category?: string;
  images: string[];
  price: string | number;
  rating: string | number;
  stock: number;
  merchant?: string;
  affiliateUrl?: string;
  highlightTag?: string;
};

const ProductCard = ({
  product,
  priority = false,
  locale = 'en',
}: {
  product: ProductCardItem;
  priority?: boolean;
  locale?: Locale;
}) => {
  const dict = getDictionary(locale);
  const primaryImage = product.images?.[0];
  const secondaryImage = product.images?.[1];

  return (
    <article className='group flex flex-col gap-3.5'>
      <div className='relative aspect-[3/4] w-full overflow-hidden rounded-2xl border border-border/60 bg-secondary transition-all duration-300 ease-out group-hover:border-primary/45 group-hover:shadow-lg'>
        <Link
          href={`/product/${product.slug}`}
          className='relative block h-full w-full transition-transform duration-300 ease-out active:scale-[0.98] motion-reduce:transform-none'
        >
          {primaryImage ? (
            <>
              <Image
                priority={priority}
                src={primaryImage}
                alt={product.name}
                fill
                sizes='(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 25vw'
                className={`object-cover object-center transition-all duration-700 ease-out group-hover:scale-[1.04] motion-reduce:transform-none ${
                  secondaryImage ? 'group-hover:opacity-0' : ''
                }`}
              />
              {secondaryImage ? (
                <Image
                  src={secondaryImage}
                  alt={`${product.name} alternate view`}
                  fill
                  sizes='(max-width: 640px) 100vw, (max-width: 1024px) 50vw, 25vw'
                  className='object-cover object-center opacity-0 transition-all duration-700 ease-out group-hover:opacity-100 group-hover:scale-[1.04] motion-reduce:transform-none'
                />
              ) : null}
            </>
          ) : (
            <div className='flex h-full w-full items-center justify-center'>
              <span className='text-muted-foreground text-sm'>
                {dict.product.noImage}
              </span>
            </div>
          )}
          <div className='pointer-events-none absolute inset-0 bg-gradient-to-t from-black/50 via-transparent to-black/15 opacity-60 transition-opacity duration-300 group-hover:opacity-80' />
        </Link>

        {/* Top badges: Merchant & Highlight */}
        <div className='pointer-events-none absolute top-3 left-3 right-3 z-10 flex items-center justify-between gap-2'>
          {product.merchant ? (
            <span className='rounded-full bg-background/85 backdrop-blur-md border border-border/60 px-2.5 py-1 text-[11px] font-medium text-foreground'>
              {product.merchant}
            </span>
          ) : (
            <span />
          )}

          {product.stock === 0 ? (
            <span className='rounded-full bg-background/90 backdrop-blur-sm px-2.5 py-1 text-[11px] font-medium text-destructive'>
              {dict.product.outOfStock}
            </span>
          ) : product.highlightTag ? (
            <span className='rounded-full bg-primary/90 text-primary-foreground px-2.5 py-1 text-[11px] font-semibold'>
              {product.highlightTag}
            </span>
          ) : null}
        </div>

        {/* Glassmorphic action bar: always reachable on mobile/touch, hover/focus-revealed on desktop */}
        <div className='absolute inset-x-3 bottom-3 z-20 flex items-center gap-2 opacity-100 translate-y-0 md:translate-y-2 md:opacity-0 transition-all duration-300 ease-out md:group-hover:translate-y-0 md:group-hover:opacity-100 md:group-focus-within:translate-y-0 md:group-focus-within:opacity-100 motion-reduce:translate-y-0'>
          <Link
            href={`/product/${product.slug}`}
            className='flex-1 rounded-full bg-background/85 backdrop-blur-md border border-border/60 py-2 text-center text-xs font-medium text-foreground transition-colors hover:bg-background active:scale-[0.98]'
          >
            {dict.product.quickView}
          </Link>
          {product.affiliateUrl ? (
            <a
              href={product.affiliateUrl}
              target='_blank'
              rel='noopener noreferrer sponsored'
              className='inline-flex items-center justify-center gap-1 rounded-full bg-primary text-primary-foreground px-3.5 py-2 text-xs font-semibold transition-all duration-200 hover:opacity-90 active:scale-[0.98]'
              aria-label={`${dict.product.buyOn} ${product.merchant ?? ''}`}
            >
              <span>{product.merchant ?? 'Shop'}</span>
              <ArrowUpRight className='h-3.5 w-3.5' />
            </a>
          ) : null}
        </div>
      </div>

      <div className='flex flex-col gap-1 px-0.5'>
        <div className='flex items-center justify-between gap-2 text-xs text-muted-foreground'>
          <span className='truncate'>
            {product.category ?? product.brand}
          </span>
          <span className='inline-flex items-center gap-1 tabular-nums shrink-0'>
            <Star className='h-3.5 w-3.5 fill-brass text-brass' />
            {Number(product.rating).toFixed(1)}
          </span>
        </div>

        <Link
          href={`/product/${product.slug}`}
          className='text-sm font-medium text-foreground leading-snug hover:text-primary transition-colors line-clamp-1'
        >
          {product.name}
        </Link>

        <div className='pt-0.5 flex items-center justify-between gap-2 tabular-nums'>
          {product.stock > 0 ? (
            <ProductPrice
              value={Number(product.price)}
              className='text-base font-semibold text-foreground'
            />
          ) : (
            <p className='text-destructive text-sm font-medium'>
              {dict.product.outOfStock}
            </p>
          )}
          <span className='text-xs text-muted-foreground'>{product.brand}</span>
        </div>
      </div>
    </article>
  );
};

export default ProductCard;
