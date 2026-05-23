# Plan: Add Color & Size Badges to Product Previews

## Status: READY TO IMPLEMENT

## Worktree
- Path: `../add-color-size-preview`
- Branch: `feat/add-color-size-preview` (created from `dev`)

## Changes

### 1. VariantsManager.tsx
**File:** `dashboard/src/components/products/VariantsManager.tsx`

**Location:** Lines 50-53, inside `<div className="flex gap-2 items-center">`, BEFORE the stock span.

**Current code (lines 50-53):**
```tsx
<div className="flex gap-2 items-center">
  <span className="text-gray-500 text-xs">
    {variant.stock} unidades
  </span>
```

**Replace with:**
```tsx
<div className="flex gap-2 items-center">
  {variant.color && (
    <span className="bg-purple-50 text-purple-700 px-1.5 py-0.5 rounded text-[10px] font-medium flex items-center gap-1">
      <span className="w-2 h-2 rounded-full bg-purple-400" />
      {variant.color}
    </span>
  )}
  {variant.size && (
    <span className="bg-amber-50 text-amber-700 px-1.5 py-0.5 rounded text-[10px] font-medium">
      {variant.size}
    </span>
  )}
  <span className="text-gray-500 text-xs">
    {variant.stock} unidades
  </span>
```

### 2. ProductsPage.tsx
**File:** `dashboard/src/pages/products/ProductsPage.tsx`

**Step A:** After line 358 (`const sku = variant?.sku;`), add:
```tsx
const color = variant?.color;
const size = variant?.size;
```

**Step B:** After the SKU badge (lines 399-403), before the closing `</div>` of the title row, add color and size badges.

**Current code (lines 387-407):**
```tsx
<div className="overflow-hidden">
  <div className="flex items-center gap-2">
    <p
      data-testid="product-title"
      className={clsx(
        "font-bold truncate",
        hasIntegrityError ? "text-red-600" : "text-gray-800"
      )}
      style={{ maxWidth: '250px' }}
      title={hasIntegrityError ? "Erro: Variante pai órfã" : title}
    >
      {hasIntegrityError ? `ERRO: ${title}` : title}
    </p>
    {sku && (
      <span data-testid="product-sku" className="text-[10px] bg-indigo-100 text-indigo-600 px-1.5 py-0.5 rounded font-black uppercase tracking-tighter">
        {sku}
      </span>
    )}
  </div>
  <p className="text-xs text-gray-500 truncate max-w-[250px]">
    {hasIntegrityError ? "Verifique as configurações deste produto selecionando uma nova variante pai." : description}
  </p>
</div>
```

**Replace with:**
```tsx
<div className="overflow-hidden">
  <div className="flex items-center gap-2">
    <p
      data-testid="product-title"
      className={clsx(
        "font-bold truncate",
        hasIntegrityError ? "text-red-600" : "text-gray-800"
      )}
      style={{ maxWidth: '250px' }}
      title={hasIntegrityError ? "Erro: Variante pai órfã" : title}
    >
      {hasIntegrityError ? `ERRO: ${title}` : title}
    </p>
    {sku && (
      <span data-testid="product-sku" className="text-[10px] bg-indigo-100 text-indigo-600 px-1.5 py-0.5 rounded font-black uppercase tracking-tighter">
        {sku}
      </span>
    )}
    {color && (
      <span className="text-[10px] bg-purple-100 text-purple-600 px-1.5 py-0.5 rounded font-medium flex items-center gap-1">
        <span className="w-2 h-2 rounded-full bg-purple-400" />
        {color}
      </span>
    )}
    {size && (
      <span className="text-[10px] bg-amber-100 text-amber-600 px-1.5 py-0.5 rounded font-medium">
        {size}
      </span>
    )}
  </div>
  <p className="text-xs text-gray-500 truncate max-w-[250px]">
    {hasIntegrityError ? "Verifique as configurações deste produto selecionando uma nova variante pai." : description}
  </p>
</div>
```

**Step A detail - add variable extraction:** After line 358 (`const sku = variant?.sku;`), add these two lines:
```tsx
const color = variant?.color;
const size = variant?.size;
```

## Validation
1. Run: `npx jest --testPathIgnorePatterns='/tests-e2e/'` in the dashboard project
2. Run: `./scripts/frontend-dashboard.sh` (or equivalent) for full project validation
3. Check no existing tests break (tests use `getByDisplayValue`, `getByText` for SKU — new badges are additive)

## Post-implementation
- Merge with `dev` only after user authorization
- Remove worktree: `git worktree remove ../add-color-size-preview`
- Delete branch: `git branch -d feat/add-color-size-preview`
