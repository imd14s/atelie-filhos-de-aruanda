import React, { useEffect, useState } from 'react';
import { CategoryService } from '../../services/CategoryService';
import type { Category } from '../../types/category';
import { Plus, Trash2, Edit2 } from 'lucide-react';
import Button from '../../components/ui/Button';
import Spinner from '../../components/ui/Spinner';
import { useToast } from '../../context/ToastContext';
import BaseModal from '../../components/ui/BaseModal';
import Skeleton from '../../components/ui/Skeleton';
import clsx from 'clsx';

export function CategoriesPage() {
    const [categories, setCategories] = useState<Category[]>([]);
    const [loading, setLoading] = useState(true);
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [editingCategory, setEditingCategory] = useState<Category | null>(null);
    const [name, setName] = useState('');
    const [active, setActive] = useState(true);
    const [isSaving, setIsSaving] = useState(false);
    const [deletingId, setDeletingId] = useState<string | null>(null);
    const { addToast } = useToast();

    useEffect(() => {
        loadCategories();
    }, []);

    const loadCategories = async () => {
        try {
            setLoading(true);
            const data = await CategoryService.getAll();
            setCategories(data);
        } catch (error) {
            console.error('Erro ao carregar categorias', error);
        } finally {
            setLoading(false);
        }
    };
    // ... deleting/saving logic
    const handleDelete = async (id: string) => {
        const confirmed = window.confirm(
            'Tem certeza que deseja excluir esta categoria? \n\n' +
            'IMPORTANTE: Todos os produtos vinculados a esta categoria serão movidos automaticamente para a categoria "Outros".'
        );
        if (!confirmed) return;

        setDeletingId(id);
        try {
            await CategoryService.delete(id);
            setCategories(prev => prev.filter(_category => _category.id !== id));
            addToast('Categoria excluída com sucesso!', 'success');
        } catch (error) {
            addToast('Erro ao excluir categoria. Verifique se não há produtos associados.', 'error');
            console.error(error);
        } finally {
            setDeletingId(null);
        }
    };

    const handleEdit = (category: Category) => {
        setEditingCategory(category);
        setName(category.name);
        setActive(category.active);
        setIsModalOpen(true);
    };

    const handleSave = async (event: React.FormEvent) => {
        event.preventDefault();
        setIsSaving(true);
        try {
            if (editingCategory) {
                await CategoryService.update(editingCategory.id, { name, active });
                addToast('Categoria atualizada com sucesso!', 'success');
            } else {
                await CategoryService.create({ name, active });
                addToast('Categoria criada com sucesso!', 'success');
            }
            await loadCategories();
            setIsModalOpen(false);
            resetForm();
        } catch (error) {
            addToast(`Erro ao ${editingCategory ? 'atualizar' : 'criar'} categoria.`, 'error');
            console.error(error);
        } finally {
            setIsSaving(false);
        }
    };

    const resetForm = () => {
        setEditingCategory(null);
        setName('');
        setActive(true);
    };

    return (
        <div className="space-y-6">
            <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
                <div>
                    <h1 className="text-2xl font-bold text-gray-800">Categorias</h1>
                    <p className="text-gray-500">Gerencie as categorias de produtos</p>
                </div>
                <Button
                    onClick={() => setIsModalOpen(true)}
                    variant="primary"
                    className="w-full sm:w-auto"
                >
                    <Plus size={20} />
                    Nova Categoria
                </Button>
            </div>

            <div className="bg-white rounded-xl shadow-sm border border-gray-100 overflow-hidden">
                <div className="overflow-x-auto">
                    <table className="w-full text-left border-collapse min-w-[600px] md:min-w-full">
                        <thead className="bg-gray-50/50 border-b border-gray-100">
                            <tr>
                                <th className="px-4 md:px-6 py-4 text-[11px] font-bold text-gray-400 uppercase tracking-wider">Nome da Categoria</th>
                                <th className="px-4 md:px-6 py-4 text-[11px] font-bold text-gray-400 uppercase tracking-wider text-center w-32">Status</th>
                                <th className="px-4 md:px-6 py-4 text-[11px] font-bold text-gray-400 uppercase tracking-wider text-right w-36">Ações</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-gray-50">
                            {loading ? (
                                [...Array(3)].map((_unused, _index) => (
                                    <tr key={_index} className="animate-pulse">
                                        <td className="px-4 md:px-6 py-5"><Skeleton className="h-4 w-40" variant="text" /></td>
                                        <td className="px-4 md:px-6 py-5 flex justify-center"><Skeleton className="h-6 w-16 rounded-full" variant="rect" /></td>
                                        <td className="px-4 md:px-6 py-5"><Skeleton className="h-8 w-8 ml-auto rounded-lg" variant="circle" /></td>
                                    </tr>
                                ))
                            ) : categories.length === 0 ? (
                                <tr>
                                    <td colSpan={3} className="px-6 py-12 text-center">
                                        <div className="flex flex-col items-center gap-2 grayscale opacity-50">
                                            <p className="text-gray-500 font-medium">Nenhuma categoria encontrada.</p>
                                            <p className="text-sm text-gray-400">Comece criando sua primeira categoria personalizada.</p>
                                        </div>
                                    </td>
                                </tr>
                            ) : (
                                categories.map((_category) => (
                                    <tr key={_category.id} className="group hover:bg-slate-50/50 transition-all duration-200">
                                        <td className="px-4 md:px-6 py-4">
                                            <div className="flex items-center gap-3">
                                                <div className="w-1.5 h-1.5 rounded-full bg-indigo-400 opacity-0 group-hover:opacity-100 transition-opacity" />
                                                <span className="font-semibold text-gray-700 group-hover:text-indigo-600 transition-colors truncate">
                                                    {_category.name}
                                                </span>
                                            </div>
                                        </td>
                                        <td className="px-4 md:px-6 py-4 text-center">
                                            <span className={clsx(
                                                "inline-flex items-center px-2.5 py-1 rounded-full text-[10px] font-bold uppercase tracking-tighter whitespace-nowrap",
                                                _category.active 
                                                    ? 'bg-emerald-50 text-emerald-600 ring-1 ring-emerald-500/20' 
                                                    : 'bg-rose-50 text-rose-600 ring-1 ring-rose-500/20'
                                            )}>
                                                {_category.active ? 'Ativo' : 'Inativo'}
                                            </span>
                                        </td>
                                        <td className="px-4 md:px-6 py-4">
                                            <div className="flex justify-end items-center gap-2">
                                                <button
                                                    onClick={() => handleEdit(_category)}
                                                    className="p-2 text-gray-400 hover:text-indigo-600 hover:bg-indigo-50 rounded-xl transition-all duration-200"
                                                    title="Editar Categoria"
                                                >
                                                    <Edit2 size={18} strokeWidth={2.5} />
                                                </button>
                                                
                                                {deletingId === _category.id ? (
                                                    <div className="p-2">
                                                        <Spinner size={18} className="text-rose-500" />
                                                    </div>
                                                ) : (
                                                    <button
                                                        onClick={() => handleDelete(_category.id)}
                                                        className="p-2 text-gray-400 hover:text-rose-600 hover:bg-rose-50 rounded-xl transition-all duration-200"
                                                        title="Excluir Categoria"
                                                    >
                                                        <Trash2 size={18} strokeWidth={2.5} />
                                                    </button>
                                                )}
                                            </div>
                                        </td>
                                    </tr>
                                ))
                            )}
                        </tbody>
                    </table>
                </div>
            </div>

            <BaseModal
                isOpen={isModalOpen}
                onClose={() => {
                    setIsModalOpen(false);
                    resetForm();
                }}
                title={editingCategory ? "Editar Categoria" : "Nova Categoria"}
            >
                <form onSubmit={handleSave} className="space-y-4">
                    <div>
                        <label className="block text-sm font-medium text-gray-700">Nome</label>
                        <input autoFocus required className="w-full border rounded p-2 focus:ring-2 focus:ring-indigo-500 outline-none" placeholder="Ex: Roupas" value={name} onChange={event => setName(event.target.value)} />
                    </div>
                    <div className="flex items-center gap-2">
                        <input type="checkbox" id="active" checked={active} onChange={event => setActive(event.target.checked)} className="rounded text-indigo-600" />
                        <label htmlFor="active" className="text-sm font-medium text-gray-700">Ativa</label>
                    </div>
                    <div className="flex justify-end gap-2 pt-2">
                        <Button type="button" onClick={() => setIsModalOpen(false)} variant="ghost">
                            Cancelar
                        </Button>
                        <Button type="submit" isLoading={isSaving} variant="primary">
                            {isSaving ? 'Salvando...' : 'Salvar'}
                        </Button>
                    </div>
                </form>
            </BaseModal>
        </div>
    );
}
