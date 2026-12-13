'use client';

import * as React from 'react';
import { cn } from '@/lib/utils';
import { Circle } from 'lucide-react';

interface RadioGroupContextValue {
  value?: string;
  onValueChange?: (value: string) => void;
  name?: string;
}

const RadioGroupContext = React.createContext<RadioGroupContextValue>({});

const RadioGroup = React.forwardRef<
  HTMLDivElement,
  React.HTMLAttributes<HTMLDivElement> & {
    value?: string;
    defaultValue?: string;
    onValueChange?: (value: string) => void;
    name?: string;
  }
>(({ className, value: controlledValue, defaultValue, onValueChange, name, ...props }, ref) => {
  const [value, setValue] = React.useState(controlledValue || defaultValue);

  React.useEffect(() => {
    if (controlledValue !== undefined) {
      setValue(controlledValue);
    }
  }, [controlledValue]);

  const handleValueChange = (val: string) => {
    if (controlledValue === undefined) {
      setValue(val);
    }
    onValueChange?.(val);
  };

  return (
    <RadioGroupContext.Provider value={{ value, onValueChange: handleValueChange, name }}>
      <div className={cn('grid gap-2', className)} ref={ref} role='radiogroup' {...props} />
    </RadioGroupContext.Provider>
  );
});
RadioGroup.displayName = 'RadioGroup';

const RadioGroupItem = React.forwardRef<
  HTMLButtonElement,
  React.ButtonHTMLAttributes<HTMLButtonElement> & { value: string }
>(({ className, value, ...props }, ref) => {
  const context = React.useContext(RadioGroupContext);
  const isChecked = context.value === value;

  return (
    <button
      ref={ref}
      type='button'
      role='radio'
      aria-checked={isChecked}
      data-state={isChecked ? 'checked' : 'unchecked'}
      className={cn(
        'aspect-square h-4 w-4 rounded-full border border-primary text-primary shadow focus:outline-none focus-visible:ring-1 focus-visible:ring-ring disabled:cursor-not-allowed disabled:opacity-50 flex items-center justify-center',
        className
      )}
      onClick={() => context.onValueChange?.(value)}
      {...props}
    >
      {isChecked && <Circle className='h-2.5 w-2.5 fill-primary' />}
    </button>
  );
});
RadioGroupItem.displayName = 'RadioGroupItem';

export { RadioGroup, RadioGroupItem };

