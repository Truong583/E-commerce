'use client';

import { useTransition } from 'react';
import { useRouter } from 'next/navigation';
import { LOCALE_COOKIE_NAME, type Locale } from '@/lib/i18n';

export default function LocaleToggle({ locale }: { locale: Locale }) {
  const router = useRouter();
  const [isPending, startTransition] = useTransition();

  const switchLocale = (nextLocale: Locale) => {
    if (nextLocale === locale) return;
    document.cookie = `${LOCALE_COOKIE_NAME}=${nextLocale}; path=/; max-age=31536000; samesite=lax`;
    startTransition(() => {
      router.refresh();
    });
  };

  return (
    <div
      className='inline-flex items-center rounded-full border border-border/80 bg-secondary/70 p-0.5 text-xs font-medium'
      role='group'
      aria-label='Language switcher'
    >
      <button
        type='button'
        disabled={isPending}
        onClick={() => switchLocale('en')}
        className={`rounded-full px-2.5 py-1 transition-all duration-200 cursor-pointer active:scale-95 ${
          locale === 'en'
            ? 'bg-background text-foreground shadow-xs'
            : 'text-muted-foreground hover:text-foreground'
        }`}
      >
        EN
      </button>
      <button
        type='button'
        disabled={isPending}
        onClick={() => switchLocale('vi')}
        className={`rounded-full px-2.5 py-1 transition-all duration-200 cursor-pointer active:scale-95 ${
          locale === 'vi'
            ? 'bg-background text-foreground shadow-xs'
            : 'text-muted-foreground hover:text-foreground'
        }`}
      >
        VI
      </button>
    </div>
  );
}

