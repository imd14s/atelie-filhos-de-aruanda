import { useState, useEffect, useCallback } from 'react';
import { 
  CheckCircle, 
  XCircle, 
  Trash2, 
  Clock, 
  MessageCircle, 
  User, 
  Send, 
  Search,
  Tag as TagIcon,
  Eye,
  X,
  ArrowLeft
} from 'lucide-react';
import type { BlogComment } from '../../services/api/blog.service';
import { BlogService } from '../../services/api/blog.service';
import { useToast } from '../../context/ToastContext';
import Button from '../../components/ui/Button';
import Spinner from '../../components/ui/Spinner';
import { getImageUrl } from '../../utils/imageUtils';
import { parseVideoContent } from '../../utils/videoUtils';
import type { BlogPost } from '../../services/api/blog.service';

export function BlogCommentsPage() {
  const [comments, setComments] = useState<BlogComment[]>([]);
  const [selectedComment, setSelectedComment] = useState<BlogComment | null>(null);
  const [loading, setLoading] = useState(true);
  const [sending, setSending] = useState(false);
  const [filter, setFilter] = useState<'PENDING' | 'APPROVED' | 'REJECTED' | 'ALL'>('PENDING');
  const [reply, setReply] = useState('');
  const [previewOpen, setPreviewOpen] = useState(false);
  const [previewPost, setPreviewPost] = useState<BlogPost | null>(null);
  const { addToast } = useToast();

  const fetchComments = useCallback(async () => {
    try {
      setLoading(true);
      const data = await BlogService.getComments(filter === 'ALL' ? undefined : filter);
      setComments(data);
      
      // Manter o comentário selecionado atualizado se ele ainda estiver na lista filtrada
      if (selectedComment) {
        const updated = data.find(_comment => _comment.id === selectedComment.id);
        if (updated) setSelectedComment(updated);
        else setSelectedComment(null);
      }
    } catch {
      addToast('Erro ao carregar comentários', 'error');
    } finally {
      setLoading(false);
    }
  }, [filter, selectedComment, addToast]);

  useEffect(() => {
    fetchComments();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filter]);

  const handleUpdateStatus = async (id: string, status: 'APPROVED' | 'REJECTED') => {
    try {
      setSending(true);
      await BlogService.updateCommentStatus(id, status);
      addToast(`Comentário ${status === 'APPROVED' ? 'aprovado' : 'rejeitado'}.`, 'success');
      
      // Se estiver visualizando o que mudou, removemos da lista se não for mais do filtro
      if (filter !== 'ALL' && filter !== status) {
        setComments(prev => prev.filter(_comment => _comment.id !== id));
        setSelectedComment(null);
      } else {
        await fetchComments();
      }
    } catch {
      addToast('Erro ao atualizar status do comentário', 'error');
    } finally {
      setSending(false);
    }
  };

  const handleDelete = async (id: string) => {
    if (!window.confirm('Tem certeza que deseja excluir permanentemente este comentário?')) return;
    try {
      setSending(true);
      await BlogService.deleteComment(id);
      addToast('Comentário excluído definitivamente', 'success');
      setComments(prev => prev.filter(_comment => _comment.id !== id));
      if (selectedComment?.id === id) setSelectedComment(null);
    } catch {
      addToast('Erro ao excluir comentário', 'error');
    } finally {
      setSending(false);
    }
  };

  const handleReply = async () => {
    if (!selectedComment || !reply.trim()) return;

    try {
      setSending(true);
      const updated = await BlogService.replyComment(selectedComment.id, reply);
      addToast('Resposta enviada e comentário aprovado!', 'success');
      setReply('');
      
      // Atualiza na lista local
      setComments(prev => prev.map(_commentItem => _commentItem.id === updated.id ? updated : _commentItem));
      setSelectedComment(updated);

      // Se o filtro for PENDING, removemos da lista pois agora é APPROVED
      if (filter === 'PENDING') {
        setComments(prev => prev.filter(_commentItem => _commentItem.id !== updated.id));
        setSelectedComment(null);
      }
    } catch {
      addToast('Erro ao enviar resposta', 'error');
    } finally {
      setSending(false);
    }
  };
  
  /**
   * Busca os detalhes do artigo e abre o modal de pré-visualização.
   * @param postId ID do artigo a ser visualizado.
   */
  const handlePreviewArticle = async (postId: string) => {
    try {
      setLoading(true);
      const posts = await BlogService.getPosts();
      const post = posts.find(_postItem => _postItem.id === postId);
      if (post) {
        setPreviewPost(post);
        setPreviewOpen(true);
      } else {
        addToast('Artigo não encontrado.', 'error');
      }
    } catch {
      addToast('Erro ao buscar detalhes do artigo.', 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-[calc(100dvh-5rem)] flex-col bg-gray-50 md:-m-6 md:h-[calc(100vh-80px)]">
      {/* Header com Tabs */}
      <div className="bg-white border-b border-gray-200 px-4 py-4 sm:px-6">
        <div className="flex flex-col md:flex-row justify-between items-start md:items-center gap-4">
          <div>
            <h1 className="text-xl font-bold text-gray-800 flex items-center gap-2">
              <MessageCircle className="text-indigo-500" /> Moderação de Blog
            </h1>
            <p className="text-sm text-gray-500">Gerencie e responda aos comentários dos leitores.</p>
          </div>

          <div className="flex bg-gray-100 p-1 rounded-lg self-stretch md:self-auto overflow-x-auto">
            {(['PENDING', 'APPROVED', 'REJECTED', 'ALL'] as const).map((_filterType) => (
              <button
                key={_filterType}
                onClick={() => setFilter(_filterType)}
                className={`min-h-11 px-4 py-2 text-xs font-bold rounded-md transition-all whitespace-nowrap ${
                  filter === _filterType 
                    ? 'bg-white text-indigo-600 shadow-sm' 
                    : 'text-gray-500 hover:text-gray-700'
                }`}
              >
                {_filterType === 'PENDING' ? 'Pendentes' : _filterType === 'APPROVED' ? 'Aprovados' : _filterType === 'REJECTED' ? 'Rejeitados' : 'Todos'}
              </button>
            ))}
          </div>
        </div>
      </div>

      <div className="flex flex-1 overflow-hidden">
        {/* Lado Esquerdo: Lista */}
        <div className={`w-full md:block md:w-1/3 lg:w-1/4 border-r border-gray-200 bg-white flex flex-col h-full overflow-hidden ${selectedComment ? 'hidden' : 'flex'}`}>
          <div className="p-4 border-b border-gray-100 bg-gray-50/50">
            <div className="relative">
              <Search className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400" size={16} />
              <input 
                type="text" 
                placeholder="Buscar por autor..." 
                className="w-full pl-10 pr-4 py-2 text-base sm:text-sm bg-white border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
              />
            </div>
          </div>

          <div className="flex-1 overflow-y-auto">
            {loading ? (
              <div className="flex justify-center p-10"><Spinner size={32} /></div>
            ) : comments.length === 0 ? (
              <div className="p-10 text-center text-gray-400">
                <MessageCircle className="mx-auto mb-2 opacity-20" size={48} />
                <p className="text-sm">Nenhum comentário encontrado.</p>
              </div>
            ) : (
              <div className="divide-y divide-gray-100">
                {comments.map((comment) => (
                  <div
                    key={comment.id}
                    onClick={() => setSelectedComment(comment)}
                    className={`p-4 cursor-pointer hover:bg-indigo-50 transition-colors border-l-4 ${
                      selectedComment?.id === comment.id 
                        ? 'bg-indigo-50 border-indigo-500' 
                        : 'border-transparent'
                    }`}
                  >
                    <div className="flex justify-between items-start mb-2">
                      <div className="flex items-center gap-2 truncate">
                        {comment.userPhotoUrl ? (
                          <img 
                            src={getImageUrl(comment.userPhotoUrl)} 
                            alt={comment.userName} 
                            className="w-5 h-5 rounded-full object-cover border border-gray-200"
                          />
                        ) : (
                          <div className="w-5 h-5 bg-indigo-100 rounded-full flex items-center justify-center text-indigo-600">
                            <User size={12} />
                          </div>
                        )}
                        <span className="font-bold text-gray-800 text-sm truncate">{comment.userName}</span>
                      </div>
                      <span className="text-[10px] text-gray-400 whitespace-nowrap mt-1">
                        {new Date(comment.createdAt).toLocaleDateString()}
                      </span>
                    </div>
                    <p className="text-xs text-gray-600 line-clamp-2 italic mb-2">
                      "{comment.content}"
                    </p>
                    <div className="flex items-center gap-2">
                       {comment.status === 'PENDING' && (
                         <span className="text-[9px] bg-amber-50 text-amber-600 px-1.5 py-0.5 rounded-full font-bold uppercase tracking-wider">Pendente</span>
                       )}
                       {comment.status === 'APPROVED' && (
                         <span className="text-[9px] bg-emerald-50 text-emerald-600 px-1.5 py-0.5 rounded-full font-bold uppercase tracking-wider">Aprovado</span>
                       )}
                       {comment.status === 'REJECTED' && (
                         <span className="text-[9px] bg-red-50 text-red-600 px-1.5 py-0.5 rounded-full font-bold uppercase tracking-wider">Rejeitado</span>
                       )}
                       {comment.reply && (
                         <span className="text-[9px] bg-indigo-50 text-indigo-600 px-1.5 py-0.5 rounded-full font-bold uppercase tracking-wider">Respondido</span>
                       )}
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Lado Direito: Detalhes */}
        <div className={`flex-1 bg-gray-50 flex-col overflow-hidden h-full ${selectedComment ? 'flex' : 'hidden md:flex'}`}>
          {selectedComment ? (
            <>
              <div className="flex items-center border-b border-gray-200 bg-white px-4 py-2 md:hidden">
                <button
                  onClick={() => { setSelectedComment(null); setReply(''); }}
                  className="inline-flex min-h-11 items-center gap-2 rounded-lg px-3 text-sm font-semibold text-gray-700 hover:bg-gray-100"
                >
                  <ArrowLeft size={18} /> Voltar para a lista
                </button>
              </div>
              <div className="flex-1 overflow-y-auto p-4 sm:p-8">
                {/* Cabeçalho do Comentário */}
                <div className="bg-white p-4 sm:p-6 rounded-2xl shadow-sm border border-gray-100 mb-6">
                  <div className="flex flex-wrap justify-between items-start gap-4 mb-6">
                    <div className="flex items-center gap-4">
                      {selectedComment.userPhotoUrl ? (
                        <img 
                          src={getImageUrl(selectedComment.userPhotoUrl)} 
                          alt={selectedComment.userName} 
                          className="w-12 h-12 rounded-full object-cover border-2 border-indigo-100"
                        />
                      ) : (
                        <div className="w-12 h-12 bg-indigo-100 rounded-full flex items-center justify-center text-indigo-600">
                          <User size={24} />
                        </div>
                      )}
                      <div>
                        <h2 className="text-lg font-bold text-gray-800">{selectedComment.userName}</h2>
                        <div className="flex flex-wrap items-center gap-x-4 gap-y-1 mt-1">
                          <div className="flex items-center gap-1.5 text-xs text-gray-500">
                            <Clock size={12} /> {new Date(selectedComment.createdAt).toLocaleString()}
                          </div>
                          <div className="flex items-center gap-1.5 text-xs text-indigo-600 font-semibold cursor-pointer hover:text-indigo-800 transition-colors" onClick={() => handlePreviewArticle(selectedComment.postId)}>
                            <TagIcon size={12} /> {selectedComment.postTitle}
                            <div className="flex items-center gap-1 ml-2 px-1.5 py-0.5 bg-indigo-100 rounded-md text-[10px] text-indigo-700 shadow-sm">
                              <Eye size={10} /> Visualizar Artigo
                            </div>
                          </div>
                        </div>
                      </div>
                    </div>

                    <div className="flex flex-wrap gap-2">
                      {selectedComment.status !== 'APPROVED' && (
                        <Button 
                          onClick={() => handleUpdateStatus(selectedComment.id, 'APPROVED')}
                          className="flex min-h-11 flex-1 items-center justify-center gap-2 bg-emerald-600 text-white shadow-lg shadow-emerald-100 hover:bg-emerald-700 sm:flex-none"
                          disabled={sending}
                        >
                          <CheckCircle size={16} /> Aprovar
                        </Button>
                      )}
                      {selectedComment.status !== 'REJECTED' && (
                        <Button 
                          onClick={() => handleUpdateStatus(selectedComment.id, 'REJECTED')}
                          className="flex min-h-11 flex-1 items-center justify-center gap-2 border-amber-200 bg-amber-50 text-amber-600 hover:bg-amber-100 sm:flex-none"
                          disabled={sending}
                        >
                          <XCircle size={16} /> Rejeitar
                        </Button>
                      )}
                      <Button 
                        onClick={() => handleDelete(selectedComment.id)}
                        className="flex h-11 w-11 items-center justify-center bg-red-500 p-2 text-white shadow-md shadow-red-100 hover:bg-red-600"
                        disabled={sending}
                        title="Excluir Permanentemente"
                        aria-label="Excluir comentário permanentemente"
                      >
                        <Trash2 size={16} />
                      </Button>
                    </div>
                  </div>

                  <div className="bg-gray-50 p-4 sm:p-6 rounded-xl border border-gray-200 relative mb-4">
                    <div className="absolute -top-3 left-6 px-2 bg-gray-50 text-[10px] font-black text-gray-400 uppercase tracking-[0.2em]">Conteúdo do Comentário</div>
                    <p className="text-gray-700 italic leading-relaxed">
                      "{selectedComment.content}"
                    </p>
                  </div>
                </div>

                {/* Histórico de Resposta */}
                {selectedComment.reply && (
                  <div className="bg-indigo-50 p-4 sm:p-6 rounded-2xl border border-indigo-100 animate-in fade-in slide-in-from-bottom-4 duration-500 shadow-sm">
                    <div className="flex items-center gap-2 text-indigo-700 font-black text-[10px] uppercase tracking-widest mb-4">
                      <CheckCircle size={14} /> Resposta enviada em {selectedComment.repliedAt ? new Date(selectedComment.repliedAt).toLocaleString() : 'Data não registrada'}
                    </div>
                    <p className="text-gray-700 text-sm leading-relaxed whitespace-pre-wrap">
                      {selectedComment.reply}
                    </p>
                  </div>
                )}
              </div>

              {/* Área de Resposta (Se ainda não respondido) */}
              {!selectedComment.reply && (
                <div className="p-4 sm:p-6 bg-white border-t border-gray-200 shadow-[0_-4px_20px_rgba(0,0,0,0.03)] z-10">
                  <div className="max-w-4xl mx-auto">
                    <label className="block text-[10px] font-black text-gray-400 uppercase tracking-widest mb-3 px-1">Sua Resposta Oficial</label>
                    <textarea
                      value={reply}
                      onChange={(event) => setReply(event.target.value)}
                      className="w-full h-32 p-4 bg-gray-50 border border-gray-200 rounded-xl focus:ring-2 focus:ring-indigo-500 focus:bg-white outline-none transition-all resize-none text-base sm:text-sm placeholder:text-gray-400"
                      placeholder="Escreva sua resposta aqui... O autor receberá um e-mail automático com este texto e o comentário será aprovado."
                    />
                    <div className="mt-4 flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                      <p className="text-[10px] text-gray-400 italic">
                        * Ao responder, o comentário será marcado como aprovado automaticamente.
                      </p>
                      <Button
                        onClick={handleReply}
                        disabled={!reply.trim() || sending}
                        className="flex h-11 w-full items-center justify-center gap-2 bg-indigo-600 px-8 text-white shadow-lg shadow-indigo-100 hover:bg-indigo-700 sm:w-auto"
                      >
                        {sending ? <Spinner size={16} /> : <Send size={16} />} 
                        Enviar e Aprovar
                      </Button>
                    </div>
                  </div>
                </div>
              )}
            </>
          ) : (
            <div className="flex-1 flex flex-col items-center justify-center text-gray-300">
              <div className="w-24 h-24 bg-gray-100 rounded-full flex items-center justify-center mb-4">
                <MessageCircle size={48} strokeWidth={1} className="opacity-20" />
              </div>
              <p className="text-lg font-medium opacity-40">Selecione um comentário para moderar</p>
              <p className="text-sm opacity-30">Escolha um item na lista ao lado.</p>
            </div>
          )}
        </div>
      </div>

      {/* Preview Modal (Idêntico ao do BlogPostForm) */}
      {previewOpen && previewPost && (
        <div className="fixed inset-0 z-[100] flex items-center justify-center bg-black/60 p-3 pt-[calc(0.75rem+env(safe-area-inset-top))] pb-[calc(0.75rem+env(safe-area-inset-bottom))] backdrop-blur-sm animate-in fade-in duration-300 sm:p-4">
          <div className="flex max-h-[calc(100dvh-1.5rem-env(safe-area-inset-top)-env(safe-area-inset-bottom))] w-full max-w-4xl flex-col overflow-hidden rounded-xl bg-white shadow-2xl animate-in zoom-in-95 duration-300">
            <div className="flex items-center justify-between gap-2 border-b bg-gray-50 px-4 py-4 sm:px-6">
              <h2 className="text-lg sm:text-xl font-bold text-gray-800 flex items-center gap-2">
                <Eye className="text-indigo-600" />
                Dando uma olhada no Artigo
              </h2>
              <button 
                onClick={() => {
                  setPreviewOpen(false);
                  setPreviewPost(null);
                }} 
                className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full text-gray-500 transition hover:bg-gray-200 hover:text-gray-900"
                aria-label="Fechar pré-visualização"
              >
                <X className="w-5 h-5" />
              </button>
            </div>
            <div className="overflow-y-auto w-full">
              {/* Cover Image Preview */}
              {previewPost.coverImageUrl && (
                <div className="h-48 w-full overflow-hidden sm:h-64">
                  <img 
                    src={getImageUrl(previewPost.coverImageUrl)} 
                    alt="Capa" 
                    className="w-full h-full object-cover" 
                    onError={(event) => { (event.target as HTMLImageElement).src = 'https://images.unsplash.com/photo-1499750310107-5fef28a66643?w=800&auto=format&fit=crop&q=60'; }}
                  />
                </div>
              )}

              <div className="p-4 sm:p-8 prose prose-indigo max-w-none break-words" style={{ wordBreak: 'break-word', overflowWrap: 'break-word' }}>
                <h1 className="text-2xl sm:text-4xl font-extrabold text-gray-900 mb-6 font-serif">
                  {previewPost.title}
                </h1>

                {/* Corpo do Artigo */}
                <div
                  className="mt-6 text-gray-800 leading-relaxed text-base sm:text-lg break-words [&_iframe]:w-full [&_iframe]:aspect-video [&_iframe]:rounded-xl [&_iframe]:my-6 [&_iframe]:shadow-lg [&_iframe]:border [&_iframe]:border-gray-100"
                  style={{ wordBreak: 'break-word', overflowWrap: 'break-word' }}
                >
                  <div 
                    className="ql-editor prose prose-indigo max-w-none break-words" 
                    dangerouslySetInnerHTML={{ __html: parseVideoContent(previewPost.content) }} 
                  />
                </div>
              </div>
            </div>
            <div className="flex justify-end border-t bg-gray-50 p-4">
              <button
                type="button"
                onClick={() => {
                  setPreviewOpen(false);
                  setPreviewPost(null);
                }}
                className="px-6 py-2 bg-indigo-600 text-white rounded-lg hover:bg-indigo-700 transition shadow-sm font-medium"
              >
                Fechar Visualização
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
