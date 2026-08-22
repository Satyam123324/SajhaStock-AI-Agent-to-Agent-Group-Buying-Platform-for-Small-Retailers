import { Routes, Route, Navigate } from 'react-router-dom'
import { ToastProvider } from './components/Toast'
import ProtectedRoute from './components/ProtectedRoute'
import Layout from './components/Layout'
import { useAuth } from './context/AuthContext'

import Landing from './pages/Landing'
import Login from './pages/Login'
import Register from './pages/Register'
import ShopDashboard from './pages/ShopDashboard'
import OrderIntake from './pages/OrderIntake'
import Pools from './pages/Pools'
import PoolDetail from './pages/PoolDetail'
import Payments from './pages/Payments'
import TrustScore from './pages/TrustScore'
import AnalyticsDashboard from './pages/AnalyticsDashboard'
import Wholesalers from './pages/Wholesalers'
import Deliveries from './pages/Deliveries'
import Notifications from './pages/Notifications'

// The landing screen for /app depends on the user's role.
function RoleHome() {
  const { user } = useAuth()
  if (user?.role === 'SHOP_OWNER') return <ShopDashboard />
  if (user?.role === 'DELIVERY_PARTNER') return <Deliveries />
  return <AnalyticsDashboard />
}

function Shell({ children }) {
  return (
    <ProtectedRoute>
      <Layout>{children}</Layout>
    </ProtectedRoute>
  )
}

export default function App() {
  return (
    <ToastProvider>
      <Routes>
        <Route path="/" element={<Landing />} />
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />

        <Route path="/app" element={<Shell><RoleHome /></Shell>} />
        <Route path="/app/order" element={<Shell><OrderIntake /></Shell>} />
        <Route path="/app/pools" element={<Shell><Pools /></Shell>} />
        <Route path="/app/pools/:id" element={<Shell><PoolDetail /></Shell>} />
        <Route path="/app/payments" element={<Shell><Payments /></Shell>} />
        <Route path="/app/trust" element={<Shell><TrustScore /></Shell>} />
        <Route path="/app/analytics" element={<Shell><AnalyticsDashboard /></Shell>} />
        <Route path="/app/wholesalers" element={<Shell><Wholesalers /></Shell>} />
        <Route path="/app/deliveries" element={<Shell><Deliveries /></Shell>} />
        <Route path="/app/notifications" element={<Shell><Notifications /></Shell>} />

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </ToastProvider>
  )
}
