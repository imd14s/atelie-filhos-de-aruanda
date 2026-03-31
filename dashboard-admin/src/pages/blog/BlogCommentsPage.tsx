import { useState, useEffect } from 'react';
import { CheckCircle, XCircle, Trash2, Clock } from 'lucide-react';
import type { BlogComment } from '../../services/api/blog.service';
import { BlogService } from '../../services/api/blog.service';
import { useToast } from '../../context/ToastContext';

export function BlogCommentsPage() {
  const [comments, setComments] = useState<BlogComment[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<'ALL' | 'PENDING' | 'APPROVED' | 'REJECTED'>('PENDING');
  const { addToast } = useToast();

  useEffect(() => {
    fetchComments();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filter]);

  const fetchComments = async () => {
    try {
      setLoading(true);
      const data = await BlogService.getComments(filter === 'ALL' ? undefined : filter);
      setComments(data);
    } catch {
      addToast('Erro ao carregar comentários', 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleUpdateStatus = async (id: string, status: 'APPROVED' | 'REJECTED') => {
    try {
      await BlogService.updateCommentStatus(id, status);
      addToast(`Comentário ${status === 'APPROVED' ? 'aprovado' : 'rejeitado'}.`, 'success');
      fetchComments();
    } catch {
      addToast('Erro ao atualizar status do comentário', 'error');
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Tem certeza que deseja excluir o comentário?')) return;
    try {
      await BlogService.deleteComment(id);
      addToast('Comentário excluído', 'success');
      fetchComments();
    } catch {
      addToast('Erro ao excluir comentário', 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex justify-between items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Moderação de Comentários</h1>
          <p className="text-muted-foreground">Aprove ou rejeite os comentários feitos nos artigos.</p>
        </div>
      </div>

      <div className="flex gap-2">
        {['PENDING', 'APPROVED', 'REJECTED', 'ALL'].map((status) => (
          <button
            key={status}
            onClick={() => setFilter(status as 'ALL' | 'PENDING' | 'APPROVED' | 'REJECTED')}
            className={`px-4 py-2 text-sm font-medium rounded-md ${
              filter === status
                ? 'bg-primary text-primary-foreground'
                : 'bg-white text-gray-700 border hover:bg-gray-50'
            }`}
          >
            {status === 'ALL' ? 'Todos' : status === 'PENDING' ? 'Pendentes' : status === 'APPROVED' ? 'Aprovados' : 'Rejeitados'}
          </button>
        ))}
      </div>

      <div className="border rounded-lg shadow-sm bg-white overflow-x-auto">
        <table className="w-full text-sm text-left">
          <thead className="text-xs text-gray-700 uppercase bg-gray-50 border-b">
            <tr>
              <th className="px-6 py-3">Data</th>
              <th className="px-6 py-3">Autor</th>
              <th className="px-6 py-3 w-1/2">Comentário</th>
              <th className="px-6 py-3 text-center">Status</th>
              <th className="px-6 py-3 text-right">Ações</th>
            </tr>
          </thead>
          <tbody>
            {loading ? (
              <tr>
                <td colSpan={5} className="px-6 py-8 text-center text-gray-500">
                  <div className="w-6 h-6 border-2 border-indigo-500 border-t-transparent rounded-full animate-spin mx-auto"></div>
                </td>
              </tr>
            ) : comments.map((comment) => (
              <tr key={comment.id} className="bg-white border-b hover:bg-gray-50">
                <td className="px-6 py-4 text-gray-500">
                  {new Date(comment.createdAt).toLocaleDateString('pt-BR')}
                </td>
                <td className="px-6 py-4 font-medium text-gray-900">
                  {comment.userName}
                </td>
                <td className="px-6 py-4 text-gray-700 italic">
                  "{comment.content}"
                </td>
                <td className="px-6 py-4 text-center">
                  {comment.status === 'PENDING' ? (
                    <span className="inline-flex items-center gap-1 px-2 py-1 rounded-full text-xs font-medium bg-yellow-100 text-yellow-800">
                      <Clock className="w-3 h-3" /> Pendente
                    </span>
                  ) : comment.status === 'APPROVED' ? (
                    <span className="inline-flex items-center gap-1 px-2 py-1 rounded-full text-xs font-medium bg-green-100 text-green-800">
                      <CheckCircle className="w-3 h-3" /> Aprovado
                    </span>
                  ) : (
                    <span className="inline-flex items-center gap-1 px-2 py-1 rounded-full text-xs font-medium bg-red-100 text-red-800">
                      <XCircle className="w-3 h-3" /> Rejeitado
                    </span>
                  )}
                </td>
                <td className="px-6 py-4 flex gap-2 justify-end">
                  {comment.status !== 'APPROVED' && (
                    <button onClick={() => handleUpdateStatus(comment.id, 'APPROVED')} className="text-green-600 hover:text-green-900" title="Aprovar">
                      <CheckCircle className="w-5 h-5" />
                    </button>
                  )}
                  {comment.status !== 'REJECTED' && (
                    <button onClick={() => handleUpdateStatus(comment.id, 'REJECTED')} className="text-orange-600 hover:text-orange-900" title="Rejeitar">
                      <XCircle className="w-5 h-5" />
                    </button>
                  )}
                  <button onClick={() => handleDelete(comment.id)} className="text-red-600 hover:text-red-900" title="Excluir Definitivamente">
                    <Trash2 className="w-5 h-5" />
                  </button>
                </td>
              </tr>
            ))}
            {!loading && comments.length === 0 && (
              <tr>
                <td colSpan={5} className="px-6 py-8 text-center text-gray-500">
                  Nenhum comentário encontrado.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
