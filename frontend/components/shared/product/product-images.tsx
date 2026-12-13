'use client';

import Image from 'next/image';
import { cn } from '@/lib/utils';
import { useState } from 'react';

const ProductImages = ({ images }: { images: string[] }) => {
  const [current, setCurrent] = useState(0);

  if (!images || images.length === 0) {
    return (
      <div className='aspect-[4/5] bg-secondary flex items-center justify-center rounded-2xl'>
        <span className='text-muted-foreground text-sm'>No image available</span>
      </div>
    );
  }

  return (
    <div className='space-y-4'>
      <div className='relative aspect-[4/5] w-full overflow-hidden rounded-2xl bg-secondary'>
        <Image
          src={images[current]}
          alt='Product image'
          fill
          sizes='(max-width: 1024px) 100vw, 55vw'
          className='object-cover object-center transition-opacity duration-300 ease-out'
          priority
        />
      </div>
      {images.length > 1 ? (
        <div className='flex gap-3'>
          {images.map((image, index) => (
            <button
              key={image}
              type='button'
              className={cn(
                'relative h-20 w-16 overflow-hidden rounded-lg bg-secondary border transition-all duration-300 ease-out active:scale-[0.97] cursor-pointer focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring',
                current === index
                  ? 'border-primary ring-2 ring-primary/25'
                  : 'border-border/70 opacity-75 hover:opacity-100'
              )}
              onClick={() => setCurrent(index)}
              aria-label={`View image ${index + 1}`}
              aria-pressed={current === index}
            >
              <Image
                src={image}
                alt={`Product thumbnail ${index + 1}`}
                fill
                sizes='64px'
                className='object-cover object-center'
              />
            </button>
          ))}
        </div>
      ) : null}
    </div>
  );
};

export default ProductImages;
