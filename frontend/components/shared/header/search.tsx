import { Button } from '@/components/ui/button';
import { Input } from '@/components/ui/input';
import { Select, SelectItem } from '@/components/ui/select';
import { getAllCategories } from '@/lib/actions/product.actions';
import { getServerI18n } from '@/lib/i18n-server';
import { SearchIcon } from 'lucide-react';

const Search = async () => {
  const [categories, { dict }] = await Promise.all([
    getAllCategories(),
    getServerI18n(),
  ]);

  return (
    <form action='/search' method='GET'>
      <div className='flex w-full max-w-sm items-center space-x-2'>
        <div className='w-[140px]'>
          <Select name='category' defaultValue='all'>
            <SelectItem value='all'>{dict.nav.all}</SelectItem>
            {categories.map((x) => (
              <SelectItem key={x.category} value={x.category}>
                {x.category}
              </SelectItem>
            ))}
          </Select>
        </div>
        <Input
          name='q'
          type='text'
          placeholder={dict.nav.searchPlaceholder}
          className='md:w-[140px] lg:w-[260px]'
        />
        <Button type='submit' aria-label='Search'>
          <SearchIcon className='w-4 h-4' />
        </Button>
      </div>
    </form>
  );
};

export default Search;
