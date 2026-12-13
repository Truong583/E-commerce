import { type ProductCardItem } from '@/components/shared/product/product-card';
import HeroShowcase, {
  type HeroFeaturedItem,
} from '@/components/shared/hero-showcase';
import AffiliateCatalog from '@/components/shared/affiliate-catalog';
import DirectorsCut from '@/components/shared/directors-cut';
import {
  getFeaturedProducts,
  getLatestProducts,
} from '@/lib/actions/product.actions';
import { getServerI18n } from '@/lib/i18n-server';
import IconBoxes from '@/components/icon-boxes';

const HomePage = async () => {
  const { locale } = await getServerI18n();
  let catalogProducts: ProductCardItem[] = [];
  let featuredProducts: HeroFeaturedItem[] = [];

  try {
    const [latest, featured] = await Promise.all([
      getLatestProducts(),
      getFeaturedProducts(),
    ]);

    if (latest && latest.length > 0) {
      catalogProducts = latest;
    } else {
      const sampleData = (await import('@/db/sample-data')).default;
      catalogProducts = sampleData.products;
    }

    if (featured && featured.length > 0) {
      featuredProducts = featured.map((p) => ({
        slug: p.slug,
        name: p.name,
        brand: p.brand,
        price: p.price,
      }));
    } else {
      featuredProducts = catalogProducts.slice(0, 2).map((p) => ({
        slug: p.slug,
        name: p.name,
        brand: p.brand,
        price: p.price,
        merchant: p.merchant,
        affiliateUrl: p.affiliateUrl,
      }));
    }
  } catch {
    const sampleData = (await import('@/db/sample-data')).default;
    catalogProducts = sampleData.products;
    featuredProducts = sampleData.products
      .filter((p) => p.isFeatured)
      .map((p) => ({
        slug: p.slug,
        name: p.name,
        brand: p.brand,
        price: p.price,
        merchant: p.merchant,
        affiliateUrl: p.affiliateUrl,
      }));
  }

  const spotlightProduct =
    catalogProducts.find((p) => p.stock > 0 && p.slug !== catalogProducts[0]?.slug) ??
    catalogProducts.find((p) => p.stock > 0) ??
    catalogProducts[0] ??
    null;

  return (
    <div className='space-y-4'>
      <HeroShowcase featuredProducts={featuredProducts} locale={locale} />
      <AffiliateCatalog products={catalogProducts} locale={locale} />
      <DirectorsCut product={spotlightProduct} locale={locale} />
      <IconBoxes />
    </div>
  );
};

export default HomePage;
