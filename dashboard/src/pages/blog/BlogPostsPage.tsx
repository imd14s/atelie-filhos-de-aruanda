import { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { Plus, Edit2, Trash2, ExternalLink } from 'lucide-react';
import type { BlogPost } from '../../services/api/blog.service';
import { BlogService } from '../../services/api/blog.service';
import { useToast } from '../../context/ToastContext';

export function BlogPostsPage() {
  const [posts, setPosts] = useState<BlogPost[]>([]);
  const [loading, setLoading] = useState(true);
  const { addToast } = useToast();
  const navigate = useNavigate();

  useEffect(() => {
    fetchPosts();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const fetchPosts = async () => {
    try {
      setLoading(true);
      const data = await BlogService.getPosts();
      setPosts(data);
    } catch {
      addToast('Erro ao carregar artigos do blog', 'error');
    } finally {
      setLoading(false);
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Tem certeza que deseja excluir este artigo?')) return;
    try {
      await BlogService.deletePost(id);
      addToast('Artigo excluído com sucesso', 'success');
      fetchPosts();
    } catch {
      addToast('Erro ao excluir artigo.', 'error');
    }
  };

  if (loading) return <div className="w-8 h-8 border-4 border-indigo-600 border-t-transparent rounded-full animate-spin mx-auto mt-20"></div>;

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight">Artigos do Blog</h1>
          <p className="text-muted-foreground">Gerencie as publicações do seu blog.</p>
        </div>
        <button onClick={() => navigate('/blog/posts/new')} className="inline-flex w-full items-center justify-center rounded-md text-sm font-medium bg-primary text-primary-foreground h-11 px-4 py-2 hover:bg-primary/90 sm:w-auto">
          <Plus className="mr-2 h-4 w-4" /> Novo Artigo
        </button>
      </div>

      <div className="border rounded-lg shadow-sm bg-white overflow-x-auto">
        <table className="w-full min-w-[640px] text-sm text-left">
          <thead className="text-xs text-gray-700 uppercase bg-gray-50 border-b">
            <tr>
              <th className="px-6 py-3">Título</th>
              <th className="px-6 py-3">Data</th>
              <th className="px-6 py-3">Status</th>
              <th className="px-6 py-3 text-right">Ações</th>
            </tr>
          </thead>
          <tbody>
            {posts.map((post) => (
              <tr key={post.id} className="bg-white border-b hover:bg-gray-50">
                <td className="px-6 py-4 font-medium text-gray-900">
                  <div className="flex items-center gap-2">
                    {post.title}
                    <a href={`/blog/${post.slug}`} target="_blank" rel="noreferrer" className="text-gray-400 hover:text-blue-600">
                      <ExternalLink className="w-3 h-3" />
                    </a>
                  </div>
                </td>
                <td className="px-6 py-4">
                  {new Date(post.createdAt).toLocaleDateString('pt-BR')}
                </td>
                <td className="px-6 py-4">
                  <span className={`px-2 py-1 rounded-full text-xs font-medium ${post.active ? 'bg-green-100 text-green-800' : 'bg-yellow-100 text-yellow-800'}`}>
                    {post.active ? 'Publicado' : 'Rascunho'}
                  </span>
                </td>
                <td className="px-6 py-4 flex gap-2 justify-end">
                  <button onClick={() => navigate(`/blog/posts/edit/${post.id}`)} className="text-blue-600 hover:text-blue-900" title="Editar" aria-label={`Editar artigo ${post.title}`}>
                    <Edit2 className="w-4 h-4" />
                  </button>
                  <button onClick={() => handleDelete(post.id)} className="text-red-600 hover:text-red-900" title="Excluir" aria-label={`Excluir artigo ${post.title}`}>
                    <Trash2 className="w-4 h-4" />
                  </button>
                </td>
              </tr>
            ))}
            {posts.length === 0 && (
              <tr>
                <td colSpan={4} className="px-6 py-8 text-center text-gray-500">
                  Nenhum artigo publicado.
                </td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
}
