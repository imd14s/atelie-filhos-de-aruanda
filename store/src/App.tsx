import React, { Suspense, lazy, useEffect } from "react";
import { CompanyProvider } from './context/CompanyContext';
import { authService } from "./services/authService";
import { BrowserRouter as Router, Routes, Route } from "react-router-dom";
import Header from "./components/Header";
import Footer from "./components/Footer";
import GlobalAlertModal from "./components/GlobalAlertModal";
import { FavoritesProvider } from "./context/FavoritesContext";
import { PaymentProvider } from "./context/PaymentContext";
import { InstallmentRateProvider } from "./context/InstallmentRateContext";
import { UIProvider, useUI } from "./context/UIContext";
import ScrollToTop from "./components/ScrollToTop";
import CartDrawer from "./components/CartDrawer";
import AuthModal from "./components/AuthModal";
import CookieConsentBanner from "./components/CookieConsentBanner";
import GoogleReviewsBadge from "./components/GoogleReviewsBadge";
import FreeShippingBanner from "./components/FreeShippingBanner";
import PublicCouponBanner from "./components/PublicCouponBanner";
import LegacyStoreRedirect from "./components/LegacyStoreRedirect";
import LegacyRouteRedirect from "./components/LegacyRouteRedirect";
import SiteStructuredData from "./components/SiteStructuredData";
import { initDynamicAnalytics } from "./utils/gtag";
import { hasConsent, syncConsentModeFromStorage, CONSENT_CHANGED_EVENT } from "./utils/cookieConsent";

// Carregamento Preguiçoso (Lazy Loading) das Páginas
const Home = lazy(() => import("./pages/Home"));
const HighlightsPage = lazy(() => import("./pages/HighlightsPage"));
const PromotionPage = lazy(() => import("./pages/PromotionPage"));
const PromotionsIndexPage = lazy(() => import("./pages/PromotionsIndexPage"));
const BuscarPage = lazy(() => import("./pages/SearchPage"));
const CategoryPage = lazy(() => import("./pages/CategoryPage"));
const ProductPage = lazy(() => import("./pages/ProductPage"));
const SobrePage = lazy(() => import("./pages/AboutPage"));
const EticaPage = lazy(() => import("./pages/EthicsPage"));
const ShopPage = lazy(() => import("./pages/ShopPage"));
const ContactPage = lazy(() => import("./pages/ContactPage"));
const ShippingPolicyPage = lazy(() => import("./pages/ShippingPolicyPage"));
const ReturnsPolicyPage = lazy(() => import("./pages/ReturnsPolicyPage"));
const FAQPage = lazy(() => import("./pages/FAQPage"));
const TermsOfUsePage = lazy(() => import("./pages/TermsOfUsePage"));
const PrivacyPolicyPage = lazy(() => import("./pages/PrivacyPolicyPage"));
const CookiePolicyPage = lazy(() => import("./pages/CookiePolicyPage"));
const CheckoutPage = lazy(() => import("./pages/CheckoutPage"));
const CartPage = lazy(() => import("./pages/CartPage"));
const ProfilePage = lazy(() => import("./pages/ProfilePage"));
const OrdersPage = lazy(() => import("./pages/OrdersPage"));
const SubscriptionsPage = lazy(() => import("./pages/SubscriptionsPage"));
const SavedCardsPage = lazy(() => import("./pages/SavedCardsPage"));
const ReviewsPage = lazy(() => import("./pages/ReviewsPage"));
const HistoryPage = lazy(() => import("./pages/HistoryPage"));
const FavoritesPage = lazy(() => import("./pages/FavoritesPage"));
const BenefitsPage = lazy(() => import("./pages/BenefitsPage"));
const AddressesPage = lazy(() => import("./pages/AddressesPage"));
const OrderDetailPage = lazy(() => import("./pages/OrderDetailPage"));
const AtelieSubscribePage = lazy(() => import("./pages/AtelieSubscribePage"));
const VerificarNewsletter = lazy(() => import("./pages/VerifyNewsletter"));
const CancelarInscricao = lazy(() => import("./pages/UnsubscribeNewsletter"));
const PasswordResetPage = lazy(() => import("./pages/PasswordResetPage"));
const UserLayout = lazy(() => import("./pages/UserLayout"));
const SubscriptionCheckoutPage = lazy(() => import("./pages/SubscriptionCheckoutPage"));
const SubscriptionDetailPage = lazy(() => import("./pages/SubscriptionDetailPage"));
const BlogListPage = lazy(() => import("./pages/blog/BlogListPage").then(module => ({ default: module.BlogListPage })));
const BlogPostPage = lazy(() => import("./pages/blog/BlogPostPage").then(module => ({ default: module.BlogPostPage })));
const CreatorHubPage = lazy(() => import("./pages/creator/CreatorHubPage"));

// Componente de Fallback Premium
const PageLoader = () => (
  <div className="flex flex-col items-center justify-center min-h-[60vh] gap-4">
    <div className="w-12 h-12 border-4 border-[var(--dourado-suave)]/20 border-t-[var(--dourado-suave)] rounded-full animate-spin"></div>
    <span className="font-playfair text-[var(--azul-profundo)] animate-pulse uppercase tracking-widest text-xs">
      Carregando axé...
    </span>
  </div>
);

const AppContent: React.FC = () => {
  const { isCartOpen, setIsCartOpen, isAuthOpen, setIsAuthOpen, cart, setCart } = useUI();

  useEffect(() => {
    // Reaplica ao Consent Mode a escolha já salva em visitas anteriores.
    syncConsentModeFromStorage();

    // Só inicializa o Analytics se houver consentimento da categoria analítica.
    if (hasConsent('analiticos')) {
      initDynamicAnalytics().catch(console.error);
    }

    // Reage quando o visitante consente pelo banner (sem exigir reload).
    const handleConsentChanged = () => {
      if (hasConsent('analiticos')) {
        initDynamicAnalytics().catch(console.error);
      }
    };
    window.addEventListener(CONSENT_CHANGED_EVENT, handleConsentChanged);
    return () => window.removeEventListener(CONSENT_CHANGED_EVENT, handleConsentChanged);
  }, []);

  return (
    <div className="min-h-screen bg-[var(--branco-off-white)] flex flex-col font-lato text-[var(--azul-profundo)]">
      <SiteStructuredData />
      <ScrollToTop />
      <GlobalAlertModal />
      <div className="sticky top-0 z-[100]">
        <FreeShippingBanner />
        <PublicCouponBanner />
        <Header />
      </div>

      <main className="flex-grow">
        <Suspense fallback={<PageLoader />}>
          <Routes>
            <Route path="/" element={<Home />} />
            <Route path="/loja-de-artigos-religiosos" element={<ShopPage />} />
            {/* Redirect 301-like da URL legada para o novo slug de SEO (preserva query/hash) */}
            <Route path="/store" element={<LegacyStoreRedirect />} />
            {/* Catálogo também em /produtos; /produto sem slug deixa de ser 404 */}
            <Route path="/produtos" element={<ShopPage />} />
            <Route path="/produto" element={<LegacyRouteRedirect to="/produtos" />} />
            {/* Links de e-mail usam /unsubscribe; a página é /cancelar-inscricao */}
            <Route path="/unsubscribe" element={<LegacyRouteRedirect to="/cancelar-inscricao" />} />
            <Route path="/buscar" element={<BuscarPage />} />
            <Route path="/destaques" element={<HighlightsPage />} />
            <Route path="/promocao" element={<PromotionsIndexPage />} />
            <Route path="/promocao/:slug" element={<PromotionPage />} />
            <Route path="/sobre" element={<SobrePage />} />
            <Route path="/etica" element={<EticaPage />} />
            <Route path="/checkout" element={<CheckoutPage />} />
            <Route path="/politicas-de-envio" element={<ShippingPolicyPage />} />
            <Route path="/trocas-e-devolucoes" element={<ReturnsPolicyPage />} />
            <Route path="/faq" element={<FAQPage />} />
            <Route path="/termos" element={<TermsOfUsePage />} />
            <Route path="/privacidade" element={<PrivacyPolicyPage />} />
            <Route path="/cookies" element={<CookiePolicyPage />} />
            <Route path="/contato" element={<ContactPage />} />
            <Route path="/assinaturas" element={<AtelieSubscribePage />} />
            <Route path="/assinaturas/:id" element={<SubscriptionDetailPage />} />
            <Route path="/verificar-newsletter" element={<VerificarNewsletter />} />
            <Route path="/cancelar-inscricao" element={<CancelarInscricao />} />
            <Route path="/assinar/:id" element={<SubscriptionCheckoutPage />} />
            <Route path="/redefinir-senha" element={<PasswordResetPage />} />

            {/* Blog */}
            <Route path="/blog" element={<BlogListPage />} />
            <Route path="/blog/:slug" element={<BlogPostPage />} />

            <Route path="/carrinho" element={<CartPage />} />
            <Route path="/categoria/:slug" element={<CategoryPage />} />
            {/* URL pública sem IDs: o slug da variante resolve produto + variante */}
            <Route path="/produto/:slug" element={<ProductPage />} />
            {/* Alias plural: mesma página de produto, sem mudar o contrato das URLs geradas */}
            <Route path="/produtos/:slug" element={<ProductPage />} />

              <Route path="/perfil" element={<UserLayout />}>
                <Route index element={<ProfilePage />} />
                <Route path="compras" element={<OrdersPage />} />
                <Route path="beneficios" element={<BenefitsPage />} />
                <Route path="assinaturas" element={<SubscriptionsPage />} />
                <Route path="cartoes" element={<SavedCardsPage />} />
                <Route path="opinioes" element={<ReviewsPage />} />
                <Route path="historico" element={<HistoryPage />} />
<Route path="favoritos" element={<FavoritesPage />} />
<Route path="enderecos" element={<AddressesPage />} />
<Route path="compras/:id" element={<OrderDetailPage />} />
<Route path="affiliate-hub" element={<CreatorHubPage />} />
</Route>

            <Route
              path="*"
              element={
                <div className="flex flex-col items-center justify-center py-40 font-playfair px-4 text-center">
                  <h2 className="text-6xl mb-4">404</h2>
                  <p className="font-lato uppercase tracking-[0.3em] text-[#C9A24D] text-sm">
                    Caminho não encontrado no axé.
                  </p>
                  <a href="/" className="mt-8 text-xs uppercase tracking-widest border-b border-[#0f2A44] pb-1">
                    Voltar para o início
                  </a>
                </div>
              }
            />
          </Routes>
        </Suspense>
      </main>

      <Footer />
      
      <CartDrawer 
        isOpen={isCartOpen} 
        onClose={() => setIsCartOpen(false)} 
        cartItems={cart?.items || []} 
        onUpdateCart={setCart} 
      />
      <AuthModal
        isOpen={isAuthOpen}
        onClose={() => setIsAuthOpen(false)}
      />
      <CookieConsentBanner />
      <GoogleReviewsBadge />
    </div>
  );
};

function App() {
  useEffect(() => {
    authService.fetchMe(true);
  }, []);

  return (
    <Router>
      <CompanyProvider>
      <PaymentProvider>
        <InstallmentRateProvider>
          <FavoritesProvider>
            <UIProvider>
              <AppContent />
            </UIProvider>
          </FavoritesProvider>
        </InstallmentRateProvider>
      </PaymentProvider>
      </CompanyProvider>
    </Router>
  );
}

export default App;
