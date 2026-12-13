import { cookies } from 'next/headers';
import {
  LOCALE_COOKIE_NAME,
  getDictionary,
  type Locale,
} from '@/lib/i18n';

export async function getLocale(): Promise<Locale> {
  const cookieStore = await cookies();
  const value = cookieStore.get(LOCALE_COOKIE_NAME)?.value;
  return value === 'vi' ? 'vi' : 'en';
}

export async function getServerI18n() {
  const locale = await getLocale();
  return {
    locale,
    dict: getDictionary(locale),
  };
}

