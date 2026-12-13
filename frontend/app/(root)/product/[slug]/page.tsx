import type { Metadata } from 'next';
import { notFound } from 'next/navigation';
import Link from 'next/link';
import { ArrowUpRight, Star } from 'lucide-react';
import ProductPrice from '@/components/shared/product/product-price';
import ProductImages from '@/components/shared/product/product-images';
import { Badge } from '@/components/ui/badge';
import { Button } from '@/components/ui/button';
import { getProductBySlug } from '@/lib/actions/product.actions';
import { getMyCart } from '@/lib/actions/cart.actions';
import { getServerI18n } from '@/lib/i18n-server';
import AddToCart from '@/components/shared/product/add-to-cart';

export async function generateMetadata(props: {
  params: Promise<{ slug: string }>;
}): Promise<Metadata> {
  const { slug } = await props.params;
  const product = await getProductBySlug(slug);
  if (!product) {
    return { title: 'Product Not Found' };
  }
  const description = product.description.slice(0, 155);
  return {
    title: product.name,
    description,
    openGraph: {
      title: product.name,
      description,
      images: product.images?.[0] ? [{ url: product.images[0] }] : undefined,
    },
  };
}

const ProductDetailsPage = async (props: {
  params: Promise<{ slug: string }>;
}) => {
  const { slug } = await props.params;

  const [product, cart, { dict }] = await Promise.all([
    getProductBySlug(slug),
    getMyCart(),
    getServerI18n(),
  ]);

  if (!product) notFound();

  const affiliateProduct = product as typeof product & {
    merchant?: string;
    affiliateUrl?: string;
    highlightTag?: string;
  };

  return (
    <section className='py-6 lg:py-10'>
      <nav
        aria-label='Breadcrumb'
        className='mb-6 flex items-center gap-2 text-xs text-muted-foreground'
      >
        <Link href='/' className='hover:text-foreground transition-colors'>
          {dict.product.home}
        </Link>
        <span>/</span>
        <Link
          href={`/search?category=${encodeURIComponent(product.category)}`}
          className='hover:text-foreground transition-colors'
        >
          {product.category}
        </Link>
        <span>/</span>
        <span className='text-foreground truncate'>{product.name}</span>
      </nav>

      <div className='grid grid-cols-1 lg:grid-cols-12 gap-8 lg:gap-12 items-start'>
        {/* Product gallery */}
        <div className='lg:col-span-7'>
          <ProductImages images={product.images || []} />
        </div>

        {/* Sticky buy box & affiliate CTA */}
        <div className='lg:col-span-5 lg:sticky lg:top-24 space-y-6'>
          <div className='space-y-2 border-b border-border/70 pb-6'>
            <div className='flex items-center gap-2'>
              <p className='text-sm text-muted-foreground'>{product.brand}</p>
              {affiliateProduct.highlightTag ? (
                <Badge className='rounded-full text-[11px]'>
                  {affiliateProduct.highlightTag}
                </Badge>
              ) : null}
            </div>
            <h1 className='font-heading text-3xl sm:text-4xl font-semibold tracking-tight text-foreground leading-tight'>
              {product.name}
            </h1>
            <div className='flex items-center gap-2 pt-1 text-sm text-muted-foreground'>
              <span className='inline-flex items-center gap-1 font-medium text-foreground tabular-nums'>
                <Star className='h-4 w-4 fill-brass text-brass' />
                {Number(product.rating).toFixed(1)}
              </span>
              <span>
                ({product.numReviews} {dict.product.reviews})
              </span>
            </div>
          </div>

          <div className='flex items-center justify-between gap-4'>
            <ProductPrice
              value={Number(product.price)}
              className='text-2xl font-semibold tabular-nums text-foreground'
            />
            {product.stock > 0 ? (
              <Badge
                variant='outline'
                className='rounded-full border-primary/40 text-primary px-3 py-1'
              >
                {dict.product.inStock}
              </Badge>
            ) : (
              <Badge variant='destructive' className='rounded-full px-3 py-1'>
                {dict.product.outOfStock}
              </Badge>
            )}
          </div>

          <div className='space-y-2'>
            <h2 className='text-sm font-semibold text-foreground'>
              {dict.product.description}
            </h2>
            <p className='text-sm text-muted-foreground leading-relaxed max-w-[55ch]'>
              {product.description}
            </p>
          </div>

          <div className='space-y-3 pt-2'>
            {affiliateProduct.affiliateUrl ? (
              <>
                <Button
                  size='lg'
                  asChild
                  className='w-full h-12 rounded-full text-sm font-semibold'
                >
                  <a
                    href={affiliateProduct.affiliateUrl}
                    target='_blank'
                    rel='noopener noreferrer sponsored'
                  >
                    {affiliateProduct.merchant
                      ? `${dict.product.buyOn} ${affiliateProduct.merchant}`
                      : dict.product.shopDirect}
                    <ArrowUpRight className='h-4 w-4' />
                  </a>
                </Button>
                <p className='text-xs text-muted-foreground leading-relaxed'>
                  {dict.product.affiliateNote}
                </p>
              </>
            ) : product.stock > 0 ? (
              <AddToCart
                cart={cart}
                item={{
                  productId: product.id,
                  name: product.name,
                  slug: product.slug,
                  price: product.price.toString(),
                  qty: 1,
                  image: product.images![0],
                }}
              />
            ) : null}
          </div>
        </div>
      </div>
    </section>
  );
};

export default ProductDetailsPage;
