import Link from 'next/link';
import ProductCard, { type ProductCardItem } from './product-card';
import { getDictionary, type Locale } from '@/lib/i18n';

const ProductList = ({
  data,
  title,
  limit,
  id,
  showViewAll = false,
  locale = 'en',
}: {
  data: ProductCardItem[];
  title?: string;
  limit?: number;
  id?: string;
  showViewAll?: boolean;
  locale?: Locale;
}) => {
  const dict = getDictionary(locale);
  const limitedData = limit ? data.slice(0, limit) : data;

  return (
    <section id={id} className='my-10 scroll-mt-24'>
      {title || showViewAll ? (
        <div className='flex items-baseline justify-between gap-4 mb-6'>
          {title ? <h2 className='h2-bold'>{title}</h2> : <div />}
          {showViewAll ? (
            <Link
              href='/search'
              className='text-sm font-medium text-muted-foreground hover:text-foreground underline underline-offset-4 transition-colors'
            >
              {dict.home.viewCatalog}
            </Link>
          ) : null}
        </div>
      ) : null}

      {limitedData.length > 0 ? (
        <div className='grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-x-6 gap-y-10'>
          {limitedData.map((product, index) => (
            <ProductCard
              key={product.slug}
              product={product}
              priority={index < 4}
              locale={locale}
            />
          ))}
        </div>
      ) : (
        <div className='rounded-xl border border-dashed border-border p-10 text-center'>
          <p className='text-muted-foreground text-sm'>
            {dict.product.noProducts}
          </p>
        </div>
      )}
    </section>
  );
};

export default ProductList;
