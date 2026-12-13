'use client';

import { useEffect, useRef, useState } from 'react';
import Image from 'next/image';
import Link from 'next/link';
import gsap from 'gsap';
import { ArrowUpRight } from 'lucide-react';
import { Button } from '@/components/ui/button';
import { formatCurrency } from '@/lib/utils';
import { getDictionary, type Locale } from '@/lib/i18n';

export type HeroFeaturedItem = {
  slug: string;
  name: string;
  brand: string;
  price: string | number;
  merchant?: string;
  affiliateUrl?: string;
};

const SLIDE_DURATION_MS = 6000;

export default function HeroShowcase({
  featuredProducts,
  locale = 'en',
}: {
  featuredProducts: HeroFeaturedItem[];
  locale?: Locale;
}) {
  const dict = getDictionary(locale);
  const slides = dict.hero.slides;
  const [activeIndex, setActiveIndex] = useState(0);
  const [isPaused, setIsPaused] = useState(false);
  const textGroupRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    if (isPaused) return;
    const timer = window.setInterval(() => {
      setActiveIndex((prev) => (prev + 1) % slides.length);
    }, SLIDE_DURATION_MS);

    return () => window.clearInterval(timer);
  }, [isPaused, slides.length]);

  useEffect(() => {
    const prefersReducedMotion = window.matchMedia(
      '(prefers-reduced-motion: reduce)'
    ).matches;
    if (prefersReducedMotion || !textGroupRef.current) return;

    const ctx = gsap.context(() => {
      gsap.fromTo(
        '.hero-reveal',
        { y: 28, opacity: 0 },
        {
          y: 0,
          opacity: 1,
          duration: 0.85,
          stagger: 0.09,
          ease: 'power3.out',
          clearProps: 'transform',
        }
      );
    }, textGroupRef);

    return () => ctx.revert();
  }, [activeIndex]);

  const currentSlide = slides[activeIndex];
  const featuredPick =
    featuredProducts.length > 0
      ? featuredProducts[activeIndex % featuredProducts.length]
      : null;

  return (
    <section
      className='relative overflow-hidden rounded-2xl sm:rounded-3xl border border-border/60 bg-[#07080c] text-[#f4f2ed] min-h-[70vh] sm:min-h-[76vh] lg:min-h-[82vh] flex flex-col justify-between p-5 sm:p-10 lg:p-14'
      onMouseEnter={() => setIsPaused(true)}
      onMouseLeave={() => setIsPaused(false)}
    >
      {/* Full-bleed Widescreen Background Slides with Ken Burns */}
      {slides.map((slide, index) => {
        const isActive = index === activeIndex;
        return (
          <div
            key={slide.id}
            className={`absolute inset-0 transition-opacity duration-1000 ease-out ${
              isActive
                ? 'opacity-100 z-0'
                : 'opacity-0 z-0 pointer-events-none'
            }`}
          >
            <Image
              src={slide.image}
              alt={slide.alt}
              fill
              priority={index === 0}
              sizes='100vw'
              className={`object-cover object-center ${
                isActive ? 'animate-ken-burns' : ''
              }`}
            />
          </div>
        );
      })}

      {/* Cinematic Vignette, Spotlight & Subtle Film Grain */}
      <div className='pointer-events-none absolute inset-0 z-10 bg-gradient-to-r from-[#07080c]/95 via-[#07080c]/82 to-[#07080c]/35' />
      <div className='pointer-events-none absolute inset-0 z-10 bg-gradient-to-t from-[#07080c]/92 via-transparent to-[#07080c]/45' />
      <div className='pointer-events-none absolute inset-0 z-10 cinema-grain' />

      {/* Top Cinema Frame Bar */}
      <div className='relative z-20 flex items-center justify-between text-xs text-[#f4f2ed]/75'>
        <span className='inline-flex items-center gap-2 font-medium tracking-wide'>
          <span className='h-2 w-2 rounded-full bg-[#d8a85a]' />
          {currentSlide.sceneCode}
        </span>
        <span className='tabular-nums'>
          0{activeIndex + 1} / 0{slides.length}
        </span>
      </div>

      {/* Main Editorial Centerpiece */}
      <div
        ref={textGroupRef}
        className='relative z-20 my-auto py-8 sm:py-12 lg:py-16 max-w-2xl space-y-5 sm:space-y-6'
      >
        <h1 className='hero-reveal font-heading text-3xl sm:text-5xl lg:text-[4.25rem] font-semibold leading-[1.06] tracking-tight text-[#f4f2ed]'>
          {currentSlide.headline}
        </h1>

        <p className='hero-reveal text-base sm:text-lg text-[#f4f2ed]/75 leading-relaxed max-w-[48ch]'>
          {currentSlide.subtitle}
        </p>

        <div className='hero-reveal flex flex-wrap items-center gap-3 pt-2'>
          <Button
            size='lg'
            asChild
            className='px-7 h-12 rounded-full bg-[#d8a85a] text-[#07080c] hover:bg-[#e5b96c] font-semibold'
          >
            <Link href={currentSlide.ctaHref}>{currentSlide.ctaLabel}</Link>
          </Button>
          <Button
            size='lg'
            variant='outline'
            asChild
            className='px-6 h-12 rounded-full border-[#f4f2ed]/25 bg-[#f4f2ed]/5 text-[#f4f2ed] hover:bg-[#f4f2ed]/15 hover:text-[#f4f2ed]'
          >
            <Link href={currentSlide.ctaHref === '/search' ? '#curated-drops' : '/search'}>
              {currentSlide.ctaHref === '/search'
                ? dict.hero.slides[0].ctaLabel
                : dict.hero.secondaryCta}
            </Link>
          </Button>
        </div>
      </div>

      {/* Bottom Cinema Timeline + Featured Affiliate Drop Card */}
      <div className='relative z-20 flex flex-col lg:flex-row lg:items-end justify-between gap-6 pt-4 border-t border-[#f4f2ed]/15'>
        <div className='flex items-center gap-5 w-full max-w-sm'>
          {slides.map((slide, index) => {
            const isActive = index === activeIndex;
            return (
              <button
                key={slide.id}
                type='button'
                onClick={() => setActiveIndex(index)}
                className='group flex-1 text-left cursor-pointer focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-[#d8a85a] rounded-sm py-1'
                aria-label={`${dict.hero.sceneLabel} 0${index + 1}`}
                aria-current={isActive ? 'true' : undefined}
              >
                <div className='h-0.5 w-full bg-[#f4f2ed]/20 overflow-hidden rounded-full'>
                  {isActive ? (
                    <div
                      key={`${slide.id}-${activeIndex}-${isPaused ? 'paused' : 'play'}`}
                      className={`h-full w-full bg-[#d8a85a] ${
                        isPaused ? 'scale-x-100' : 'animate-slide-progress'
                      }`}
                    />
                  ) : (
                    <div className='h-full w-0 bg-[#d8a85a]/40' />
                  )}
                </div>
                <span
                  className={`mt-2 block text-xs transition-colors duration-300 ${
                    isActive
                      ? 'text-[#f4f2ed] font-medium'
                      : 'text-[#f4f2ed]/55 group-hover:text-[#f4f2ed]'
                  }`}
                >
                  {slide.sceneCode}
                </span>
              </button>
            );
          })}
        </div>

        {featuredPick ? (
          <div className='w-full lg:w-auto sm:min-w-[320px] rounded-2xl bg-[#0b0d14]/80 backdrop-blur-md border border-[#f4f2ed]/15 px-4 sm:px-5 py-3.5 flex items-center justify-between gap-4 sm:gap-5'>
            <Link
              href={`/product/${featuredPick.slug}`}
              className='min-w-0 group'
            >
              <p className='text-[11px] text-[#d8a85a] font-medium'>
                {dict.hero.featuredDropLabel}
                {featuredPick.merchant ? ` • ${featuredPick.merchant}` : ''}
              </p>
              <p className='text-sm font-medium text-[#f4f2ed] truncate group-hover:text-[#d8a85a] transition-colors'>
                {featuredPick.name}
              </p>
              <p className='text-xs text-[#f4f2ed]/70 tabular-nums mt-0.5'>
                {formatCurrency(featuredPick.price)}
              </p>
            </Link>

            {featuredPick.affiliateUrl ? (
              <a
                href={featuredPick.affiliateUrl}
                target='_blank'
                rel='noopener noreferrer sponsored'
                className='inline-flex items-center gap-1 rounded-full bg-[#f4f2ed] text-[#07080c] px-3.5 py-2 text-xs font-semibold shrink-0 transition-all duration-300 hover:bg-[#d8a85a] active:scale-[0.97]'
              >
                {featuredPick.merchant ?? 'Shop'}
                <ArrowUpRight className='h-3.5 w-3.5' />
              </a>
            ) : (
              <Link
                href={`/product/${featuredPick.slug}`}
                className='inline-flex items-center gap-1 rounded-full bg-[#f4f2ed] text-[#07080c] px-3.5 py-2 text-xs font-semibold shrink-0 transition-all duration-300 hover:bg-[#d8a85a] active:scale-[0.97]'
              >
                {dict.product.quickView}
              </Link>
            )}
          </div>
        ) : null}
      </div>
    </section>
  );
}
