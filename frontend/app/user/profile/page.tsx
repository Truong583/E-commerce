import { Metadata } from 'next';
import { redirect } from 'next/navigation';
import { getSession } from '@/lib/session';
import ProfileForm from './profile-form';

export const metadata: Metadata = {
  title: 'Customer Profile',
};

const ProfilePage = async () => {
  const session = await getSession();
  if (!session?.user?.id) {
    redirect('/sign-in?callbackUrl=/user/profile');
  }

  return (
    <div className='max-w-md mx-auto space-y-4'>
      <h2 className='h2-bold'>Profile</h2>
      <ProfileForm
        initialName={session.user.name}
        initialEmail={session.user.email}
      />
    </div>
  );
};

export default ProfilePage;
