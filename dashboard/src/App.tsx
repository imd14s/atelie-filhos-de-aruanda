import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { TenantProvider } from './context/TenantContext';
import { ToastProvider } from './context/ToastContext';
import { LoadingProvider } from './context/LoadingContext';
import GlobalOverlay from './components/ui/GlobalOverlay';
import { LoginPage } from './pages/auth/LoginPage';
import { DashboardHome } from './pages/dashboard/DashboardHome';
import { ProductsPage } from './pages/products/ProductsPage';
import { ProductVariantsPage } from './pages/products/ProductVariantsPage';
import { VariantFormPage } from './pages/products/VariantFormPage';
import { HomeHighlightsPage } from './pages/home/HomeHighlightsPage';
import { OrdersPage } from './pages/orders/OrdersList';
import { AiConfigPage } from './pages/settings/AiConfigPage';
import { TeamPage } from './pages/settings/TeamPage';
import { AuditLogPage } from './pages/settings/AuditLogPage';
import { ShippingPage } from './pages/settings/ShippingPage';
import { PaymentPage } from './pages/settings/PaymentPage';
import { CouponList } from './pages/marketing/CouponList';
import { OutdoorPage } from './pages/marketing/OutdoorPage';
import { PromotionsPage } from './pages/marketing/PromotionsPage';
import { CampaignsPage } from './pages/marketing/CampaignsPage';
import { AbandonedCartPage } from './pages/marketing/AbandonedCartPage';
import { ProductForm } from './pages/products/ProductForm';
import { StockAlertPage } from './pages/settings/StockAlertPage';
import { AutomationsPage } from './pages/marketing/AutomationsPage';
import { IntegrationsPage } from './pages/settings/IntegrationsPage';
import { CategoriesPage } from './pages/categories/CategoriesPage';
import MessagesPage from './pages/crm/MessagesPage';
import { SubscriptionPlansPage } from './pages/subscriptions/SubscriptionPlansPage';
import { ActiveSubscriptionsPage } from './pages/subscriptions/ActiveSubscriptionsPage';
import { SubscribersPage } from './pages/marketing/SubscribersPage';
import EmailMarketingHub from './pages/marketing/EmailMarketingHub';
import EmailQueuePage from './pages/marketing/EmailQueuePage';
import ProductFavoritesRanking from './pages/marketing/ProductFavoritesRanking';
import { ClientsPage } from './pages/settings/ClientsPage';
import { CompanySettingsPage } from './pages/settings/CompanySettingsPage';
import { InvoiceSettingsPage } from './pages/settings/InvoiceSettingsPage';
import { AnalyticsSettingsPage } from './pages/settings/AnalyticsSettingsPage';
import { DashboardLayout } from './components/layout/DashboardLayout';
import { BlogCategoriesPage } from './pages/blog/BlogCategoriesPage';
import { BlogPostsPage } from './pages/blog/BlogPostsPage';
import { BlogPostForm } from './pages/blog/BlogPostForm';
import { BlogCommentsPage } from './pages/blog/BlogCommentsPage';
import { StaffNotificationsPage } from './pages/settings/StaffNotificationsPage';
import { AffiliatesPage } from './pages/affiliates/AffiliatesPage';
import { AffiliateDetailPage } from './pages/affiliates/AffiliateDetailPage';
import { FinancePage } from './pages/finance/FinancePage';

const PrivateRoute = () => {
  const { isAuthenticated, isLoading } = useAuth();
  if (isLoading) return <div className="flex h-screen items-center justify-center">Carregando...</div>;
  return isAuthenticated ? <DashboardLayout /> : <Navigate to="/login" />;
};

function AppRoutes() {
return (
<Routes>
<Route path="/login" element={<LoginPage />} />

<Route element={<PrivateRoute />}>
        <Route path="/" element={<DashboardHome />} />

        {/* Produtos e Categorias */}
        <Route path="/products" element={<ProductsPage />} />
        <Route path="/products/new" element={<ProductForm />} />
        <Route path="/products/edit/:id" element={<ProductForm />} />
        <Route path="/products/:productId/variants" element={<ProductVariantsPage />} />
        <Route path="/products/:productId/variants/new" element={<VariantFormPage />} />
        <Route path="/products/:productId/variants/:variantId" element={<VariantFormPage />} />
        <Route path="/home-highlights" element={<HomeHighlightsPage />} />
        <Route path="/categories" element={<CategoriesPage />} />

        {/* Pedidos */}
        <Route path="/orders" element={<OrdersPage />} />

        {/* Financeiro */}
        <Route path="/financeiro" element={<FinancePage />} />

  {/* Marketing */}
  <Route path="/marketing/coupons" element={<CouponList />} />
  <Route path="/marketing/outdoor" element={<OutdoorPage />} />
  <Route path="/marketing/promotions" element={<PromotionsPage />} />
  <Route path="/marketing/campaigns" element={<CampaignsPage />} />
  <Route path="/marketing/abandoned-cart" element={<AbandonedCartPage />} />
  <Route path="/marketing/email" element={<EmailMarketingHub />} />
  <Route path="/marketing/email-queue" element={<EmailQueuePage />} />
  <Route path="/marketing/favorites" element={<ProductFavoritesRanking />} />
  <Route path="/marketing/subscribers" element={<SubscribersPage />} />

        {/* Blog */}
        <Route path="/blog/categories" element={<BlogCategoriesPage />} />
        <Route path="/blog/posts" element={<BlogPostsPage />} />
        <Route path="/blog/posts/new" element={<BlogPostForm />} />
        <Route path="/blog/posts/edit/:id" element={<BlogPostForm />} />
        <Route path="/blog/comments" element={<BlogCommentsPage />} />

      {/* Automações e Assinaturas */}
      <Route path="/automations" element={<AutomationsPage />} />
      <Route path="/subscriptions" element={<SubscriptionPlansPage />} />
      <Route path="/subscriptions/active" element={<ActiveSubscriptionsPage />} />

        {/* Configurações */}
        <Route path="/settings/ai" element={<AiConfigPage />} />
        <Route path="/settings/team" element={<TeamPage />} />
        <Route path="/settings/audit" element={<AuditLogPage />} />
        <Route path="/settings/shipping" element={<ShippingPage />} />
        <Route path="/settings/payment" element={<PaymentPage />} />
        <Route path="/settings/stock-alerts" element={<StockAlertPage />} />
        <Route path="/settings/integrations" element={<IntegrationsPage />} />
        <Route path="/settings/analytics" element={<AnalyticsSettingsPage />} />
        <Route path="/settings/company" element={<CompanySettingsPage />} />
        <Route path="/settings/fiscal" element={<Navigate to="/settings/shipping" replace />} />
        <Route path="/settings/nota-fiscal" element={<InvoiceSettingsPage />} />
        <Route path="/settings/users" element={<ClientsPage />} />
        <Route path="/marketing/staff-notifications" element={<StaffNotificationsPage />} />

      {/* CRM */}
      <Route path="/messages" element={<MessagesPage />} />

      {/* Affiliate Program */}
      <Route path="/affiliates" element={<AffiliatesPage />} />
      <Route path="/affiliates/:id" element={<AffiliateDetailPage />} />

      {/* Fallback */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Route>
  </Routes>
);
}

export default function DashboardApp() {
  return (
    <Router>
      <ToastProvider>
        <LoadingProvider>
          <GlobalOverlay />
          <AuthProvider>
            <TenantProvider>
              <AppRoutes />
            </TenantProvider>
          </AuthProvider>
        </LoadingProvider>
      </ToastProvider>
    </Router>
  );
}
