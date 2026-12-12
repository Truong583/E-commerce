export { cn } from "cn";

export function formatNumberWithDecimal(num: number): string {
  const [int, decimal] = num.toString().split('.');
  return decimal ? `${int}.${decimal.padEnd(2, '0')}` : `${int}.00`;
}

export function convertToPlainObject<T>(value: T): T {
  return JSON.parse(JSON.stringify(value));
}

// Form URL Query
export function formUrlQuery({
  params,
  key,
  value,
}: {
  params: string;
  key: string;
  value: string | null;
}) {
  const currentParams = new URLSearchParams(params);
  if (value) {
    currentParams.set(key, value);
  } else {
    currentParams.delete(key);
  }
  return `?${currentParams.toString()}`;
}
export function formatId(id: string) {
  return `..${id.substring(id.length - 6)}`;
}

// Format DateTime
export const formatDateTime = (dateString: Date) => {
  const dateTimeOptions: Intl.DateTimeFormatOptions = {
    month: 'short',
    year: 'numeric',
    day: 'numeric',
    hour: 'numeric',
    minute: 'numeric',
    hour12: true,
  };
  const dateOptions: Intl.DateTimeFormatOptions = {
    weekday: 'short',
    month: 'short',
    year: 'numeric',
    day: 'numeric',
  };
  const timeOptions: Intl.DateTimeFormatOptions = {
    hour: 'numeric',
    minute: 'numeric',
    hour12: true,
  };
  const formattedDateTime: string = new Date(dateString).toLocaleString(
    'en-US',
    dateTimeOptions
  );
  const formattedDate: string = new Date(dateString).toLocaleString(
    'en-US',
    dateOptions
  );
  const formattedTime: string = new Date(dateString).toLocaleString(
    'en-US',
    timeOptions
  );
  return {
    dateTime: formattedDateTime,
    dateOnly: formattedDate,
    timeOnly: formattedTime,
  };
};
export const round2 = (value: number | string) => {
  if (typeof value === 'number') {
    return Math.round((value + Number.EPSILON) * 100) / 100;
  } else if (typeof value === 'string') {
    return Math.round((Number(value) + Number.EPSILON) * 100) / 100;
  } else {
    throw new Error('value is not a number nor a string');
  }
};

// Validate relative callback URL to prevent open redirects
export function getSafeCallbackUrl(url?: string | null): string {
  if (!url || !url.startsWith('/') || url.startsWith('//')) {
    return '/';
  }
  return url;
}

// Format errors (compatible with Zod v4 & masks internal DB details)
export function formatError(error: unknown): string {
  if (typeof error === 'object' && error !== null && 'name' in error) {
    const errName = String((error as { name: unknown }).name);

    if (errName === 'ZodError') {
      if ('issues' in error && Array.isArray((error as { issues: unknown }).issues)) {
        const issues = (error as { issues: Array<{ message: string }> }).issues;
        return issues.map((issue) => issue.message).join('. ');
      }
      if (
        'errors' in error &&
        typeof (error as { errors: unknown }).errors === 'object' &&
        (error as { errors: unknown }).errors !== null
      ) {
        const errorsObj = (
          error as { errors: Record<string, { message: string }> }
        ).errors;
        return Object.keys(errorsObj)
          .map((field) => errorsObj[field].message)
          .join('. ');
      }
    }

    if (
      errName === 'PrismaClientKnownRequestError' &&
      'code' in error &&
      (error as { code: unknown }).code === 'P2002'
    ) {
      const prismaError = error as { meta?: { target?: string[] } };
      const field = prismaError.meta?.target
        ? prismaError.meta.target[0]
        : 'Field';
      return `${field.charAt(0).toUpperCase() + field.slice(1)} already exists`;
    }

    if (errName.startsWith('PrismaClient')) {
      return 'An unexpected database error occurred';
    }
  }

  if (error instanceof Error) {
    return error.message;
  }

  return 'An unexpected error occurred';
}

const CURRENCY_FORMATTER = new Intl.NumberFormat('en-US', {
  currency: 'USD',
  style: 'currency',
  minimumFractionDigits: 2,
});

// Format currency
export function formatCurrency(amount: number | string | null) {
  if (typeof amount === 'number') {
    return CURRENCY_FORMATTER.format(amount);
  } else if (typeof amount === 'string') {
    return CURRENCY_FORMATTER.format(Number(amount));
  } else {
    return 'NaN';
  }
}
