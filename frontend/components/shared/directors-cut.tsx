'use client';

import { useEffect, useRef } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import gsap from 'gsap';
import { ScrollTrigger } from 'gsap/ScrollTrigger';
import { ArrowUpRight } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { formatCurrency } from '@/lib/utils';
import { getDictionary, type Locale } from '@/lib/i18n';
import type { ProductCardItem } from '@/components/shared/product/product-card';

gsap.registerPlugin(ScrollTrigger);

export default function DirectorsCut({
  product,
  locale = 'en',
}: {
  product: ProductCardItem | null;
  locale?: Locale;
}) {
  const dict = getDictionary(locale);
  const sectionRef = useRef<HTMLElement>(null);

  useEffect(() => {
    const prefersReducedMotion = window.matchMedia(
      '(prefers-reduced-motion: reduce)'
    ).matches;
    if (prefersReducedMotion || !sectionRef.current) return;

    const ctx = gsap.context(() => {
      gsap.fromTo(
        '.dc-reveal',
        { y: 32, opacity: 0 },
        {
          y: 0,
          opacity: 1,
          duration: 0.9,
          stagger: 0.1,
          ease: 'power3.out',
          scrollTrigger: {
            trigger: sectionRef.current,
            start: 'top 78%',
            once: true,
          },
        }
      );

      gsap.fromTo(
        '.dc-parallax-img',
        { scale: 1.08, yPercent: -4 },
        {
          scale: 1,
          yPercent: 4,
          ease: 'none',
          scrollTrigger: {
            trigger: sectionRef.current,
            start: 'top bottom',
            end: 'bottom top',
            scrub: true,
          },
        }
      );
    }, sectionRef);

    return () => ctx.revert();
  }, []);

  if (!product) return null;

  const imageSrc = product.images?.[0] ?? '/images/banner-2.jpg';

  return (
    <section
      ref={sectionRef}
      className='relative overflow-hidden rounded-2xl sm:rounded-3xl border border-border/70 bg-card my-6'
    >
      <div className='pointer-events-none absolute inset-0 cinema-spotlight' />

      <div className='relative grid grid-cols-1 lg:grid-cols-12 items-center'>
        <div className='lg:col-span-6 p-6 sm:p-12 lg:p-14 space-y-5 sm:space-y-6'>
          <p className='dc-reveal text-xs font-semibold text-primary'>
            {dict.home.directorsCutKicker}
            {product.merchant ? ` • ${product.merchant}` : ''}
          </p>

          <h2 className='dc-reveal font-heading text-3xl sm:text-4xl lg:text-5xl font-semibold tracking-tight leading-[1.08] text-foreground'>
            {dict.home.directorsCutTitle}
          </h2>

          <div className='dc-reveal space-y-1.5 pt-1'>
            <p className='text-lg font-medium text-foreground'>
              {product.name}
            </p>
            <p className='text-sm text-muted-foreground'>
              {product.brand}
              {product.category ? ` — ${product.category}` : ''}
            </p>
            <p className='text-2xl font-semibold tabular-nums text-primary pt-1'>
              {formatCurrency(product.price)}
            </p>
          </div>

          <div className='dc-reveal flex flex-wrap items-center gap-3 pt-2'>
            {product.affiliateUrl ? (
              <Button
                size='lg'
                asChild
                className='rounded-full px-7 h-11 font-semibold'
              >
                <a
                  href={product.affiliateUrl}
                  target='_blank'
                  rel='noopener noreferrer sponsored'
                >
                  {dict.home.directorsCutCta}
                  <ArrowUpRight className='h-4 w-4' />
                </a>
              </Button>
            ) : null}

            <Button
              size='lg'
              variant='outline'
              asChild
              className='rounded-full px-6 h-11'
            >
              <Link href={`/product/${product.slug}`}>
                {dict.home.directorsCutDetails}
              </Link>
            </Button>
          </div>
        </div>

        <div className='lg:col-span-6 relative aspect-[4/3] lg:aspect-auto lg:h-full min-h-[320px] overflow-hidden bg-secondary'>
          <Image
            src={imageSrc}
            alt={product.name}
            fill
            sizes='(max-width: 1024px) 100vw, 50vw'
            className='dc-parallax-img object-cover object-center'
          />
        </div>
      </div>
    </section>
  );
}

