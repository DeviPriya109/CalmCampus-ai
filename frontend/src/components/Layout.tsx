import { Suspense } from 'react';
import { Link, NavLink, Outlet } from 'react-router-dom';
import { LifeBuoy } from 'lucide-react';
import { useMe, useSignOut } from '../api/queries';
import { LoadingRows } from './ui';

export function Logo() {
  return (
    <span className="inline-flex items-center gap-2 text-lg font-bold sm:text-xl tracking-tight whitespace-nowrap">
      <svg viewBox="0 0 32 32" className="size-8" aria-hidden>
        <rect width="32" height="32" rx="9" fill="var(--color-accent-600)" />
        <path d="M5 20c4 0 4-9 8-9s4 9 8 9h6" fill="none" stroke="white" strokeWidth="3" strokeLinecap="round" />
      </svg>
      CalmCampus AI
    </span>
  );
}

const PAGES = [['/today', 'Today'], ['/plan', 'Plan'], ['/trends', 'Trends'], ['/campus', 'Campus'], ['/settings', 'Settings']];
const navClass = ({ isActive }: { isActive: boolean }) =>
  `flex min-h-10 items-center rounded-lg px-3 font-medium ${isActive ? 'bg-accent-50 text-accent-700' : 'text-muted hover:text-ink'}`;

export function Layout() {
  const { data: user } = useMe();
  const signOut = useSignOut();
  return (
    <>
      <a href="#main" className="sr-only bg-white p-3 focus:not-sr-only focus:fixed focus:z-50">Skip to content</a>
      <header className="border-b border-line bg-white">
        <div className="mx-auto flex max-w-6xl flex-wrap items-center gap-x-6 px-4 py-2 max-sm:gap-x-2 sm:px-6">
          <Link to="/today"><Logo /></Link>
          <div className="ml-auto flex items-center gap-5 text-sm max-sm:gap-3 md:order-last">
            <Link to="/help" className="link inline-flex min-h-10 items-center gap-1.5"><LifeBuoy className="size-4" aria-hidden />Get help</Link>
            <button type="button" className="min-h-10 text-muted hover:text-ink" disabled={signOut.isPending} onClick={() => signOut.mutate()}>Sign out</button>
          </div>
          <nav aria-label="Main" className="-mx-3 flex max-md:w-full max-md:overflow-x-auto">
            {PAGES.map(([to, name]) => <NavLink key={to} to={to} className={navClass}>{name}</NavLink>)}
          </nav>
        </div>
      </header>
      {user?.demo && (
        <p className="border-b border-line bg-accent-50 px-4 py-2 text-center text-sm">
          This is a demo with invented data. It is deleted after one day.
        </p>
      )}
      <main id="main" className="mx-auto max-w-6xl px-4 py-7 sm:px-6">
        <Suspense fallback={<LoadingRows />}><Outlet /></Suspense>
      </main>
    </>
  );
}
