import Pagination from '@/components/shared/pagination';
import ProductCard from '@/components/shared/product/product-card';
import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import {
  getAllCategories,
  getAllProducts,
} from '@/lib/actions/product.actions';
import { getServerI18n } from '@/lib/i18n-server';
import { SearchIcon } from 'lucide-react';
import Link from 'next/link';

const prices = [
  { name: '$1 – $50', value: '1-50' },
  { name: '$51 – $100', value: '51-100' },
  { name: '$101 – $200', value: '101-200' },
  { name: '$201 – $500', value: '201-500' },
  { name: '$501 – $1000', value: '501-1000' },
];

const sortOrders = ['newest', 'lowest', 'highest', 'rating'];

export async function generateMetadata(props: {
  searchParams: Promise<{
    q?: string;
    category?: string;
    price?: string;
    rating?: string;
  }>;
}) {
  const {
    q = 'all',
    category = 'all',
    price = 'all',
    rating = 'all',
  } = await props.searchParams;

  const isQuerySet = q && q.trim() !== '' && q !== 'all';
  const isCategorySet =
    category && category.trim() !== '' && category !== 'all';
  const isPriceSet = price && price.trim() !== '' && price !== 'all';
  const isRatingSet = rating && rating.trim() !== '' && rating !== 'all';

  if (isQuerySet || isCategorySet || isPriceSet || isRatingSet) {
    return {
      title: `Search ${isQuerySet ? q : ''} ${
        isCategorySet ? `: ${category}` : ''
      } ${isPriceSet ? `: $${price}` : ''} ${
        isRatingSet ? `: ${rating}+` : ''
      }`,
    };
  }
  return {
    title: 'Catalog',
  };
}

const SearchPage = async (props: {
  searchParams: Promise<{
    q?: string;
    category?: string;
    price?: string;
    rating?: string;
    sort?: string;
    page?: string;
  }>;
}) => {
  const {
    q = 'all',
    category = 'all',
    price = 'all',
    rating = 'all',
    sort = 'newest',
    page = '1',
  } = await props.searchParams;

  const getFilterUrl = ({
    c,
    p,
    s,
    r,
    pg,
  }: {
    c?: string;
    p?: string;
    s?: string;
    r?: string;
    pg?: string;
  }) => {
    const params = { q, category, price, rating, sort, page };

    if (c) params.category = c;
    if (p) params.price = p;
    if (s) params.sort = s;
    if (r) params.rating = r;
    if (pg) params.page = pg;

    return `/search?${new URLSearchParams(params).toString()}`;
  };

  const [categories, products, { locale, dict }] = await Promise.all([
    getAllCategories(),
    getAllProducts({
      category,
      query: q,
      price,
      rating,
      page: Number(page),
      sort,
    }),
    getServerI18n(),
  ]);

  const hasActiveFilters =
    (q !== 'all' && q !== '') ||
    (category !== 'all' && category !== '') ||
    rating !== 'all' ||
    price !== 'all';

  return (
    <div className='space-y-6 my-6'>
      {/* Mobile keyword search bar */}
      <form
        action='/search'
        method='GET'
        className='flex md:hidden items-center gap-2'
      >
        <Input
          name='q'
          type='search'
          defaultValue={q === 'all' ? '' : q}
          placeholder={dict.nav.searchPlaceholder}
          className='h-10 flex-1'
        />
        <Button type='submit' size='icon' className='h-10 w-10 shrink-0' aria-label='Search'>
          <SearchIcon className='h-4 w-4' />
        </Button>
      </form>

      <div className='grid grid-cols-1 md:grid-cols-5 gap-6 md:gap-8'>
        {/* Sidebar filters (compact pills on mobile, vertical sidebar on md+) */}
        <aside className='space-y-5 md:space-y-8 border-b md:border-b-0 md:border-r border-border/70 pb-5 md:pb-0 md:pr-6'>
          <div>
            <h2 className='font-heading text-base md:text-lg font-semibold mb-2.5 md:mb-3'>
              {dict.search.department}
            </h2>
            <ul className='flex flex-wrap gap-2 md:flex-col md:gap-0 md:space-y-2 text-xs sm:text-sm'>
              <li>
                <Link
                  className={`inline-block rounded-full px-3 py-1.5 md:rounded-none md:px-0 md:py-0 transition-colors ${
                    category === 'all' || category === ''
                      ? 'bg-primary text-primary-foreground font-medium md:bg-transparent md:text-primary md:font-semibold'
                      : 'bg-secondary text-muted-foreground hover:text-foreground md:bg-transparent'
                  }`}
                  href={getFilterUrl({ c: 'all' })}
                >
                  {dict.search.any}
                </Link>
              </li>
              {categories.map((x) => (
                <li key={x.category}>
                  <Link
                    className={`inline-block rounded-full px-3 py-1.5 md:rounded-none md:px-0 md:py-0 transition-colors ${
                      x.category === category
                        ? 'bg-primary text-primary-foreground font-medium md:bg-transparent md:text-primary md:font-semibold'
                        : 'bg-secondary text-muted-foreground hover:text-foreground md:bg-transparent'
                    }`}
                    href={getFilterUrl({ c: x.category })}
                  >
                    {x.category}
                  </Link>
                </li>
              ))}
            </ul>
          </div>

          <div>
            <h2 className='font-heading text-base md:text-lg font-semibold mb-2.5 md:mb-3'>
              {dict.search.price}
            </h2>
            <ul className='flex flex-wrap gap-2 md:flex-col md:gap-0 md:space-y-2 text-xs sm:text-sm'>
              <li>
                <Link
                  className={`inline-block rounded-full px-3 py-1.5 md:rounded-none md:px-0 md:py-0 transition-colors ${
                    price === 'all'
                      ? 'bg-primary text-primary-foreground font-medium md:bg-transparent md:text-primary md:font-semibold'
                      : 'bg-secondary text-muted-foreground hover:text-foreground md:bg-transparent'
                  }`}
                  href={getFilterUrl({ p: 'all' })}
                >
                  {dict.search.any}
                </Link>
              </li>
              {prices.map((p) => (
                <li key={p.value}>
                  <Link
                    className={`inline-block rounded-full px-3 py-1.5 md:rounded-none md:px-0 md:py-0 transition-colors tabular-nums ${
                      p.value === price
                        ? 'bg-primary text-primary-foreground font-medium md:bg-transparent md:text-primary md:font-semibold'
                        : 'bg-secondary text-muted-foreground hover:text-foreground md:bg-transparent'
                    }`}
                    href={getFilterUrl({ p: p.value })}
                  >
                    {p.name}
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        </aside>

      {/* Main results */}
      <div className='md:col-span-4 space-y-6'>
        <div className='flex flex-col sm:flex-row sm:items-center justify-between gap-4 border-b border-border/70 pb-4 text-sm'>
          <div className='flex flex-wrap items-center gap-2 text-muted-foreground'>
            {q !== 'all' && q !== '' ? (
              <span>
                {dict.search.queryLabel}:{' '}
                <strong className='text-foreground'>{q}</strong>
              </span>
            ) : null}
            {category !== 'all' && category !== '' ? (
              <span>
                {dict.search.categoryLabel}:{' '}
                <strong className='text-foreground'>{category}</strong>
              </span>
            ) : null}
            {price !== 'all' ? (
              <span>
                {dict.search.priceLabel}:{' '}
                <strong className='text-foreground'>${price}</strong>
              </span>
            ) : null}
            {rating !== 'all' ? (
              <span>
                {dict.search.ratingLabel}:{' '}
                <strong className='text-foreground'>
                  {rating} {dict.search.starsAndUp}
                </strong>
              </span>
            ) : null}
            {hasActiveFilters ? (
              <Button variant='link' size='sm' asChild className='px-1 h-auto'>
                <Link href='/search'>{dict.search.clear}</Link>
              </Button>
            ) : null}
          </div>

          <div className='flex flex-wrap items-center gap-2'>
            <span className='text-muted-foreground'>{dict.search.sortBy}:</span>
            {sortOrders.map((s) => (
              <Link
                key={s}
                className={`rounded-full px-3 py-1 text-xs transition-colors ${
                  sort === s
                    ? 'bg-primary text-primary-foreground font-medium'
                    : 'bg-secondary text-muted-foreground hover:text-foreground'
                }`}
                href={getFilterUrl({ s })}
              >
                {dict.search.sortLabels[s] ?? s}
              </Link>
            ))}
          </div>
        </div>

        {products.data.length === 0 ? (
          <div className='rounded-xl border border-dashed border-border p-12 text-center'>
            <p className='text-muted-foreground text-sm'>
              {dict.product.noProducts}
            </p>
          </div>
        ) : (
          <div className='grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-x-6 gap-y-10'>
            {products.data.map((product, index) => (
              <ProductCard
                key={product.id}
                product={product}
                priority={index < 3}
                locale={locale}
              />
            ))}
          </div>
        )}

        {products.totalPages > 1 ? (
          <Pagination page={page} totalPages={products.totalPages} />
        ) : null}
      </div>
      </div>
    </div>
  );
};

export default SearchPage;
