export type Locale = 'en' | 'vi';

export const LOCALE_COOKIE_NAME = 'prostore-locale';

const dictionaries = {
  en: {
    nav: {
      cart: 'Cart',
      signIn: 'Sign In',
      menu: 'Menu',
      all: 'All',
      searchPlaceholder: 'Search curated gear...',
    },
    hero: {
      slides: [
        {
          id: 'scene-01',
          sceneCode: 'SCENE 01',
          image: '/images/banner-1.jpg',
          alt: 'Cinematic curated essentials showcase',
          headline: 'Curated gear. Shot like cinema.',
          subtitle:
            'Hand-picked affiliate drops across style, desk setup, audio, and everyday carry — tested in real life, linked directly to trusted stores.',
          ctaLabel: 'Explore the reel',
          ctaHref: '#curated-drops',
        },
        {
          id: 'scene-02',
          sceneCode: 'SCENE 02',
          image: '/images/banner-2.jpg',
          alt: 'Minimalist wardrobe and studio gear showcase',
          headline: 'Less noise. Only pieces worth owning.',
          subtitle:
            'Every product featured here is selected for build quality, silhouette, and daily value — tap straight through to Shopee, TikTok Shop, or Amazon.',
          ctaLabel: 'Browse full catalog',
          ctaHref: '/search',
        },
      ],
      secondaryCta: 'Full catalog',
      sceneLabel: 'Scene',
      featuredDropLabel: 'Featured drop',
    },
    home: {
      curatedTitle: 'Curated affiliate drops',
      curatedSubtitle:
        'Filter by chapter — every card links straight to the verified store page.',
      allChapters: 'All drops',
      viewCatalog: 'Full catalog',
      directorsCutKicker: "Director's cut",
      directorsCutTitle: 'The piece I reach for every single day.',
      directorsCutCta: 'Shop this pick',
      directorsCutDetails: 'Read full breakdown',
    },
    product: {
      quickView: 'View details',
      buyOn: 'Buy on',
      shopDirect: 'Shop direct link',
      affiliateNote:
        'Affiliate link — purchasing through this link supports the channel at zero extra cost to you.',
      outOfStock: 'Out of stock',
      inStock: 'Available now',
      noImage: 'No image',
      noProducts: 'No products found in this chapter.',
      home: 'Home',
      reviews: 'reviews',
      description: 'Why it made the cut',
    },
    search: {
      department: 'Chapters',
      price: 'Price range',
      any: 'All',
      queryLabel: 'Query',
      categoryLabel: 'Chapter',
      priceLabel: 'Price',
      ratingLabel: 'Rating',
      starsAndUp: 'stars & up',
      clear: 'Clear',
      sortBy: 'Sort by',
      sortLabels: {
        newest: 'Newest',
        lowest: 'Price: Low to High',
        highest: 'Price: High to Low',
        rating: 'Top Rated',
      } as Record<string, string>,
    },
    pillars: [
      {
        title: 'Hand-picked only',
        description: 'Every product is vetted for real-world build and design.',
      },
      {
        title: 'Verified store links',
        description: 'Direct links to official Shopee, TikTok Shop & Amazon stores.',
      },
      {
        title: 'Multi-category curation',
        description: 'Menswear, desk tech, audio gear, and everyday carry in one hub.',
      },
      {
        title: 'Zero extra cost',
        description: 'Same official price & vouchers — supporting our content for free.',
      },
    ],
    footer: {
      tagline:
        'A cinematic affiliate showroom curating standout style, tech setups, and everyday gear.',
      shop: 'Showroom',
      allProducts: 'All curated drops',
      shoppingBag: 'Shopping bag',
      account: 'Account',
      profile: 'Profile',
      orderHistory: 'Order history',
      rights: 'All rights reserved.',
    },
  },
  vi: {
    nav: {
      cart: 'Giỏ hàng',
      signIn: 'Đăng nhập',
      menu: 'Danh mục',
      all: 'Tất cả',
      searchPlaceholder: 'Tìm sản phẩm review...',
    },
    hero: {
      slides: [
        {
          id: 'scene-01',
          sceneCode: 'CẢNH 01',
          image: '/images/banner-1.jpg',
          alt: 'Không gian trưng bày sản phẩm tuyển chọn phong cách điện ảnh',
          headline: 'Sản phẩm tuyển chọn. Đậm chất điện ảnh.',
          subtitle:
            'Bộ sưu tập affiliate đa ngành từ thời trang, góc setup, âm thanh đến phụ kiện hằng ngày — chọn lọc kỹ và dẫn thẳng tới gian hàng chính hãng.',
          ctaLabel: 'Khám phá bộ sưu tập',
          ctaHref: '#curated-drops',
        },
        {
          id: 'scene-02',
          sceneCode: 'CẢNH 02',
          image: '/images/banner-2.jpg',
          alt: 'Thời trang tối giản và phụ kiện studio chọn lọc',
          headline: 'Ít ồn ào. Chỉ giữ lại món đáng mua.',
          subtitle:
            'Mỗi sản phẩm đều được chọn theo phom dáng, độ hoàn thiện và trải nghiệm thực tế — bấm mở thẳng Shopee, TikTok Shop hoặc Amazon.',
          ctaLabel: 'Xem toàn bộ danh mục',
          ctaHref: '/search',
        },
      ],
      secondaryCta: 'Toàn bộ danh mục',
      sceneLabel: 'Cảnh',
      featuredDropLabel: 'Gợi ý nổi bật',
    },
    home: {
      curatedTitle: 'Bộ sưu tập Affiliate tuyển chọn',
      curatedSubtitle:
        'Lọc nhanh theo từng chủ đề — bấm mua trực tiếp tại gian hàng chính hãng.',
      allChapters: 'Tất cả',
      viewCatalog: 'Xem toàn bộ',
      directorsCutKicker: 'Lựa chọn của đạo diễn',
      directorsCutTitle: 'Món đồ mình dùng nhiều nhất mỗi ngày.',
      directorsCutCta: 'Mua ngay tại sàn',
      directorsCutDetails: 'Xem đánh giá chi tiết',
    },
    product: {
      quickView: 'Xem chi tiết',
      buyOn: 'Mua trên',
      shopDirect: 'Mở link mua hàng',
      affiliateNote:
        'Liên kết Affiliate — mua qua link này giữ nguyên giá & voucher chính hãng, đồng thời ủng hộ kênh ra thêm nội dung.',
      outOfStock: 'Tạm hết hàng',
      inStock: 'Đang mở bán',
      noImage: 'Chưa có ảnh',
      noProducts: 'Chưa có sản phẩm nào trong chủ đề này.',
      home: 'Trang chủ',
      reviews: 'đánh giá',
      description: 'Lý do đáng sở hữu',
    },
    search: {
      department: 'Chủ đề',
      price: 'Khoảng giá',
      any: 'Tất cả',
      queryLabel: 'Từ khóa',
      categoryLabel: 'Chủ đề',
      priceLabel: 'Giá',
      ratingLabel: 'Đánh giá',
      starsAndUp: 'sao trở lên',
      clear: 'Xóa lọc',
      sortBy: 'Sắp xếp',
      sortLabels: {
        newest: 'Mới nhất',
        lowest: 'Giá tăng dần',
        highest: 'Giá giảm dần',
        rating: 'Đánh giá cao',
      } as Record<string, string>,
    },
    pillars: [
      {
        title: 'Tuyển chọn thực tế',
        description: 'Mỗi món đồ đều được lọc kỹ về chất liệu, thẩm mỹ và độ bền.',
      },
      {
        title: 'Link sàn chính hãng',
        description: 'Dẫn trực tiếp sang gian hàng Shopee, TikTok Shop & Amazon uy tín.',
      },
      {
        title: 'Đa dạng danh mục',
        description: 'Hội tụ Thời trang, Tech Setup, Âm thanh và Phụ kiện hằng ngày.',
      },
      {
        title: 'Không phát sinh chi phí',
        description: 'Áp trọn mã giảm giá sàn, không tăng giá khi mua qua link.',
      },
    ],
    footer: {
      tagline:
        'Không gian Affiliate phong cách điện ảnh tuyển chọn thời trang, góc setup và phụ kiện đáng mua.',
      shop: 'Trưng bày',
      allProducts: 'Tất cả sản phẩm',
      shoppingBag: 'Giỏ hàng',
      account: 'Tài khoản',
      profile: 'Hồ sơ cá nhân',
      orderHistory: 'Lịch sử đơn hàng',
      rights: 'Đã đăng ký bản quyền.',
    },
  },
} as const;

export type Dictionary = (typeof dictionaries)[Locale];

export function getDictionary(locale: Locale): Dictionary {
  return dictionaries[locale] ?? dictionaries.en;
}
