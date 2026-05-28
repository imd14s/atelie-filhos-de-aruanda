import React, { useState, useEffect } from 'react';
import { Save } from 'lucide-react';
import type { BlogCategory, BlogCategoryRequest } from '../../services/api/blog.service';
import { BlogService } from '../../services/api/blog.service';
import { useToast } from '../../context/ToastContext';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';

interface BlogCategoryFormProps {
  id?: string;
  isOpen: boolean;
  onClose: () => void;
  onSuccess: () => void;
}

export function BlogCategoryForm({ id, isOpen, onClose, onSuccess }: BlogCategoryFormProps) {
  const isEditing = !!id;
  const { addToast } = useToast();

  const [categories, setCategories] = useState<BlogCategory[]>([]);
  const [formData, setFormData] = useState<BlogCategoryRequest>({
    title: '',
    parentId: undefined,
    active: true,
  });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (isOpen) {
      fetchCategories();
      if (isEditing) {
        loadCategory();
      } else {
        setFormData({
          title: '',
          parentId: undefined,
          active: true,
        });
      }
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id, isOpen, isEditing]);

  const fetchCategories = async () => {
    try {
      const data = await BlogService.getCategories();
      // Não pode ser pai dela mesma, nem selecionar filhas
      setCategories(data.filter(category => category.id !== id && !category.parentId));
    } catch {
      console.error('Erro ao carregar categorias');
    }
  };

  const loadCategory = async () => {
    try {
      setLoading(true);
      const data = await BlogService.getCategories();
      const current = data.find(category => category.id === id);
      if (current) {
        setFormData({
          title: current.title,
          parentId: current.parentId,
          active: current.active,
        });
      }
    } catch {
      addToast('Erro ao carregar categoria', 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    try {
      setLoading(true);
      if (isEditing) {
        await BlogService.updateCategory(id!, formData);
        addToast('Categoria atualizada com sucesso', 'success');
      } else {
        await BlogService.createCategory(formData);
        addToast('Categoria criada com sucesso', 'success');
      }
      onSuccess();
      onClose();
    } catch (exception: unknown) {
      console.error('Erro ao salvar categoria:', exception);
      let errorMessage = 'Erro ao processar sua solicitação';
      
      const axiosError = exception as {
        response?: { 
          status?: number; 
          data?: { message?: string; detail?: string } 
        } 
      };
      
      if (axiosError.response) {
        const { status, data } = axiosError.response;
        if (status === 409) {
          errorMessage = data?.detail || data?.message || 'Já existe uma categoria com este nome/link.';
        } else if (data && (data.detail || data.message)) {
          errorMessage = data.detail || data.message || 'Erro no servidor';
        }
      }
      
      addToast(errorMessage, 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <BaseModal
      isOpen={isOpen}
      onClose={onClose}
      title={isEditing ? 'Editar Categoria' : 'Nova Categoria'}
      maxWidth="max-w-lg"
    >
      <form onSubmit={handleSubmit} className="space-y-6">
        <div>
          <label htmlFor="category-name" className="block text-sm font-medium text-gray-700 mb-1">
            Nome da Categoria
          </label>
          <input
            id="category-name"
            type="text"
            value={formData.title}
            onChange={event => setFormData({ ...formData, title: event.target.value })}
            required
            className="w-full rounded-md border-gray-300 shadow-sm focus:border-indigo-500 focus:ring-indigo-500 bg-white"
            placeholder="Ex: Curiosidades"
          />
        </div>

        <div>
          <label htmlFor="category-parent" className="block text-sm font-medium text-gray-700 mb-1">
            Categoria Pai (Opcional)
          </label>
          <select
            id="category-parent"
            value={formData.parentId || ''}
            onChange={event => setFormData({ ...formData, parentId: event.target.value || undefined })}
            className="w-full rounded-md border-gray-300 shadow-sm focus:border-indigo-500 focus:ring-indigo-500 bg-white"
          >
            <option value="">Nenhuma (Categoria Principal)</option>
            {categories.map(category => (
              <option key={category.id} value={category.id}>{category.title}</option>
            ))}
          </select>
          <p className="text-xs text-gray-500 mt-1">Selecione apenas se esta for uma subcategoria.</p>
        </div>

        <div className="flex items-center">
          <input
            type="checkbox"
            id="category-active"
            checked={formData.active}
            onChange={event => setFormData({ ...formData, active: event.target.checked })}
            className="h-4 w-4 text-indigo-600 focus:ring-indigo-500 border-gray-300 rounded cursor-pointer"
          />
          <label htmlFor="category-active" className="ml-2 block text-sm text-gray-900 cursor-pointer select-none">
            Categoria Ativa (Exibir no site)
          </label>
        </div>

        <div className="flex justify-end gap-3 pt-4 border-t">
          <Button
            type="button"
            variant="secondary"
            onClick={onClose}
          >
            Cancelar
          </Button>
          <Button
            type="submit"
            isLoading={loading}
          >
            <Save className="w-4 h-4" />
            Salvar Categoria
          </Button>
        </div>
      </form>
    </BaseModal>
  );
}
