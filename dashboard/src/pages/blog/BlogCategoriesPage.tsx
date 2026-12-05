import { useState, useEffect } from 'react';
import { Plus, Edit2, Trash2 } from 'lucide-react';
import type { BlogCategory } from '../../services/api/blog.service';
import { BlogService } from '../../services/api/blog.service';
import { useToast } from '../../context/ToastContext';
import { BlogCategoryForm } from './BlogCategoryForm';
import Button from '../../components/ui/Button';

export function BlogCategoriesPage() {
  const [categories, setCategories] = useState<BlogCategory[]>([]);
  const [loading, setLoading] = useState(true);
  const [isModalOpen, setIsModalOpen] = useState(false);
  const [editingId, setEditingId] = useState<string | undefined>();
  const { addToast } = useToast();

  useEffect(() => {
    fetchCategories();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const fetchCategories = async () => {
    try {
      setLoading(true);
      const data = await BlogService.getCategories();
      setCategories(data);
    } catch {
      addToast('Erro ao carregar categorias do blog', 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleCreate = () => {
    setEditingId(undefined);
    setIsModalOpen(true);
  };

  const handleEdit = (id: string) => {
    setEditingId(id);
    setIsModalOpen(true);
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Tem certeza que deseja excluir esta categoria? Os artigos diretamente vinculados serão movidos para "Outros" e as subcategorias se tornarão categorias pai.')) return;
    try {
      await BlogService.deleteCategory(id);
      addToast('Categoria excluída com sucesso', 'success');
      fetchCategories();
    } catch {
      addToast('Erro ao excluir categoria.', 'error');
    }
  };

  if (loading) return <div className="w-8 h-8 border-4 border-indigo-600 border-t-transparent rounded-full animate-spin mx-auto mt-20"></div>;

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-gray-800">Categorias do Blog</h1>
          <p className="text-sm text-gray-500">Gerencie as categorias dos seus artigos.</p>
        </div>
        <Button onClick={handleCreate} className="w-full shadow-sm sm:w-auto">
          <Plus className="w-4 h-4 mr-2" /> Nova Categoria
        </Button>
      </div>

      <div className="border rounded-xl shadow-sm bg-white overflow-x-auto border-gray-100">
        <table className="w-full min-w-[720px] text-sm text-left">
          <thead className="text-xs text-gray-500 uppercase bg-gray-50/50 border-b border-gray-100">
            <tr>
              <th className="px-6 py-4 font-semibold">Nome</th>
              <th className="px-6 py-4 font-semibold">Status</th>
              <th className="px-6 py-4 font-semibold">Ações</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-50">
            {categories.map((_categoryItem) => (
              <tr key={_categoryItem.id} className="bg-white hover:bg-gray-50/50 transition-colors">
                <td className="px-6 py-4 font-medium text-gray-900">
                  <div className="flex items-center">
                    {_categoryItem.title}
                    {_categoryItem.parentId && (
                      <span className="ml-2 text-[10px] bg-slate-100 text-slate-600 px-1.5 py-0.5 rounded-full font-bold uppercase tracking-wider border border-slate-200">
                        Subcategoria
                      </span>
                    )}
                  </div>
                </td>
                <td className="px-6 py-4">
                  <span className={`px-2.5 py-0.5 rounded-full text-xs font-bold ${_categoryItem.active ? 'bg-green-50 text-green-700' : 'bg-red-50 text-red-700'}`}>
                    {_categoryItem.active ? 'Ativo' : 'Inativo'}
                  </span>
                </td>
                <td className="px-6 py-4 flex gap-1">
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => handleEdit(_categoryItem.id)}
                    title="Editar"
                    className="text-indigo-600 hover:text-indigo-800 hover:bg-indigo-50"
                  >
                    <Edit2 className="w-4 h-4" />
                  </Button>
                  <Button
                    variant="ghost"
                    size="sm"
                    onClick={() => handleDelete(_categoryItem.id)}
                    title="Excluir"
                    className="text-red-500 hover:text-red-700 hover:bg-red-50"
                  >
                    <Trash2 className="w-4 h-4" />
                  </Button>
                </td>
              </tr>
            ))}
            {categories.length === 0 && (
              <tr>
                <td colSpan={3} className="px-6 py-12 text-center text-gray-400 italic">
                  Nenhuma categoria cadastrada.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>

      <BlogCategoryForm 
        isOpen={isModalOpen} 
        onClose={() => setIsModalOpen(false)} 
        id={editingId} 
        onSuccess={fetchCategories} 
      />
    </div>
  );
}
