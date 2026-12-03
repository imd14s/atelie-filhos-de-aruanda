import { useMemo, useState } from 'react';
import { Edit2, Layers, Plus, Search, Trash2 } from 'lucide-react';
import type { Supply } from '../../types/finance';
import { formatCurrency } from '../../utils/currency';
import Button from '../ui/Button';
import { MobileCard, MobileCardItem } from '../ui/MobileCard';
import Skeleton from '../ui/Skeleton';
import { SupplyModal } from './SupplyModal';

interface SuppliesTabProps {
  supplies: Supply[];
  loading: boolean;
  errorMessage: string | null;
  onRetry: () => void;
  onRefresh: () => Promise<void>;
  onDelete: (supply: Supply) => Promise<void>;
}

/**
 * Aba de insumos com busca, custo unitário e ações de manutenção.
 *
 * @param props lista de insumos e callbacks de atualização
 * @returns conteúdo da aba Insumos
 */
export function SuppliesTab({
  supplies,
  loading,
  errorMessage,
  onRetry,
  onRefresh,
  onDelete
}: SuppliesTabProps) {
  const [search, setSearch] = useState('');
  const [modalOpen, setModalOpen] = useState(false);
  const [editingSupply, setEditingSupply] = useState<Supply | null>(null);

  const filteredSupplies = useMemo(() => {
    const term = search.trim().toLowerCase();
    if (!term) return supplies;
    return supplies.filter((supply) => supply.name.toLowerCase().includes(term));
  }, [supplies, search]);

  /**
   * Abre o modal para criar um novo insumo.
   */
  const handleOpenCreate = () => {
    setEditingSupply(null);
    setModalOpen(true);
  };

  /**
   * Abre o modal para editar o insumo selecionado.
   *
   * @param supply insumo selecionado
   */
  const handleOpenEdit = (supply: Supply) => {
    setEditingSupply(supply);
    setModalOpen(true);
  };

  if (loading && supplies.length === 0) {
    return (
      <div className="space-y-3">
        {[...Array(3)].map((_unused, index) => (
          <Skeleton key={index} className="h-20 w-full rounded-2xl" variant="rect" />
        ))}
      </div>
    );
  }

  if (errorMessage && supplies.length === 0) {
    return (
      <div role="alert" className="rounded-2xl border border-red-200 bg-red-50 p-6 text-center">
        <p className="text-sm font-medium text-red-800">{errorMessage}</p>
        <Button type="button" variant="secondary" className="mt-4 min-h-[44px]" onClick={onRetry}>
          Tentar novamente
        </Button>
      </div>
    );
  }

  return (
    <div className="space-y-4">
      <div className="flex flex-col gap-3 rounded-2xl border border-gray-100 bg-white p-4 shadow-sm sm:flex-row sm:items-center sm:justify-between">
        <div className="relative w-full sm:max-w-xs">
          <Search className="pointer-events-none absolute left-3 top-3.5 h-4 w-4 text-gray-400" />
          <input
            type="text"
            value={search}
            onChange={(event) => setSearch(event.target.value)}
            placeholder="Buscar insumo"
            aria-label="Buscar insumo"
            className="min-h-[44px] w-full rounded-lg border border-gray-300 pl-9 pr-3 text-base outline-none focus:ring-2 focus:ring-indigo-500"
          />
        </div>
        <Button type="button" className="min-h-[44px] w-full sm:w-auto" onClick={handleOpenCreate}>
          <Plus className="h-4 w-4" />
          Novo insumo
        </Button>
      </div>

      <section className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm">
        <div className="mb-4">
          <h3 className="text-lg font-bold text-gray-800">Insumos cadastrados</h3>
          <p className="text-xs text-gray-500">
            Total encontrado: {filteredSupplies.length} de {supplies.length} insumo(s)
          </p>
        </div>

        {filteredSupplies.length === 0 ? (
          <div className="rounded-xl border border-dashed border-gray-200 p-8 text-center">
            <p className="text-sm text-gray-500">
              {supplies.length === 0
                ? 'Nenhum insumo cadastrado ainda.'
                : 'Nenhum insumo corresponde à busca.'}
            </p>
            <Button type="button" className="mt-3 min-h-[44px]" onClick={handleOpenCreate}>
              Cadastrar primeiro insumo
            </Button>
          </div>
        ) : (
          <>
            <div className="space-y-3 md:hidden">
              {filteredSupplies.map((supply) => (
                <MobileCard
                  key={supply.id}
                  title={supply.name}
                  subtitle={`${supply.packageQuantity} ${supply.unit} por embalagem`}
                  icon={<Layers className="h-5 w-5" />}
                  status={
                    <span
                      className={`rounded-full px-2 py-0.5 text-xs font-medium ${
                        supply.active ? 'bg-emerald-50 text-emerald-700' : 'bg-gray-100 text-gray-500'
                      }`}
                    >
                      {supply.active ? 'Ativo' : 'Inativo'}
                    </span>
                  }
                  actions={
                    <>
                      <Button
                        type="button"
                        variant="secondary"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => handleOpenEdit(supply)}
                      >
                        <Edit2 className="h-4 w-4" />
                        Editar
                      </Button>
                      <Button
                        type="button"
                        variant="danger"
                        size="sm"
                        className="min-h-[44px] flex-1"
                        onClick={() => onDelete(supply)}
                      >
                        <Trash2 className="h-4 w-4" />
                        Excluir
                      </Button>
                    </>
                  }
                >
                  <MobileCardItem label="Embalagem" value={formatCurrency(supply.packagePrice)} />
                  <MobileCardItem label="Custo unitário" value={formatCurrency(supply.unitCost)} />
                </MobileCard>
              ))}
            </div>

            <div className="hidden overflow-x-auto md:block">
              <table className="w-full text-left text-sm">
                <thead className="border-b border-gray-100 bg-gray-50 text-xs uppercase text-gray-500">
                  <tr>
                    <th className="px-4 py-3">Insumo</th>
                    <th className="px-4 py-3">Embalagem</th>
                    <th className="px-4 py-3 text-right">Preço</th>
                    <th className="px-4 py-3 text-right">Custo unitário</th>
                    <th className="px-4 py-3 text-center">Situação</th>
                    <th className="px-4 py-3 text-right">Ações</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-gray-100">
                  {filteredSupplies.map((supply) => (
                    <tr key={supply.id} className="hover:bg-gray-50/70">
                      <td className="px-4 py-3 font-semibold text-gray-800">{supply.name}</td>
                      <td className="px-4 py-3 text-gray-600">
                        {supply.packageQuantity} {supply.unit}
                      </td>
                      <td className="px-4 py-3 text-right text-gray-700">{formatCurrency(supply.packagePrice)}</td>
                      <td className="px-4 py-3 text-right font-semibold text-indigo-700">
                        {formatCurrency(supply.unitCost)}
                      </td>
                      <td className="px-4 py-3 text-center">
                        <span
                          className={`rounded-full px-2 py-0.5 text-xs font-medium ${
                            supply.active ? 'bg-emerald-50 text-emerald-700' : 'bg-gray-100 text-gray-500'
                          }`}
                        >
                          {supply.active ? 'Ativo' : 'Inativo'}
                        </span>
                      </td>
                      <td className="px-4 py-3 text-right">
                        <div className="inline-flex items-center gap-1">
                          <button
                            type="button"
                            aria-label={`Editar insumo ${supply.name}`}
                            onClick={() => handleOpenEdit(supply)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-indigo-50 hover:text-indigo-600"
                          >
                            <Edit2 className="h-4 w-4" />
                          </button>
                          <button
                            type="button"
                            aria-label={`Excluir insumo ${supply.name}`}
                            onClick={() => onDelete(supply)}
                            className="flex h-10 w-10 items-center justify-center rounded-lg text-gray-500 hover:bg-red-50 hover:text-red-600"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}
      </section>

      <SupplyModal
        isOpen={modalOpen}
        onClose={() => setModalOpen(false)}
        initialSupply={editingSupply}
        onSaved={async () => {
          await onRefresh();
        }}
      />
    </div>
  );
}
