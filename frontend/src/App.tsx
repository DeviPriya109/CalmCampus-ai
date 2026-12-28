import { lazy } from 'react';
import { Link, Navigate, Outlet, Route, Routes, useLocation } from 'react-router-dom';
import { useMe } from './api/queries';
import { Layout } from './components/Layout';
import { buttonClass, EmptyState, QueryState } from './components/ui';
import { Landing, Login, Register } from './pages/Public';
import TodayPage from './pages/TodayPage';

const PlanPage = lazy(() => import('./pages/PlanPage'));
const TrendsPage = lazy(() => import('./pages/TrendsPage'));
const CampusPage = lazy(() => import('./pages/CampusPage'));
const SettingsPage = lazy(() => import('./pages/SettingsPage'));
const HelpPage = lazy(() => import('./pages/HelpPage'));

function RequireSignIn() {
  const { data: user } = useMe();
  const { pathname } = useLocation();
  return user ? <Outlet /> : <Navigate to="/login" state={{ from: pathname }} replace />;
}

function PublicOnly() {
  const { data: user } = useMe();
  const from = (useLocation().state as { from?: string } | null)?.from;
  return user ? <Navigate to={from ?? '/today'} replace /> : <Outlet />;
}

export default function App() {
  return (
    <QueryState query={useMe()}>
      {() => (
        <Routes>
          <Route element={<PublicOnly />}>
            <Route path="/" element={<Landing />} />
            <Route path="/login" element={<Login />} />
            <Route path="/register" element={<Register />} />
          </Route>
          <Route element={<RequireSignIn />}>
            <Route element={<Layout />}>
              <Route path="/today" element={<TodayPage />} />
              <Route path="/plan" element={<PlanPage />} />
              <Route path="/trends" element={<TrendsPage />} />
              <Route path="/campus" element={<CampusPage />} />
              <Route path="/settings" element={<SettingsPage />} />
              <Route path="/help" element={<HelpPage />} />
            </Route>
          </Route>
          <Route path="*" element={
            <main className="pt-20">
              <EmptyState title="Page not found" text="The link may be old or mistyped."
                action={<Link to="/" className={buttonClass()}>Go to the home page</Link>} />
            </main>
          } />
        </Routes>
      )}
    </QueryState>
  );
}
