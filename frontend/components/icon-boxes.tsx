import { DollarSign, Headset, ShoppingBag, WalletCards } from 'lucide-react';
import { getServerI18n } from '@/lib/i18n-server';

const PILLAR_ICONS = [ShoppingBag, DollarSign, WalletCards, Headset];

const IconBoxes = async () => {
  const { dict } = await getServerI18n();

  return (
    <section className='border-y border-border/70 py-10 my-12'>
      <div className='grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-8'>
        {dict.pillars.map((pillar, index) => {
          const Icon = PILLAR_ICONS[index] ?? ShoppingBag;
          return (
            <div key={pillar.title} className='space-y-2.5'>
              <Icon className='h-5 w-5 text-primary' strokeWidth={1.6} />
              <h3 className='text-sm font-semibold text-foreground'>
                {pillar.title}
              </h3>
              <p className='text-sm text-muted-foreground leading-relaxed'>
                {pillar.description}
              </p>
            </div>
          );
        })}
      </div>
    </section>
  );
};

export default IconBoxes;
