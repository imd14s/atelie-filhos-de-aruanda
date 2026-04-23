# Relatório de Impacto de Refactoring - dashboard-admin

| Arquivo | Linha | De | Para | Contexto |
| :--- | :--- | :--- | :--- | :--- |
| App.tsx | 118 | `App` | **`DashboardApp`** | `export default function App() {...` |
| axios.ts | 7 | `api` | **`apiClient`** | `export const api = axios.create({...` |
| AffiliateApprovalModal.tsx | 71 | `err` | **`exception`** | `} catch (err) {...` |
| AffiliateApprovalModal.tsx | 108 | `e` | **`event`** | `onChange={(e) => setCommissionRate(Number(e.target...` |
| AffiliateApprovalModal.tsx | 128 | `e` | **`event`** | `onChange={(e) => setCouponDiscount(Number(e.target...` |
| AffiliateCreateModal.tsx | 28 | `e` | **`event`** | `const handleSubmit = async (e: React.FormEvent) =>...` |
| AffiliateCreateModal.tsx | 58 | `e` | **`event`** | `const handleChange = (e: React.ChangeEvent<HTMLInp...` |
| AffiliateList.test.tsx | 239 | `btn` | **`button`** | `const nextButton = nextButtons.find(btn => btn.que...` |
| AffiliateList.tsx | 44 | `err` | **`exception`** | `} catch (err) {...` |
| AffiliateList.tsx | 161 | `e` | **`event`** | `onChange={(e) => setSearchInput(e.target.value)}...` |
| AffiliateList.tsx | 162 | `e` | **`event`** | `onKeyDown={(e) => e.key === 'Enter' && handleSearc...` |
| AffiliateList.tsx | 173 | `e` | **`event`** | `onChange={(e) => handleStatusFilter(e.target.value...` |
| AffiliateList.tsx | 213 | `_` | **`unused`** | `{[...Array(5)].map((_, i) => (...` |
| AffiliateList.tsx | 213 | `i` | **`index`** | `{[...Array(5)].map((_, i) => (...` |
| AffiliateList.tsx | 283 | `e` | **`event`** | `<td className="p-4" onClick={(e) => e.stopPropagat...` |
| AffiliateMetricsCard.tsx | 129 | `_` | **`unused`** | `{[...Array(4)].map((_, i) => (...` |
| AffiliateMetricsCard.tsx | 129 | `i` | **`index`** | `{[...Array(4)].map((_, i) => (...` |
| CreatableBlogCategorySelect.tsx | 28 | `cat` | **`category`** | `const options = categories.map((cat) => ({...` |
| CreatableBlogCategorySelect.tsx | 41 | `opt` | **`option`** | `: options.find((opt) => opt.value === value) \|\| nu...` |
| CreatableBlogCategorySelect.tsx | 54 | `val` | **`value`** | `const val = newValue as { value: string; label: st...` |
| CreatableBlogCategorySelect.tsx | 69 | `opt` | **`option`** | `(opt) => {...` |
| CreatableCategorySelect.tsx | 15 | `cat` | **`category`** | `const options = categories.map((cat) => ({...` |
| CreatableCategorySelect.tsx | 24 | `opt` | **`option`** | `: options.find((opt) => opt.value === value) \|\| nu...` |
| CreatableCategorySelect.tsx | 32 | `val` | **`value`** | `const val = newValue as { value: string; label: st...` |
| CreatableCategorySelect.tsx | 47 | `opt` | **`option`** | `(opt) => {...` |
| CreatableCategorySelect.tsx | 62 | `e` | **`event`** | `onChange={(e) => {...` |
| MediaGallery.tsx | 16 | `e` | **`event`** | `const handleUpload = (e: React.ChangeEvent<HTMLInp...` |
| MediaGallery.tsx | 25 | `m` | **`media`** | `const batchAlreadyHasMain = newMediaItems.some(m =...` |
| MediaGallery.tsx | 48 | `m` | **`media`** | `onChange(media.filter(m => m.id !== id));...` |
| MediaGallery.tsx | 52 | `m` | **`media`** | `onChange(media.map(m => ({...` |
| MediaGallery.tsx | 111 | `e` | **`event`** | `onError={(e) => {...` |
| VariantsManager.tsx | 15 | `v` | **`variant`** | `onChange(variants.filter(v => v.id !== id));...` |
| J3FlexConfig.tsx | 44 | `e` | **`event`** | `onChange={(e) => setDisplayName(e.target.value)}...` |
| J3FlexConfig.tsx | 60 | `e` | **`event`** | `onChange={(e) => setCost(e.target.value)}...` |
| J3FlexConfig.tsx | 74 | `e` | **`event`** | `onChange={(e) => setDeliveryDays(e.target.value)}...` |
| MandaBemConfig.tsx | 67 | `e` | **`event`** | `onChange={(e) => setZipCode(e.target.value)}...` |
| MandaBemConfig.tsx | 83 | `e` | **`event`** | `onChange={(e) => setDefaultWeight(e.target.value)}...` |
| MandaBemConfig.tsx | 97 | `e` | **`event`** | `onChange={(e) => setEstimatedDays(e.target.value)}...` |
| MandaBemConfig.tsx | 124 | `e` | **`event`** | `onChange={(e) => setFreeShippingMinAmount(e.target...` |
| MelhorEnvioConfig.tsx | 67 | `r` | **`rule`** | `rules.forEach(r => {...` |
| MelhorEnvioConfig.tsx | 81 | `c` | **`carrier`** | `prev.includes(id) ? prev.filter(c => c !== id) : [...` |
| MelhorEnvioConfig.tsx | 95 | `r` | **`rule`** | `setRules(prev => prev.filter(r => r.id !== id));...` |
| MelhorEnvioConfig.tsx | 99 | `r` | **`rule`** | `setRules(prev => prev.map(r => r.id === id ? { ......` |
| MelhorEnvioConfig.tsx | 134 | `e` | **`event`** | `onChange={(e) => setZipCode(e.target.value)}...` |
| MelhorEnvioConfig.tsx | 197 | `e` | **`event`** | `onChange={(e) => updateRule(rule.id, 'name', e.tar...` |
| MelhorEnvioConfig.tsx | 205 | `e` | **`event`** | `onChange={(e) => updateRule(rule.id, 'state', e.ta...` |
| MelhorEnvioConfig.tsx | 209 | `uf` | **`stateCode`** | `{UF_LIST.map(uf => <option key={uf} value={uf}>{uf...` |
| MelhorEnvioConfig.tsx | 218 | `e` | **`event`** | `onChange={(e) => updateRule(rule.id, 'minAmount', ...` |
| BaseModal.tsx | 21 | `e` | **`event`** | `const handleEsc = (e: KeyboardEvent) => {...` |
| MobileCard.tsx | 54 | `e` | **`event`** | `<div className="flex items-center gap-2 pt-3 borde...` |
| TokenModal.tsx | 36 | `e` | **`event`** | `onChange={(e) => setToken(e.target.value)}...` |
| TenantContext.tsx | 41 | `t` | **`tenant`** | `const selected = data.find(t => t.id === savedId) ...` |
| TenantContext.tsx | 58 | `t` | **`tenant`** | `const tenant = tenants.find(t => t.id === tenantId...` |
| ToastContext.tsx | 27 | `t` | **`toast`** | `setToasts((prev) => prev.filter((t) => t.id !== id...` |
| ToastContext.tsx | 32 | `t` | **`toast`** | `setToasts((prev) => prev.filter((t) => t.id !== id...` |
| useStockAlerts.ts | 24 | `a` | **`aParam`** | `.sort((a, b) => a.maxLevel - b.maxLevel)...` |
| useStockAlerts.ts | 24 | `b` | **`bParam`** | `.sort((a, b) => a.maxLevel - b.maxLevel)...` |
| useStockAlerts.ts | 25 | `pr` | **`prParam`** | `.find(pr => stock <= pr.maxLevel) \|\| null;...` |
| useStockAlerts.ts | 95 | `_` | **`unused`** | `priorities: settings.priorities.filter((_, i) => i...` |
| useStockAlerts.ts | 95 | `i` | **`iParam`** | `priorities: settings.priorities.filter((_, i) => i...` |
| useStockAlerts.ts | 110 | `p` | **`product`** | `.filter(p => p.stock <= settings.threshold + 20)...` |
| useStockAlerts.ts | 111 | `p` | **`product`** | `.map(p => ({...` |
| useStockAlerts.ts | 115 | `a` | **`aParam`** | `.sort((a, b) => a.stock - b.stock);...` |
| useStockAlerts.ts | 115 | `b` | **`bParam`** | `.sort((a, b) => a.stock - b.stock);...` |
| main.tsx | 4 | `App` | **`AppParam`** | `import App from './App'...` |
| AffiliateDetailPage.tsx | 45 | `err` | **`exception`** | `} catch (err) {...` |
| AffiliateDetailPage.tsx | 59 | `err` | **`exception`** | `} catch (err) {...` |
| AffiliateDetailPage.tsx | 192 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 200 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 208 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 216 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 244 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 252 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 260 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 268 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| AffiliateDetailPage.tsx | 293 | `c` | **`category`** | `{commissions.commissions.map(c => (...` |
| AffiliateDetailPage.tsx | 341 | `e` | **`event`** | `<input type="number" step="0.5" className="w-full ...` |
| AffiliatesPage.tsx | 69 | `num` | **`numParam`** | `const num = value ?? 0;...` |
| AffiliatesPage.tsx | 112 | `sum` | **`sumParam`** | `{formatCurrency(metricsData.reduce((sum, m) => sum...` |
| AffiliatesPage.tsx | 112 | `m` | **`message`** | `{formatCurrency(metricsData.reduce((sum, m) => sum...` |
| AffiliatesPage.tsx | 122 | `sum` | **`sumParam`** | `{formatCurrency(metricsData.reduce((sum, m) => sum...` |
| AffiliatesPage.tsx | 122 | `m` | **`message`** | `{formatCurrency(metricsData.reduce((sum, m) => sum...` |
| AffiliatesPage.tsx | 132 | `sum` | **`sumParam`** | `{formatCurrency(metricsData.reduce((sum, m) => sum...` |
| AffiliatesPage.tsx | 132 | `m` | **`message`** | `{formatCurrency(metricsData.reduce((sum, m) => sum...` |
| BlogCategoriesPage.tsx | 78 | `cat` | **`category`** | `{categories.map((cat) => (...` |
| BlogCategoryForm.tsx | 48 | `c` | **`category`** | `setCategories(data.filter(c => c.id !== id && !c.p...` |
| BlogCategoryForm.tsx | 58 | `c` | **`category`** | `const current = data.find(c => c.id === id);...` |
| BlogCategoryForm.tsx | 73 | `e` | **`event`** | `const handleSubmit = async (e: React.FormEvent) =>...` |
| BlogCategoryForm.tsx | 86 | `err` | **`exception`** | `} catch (err: unknown) {...` |
| BlogCategoryForm.tsx | 128 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, name: e....` |
| BlogCategoryForm.tsx | 142 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, parentId...` |
| BlogCategoryForm.tsx | 146 | `cat` | **`category`** | `{categories.map(cat => (...` |
| BlogCategoryForm.tsx | 158 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, active: ...` |
| BlogCategoryFormDDT.test.tsx | 91 | `o` | **`oParam`** | `expect(options.map(o => o.textContent)).not.toCont...` |
| BlogCommentsPage.tsx | 43 | `c` | **`category`** | `const updated = data.find(c => c.id === selectedCo...` |
| BlogCommentsPage.tsx | 67 | `c` | **`category`** | `setComments(prev => prev.filter(c => c.id !== id))...` |
| BlogCommentsPage.tsx | 85 | `c` | **`category`** | `setComments(prev => prev.filter(c => c.id !== id))...` |
| BlogCommentsPage.tsx | 104 | `c` | **`category`** | `setComments(prev => prev.map(c => c.id === updated...` |
| BlogCommentsPage.tsx | 109 | `c` | **`category`** | `setComments(prev => prev.filter(c => c.id !== upda...` |
| BlogCommentsPage.tsx | 127 | `p` | **`product`** | `const post = posts.find(p => p.id === postId);...` |
| BlogCommentsPage.tsx | 154 | `s` | **`service`** | `{(['PENDING', 'APPROVED', 'REJECTED', 'ALL'] as co...` |
| BlogCommentsPage.tsx | 342 | `e` | **`event`** | `onChange={(e) => setReply(e.target.value)}...` |
| BlogCommentsPage.tsx | 402 | `e` | **`event`** | `onError={(e) => { (e.target as HTMLImageElement).s...` |
| BlogPostForm.tsx | 61 | `res` | **`response`** | `const res = await ProductService.getAll({ size: 10...` |
| BlogPostForm.tsx | 85 | `err` | **`exception`** | `} catch (err) {...` |
| BlogPostForm.tsx | 99 | `c` | **`category`** | `setCategories(catData.filter(c => c.active));...` |
| BlogPostForm.tsx | 103 | `p` | **`product`** | `const current = postsData.find(p => p.id === id);...` |
| BlogPostForm.tsx | 117 | `a` | **`aParam`** | `[...current.products].sort((a, b) => a.position - ...` |
| BlogPostForm.tsx | 117 | `b` | **`bParam`** | `[...current.products].sort((a, b) => a.position - ...` |
| BlogPostForm.tsx | 117 | `p` | **`product`** | `[...current.products].sort((a, b) => a.position - ...` |
| BlogPostForm.tsx | 120 | `res` | **`response`** | `const res = await ProductService.getById(p.product...` |
| BlogPostForm.tsx | 125 | `v` | **`variant`** | `const variant = res.variants.find(v => v.id === p....` |
| BlogPostForm.tsx | 138 | `err` | **`exception`** | `} catch (err) {...` |
| BlogPostForm.tsx | 144 | `p` | **`product`** | `setSelectedProducts(productDetails.filter((p): p i...` |
| BlogPostForm.tsx | 166 | `e` | **`event`** | `const handleFileUpload = (e: React.ChangeEvent<HTM...` |
| BlogPostForm.tsx | 181 | `e` | **`event`** | `const handleSubmit = async (e: React.FormEvent) =>...` |
| BlogPostForm.tsx | 240 | `c` | **`category`** | `(c) => c.name.toLowerCase() === newCategoryName.to...` |
| BlogPostForm.tsx | 254 | `p` | **`product`** | `const uniqueProducts = Array.from(new Set(selected...` |
| BlogPostForm.tsx | 255 | `p` | **`product`** | `.map(id => selectedProducts.find(p => p.id === id)...` |
| BlogPostForm.tsx | 266 | `p` | **`product`** | `products: uniqueProducts.map((p, index) => ({...` |
| BlogPostForm.tsx | 275 | `p` | **`product`** | `productIds: postPayload.products?.map(p => p.produ...` |
| BlogPostForm.tsx | 288 | `err` | **`exception`** | `} catch (err: unknown) {...` |
| BlogPostForm.tsx | 352 | `e` | **`event`** | `onError={(e) => { (e.target as HTMLImageElement).s...` |
| BlogPostForm.tsx | 400 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, title: e...` |
| BlogPostForm.tsx | 423 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, active: ...` |
| BlogPostForm.tsx | 450 | `e` | **`event`** | `onChange={(e) => setProductSearchTerm(e.target.val...` |
| BlogPostForm.tsx | 461 | `p` | **`product`** | `) : allProducts.filter((p) => !productSearchTerm \|...` |
| BlogPostForm.tsx | 465 | `p` | **`product`** | `.filter((p) => !productSearchTerm \|\| p.title?.toLo...` |
| BlogPostForm.tsx | 467 | `p` | **`product`** | `const isSelected = selectedProducts.some(p => p.id...` |
| BlogPostForm.tsx | 475 | `p` | **`product`** | `setSelectedProducts(selectedProducts.filter(p => p...` |
| BlogPostForm.tsx | 506 | `e` | **`event`** | `onDragOver={(e) => e.preventDefault()}...` |
| BlogPostForm.tsx | 513 | `e` | **`event`** | `onDragOver={(e) => {...` |
| BlogPostForm.tsx | 577 | `p` | **`product`** | `onClick={() => setSelectedProducts(selectedProduct...` |
| BlogPostFlow.test.tsx | 43 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value)}...` |
| CategoriesPage.tsx | 49 | `c` | **`category`** | `setCategories(prev => prev.filter(c => c.id !== id...` |
| CategoriesPage.tsx | 66 | `e` | **`event`** | `const handleSave = async (e: React.FormEvent) => {...` |
| CategoriesPage.tsx | 122 | `_` | **`unused`** | `[...Array(3)].map((_, i) => (...` |
| CategoriesPage.tsx | 122 | `i` | **`index`** | `[...Array(3)].map((_, i) => (...` |
| CategoriesPage.tsx | 139 | `cat` | **`category`** | `categories.map((cat) => (...` |
| CategoriesPage.tsx | 203 | `e` | **`event`** | `<input autoFocus required className="w-full border...` |
| CategoriesPage.tsx | 206 | `e` | **`event`** | `<input type="checkbox" id="active" checked={active...` |
| ConfigPage.tsx | 41 | `c` | **`category`** | `setConfigs((prev: SystemConfig[]) => prev.filter(c...` |
| ConfigPage.tsx | 49 | `e` | **`event`** | `const handleSave = async (e: React.FormEvent) => {...` |
| ConfigPage.tsx | 156 | `e` | **`event`** | `onChange={e => setConfigKey(e.target.value.toUpper...` |
| ConfigPage.tsx | 166 | `e` | **`event`** | `onChange={e => setConfigValue(e.target.value)}...` |
| MessagesPage.tsx | 67 | `m` | **`message`** | `setMessages(prev => prev.map(m => m.id === updated...` |
| MessagesPage.tsx | 69 | `m` | **`message`** | `setMessages(prev => prev.filter(m => m.id !== upda...` |
| MessagesPage.tsx | 85 | `r` | **`rParam`** | `setReviews(prev => prev.filter(r => r.id !== revie...` |
| MessagesPage.tsx | 101 | `r` | **`rParam`** | `setReviews(prev => prev.filter(r => r.id !== selec...` |
| MessagesPage.tsx | 119 | `r` | **`rParam`** | `setReviews(prev => prev.filter(r => r.id !== revie...` |
| MessagesPage.tsx | 164 | `t` | **`tenant`** | `{(['pending', 'replied' , 'all'] as const).map((t)...` |
| MessagesPage.tsx | 193 | `msg` | **`message`** | `messages.map((msg) => (...` |
| MessagesPage.tsx | 217 | `rev` | **`revParam`** | `reviews.map((rev) => (...` |
| MessagesPage.tsx | 232 | `_` | **`unused`** | `{[...Array(5)].map((_, i) => (...` |
| MessagesPage.tsx | 232 | `i` | **`index`** | `{[...Array(5)].map((_, i) => (...` |
| MessagesPage.tsx | 307 | `e` | **`event`** | `onChange={(e) => setReply(e.target.value)}...` |
| MessagesPage.tsx | 356 | `_` | **`unused`** | `{[...Array(5)].map((_, i) => (...` |
| MessagesPage.tsx | 356 | `i` | **`index`** | `{[...Array(5)].map((_, i) => (...` |
| MessagesPage.tsx | 416 | `idx` | **`index`** | `{selectedReview.mediaUrls.map((url, idx) => (...` |
| MessagesPage.tsx | 447 | `e` | **`event`** | `onChange={(e) => setReply(e.target.value)}...` |
| MessagesPage.tsx | 490 | `e` | **`event`** | `onClick={(e) => e.stopPropagation()}...` |
| DashboardHome.test.tsx | 1 | `fmt` | **`fmtParam`** | `const fmt = (value: number) =>...` |
| DashboardHome.tsx | 138 | `fmt` | **`fmtParam`** | `const fmt = (value: number \| undefined \| null) =>...` |
| DashboardHome.tsx | 170 | `_` | **`unused`** | `{[...Array(4)].map((_, i) => (...` |
| DashboardHome.tsx | 170 | `i` | **`index`** | `{[...Array(4)].map((_, i) => (...` |
| DashboardHome.tsx | 181 | `_` | **`unused`** | `{[...Array(2)].map((_, i) => (...` |
| DashboardHome.tsx | 181 | `i` | **`index`** | `{[...Array(2)].map((_, i) => (...` |
| DashboardHome.tsx | 204 | `e` | **`event`** | `onChange={(e) => setPeriod(e.target.value as '7d' ...` |
| DashboardHome.tsx | 216 | `tab` | **`tabParam`** | `{TABS.map((tab) => (...` |
| DashboardHome.tsx | 300 | `val` | **`value`** | `tickFormatter={(val) => `R$ ${val}`}...` |
| DashboardHome.tsx | 304 | `val` | **`value`** | `formatter={(val: number \| string \| undefined) => [...` |
| DashboardHome.tsx | 356 | `p` | **`product`** | `{productPerformance.map((p, idx) => (...` |
| DashboardHome.tsx | 356 | `idx` | **`index`** | `{productPerformance.map((p, idx) => (...` |
| DashboardHome.tsx | 364 | `e` | **`event`** | `onError={(e) => { (e.target as HTMLImageElement).s...` |
| DashboardHome.tsx | 448 | `a` | **`aParam`** | `width: `${(count / Object.values(demographics.gend...` |
| DashboardHome.tsx | 448 | `b` | **`bParam`** | `width: `${(count / Object.values(demographics.gend...` |
| DashboardHome.tsx | 464 | `age` | **`ageParam`** | `{demographics.ageGroups && Object.entries(demograp...` |
| DashboardHome.tsx | 491 | `loc` | **`locParam`** | `{demographics.locations && Object.entries(demograp...` |
| DashboardHome.tsx | 653 | `e` | **`event`** | `onChange={(e) => setSearchQuery(e.target.value)}...` |
| DashboardHome.tsx | 654 | `e` | **`event`** | `onKeyDown={(e) => e.key === 'Enter' && handleSearc...` |
| DashboardHome.tsx | 696 | `kpi` | **`kpiParam`** | `].map((kpi, index) => (...` |
| DashboardHome.tsx | 724 | `idx` | **`index`** | `{customer.currentCart.map((item, idx) => (...` |
| DashboardHome.tsx | 728 | `e` | **`event`** | `<img src={item.imageUrl} alt={item.name} className...` |
| DashboardHome.tsx | 775 | `e` | **`event`** | `<img src={item.imageUrl} alt={item.name} className...` |
| DashboardHome.tsx | 897 | `kpi` | **`kpiParam`** | `].map((kpi) => (...` |
| FavoriteIntegrationDDT.test.tsx | 114 | `s` | **`service`** | `const scenario = integrationTestMatrix.find(s => s...` |
| FavoriteIntegrationDDT.test.tsx | 129 | `s` | **`service`** | `const errorScenarios = integrationTestMatrix.filte...` |
| FavoriteIntegrationDDT.test.tsx | 148 | `s` | **`service`** | `const scenario = integrationTestMatrix.find(s => s...` |
| FavoriteIntegrationDDT.test.tsx | 153 | `s` | **`service`** | `const scenario = integrationTestMatrix.find(s => s...` |
| FavoriteSecurityDDT.test.tsx | 84 | `s` | **`service`** | `const scenario = securityTestMatrix.find(s => s.id...` |
| FavoriteSecurityDDT.test.tsx | 90 | `s` | **`service`** | `const scenario = securityTestMatrix.find(s => s.id...` |
| FavoriteSecurityDDT.test.tsx | 96 | `s` | **`service`** | `const scenario = securityTestMatrix.find(s => s.id...` |
| FavoriteSecurityDDT.test.tsx | 128 | `f` | **`fParam`** | `const hasAccess = userFavorites.some(f => f.includ...` |
| FavoriteVariantDDT.test.tsx | 77 | `s` | **`service`** | `const scenario = favoriteVariantsTestMatrix.find(s...` |
| FavoriteVariantDDT.test.tsx | 83 | `s` | **`service`** | `const scenario = favoriteVariantsTestMatrix.find(s...` |
| AbandonedCartPage.tsx | 36 | `res` | **`response`** | `api.get<{ content: Signature[] }>('/marketing/sign...` |
| AbandonedCartPage.tsx | 40 | `err` | **`exception`** | `} catch (err) {...` |
| AbandonedCartPage.tsx | 74 | `_` | **`unused`** | `const newTriggers = (settings.triggers \|\| []).filt...` |
| AbandonedCartPage.tsx | 74 | `i` | **`iParam`** | `const newTriggers = (settings.triggers \|\| []).filt...` |
| AbandonedCartPage.tsx | 194 | `e` | **`event`** | `onChange={(e) => updateTrigger(index, 'delayMinute...` |
| AbandonedCartPage.tsx | 213 | `e` | **`event`** | `onChange={(e) => updateTrigger(index, 'subject', e...` |
| AbandonedCartPage.tsx | 284 | `e` | **`event`** | `onChange={(e) => updateTrigger(editingTriggerIndex...` |
| AbandonedCartPage.tsx | 293 | `e` | **`event`** | `onChange={(e) => updateTrigger(editingTriggerIndex...` |
| AbandonedCartPage.tsx | 297 | `sig` | **`sigParam`** | `{signatures.map(sig => (...` |
| CampaignsPage.tsx | 73 | `e` | **`event`** | `const handleCreateCampaign = async (e: React.FormE...` |
| CampaignsPage.tsx | 202 | `e` | **`event`** | `onChange={e => setNewCampaign({ ...newCampaign, na...` |
| CampaignsPage.tsx | 210 | `e` | **`event`** | `onChange={e => setNewCampaign({ ...newCampaign, au...` |
| CampaignsPage.tsx | 227 | `e` | **`event`** | `onChange={e => setNewCampaign({ ...newCampaign, su...` |
| CampaignsPage.tsx | 236 | `e` | **`event`** | `onChange={e => setNewCampaign({ ...newCampaign, si...` |
| CampaignsPage.tsx | 239 | `sig` | **`sigParam`** | `{signatures.map((sig) => (...` |
| CampaignsPage.tsx | 284 | `acc` | **`accParam`** | `<p className="text-2xl font-bold mt-2">{campaigns....` |
| CampaignsPage.tsx | 284 | `c` | **`category`** | `<p className="text-2xl font-bold mt-2">{campaigns....` |
| CampaignsPage.tsx | 288 | `c` | **`category`** | `<p className="text-2xl font-bold mt-2 text-blue-60...` |
| CouponList.tsx | 40 | `dto` | **`dtoParam`** | `const handleSave = async (dto: CreateCouponDTO) =>...` |
| CouponList.tsx | 65 | `c` | **`category`** | `setCoupons(prev => prev.map(c => c.id === id ? { ....` |
| CouponList.tsx | 75 | `c` | **`category`** | `setCoupons(prev => prev.filter(c => c.id !== id));...` |
| CouponModal.tsx | 35 | `res` | **`response`** | `ProductService.getAll({ size: 1000 }).then(res => ...` |
| CouponModal.tsx | 68 | `e` | **`event`** | `const handleSubmit = async (e: React.FormEvent) =>...` |
| CouponModal.tsx | 95 | `e` | **`event`** | `onChange={(e) => setFormData({ ...formData, code: ...` |
| CouponModal.tsx | 106 | `e` | **`event`** | `onChange={(e) => setFormData({ ...formData, type: ...` |
| CouponModal.tsx | 122 | `e` | **`event`** | `onChange={(e) => setFormData({ ...formData, value:...` |
| CouponModal.tsx | 136 | `e` | **`event`** | `onChange={(e) => {...` |
| CouponModal.tsx | 137 | `val` | **`value`** | `const val = e.target.value === '' ? 0 : parseInt(e...` |
| CouponModal.tsx | 150 | `e` | **`event`** | `onChange={(e) => setFormData({ ...formData, usageL...` |
| CouponModal.tsx | 163 | `e` | **`event`** | `onChange={(e) => setFormData({ ...formData, minPur...` |
| CouponModal.tsx | 177 | `e` | **`event`** | `onChange={(e) => setSearchTerm(e.target.value)}...` |
| CouponModal.tsx | 185 | `p` | **`product`** | `) : products.filter((p: Product) => !searchTerm \|\|...` |
| CouponModal.tsx | 189 | `p` | **`product`** | `.filter((p: Product) => !searchTerm \|\| p.title?.to...` |
| EmailMarketingHub.tsx | 445 | `e` | **`event`** | `failed: queueContent.filter((e: EmailQueued) => e....` |
| EmailMarketingHub.tsx | 446 | `e` | **`event`** | `pending: queueContent.filter((e: EmailQueued) => e...` |
| EmailMarketingHub.tsx | 499 | `t` | **`tenant`** | `const normalizedTemplates: EmailTemplate[] = templ...` |
| EmailMarketingHub.tsx | 511 | `s` | **`service`** | `const normalizedSignatures: Signature[] = signatur...` |
| EmailMarketingHub.tsx | 547 | `t` | **`tenant`** | `setTemplates(prev => prev.map(t => t.id === editin...` |
| EmailMarketingHub.tsx | 551 | `err` | **`error`** | `const err = error as { response?: { data?: { detai...` |
| EmailMarketingHub.tsx | 559 | `e` | **`event`** | `const handleCreateTemplate = async (e: React.FormE...` |
| EmailMarketingHub.tsx | 574 | `res` | **`response`** | `const res = await api.post('/marketing/email-templ...` |
| EmailMarketingHub.tsx | 580 | `err` | **`error`** | `const err = error as { response?: { data?: { detai...` |
| EmailMarketingHub.tsx | 592 | `t` | **`tenant`** | `setTemplates(prev => prev.filter(t => t.id !== id)...` |
| EmailMarketingHub.tsx | 602 | `res` | **`response`** | `const res = await api.get<{ content: EmailCampaign...` |
| EmailMarketingHub.tsx | 605 | `c` | **`category`** | `const normalizedCampaigns: EmailCampaign[] = campa...` |
| EmailMarketingHub.tsx | 622 | `e` | **`event`** | `const handleCreateCampaign = async (e: React.FormE...` |
| EmailMarketingHub.tsx | 636 | `err` | **`error`** | `const err = error as { response?: { data?: { detai...` |
| EmailMarketingHub.tsx | 688 | `sig` | **`sigParam`** | `const handleSelectSignature = (sig: Signature) => ...` |
| EmailMarketingHub.tsx | 708 | `e` | **`event`** | `const handleSaveSignature = async (e: React.FormEv...` |
| EmailMarketingHub.tsx | 717 | `err` | **`error`** | `const err = error as { response?: { data?: { detai...` |
| EmailMarketingHub.tsx | 736 | `e` | **`event`** | `const handleLogoUpload = async (e: React.ChangeEve...` |
| EmailMarketingHub.tsx | 741 | `p` | **`product`** | `const response = await MediaService.upload(e.targe...` |
| EmailMarketingHub.tsx | 743 | `err` | **`exception`** | `} catch (err) {...` |
| EmailMarketingHub.tsx | 754 | `sig` | **`sigParam`** | `const sig = signatures.find(s => s.id === signatur...` |
| EmailMarketingHub.tsx | 754 | `s` | **`service`** | `const sig = signatures.find(s => s.id === signatur...` |
| EmailMarketingHub.tsx | 827 | `res` | **`response`** | `const res = await api.get('/marketing/email-settin...` |
| EmailMarketingHub.tsx | 845 | `p` | **`product`** | `const handleApplyProvider = (p: typeof SMTP_PROVID...` |
| EmailMarketingHub.tsx | 853 | `e` | **`event`** | `const handleSaveSMTP = async (e: React.FormEvent) ...` |
| EmailMarketingHub.tsx | 877 | `e` | **`event`** | `const filteredQueue = queue.filter(e => queueFilte...` |
| EmailMarketingHub.tsx | 935 | `f` | **`fParam`** | `{['ALL', 'PENDING', 'SENT', 'FAILED'].map(f => (...` |
| EmailMarketingHub.tsx | 1029 | `st` | **`stParam`** | `].map(st => (...` |
| EmailMarketingHub.tsx | 1058 | `t` | **`tenant`** | `{templates.map(t => (...` |
| EmailMarketingHub.tsx | 1076 | `e` | **`event`** | `<button onClick={(e) => { e.stopPropagation(); han...` |
| EmailMarketingHub.tsx | 1103 | `e` | **`event`** | `onChange={e => {...` |
| EmailMarketingHub.tsx | 1105 | `t` | **`tenant`** | `const selected = AUTOMATION_TYPES.find(t => t.id =...` |
| EmailMarketingHub.tsx | 1138 | `e` | **`event`** | `onChange={e => setNewTemplate(prev => ({ ...prev, ...` |
| EmailMarketingHub.tsx | 1150 | `e` | **`event`** | `onChange={e => setNewTemplate(prev => ({ ...prev, ...` |
| EmailMarketingHub.tsx | 1153 | `s` | **`service`** | `{signatures.map(s => <option key={s.id} value={s.i...` |
| EmailMarketingHub.tsx | 1165 | `v` | **`variant`** | `<RichTextEditor value={newTemplate.content} onChan...` |
| EmailMarketingHub.tsx | 1209 | `e` | **`event`** | `onChange={e => setEditingTemplate(prev => prev ? (...` |
| EmailMarketingHub.tsx | 1226 | `e` | **`event`** | `onChange={e => setEditingTemplate(prev => prev ? (...` |
| EmailMarketingHub.tsx | 1235 | `e` | **`event`** | `onChange={e => setEditingTemplate(prev => prev ? (...` |
| EmailMarketingHub.tsx | 1238 | `s` | **`service`** | `{signatures.map(s => <option key={s.id} value={s.i...` |
| EmailMarketingHub.tsx | 1255 | `val` | **`value`** | `onChange={val => setEditingTemplate({ ...editingTe...` |
| EmailMarketingHub.tsx | 1292 | `c` | **`category`** | `{campaigns.map(c => (...` |
| EmailMarketingHub.tsx | 1351 | `e` | **`event`** | `<input required value={newCampaign.name} onChange=...` |
| EmailMarketingHub.tsx | 1355 | `e` | **`event`** | `<select required value={newCampaign.audience} onCh...` |
| EmailMarketingHub.tsx | 1368 | `e` | **`event`** | `onChange={(e) => {...` |
| EmailMarketingHub.tsx | 1369 | `tId` | **`tIdParam`** | `const tId = e.target.value;...` |
| EmailMarketingHub.tsx | 1370 | `t` | **`tenant`** | `const selectedTemplate = templates.find(t => t.id ...` |
| EmailMarketingHub.tsx | 1382 | `t` | **`tenant`** | `{templates.map(t => <option key={t.id} value={t.id...` |
| EmailMarketingHub.tsx | 1389 | `e` | **`event`** | `<input required value={newCampaign.subject} onChan...` |
| EmailMarketingHub.tsx | 1393 | `e` | **`event`** | `<select value={newCampaign.signatureId \|\| ''} onCh...` |
| EmailMarketingHub.tsx | 1395 | `s` | **`service`** | `{signatures.map(s => <option key={s.id} value={s.i...` |
| EmailMarketingHub.tsx | 1403 | `val` | **`value`** | `<RichTextEditor value={newCampaign.content} onChan...` |
| EmailMarketingHub.tsx | 1464 | `t` | **`tenant`** | `const currentTpl = templates.find(t => t.slug === ...` |
| EmailMarketingHub.tsx | 1499 | `s` | **`service`** | `{signatures.find(s => s.id === currentTpl.signatur...` |
| EmailMarketingHub.tsx | 1569 | `sig` | **`sigParam`** | `{signatures.map(sig => (...` |
| EmailMarketingHub.tsx | 1583 | `e` | **`event`** | `{selectedSignatureId === sig.id ? <CheckCircle siz...` |
| EmailMarketingHub.tsx | 1608 | `e` | **`event`** | `<input type="text" required value={signatureForm.n...` |
| EmailMarketingHub.tsx | 1612 | `e` | **`event`** | `<input type="text" required value={signatureForm.o...` |
| EmailMarketingHub.tsx | 1616 | `e` | **`event`** | `<input type="text" required value={signatureForm.r...` |
| EmailMarketingHub.tsx | 1641 | `e` | **`event`** | `onChange={e => setSignatureForm({ ...signatureForm...` |
| EmailMarketingHub.tsx | 1648 | `e` | **`event`** | `<input type="email" required value={signatureForm....` |
| EmailMarketingHub.tsx | 1658 | `e` | **`event`** | `<input type="text" required value={signatureForm.s...` |
| EmailMarketingHub.tsx | 1662 | `e` | **`event`** | `<input type="url" required value={signatureForm.st...` |
| EmailMarketingHub.tsx | 1665 | `e` | **`event`** | `<input type="text" required placeholder="Lema / Fr...` |
| EmailMarketingHub.tsx | 1692 | `p` | **`product`** | `{SMTP_PROVIDERS.map(p => (...` |
| EmailMarketingHub.tsx | 1717 | `e` | **`event`** | `<input className="w-full pl-10 pr-4 py-2 border ro...` |
| EmailMarketingHub.tsx | 1724 | `e` | **`event`** | `<input type="email" className="w-full pl-10 pr-4 p...` |
| EmailMarketingHub.tsx | 1735 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| EmailMarketingHub.tsx | 1739 | `e` | **`event`** | `<input type="number" className="w-full px-3 py-2 b...` |
| EmailMarketingHub.tsx | 1744 | `e` | **`event`** | `<input className="w-full px-3 py-2 border rounded-...` |
| EmailMarketingHub.tsx | 1781 | `tab` | **`tabParam`** | `].map(tab => (...` |
| EmailQueuePage.tsx | 63 | `e` | **`event`** | `setEmails(prev => prev.filter(e => e.id !== id));...` |
| EmailQueuePage.tsx | 69 | `e` | **`event`** | `const filteredEmails = emails.filter(e => filter =...` |
| EmailQueuePage.tsx | 107 | `s` | **`service`** | `{['ALL', 'PENDING', 'SENT', 'FAILED'].map(s => (...` |
| EmailQueuePage.tsx | 192 | `e` | **`event`** | `{emails.some(e => e.lastError) && (...` |
| EmailTemplatesPage.tsx | 71 | `t` | **`tenant`** | `setTemplates(prev => prev.map(t => t.id === editin...` |
| EmailTemplatesPage.tsx | 82 | `e` | **`event`** | `const handleCreate = async (e: React.FormEvent) =>...` |
| EmailTemplatesPage.tsx | 86 | `res` | **`response`** | `const res = await api.post('/marketing/email-templ...` |
| EmailTemplatesPage.tsx | 109 | `e` | **`event`** | `const handleDelete = async (id: string, e: React.M...` |
| EmailTemplatesPage.tsx | 114 | `t` | **`tenant`** | `setTemplates(prev => prev.filter(t => t.id !== id)...` |
| EmailTemplatesPage.tsx | 157 | `e` | **`event`** | `onChange={e => setNewTemplate({ ...newTemplate, na...` |
| EmailTemplatesPage.tsx | 168 | `e` | **`event`** | `onChange={e => setNewTemplate({ ...newTemplate, sl...` |
| EmailTemplatesPage.tsx | 181 | `e` | **`event`** | `onChange={e => setNewTemplate({ ...newTemplate, su...` |
| EmailTemplatesPage.tsx | 190 | `e` | **`event`** | `onChange={e => setNewTemplate({ ...newTemplate, si...` |
| EmailTemplatesPage.tsx | 193 | `sig` | **`sigParam`** | `{signatures.map(sig => (...` |
| EmailTemplatesPage.tsx | 232 | `t` | **`tenant`** | `) : templates.map(t => (...` |
| EmailTemplatesPage.tsx | 255 | `e` | **`event`** | `onClick={(e) => handleDelete(t.id, e)}...` |
| EmailTemplatesPage.tsx | 279 | `e` | **`event`** | `onChange={(e) => setEditingTemplate({ ...editingTe...` |
| EmailTemplatesPage.tsx | 302 | `e` | **`event`** | `onChange={(e) => setEditingTemplate({ ...editingTe...` |
| EmailTemplatesPage.tsx | 313 | `e` | **`event`** | `onChange={(e) => setEditingTemplate({ ...editingTe...` |
| EmailTemplatesPage.tsx | 317 | `sig` | **`sigParam`** | `{signatures.map(sig => (...` |
| EmailTemplatesPage.tsx | 331 | `val` | **`value`** | `onChange={(val) => setEditingTemplate({ ...editing...` |
| ProductFavoritesRanking.tsx | 31 | `res` | **`response`** | `const res = await api.get('/favorites/ranking');...` |
| ProductFavoritesRanking.tsx | 65 | `p` | **`product`** | `.filter(p => p.productName.toLowerCase().includes(...` |
| ProductFavoritesRanking.tsx | 66 | `a` | **`aParam`** | `.sort((a, b) => {...` |
| ProductFavoritesRanking.tsx | 66 | `b` | **`bParam`** | `.sort((a, b) => {...` |
| ProductFavoritesRanking.tsx | 105 | `e` | **`event`** | `onChange={e => setSearchTerm(e.target.value)}...` |
| ProductFavoritesRanking.tsx | 135 | `idx` | **`index`** | `{filteredRanking.map((item, idx) => (...` |
| SignaturesPage.tsx | 62 | `sig` | **`sigParam`** | `const handleSelect = (sig: Signature) => {...` |
| SignaturesPage.tsx | 82 | `e` | **`event`** | `const handleSave = async (e: React.FormEvent) => {...` |
| SignaturesPage.tsx | 108 | `e` | **`event`** | `const handleLogoUpload = async (e: React.ChangeEve...` |
| SignaturesPage.tsx | 118 | `err` | **`exception`** | `} catch (err) {...` |
| SignaturesPage.tsx | 194 | `sig` | **`sigParam`** | `{signatures.map(sig => (...` |
| SignaturesPage.tsx | 235 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, name: e....` |
| SignaturesPage.tsx | 243 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, ownerNam...` |
| SignaturesPage.tsx | 251 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, role: e....` |
| SignaturesPage.tsx | 298 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, whatsapp...` |
| SignaturesPage.tsx | 306 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, email: e...` |
| SignaturesPage.tsx | 321 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, storeNam...` |
| SignaturesPage.tsx | 329 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, storeUrl...` |
| SignaturesPage.tsx | 338 | `e` | **`event`** | `onChange={e => setFormData({ ...formData, motto: e...` |
| SubscribersPage.tsx | 38 | `s` | **`service`** | `setSubscribers(subscribers.filter(s => s.id !== id...` |
| SubscribersPage.tsx | 45 | `sub` | **`subParam`** | `const filteredSubscribers = subscribers.filter(sub...` |
| SubscribersPage.tsx | 60 | `e` | **`event`** | `onChange={(e) => setSearchTerm(e.target.value)}...` |
| SubscribersPage.tsx | 86 | `sub` | **`subParam`** | `filteredSubscribers.map(sub => (...` |
| OrderDetailModal.tsx | 73 | `msg` | **`message`** | `const msg = axiosErr?.response?.data?.message \|\| '...` |
| OrderDetailModal.tsx | 207 | `e` | **`event`** | `onChange={(e) => setCancelReason(e.target.value)}...` |
| OrderDetailModal.tsx | 496 | `idx` | **`index`** | `{order.items?.map((item, idx) => (...` |
| OrderDetailModal.tsx | 507 | `e` | **`event`** | `onError={(e) => {...` |
| OrdersList.tsx | 92 | `e` | **`event`** | `const handleCancelClick = (e: React.MouseEvent, id...` |
| OrdersList.tsx | 109 | `o` | **`order`** | `setOrders(orders.map(o => o.id === selectedOrderId...` |
| OrdersList.tsx | 120 | `e` | **`event`** | `const handleApproveClick = async (e: React.MouseEv...` |
| OrdersList.tsx | 124 | `o` | **`order`** | `setOrders(orders.map(o => o.id === id ? { ...o, st...` |
| OrdersList.tsx | 132 | `e` | **`event`** | `const handleShipClick = async (e: React.MouseEvent...` |
| OrdersList.tsx | 137 | `o` | **`order`** | `setOrders(orders.map(o => o.id === id ? { ...o, st...` |
| OrdersList.tsx | 145 | `e` | **`event`** | `const handleDeliveredClick = async (e: React.Mouse...` |
| OrdersList.tsx | 150 | `o` | **`order`** | `setOrders(orders.map(o => o.id === id ? { ...o, st...` |
| OrdersList.tsx | 180 | `e` | **`event`** | `onChange={(e) => setSearchTerm(e.target.value)}...` |
| OrdersList.tsx | 202 | `_` | **`unused`** | `[...Array(5)].map((_, i) => (...` |
| OrdersList.tsx | 202 | `i` | **`index`** | `[...Array(5)].map((_, i) => (...` |
| OrdersList.tsx | 253 | `e` | **`event`** | `onClick={(e) => e.stopPropagation()}...` |
| OrdersList.tsx | 265 | `e` | **`event`** | `onClick={(e) => e.stopPropagation()}...` |
| OrdersList.tsx | 280 | `e` | **`event`** | `onClick={(e) => handleApproveClick(e, order.id)}...` |
| OrdersList.tsx | 289 | `e` | **`event`** | `onClick={(e) => handleShipClick(e, order.id)}...` |
| OrdersList.tsx | 298 | `e` | **`event`** | `onClick={(e) => handleDeliveredClick(e, order.id)}...` |
| OrdersList.tsx | 307 | `e` | **`event`** | `onClick={(e) => handleCancelClick(e, order.id)}...` |
| OrdersList.tsx | 327 | `_` | **`unused`** | `[...Array(3)].map((_, i) => (...` |
| OrdersList.tsx | 327 | `i` | **`index`** | `[...Array(3)].map((_, i) => (...` |
| OrdersList.tsx | 350 | `e` | **`event`** | `onClick={(e) => { e.stopPropagation(); handleOrder...` |
| OrdersList.tsx | 357 | `e` | **`event`** | `onClick={(e) => handleApproveClick(e, order.id)}...` |
| OrdersList.tsx | 389 | `e` | **`event`** | `onChange={(e) => setCancelReason(e.target.value)}...` |
| ProductFlowSimulation.test.tsx | 61 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value)}...` |
| ProductFlowSimulation.test.tsx | 88 | `p` | **`product`** | `const found = productStore.find(p => p.id === id);...` |
| ProductFlowSimulation.test.tsx | 93 | `v` | **`variant`** | `const processedVariants = (payload.variants \|\| [])...` |
| ProductFlowSimulation.test.tsx | 99 | `v` | **`variant`** | `const mainV = processedVariants.find((v: TestVaria...` |
| ProductFlowSimulation.test.tsx | 122 | `idx` | **`index`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductFlowSimulation.test.tsx | 122 | `p` | **`product`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductFlowSimulation.test.tsx | 125 | `v` | **`variant`** | `const processedVariants = (payload.variants \|\| [])...` |
| ProductFlowSimulation.test.tsx | 125 | `i` | **`index`** | `const processedVariants = (payload.variants \|\| [])...` |
| ProductFlowSimulation.test.tsx | 131 | `v` | **`variant`** | `const mainV = processedVariants.find((v: TestVaria...` |
| ProductFlowSimulation.test.tsx | 132 | `v` | **`variant`** | `processedVariants.find((v: TestVariant) => v.id ==...` |
| ProductForm.test.tsx | 27 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value, e.target...` |
| ProductForm.test.tsx | 43 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value)}...` |
| ProductForm.test.tsx | 71 | `m` | **`message`** | `{media.map((m, i: number) => (...` |
| ProductForm.test.tsx | 71 | `i` | **`index`** | `{media.map((m, i: number) => (...` |
| ProductForm.test.tsx | 75 | `idx` | **`index`** | `<button type="button" onClick={() => onChange(medi...` |
| ProductForm.test.tsx | 79 | `_` | **`unused`** | `<button type="button" title="Remover" onClick={() ...` |
| ProductForm.test.tsx | 79 | `idx` | **`index`** | `<button type="button" title="Remover" onClick={() ...` |
| ProductForm.test.tsx | 91 | `m` | **`message`** | `<button type="button" onClick={() => onChange(medi...` |
| ProductForm.test.tsx | 179 | `m` | **`message`** | `jest.spyOn(AdminProviderService, 'listProviders')....` |
| ProductForm.test.tsx | 234 | `b` | **`bParam`** | `console.log("All buttons:", allButtons.map(b => b....` |
| ProductForm.test.tsx | 751 | `m` | **`message`** | `const hasMain = firstVariant.media && firstVariant...` |
| ProductForm.tsx | 120 | `v` | **`variant`** | `product.variants.forEach(v => {...` |
| ProductForm.tsx | 122 | `m` | **`message`** | `v.media.forEach(m => {...` |
| ProductForm.tsx | 153 | `m` | **`message`** | `const mainImage = currentMedia.find(m => m.isMain)...` |
| ProductForm.tsx | 172 | `err` | **`error`** | `const err = error as { response?: { data?: { error...` |
| ProductForm.tsx | 173 | `msg` | **`message`** | `const msg = err.response?.data?.error ?? err.respo...` |
| ProductForm.tsx | 201 | `m` | **`message`** | `const mediaWithMain = variant.media.map(m => ({...` |
| ProductForm.tsx | 207 | `m` | **`message`** | `const hasMain = mediaWithMain.some(m => m.isMain);...` |
| ProductForm.tsx | 209 | `m` | **`message`** | `const firstImageIndex = mediaWithMain.findIndex(m ...` |
| ProductForm.tsx | 217 | `m` | **`message`** | `const existingMedia = allMedia.find(m => m.url ===...` |
| ProductForm.tsx | 243 | `vW` | **`vWParam`** | `const vW = variantInput.weight;...` |
| ProductForm.tsx | 244 | `vH` | **`vHParam`** | `const vH = variantInput.height;...` |
| ProductForm.tsx | 245 | `vWi` | **`vWiParam`** | `const vWi = variantInput.width;...` |
| ProductForm.tsx | 246 | `vL` | **`vLParam`** | `const vL = variantInput.length;...` |
| ProductForm.tsx | 262 | `v` | **`variant`** | `if (skuTrimmed !== '' && variants.some(v => v.sku ...` |
| ProductForm.tsx | 284 | `m` | **`message`** | `let mainImage = currentMedia.find(m => m.isMain);...` |
| ProductForm.tsx | 287 | `m` | **`message`** | `mainImage = currentMedia.find(m => m.type === 'IMA...` |
| ProductForm.tsx | 318 | `m` | **`message`** | `media: currentMedia.map(m => ({...` |
| ProductForm.tsx | 327 | `m` | **`message`** | `for (const m of currentMedia) {...` |
| ProductForm.tsx | 328 | `ext` | **`extParam`** | `if (!newArr.some(ext => ext.url === m.url)) newArr...` |
| ProductForm.tsx | 334 | `v` | **`variant`** | `setVariants(prev => prev.map(v => v.id === editing...` |
| ProductForm.tsx | 382 | `v` | **`variant`** | `if (parentVariantId && !newVariants.some(v => v.id...` |
| ProductForm.tsx | 391 | `val` | **`value`** | `const onCategoryChange = (val: string, newName?: s...` |
| ProductForm.tsx | 416 | `e` | **`exception`** | `} catch (e: unknown) {...` |
| ProductForm.tsx | 423 | `c` | **`category`** | `(c) => c.name.toLowerCase() === newCategoryName.to...` |
| ProductForm.tsx | 454 | `v` | **`variant`** | `for (const v of finalVariants) {...` |
| ProductForm.tsx | 477 | `v` | **`variant`** | `const allVariantMedia = finalVariants.flatMap(v =>...` |
| ProductForm.tsx | 478 | `m` | **`message`** | `const mediaWithFiles = allVariantMedia.filter(m =>...` |
| ProductForm.tsx | 508 | `m` | **`message`** | `let sortedMedia = [...allMedia].map(m => ({ ...m, ...` |
| ProductForm.tsx | 512 | `m` | **`message`** | `const hasExplicitMain = sortedMedia.some(m => m.is...` |
| ProductForm.tsx | 514 | `v` | **`variant`** | `const firstVariantWithMedia = finalVariants.find(v...` |
| ProductForm.tsx | 517 | `m` | **`message`** | `const mediaIndex = sortedMedia.findIndex(m => m.ur...` |
| ProductForm.tsx | 520 | `m` | **`message`** | `sortedMedia = sortedMedia.map((m, i) => ({ ...m, i...` |
| ProductForm.tsx | 520 | `i` | **`index`** | `sortedMedia = sortedMedia.map((m, i) => ({ ...m, i...` |
| ProductForm.tsx | 528 | `v` | **`variant`** | `const parentVariant = finalVariants.find(v => v.id...` |
| ProductForm.tsx | 542 | `v` | **`variant`** | `variants: finalVariants.map(v => {...` |
| ProductForm.tsx | 546 | `m` | **`message`** | `const variantMedia = (v.media \|\| []).map(m => ({...` |
| ProductForm.tsx | 578 | `v` | **`variant`** | `parentVariantId: (id && rawParentId && !rawParentI...` |
| ProductForm.tsx | 634 | `err` | **`error`** | `const err = error as Error;...` |
| ProductForm.tsx | 658 | `err` | **`event`** | `<form onSubmit={handleSubmit(onSubmit, (err) => co...` |
| ProductForm.tsx | 709 | `e` | **`event`** | `onChange={e => {...` |
| ProductForm.tsx | 710 | `val` | **`value`** | `const val = e.target.value;...` |
| ProductForm.tsx | 744 | `val` | **`value`** | `onChange={(val) => setVariantInput(prev => ({ ...p...` |
| ProductForm.tsx | 761 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 773 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 784 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 794 | `e` | **`event`** | `onChange={e => {...` |
| ProductForm.tsx | 795 | `val` | **`value`** | `const val = e.target.value;...` |
| ProductForm.tsx | 812 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 822 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 833 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 843 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 853 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductForm.tsx | 863 | `e` | **`event`** | `onChange={e => setVariantInput(prev => ({ ...prev,...` |
| ProductFormGaps.test.tsx | 40 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value, e.target...` |
| ProductFormGaps.test.tsx | 56 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value)}...` |
| ProductIntegrationDDT.test.tsx | 40 | `e` | **`event`** | `onChange={(e) => {...` |
| ProductIntegrationDDT.test.tsx | 41 | `val` | **`value`** | `const val = e.target.value;...` |
| ProductIntegrationDDT.test.tsx | 60 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value)}...` |
| ProductIntegrationDDT.test.tsx | 258 | `cat` | **`category`** | `(CategoryService.create as jest.Mock).mockImplemen...` |
| ProductIntegrationDDT.test.tsx | 281 | `p` | **`product`** | `const found = productStore.find(p => p.id === id);...` |
| ProductIntegrationDDT.test.tsx | 304 | `v` | **`variant`** | `const processedVariants = (payload.variants \|\| [])...` |
| ProductIntegrationDDT.test.tsx | 313 | `v` | **`variant`** | `const mainV = processedVariants.find((v: TestVaria...` |
| ProductIntegrationDDT.test.tsx | 337 | `idx` | **`index`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductIntegrationDDT.test.tsx | 337 | `p` | **`product`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductIntegrationDDT.test.tsx | 344 | `v` | **`variant`** | `if (productStore[idx].variants.every(v => v.id !==...` |
| ProductIntegrationDDT.test.tsx | 355 | `v` | **`variant`** | `const mainV = variants.find(v => v.id === payload....` |
| ProductIntegrationDDT.test.tsx | 377 | `idx` | **`index`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductIntegrationDDT.test.tsx | 377 | `p` | **`product`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductIntegrationDDT.test.tsx | 449 | `e` | **`exception`** | `} catch (e) {...` |
| ProductIntegrationDDT.test.tsx | 498 | `e` | **`exception`** | `} catch (e) {...` |
| ProductIntegrationDDT.test.tsx | 536 | `btn` | **`button`** | `expandButtons.forEach(btn => fireEvent.click(btn))...` |
| ProductIntegrationDDT.test.tsx | 609 | `e` | **`exception`** | `} catch (e) {...` |
| ProductIntegrationFlow.test.tsx | 54 | `e` | **`event`** | `<select data-testid="category-select" onChange={(e...` |
| ProductIntegrationFlow.test.tsx | 69 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value)}...` |
| ProductIntegrationFlow.test.tsx | 106 | `p` | **`product`** | `return Promise.resolve({ data: productStore.find(p...` |
| ProductIntegrationFlow.test.tsx | 111 | `v` | **`variant`** | `const parent = payload.variants?.find((v: Record<s...` |
| ProductIntegrationFlow.test.tsx | 128 | `idx` | **`index`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductIntegrationFlow.test.tsx | 128 | `p` | **`product`** | `const idx = productStore.findIndex(p => p.id === i...` |
| ProductIntegrationFlow.test.tsx | 131 | `v` | **`variant`** | `const parent = updated.variants?.find((v: Record<s...` |
| ProductsPage.test.tsx | 123 | `img` | **`imgParam`** | `const variantImage = images.find(img => (img as HT...` |
| ProductsPage.test.tsx | 216 | `img` | **`imgParam`** | `const img = await screen.findByAltText('Variante Ú...` |
| ProductsPage.tsx | 85 | `e` | **`event`** | `const handleScroll = (e: React.UIEvent<HTMLDivElem...` |
| ProductsPage.tsx | 109 | `err` | **`error`** | `const err = error as { response?: { status?: numbe...` |
| ProductsPage.tsx | 195 | `e` | **`event`** | `onChange={(e) => setSearchTerm(e.target.value)}...` |
| ProductsPage.tsx | 203 | `e` | **`event`** | `onChange={(e) => setStockFilter(e.target.value as ...` |
| ProductsPage.tsx | 213 | `e` | **`event`** | `onChange={(e) => setStockSort(e.target.value as 'n...` |
| ProductsPage.tsx | 236 | `_` | **`unused`** | `[...Array(5)].map((_, index) => (...` |
| AiConfigPage.tsx | 26 | `c` | **`category`** | `const geminiConfig = Array.isArray(data) ? data.fi...` |
| AiConfigPage.tsx | 46 | `e` | **`event`** | `const handleChange = (e: React.ChangeEvent<HTMLInp...` |
| AiConfigPage.tsx | 51 | `e` | **`event`** | `const handleSubmit = async (e: React.FormEvent) =>...` |
| AiConfigPage.tsx | 61 | `err` | **`error`** | `const err = error as { response?: { data?: { detai...` |
| AnalyticsSettingsPage.tsx | 120 | `e` | **`event`** | `onChange={(e) => setSettings({ ...settings, ga4Ena...` |
| AnalyticsSettingsPage.tsx | 140 | `e` | **`event`** | `onChange={(e) => setSettings({ ...settings, ga4Mea...` |
| AnalyticsSettingsPage.tsx | 170 | `e` | **`event`** | `onChange={(e) => setSettings({ ...settings, adsEna...` |
| AnalyticsSettingsPage.tsx | 190 | `e` | **`event`** | `onChange={(e) => setSettings({ ...settings, adsCon...` |
| AuditLogPage.tsx | 38 | `e` | **`event`** | `onChange={(e) => setFilterAction(e.target.value)}...` |
| ClientsPage.tsx | 27 | `c` | **`category`** | `const filteredClients = clients.filter(c =>...` |
| ClientsPage.tsx | 49 | `e` | **`event`** | `onChange={(e) => setSearchTerm(e.target.value)}...` |
| ClientsPage.tsx | 72 | `c` | **`category`** | `{filteredClients.map(c => (...` |
| EmailSettingsPage.tsx | 37 | `res` | **`response`** | `const res = await api.get('/marketing/email-settin...` |
| EmailSettingsPage.tsx | 49 | `e` | **`event`** | `const handleSave = async (e: React.FormEvent) => {...` |
| EmailSettingsPage.tsx | 120 | `e` | **`event`** | `onChange={(e) => setConfigs({ ...configs, mailSend...` |
| EmailSettingsPage.tsx | 134 | `e` | **`event`** | `onChange={(e) => setConfigs({ ...configs, mailSend...` |
| EmailSettingsPage.tsx | 151 | `e` | **`event`** | `onChange={(e) => {...` |
| EmailSettingsPage.tsx | 152 | `p` | **`product`** | `const provider = SMTP_PROVIDERS.find(p => p.name =...` |
| EmailSettingsPage.tsx | 158 | `p` | **`product`** | `{SMTP_PROVIDERS.map(p => (...` |
| EmailSettingsPage.tsx | 178 | `e` | **`event`** | `onChange={(e) => setConfigs({ ...configs, mailHost...` |
| EmailSettingsPage.tsx | 193 | `e` | **`event`** | `onChange={(e) => setConfigs({ ...configs, mailPort...` |
| EmailSettingsPage.tsx | 206 | `e` | **`event`** | `onChange={(e) => setConfigs({ ...configs, mailUser...` |
| IntegrationsPage.tsx | 48 | `p` | **`product`** | `const marketplaceProviders = providers.filter((p: ...` |
| IntegrationsPage.tsx | 50 | `m` | **`message`** | `const results = await Promise.all(marketplaceProvi...` |
| IntegrationsPage.tsx | 57 | `p` | **`product`** | `const lojaVirtual = marketplaceProviders.find((p: ...` |
| IntegrationsPage.tsx | 100 | `p` | **`product`** | `const definedChannel = PREDEFINED_CHANNELS.find(p ...` |
| IntegrationsPage.tsx | 103 | `p` | **`product`** | `const exists = availableProviders.find(p => p.code...` |
| IntegrationsPage.tsx | 136 | `c` | **`category`** | `const channel = PREDEFINED_CHANNELS.find(c => c.co...` |
| IntegrationsPage.tsx | 142 | `p` | **`product`** | `const exists = availableProviders.find(p => p.code...` |
| IntegrationsPage.tsx | 201 | `p` | **`product`** | `const marketplaceProviders = availableProviders.fi...` |
| IntegrationsPage.tsx | 227 | `p` | **`product`** | `const preDef = PREDEFINED_CHANNELS.find(p => p.cod...` |
| IntegrationsPage.tsx | 321 | `p` | **`product`** | `const isAdded = availableProviders.some(p => p.cod...` |
| IntegrationsPage.tsx | 360 | `p` | **`product`** | `src={PREDEFINED_CHANNELS.find(p => p.code === sele...` |
| IntegrationsPage.tsx | 366 | `p` | **`product`** | `<h3 className="font-extrabold text-2xl text-gray-9...` |
| IntegrationsPage.tsx | 393 | `e` | **`event`** | `onChange={e => setAppId(e.target.value)}...` |
| IntegrationsPage.tsx | 405 | `e` | **`event`** | `onChange={e => setAppSecret(e.target.value)}...` |
| PaymentPage.tsx | 35 | `p` | **`product`** | `setProviders(data.filter(p => p.serviceType === 'P...` |
| PaymentPage.tsx | 37 | `err` | **`exception`** | `} catch (err) {...` |
| PaymentPage.tsx | 48 | `p` | **`product`** | `setProviders(prev => prev.map(p => p.id === id ? {...` |
| PaymentPage.tsx | 59 | `p` | **`product`** | `setProviders(prev => prev.filter(p => p.id !== id)...` |
| PaymentPage.tsx | 101 | `err` | **`exception`** | `} catch (err) {...` |
| PaymentPage.tsx | 254 | `p` | **`product`** | `{RECOMMENDED_PAYMENT_PROVIDERS.map(p => (...` |
| PaymentPage.tsx | 280 | `e` | **`event`** | `onChange={e => setNewProvider({ ...newProvider, na...` |
| PaymentPage.tsx | 290 | `e` | **`event`** | `onChange={e => {...` |
| PaymentPage.tsx | 304 | `e` | **`event`** | `onChange={e => setNewProvider({ ...newProvider, dr...` |
| ShippingPage.tsx | 37 | `p` | **`product`** | `setProviders(data.filter(p => p.serviceType === 'S...` |
| ShippingPage.tsx | 39 | `err` | **`exception`** | `} catch (err) {...` |
| ShippingPage.tsx | 50 | `p` | **`product`** | `setProviders((prev: AdminServiceProvider[]) => pre...` |
| ShippingPage.tsx | 61 | `p` | **`product`** | `setProviders((prev: AdminServiceProvider[]) => pre...` |
| ShippingPage.tsx | 98 | `err` | **`exception`** | `} catch (err) {...` |
| ShippingPage.tsx | 264 | `p` | **`product`** | `{RECOMMENDED_PROVIDERS.map(p => (...` |
| ShippingPage.tsx | 290 | `e` | **`event`** | `onChange={e => setNewProvider({ ...newProvider, na...` |
| ShippingPage.tsx | 300 | `e` | **`event`** | `onChange={e => {...` |
| ShippingPage.tsx | 314 | `e` | **`event`** | `onChange={e => setNewProvider({ ...newProvider, dr...` |
| StaffNotificationsPage.tsx | 47 | `c` | **`category`** | `const found = data.find(c => c.eventType === type....` |
| StaffNotificationsPage.tsx | 86 | `u` | **`uParam`** | `const filteredUsers = users.filter(u => {...` |
| StaffNotificationsPage.tsx | 118 | `e` | **`event`** | `onChange={e => setSearchTerm(e.target.value)}...` |
| StockAlertPage.tsx | 82 | `e` | **`event`** | `onChange={e => updateThreshold(parseInt(e.target.v...` |
| StockAlertPage.tsx | 94 | `e` | **`event`** | `onChange={e => updateTemplate(e.target.value)}...` |
| StockAlertPage.tsx | 126 | `p` | **`product`** | `{settings.priorities.map((p, idx) => (...` |
| StockAlertPage.tsx | 126 | `idx` | **`index`** | `{settings.priorities.map((p, idx) => (...` |
| StockAlertPage.tsx | 134 | `e` | **`event`** | `onChange={e => updatePriority(idx, 'label', e.targ...` |
| StockAlertPage.tsx | 143 | `e` | **`event`** | `onChange={e => updatePriority(idx, 'maxLevel', par...` |
| StockAlertPage.tsx | 194 | `p` | **`product`** | `lowStockProducts.map(p => {...` |
| TeamPage.tsx | 32 | `u` | **`uParam`** | `const teamOnly = result.content.filter(u => u.role...` |
| TeamPage.tsx | 64 | `e` | **`event`** | `const handleSubmit = async (e: React.FormEvent) =>...` |
| TeamPage.tsx | 179 | `e` | **`event`** | `onChange={e => setNewUser({ ...newUser, name: e.ta...` |
| TeamPage.tsx | 189 | `e` | **`event`** | `onChange={e => setNewUser({ ...newUser, email: e.t...` |
| TeamPage.tsx | 200 | `e` | **`event`** | `onChange={e => setNewUser({ ...newUser, password: ...` |
| TeamPage.tsx | 211 | `e` | **`event`** | `onChange={e => setNewUser({ ...newUser, cellphone:...` |
| TeamPage.tsx | 220 | `e` | **`event`** | `onChange={e => setNewUser({ ...newUser, birthDate:...` |
| TeamPage.tsx | 228 | `e` | **`event`** | `onChange={e => setNewUser({ ...newUser, gender: e....` |
| TeamPage.tsx | 245 | `e` | **`event`** | `onChange={e => setNewUser({ ...newUser, role: e.ta...` |
| MercadoPagoForm.tsx | 128 | `e` | **`event`** | `onChange={e => {...` |
| MercadoPagoForm.tsx | 129 | `val` | **`value`** | `const val = e.target.value === '' ? 0 : Number(e.t...` |
| MercadoPagoForm.tsx | 166 | `e` | **`event`** | `<input type="text" className="w-full border p-2 ro...` |
| MercadoPagoForm.tsx | 176 | `e` | **`event`** | `onChange={e => {...` |
| SetupWizard.tsx | 27 | `s` | **`service`** | `setStep(s => s + 1);...` |
| SetupWizard.tsx | 34 | `s` | **`service`** | `setStep(s => s + 1);...` |
| SetupWizard.tsx | 38 | `s` | **`service`** | `const handleBack = () => setStep(s => s - 1);...` |
| SetupWizard.tsx | 61 | `i` | **`index`** | `{[1, 2, 3].map(i => (...` |
| SetupWizard.tsx | 87 | `e` | **`event`** | `onChange={e => {...` |
| SetupWizard.tsx | 115 | `e` | **`event`** | `onChange={e => {...` |
| SetupWizard.tsx | 158 | `e` | **`event`** | `onChange={e => {...` |
| SetupWizard.tsx | 182 | `e` | **`event`** | `onChange={e => {...` |
| SetupWizard.tsx | 206 | `e` | **`event`** | `onChange={e => {...` |
| ActiveSubscriptionsPage.test.tsx | 126 | `_` | **`unused`** | `const manySubscriptions = Array.from({ length: 25 ...` |
| ActiveSubscriptionsPage.test.tsx | 126 | `i` | **`iParam`** | `const manySubscriptions = Array.from({ length: 25 ...` |
| ActiveSubscriptionsPage.tsx | 42 | `err` | **`exception`** | `} catch (err) {...` |
| ActiveSubscriptionsPage.tsx | 57 | `sub` | **`subParam`** | `const filteredSubscriptions = subscriptions.filter...` |
| ActiveSubscriptionsPage.tsx | 81 | `doc` | **`docParam`** | `const formatDocument = (doc: string \| null): strin...` |
| ActiveSubscriptionsPage.tsx | 175 | `e` | **`event`** | `onChange={(e) => setSearchTerm(e.target.value)}...` |
| ActiveSubscriptionsPage.tsx | 195 | `sub` | **`subParam`** | `{filteredSubscriptions.map((sub) => (...` |
| SubscriptionPlansPage.tsx | 104 | `e` | **`event`** | `const handleSave = async (e: React.FormEvent) => {...` |
| SubscriptionPlansPage.tsx | 131 | `err` | **`error`** | `const err = error as { response?: { data?: { detai...` |
| SubscriptionPlansPage.tsx | 142 | `p` | **`product`** | `const exists = products.find((p: SubscriptionProdu...` |
| SubscriptionPlansPage.tsx | 145 | `p` | **`product`** | `newProducts = products.filter((p: SubscriptionProd...` |
| SubscriptionPlansPage.tsx | 153 | `p` | **`product`** | `const newProducts = editingPlan.products.map((p: S...` |
| SubscriptionPlansPage.tsx | 161 | `r` | **`rParam`** | `const exists = frequencyRules.find((r: FrequencyRu...` |
| SubscriptionPlansPage.tsx | 164 | `r` | **`rule`** | `newRules = frequencyRules.filter((r: FrequencyRule...` |
| SubscriptionPlansPage.tsx | 172 | `r` | **`rule`** | `const newRules = editingPlan.frequencyRules.map((r...` |
| SubscriptionPlansPage.tsx | 178 | `ap` | **`product`** | `const filteredProducts = availableProducts.filter(...` |
| SubscriptionPlansPage.tsx | 179 | `p` | **`product`** | `const isNotSelected = !(editingPlan?.products \|\| [...` |
| SubscriptionPlansPage.tsx | 306 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 319 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 335 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 347 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 357 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 370 | `e` | **`event`** | `onChange={(e) => {...` |
| SubscriptionPlansPage.tsx | 414 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 424 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 434 | `e` | **`event`** | `onChange={(e) => setEditingPlan({ ...editingPlan, ...` |
| SubscriptionPlansPage.tsx | 450 | `p` | **`product`** | `{(editingPlan.products \|\| []).map((p: Subscription...` |
| SubscriptionPlansPage.tsx | 464 | `e` | **`event`** | `onChange={(e) => updateProductQuantity(p.product?....` |
| SubscriptionPlansPage.tsx | 489 | `e` | **`event`** | `onChange={(e) => setSearchTerm(e.target.value)}...` |
| SubscriptionPlansPage.tsx | 529 | `r` | **`rParam`** | `const rule = frequencyRules.find((r: FrequencyRule...` |
| SubscriptionPlansPage.tsx | 549 | `e` | **`event`** | `onChange={(e) => updateDiscount(freq.key, e.target...` |
| AdminProviderService.ts | 22 | `env` | **`envParam`** | `getProviderConfig: async (providerId: string, env:...` |
| ConfigService.ts | 16 | `c` | **`category`** | `return (data.content \|\| []).map((c: BackendConfig)...` |
| ConfigService.ts | 33 | `c` | **`category`** | `return configs.find(c => c.configKey === key) \|\| n...` |
| ProductService.ts | 71 | `p` | **`product`** | `const content = rawContent.map((p) => {...` |
| ProductService.ts | 73 | `v` | **`variant`** | `const variants = (p.variants \|\| []).map(v => ({...` |
| ProductService.ts | 78 | `v` | **`variant`** | `const parentVariant = variants.find(v => v.id === ...` |
| ProductService.ts | 100 | `res` | **`response`** | `const res = data;...` |
| ProductService.ts | 103 | `v` | **`variant`** | `const variants = (res.variants \|\| []).map((v) => {...` |
| ProductService.ts | 125 | `m` | **`message`** | `})).map((m) => {...` |
| ProductService.ts | 136 | `v` | **`variant`** | `const currentVariant = variants.find(v => v.id ===...` |
| ProductService.ts | 137 | `v` | **`variant`** | `variants.find(v => v.id === parentVariantId) \|\|...` |
| ProductService.ts | 170 | `m` | **`message`** | `const m = mMap as { file?: File; id: string; url: ...` |
| ProductService.ts | 184 | `v` | **`variant`** | `variants: (product.variants \|\| []).map(v => {...` |
| ProductService.ts | 191 | `m` | **`message`** | `const index = originalMedia.findIndex(m => (m as {...` |
| ProductService.ts | 198 | `m` | **`message`** | `const finalMedia = processedMedia.map(m => ({...` |
| ProductService.ts | 248 | `m` | **`message`** | `const m = mMap as { file?: File; id: string; url: ...` |
| ProductService.ts | 262 | `v` | **`variant`** | `variants: (product.variants \|\| []).map(v => {...` |
| ProductService.ts | 269 | `m` | **`message`** | `const index = originalMedia.findIndex(m => (m as {...` |
| ProductService.ts | 276 | `m` | **`message`** | `const finalMedia = processedMedia.map(m => ({...` |
| ShippingService.ts | 7 | `p` | **`product`** | `return data.content ? data.content.filter(p => p.s...` |
| StockAlertService.ts | 43 | `c` | **`category`** | `const config = configs.find((c) => c.key === CONFI...` |
| setupTests.ts | 21 | `g` | **`gParam`** | `const g = globalThis as unknown as GlobalExtension...` |
| test-utils.tsx | 16 | `g` | **`gParam`** | `const g = globalThis as unknown as MockGlobal;...` |
| test-utils.tsx | 65 | `e` | **`event`** | `onChange={(e) => onChange(e.target.value)}...` |
| test-utils.tsx | 136 | `ui` | **`uiParam`** | `ui: ReactElement,...` |