import React, { useState, useEffect, useCallback } from 'react';
import MessageService, { type CustomerMessage } from '../../services/MessageService';
import ReviewService from '../../services/ReviewService';
import { type Review } from '../../types/product';
import Button from '../../components/ui/Button';
import Spinner from '../../components/ui/Spinner';
import { Mail, User, Clock, Send, CheckCircle, MessageCircle, Star, Image as ImageIcon, ThumbsUp, X, Trash2, ArrowLeft } from 'lucide-react';
import { useToast } from '../../context/ToastContext';
import { getImageUrl } from '../../utils/imageUtils';

const MessagesPage: React.FC = () => {
    const [activeTab, setActiveTab] = useState<'messages' | 'reviews'>('messages');
    const [messages, setMessages] = useState<CustomerMessage[]>([]);
    const [reviews, setReviews] = useState<Review[]>([]);
    const [selectedMessage, setSelectedMessage] = useState<CustomerMessage | null>(null);
    const [selectedReview, setSelectedReview] = useState<Review | null>(null);
    const [loading, setLoading] = useState(true);
    const [reply, setReply] = useState('');
    const [sending, setSending] = useState(false);
    const [filter, setFilter] = useState<'all' | 'pending' | 'replied'>('pending');
    const [viewerImage, setViewerImage] = useState<string | null>(null);
    const { addToast } = useToast();

    const fetchMessages = useCallback(async () => {
        setLoading(true);
        try {
            const data = await MessageService.getMessages(filter === 'all' ? undefined : filter === 'replied');
            setMessages(data);
        } catch (error) {
            console.error("Error fetching messages:", error);
            addToast("Falha ao carregar mensagens.", "error");
        } finally {
            setLoading(false);
        }
    }, [filter, addToast]);

    const fetchReviews = useCallback(async () => {
        setLoading(true);
        try {
            const data = await ReviewService.getReviews(filter);
            setReviews(data);
        } catch (error) {
            console.error("Error fetching reviews:", error);
            addToast("Falha ao carregar avaliações.", "error");
        } finally {
            setLoading(false);
        }
    }, [filter, addToast]);

    useEffect(() => {
        if (activeTab === 'messages') {
            fetchMessages();
        } else {
            fetchReviews();
        }
    }, [activeTab, fetchMessages, fetchReviews]);

    const handleReply = async () => {
        if (!selectedMessage || !reply.trim()) return;

        setSending(true);
        try {
            const updated = await MessageService.replyMessage(selectedMessage.id, reply);
            addToast("Resposta enviada com sucesso!", "success");
            setReply('');
            setSelectedMessage(updated);
            setMessages(prev => prev.map(_message => _message.id === updated.id ? updated : _message));
            if (filter === 'pending') {
                 setMessages(prev => prev.filter(_message => _message.id !== updated.id));
                 setSelectedMessage(null);
            }
        } catch (error) {
            console.error("Error replying to message:", error);
            addToast("Erro ao enviar resposta.", "error");
        } finally {
            setSending(false);
        }
    };

    const handleApproveReview = async (reviewId: string) => {
        setSending(true);
        try {
            await ReviewService.approveReview(reviewId);
            addToast("Avaliação aprovada!", "success");
            setReviews(prev => prev.filter(_rParam => _rParam.id !== reviewId));
            setSelectedReview(null);
        } catch {
            addToast("Erro ao aprovar avaliação.", "error");
        } finally {
            setSending(false);
        }
    };

    const handleReplyReview = async () => {
        if (!selectedReview || !reply.trim()) return;
        setSending(true);
        try {
            await ReviewService.replyReview(selectedReview.id, reply);
            addToast("Resposta enviada e avaliação aprovada!", "success");
            setReply('');
            setReviews(prev => prev.filter(_rParam => _rParam.id !== selectedReview.id));
            setSelectedReview(null);
        } catch {
            addToast("Erro ao responder avaliação.", "error");
        } finally {
            setSending(false);
        }
    };

    const handleDeleteReview = async (reviewId: string) => {
        if (!window.confirm("Tem certeza que deseja recusar e apagar esta avaliação? Esta ação não pode ser desfeita.")) {
            return;
        }

        setSending(true);
        try {
            await ReviewService.deleteReview(reviewId);
            addToast("Avaliação recusada e apagada com sucesso.", "success");
            setReviews(prev => prev.filter(_rParam => _rParam.id !== reviewId));
            setSelectedReview(null);
        } catch (error) {
            console.error("Error deleting review:", error);
            addToast("Erro ao recusar avaliação.", "error");
        } finally {
            setSending(false);
        }
    };

    const hasSelection = activeTab === 'messages' ? selectedMessage !== null : selectedReview !== null;

    return (
        <div className="flex flex-col h-full bg-gray-50" data-testid={loading ? "crm-content-loading" : "crm-content-loaded"}>
            <div className="bg-white border-b border-gray-200">
                <div className="flex flex-col gap-4 px-4 py-4 sm:px-6 lg:flex-row lg:items-center lg:justify-between">
                    <div>
                        <h1 className="text-2xl font-bold text-gray-800 flex items-center gap-2">
                            {activeTab === 'messages' ? <MessageCircle className="text-blue-500" /> : <Star className="text-yellow-500 fill-yellow-500" />} 
                            {activeTab === 'messages' ? 'Mensagens dos Clientes' : 'Avaliações de Produtos'}
                        </h1>
                        <p className="text-sm text-gray-500">
                            {activeTab === 'messages' ? 'Gerencie contatos e dúvidas recebidas pelo site.' : 'Aprove e responda as avaliações recebidas.'}
                        </p>
                    </div>

                    <div className="flex flex-col gap-2 sm:flex-row sm:gap-4">
                        <div className="flex overflow-x-auto rounded-xl border border-gray-200 bg-gray-200/50 p-1">
                            <button
                                onClick={() => { setActiveTab('messages'); setSelectedReview(null); }}
                                className={`min-h-11 whitespace-nowrap rounded-lg px-4 py-2.5 text-xs font-black transition-all duration-300 sm:px-6 ${
                                    activeTab === 'messages' ? 'bg-white text-blue-600 shadow-md ring-1 ring-gray-100' : 'text-gray-500 hover:text-gray-800 hover:bg-white/50'
                                }`}
                            >
                                MENSAGENS
                            </button>
                            <button
                                onClick={() => { setActiveTab('reviews'); setSelectedMessage(null); }}
                                className={`min-h-11 whitespace-nowrap rounded-lg px-4 py-2.5 text-xs font-black transition-all duration-300 sm:px-6 ${
                                    activeTab === 'reviews' ? 'bg-white text-blue-600 shadow-md ring-1 ring-gray-100' : 'text-gray-500 hover:text-gray-800 hover:bg-white/50'
                                }`}
                            >
                                AVALIAÇÕES
                            </button>
                        </div>

                        <div className="flex gap-1.5 overflow-x-auto rounded-xl border border-gray-200 bg-gray-200/50 p-1">
                            {(['pending', 'replied' , 'all'] as const).map((_status) => (
                                <button
                                    key={_status}
                                    onClick={() => setFilter(_status)}
                                    className={`min-h-11 whitespace-nowrap rounded-lg px-3 py-2.5 text-[10px] font-bold uppercase tracking-wider transition-all duration-300 sm:px-4 ${
                                        filter === _status ? 'bg-blue-600 text-white shadow-lg shadow-blue-200' : 'text-gray-500 hover:text-gray-800 hover:bg-white/50'
                                    }`}
                                >
                                    {_status === 'pending' ? 'PENDENTES' : _status === 'replied' ? (activeTab === 'messages' ? 'RESPONDIDAS' : 'APROVADAS') : 'TODAS'}
                                </button>
                            ))}
                        </div>
                    </div>
                </div>
            </div>

            <div className="flex flex-1 overflow-hidden">
                {/* List Pane */}
                <div className={`w-full md:block md:w-1/3 border-r border-gray-200 bg-white overflow-y-auto ${hasSelection ? 'hidden' : 'block'}`}>
                    {loading ? (
                        <div className="flex justify-center p-10"><Spinner size={32} /></div>
                    ) : ((activeTab === 'messages' ? messages : reviews) || []).length === 0 ? (
                        <div className="p-10 text-center text-gray-400">
                            {activeTab === 'messages' ? <Mail className="mx-auto mb-2 opacity-20" size={48} /> : <Star className="mx-auto mb-2 opacity-20" size={48} />}
                            <p>Nenhuma {activeTab === 'messages' ? 'mensagem' : 'avaliação'} encontrada nesta categoria.</p>
                        </div>
                    ) : (
                        <div className="divide-y divide-gray-100">
                            {activeTab === 'messages' ? (
                                messages.map((_message) => (
                                    <div
                                        key={_message.id}
                                        onClick={() => setSelectedMessage(_message)}
                                        className={`p-4 cursor-pointer hover:bg-blue-50 transition-colors border-l-4 ${
                                            selectedMessage?.id === _message.id ? 'bg-blue-50 border-blue-500' : 'border-transparent'
                                        }`}
                                    >
                                        <div className="flex justify-between items-start mb-1">
                                            <span className="font-semibold text-gray-800 text-sm truncate">{_message.name}</span>
                                            <span className="text-[10px] text-gray-400 whitespace-nowrap">
                                                {new Date(_message.createdAt).toLocaleDateString()}
                                            </span>
                                        </div>
                                        <p className="text-xs text-gray-600 font-medium mb-1 truncate">{_message.subject}</p>
                                        <p className="text-[11px] text-gray-400 line-clamp-2">{_message.message}</p>
                                        {_message.replied && (
                                            <div className="mt-2 flex items-center gap-1 text-[10px] bg-green-50 text-green-700 px-2 py-0.5 rounded-full font-black uppercase tracking-wider border border-green-100 w-fit">
                                                <CheckCircle size={10} /> Respondida
                                            </div>
                                        )}
                                    </div>
                                ))
                            ) : (
                                reviews.map((_review) => (
                                    <div
                                        key={_review.id}
                                        onClick={() => setSelectedReview(_review)}
                                        className={`p-4 cursor-pointer hover:bg-blue-50 transition-colors border-l-4 ${
                                            selectedReview?.id === _review.id ? 'bg-blue-50 border-blue-500' : 'border-transparent'
                                        }`}
                                    >
                                        <div className="flex justify-between items-start mb-1">
                                            <span className="font-semibold text-gray-800 text-sm truncate">{_review.userName}</span>
                                            <span className="text-[10px] text-gray-400 whitespace-nowrap">
                                                {new Date(_review.createdAt).toLocaleDateString()}
                                            </span>
                                        </div>
                                        <div className="flex items-center gap-1 mb-2">
                                            {[...Array(5)].map((_unused, _index) => (
                                                <Star key={_index} size={10} className={_index < _review.rating ? 'text-yellow-400 fill-yellow-400' : 'text-gray-300'} />
                                            ))}
                                        </div>
                                        <p className="text-[11px] text-gray-400 line-clamp-2">{_review.comment}</p>
                                        <div className="mt-2 flex items-center gap-2">
                                            {_review.approved ? (
                                                <span className="text-[10px] bg-emerald-50 text-emerald-700 px-2 py-0.5 rounded-full font-black uppercase border border-emerald-100">Aprovada</span>
                                            ) : (
                                                <span className="text-[10px] bg-amber-50 text-amber-700 px-2 py-0.5 rounded-full font-black uppercase border border-amber-100">Pendente</span>
                                            )}
                                            {_review.reply && (
                                                 <span className="text-[10px] bg-blue-50 text-blue-700 px-2 py-0.5 rounded-full font-black uppercase border border-blue-100">Respondida</span>
                                            )}
                                        </div>
                                    </div>
                                ))
                            )}
                        </div>
                    )}
                </div>

                {/* Message Detail */}
                {activeTab === 'messages' && (
                    <div className={`flex-1 bg-gray-50 flex-col ${selectedMessage ? 'flex' : 'hidden md:flex'}`}>
                        {selectedMessage ? (
                            <>
                                <div className="flex items-center border-b border-gray-200 bg-white px-4 py-2 md:hidden">
                                    <button
                                        onClick={() => { setSelectedMessage(null); setReply(''); }}
                                        className="inline-flex min-h-11 items-center gap-2 rounded-lg px-3 text-sm font-semibold text-gray-700 hover:bg-gray-100"
                                    >
                                        <ArrowLeft size={18} /> Voltar para a lista
                                    </button>
                                </div>
                                <div className="p-4 sm:p-8 flex-1 overflow-y-auto">
                                    <div className="bg-white p-4 sm:p-6 rounded-xl shadow-sm border border-gray-100 mb-6">
                                        <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between mb-6">
                                            <div className="flex items-center gap-4">
                                                <div className="w-12 h-12 bg-blue-100 rounded-full flex items-center justify-center text-blue-600">
                                                    <User size={24} />
                                                </div>
                                                <div>
                                                    <h2 className="text-lg font-bold text-gray-800">{selectedMessage.name}</h2>
                                                    <p className="text-sm text-gray-500">{selectedMessage.email}</p>
                                                </div>
                                            </div>
                                            <div className="text-left sm:text-right">
                                                <span className="text-xs text-gray-400 flex items-center gap-1 sm:justify-end">
                                                    <Clock size={12} /> {new Date(selectedMessage.createdAt).toLocaleString()}
                                                </span>
                                                <div className="mt-1">
                                                    <span className="bg-blue-50 text-blue-600 text-[10px] px-2 py-0.5 rounded-full font-bold">
                                                        {selectedMessage.subject}
                                                    </span>
                                                </div>
                                            </div>
                                        </div>

                                        <div className="bg-gray-50 p-4 rounded-lg border border-gray-200">
                                            <p className="text-gray-700 whitespace-pre-wrap leading-relaxed text-sm">
                                                {selectedMessage.message}
                                            </p>
                                        </div>
                                    </div>

                                    {selectedMessage.replied && (
                                        <div className="bg-emerald-50 p-6 rounded-xl border border-emerald-100 animate-in fade-in slide-in-from-bottom-2">
                                            <div className="flex items-center gap-2 text-emerald-700 font-bold text-xs uppercase tracking-widest mb-4">
                                                <CheckCircle size={14} /> Sua Resposta em {new Date(selectedMessage.repliedAt!).toLocaleString()}
                                            </div>
                                            <p className="text-sm text-gray-700 whitespace-pre-wrap italic">
                                                "{selectedMessage.reply}"
                                            </p>
                                        </div>
                                    )}
                                </div>

                                {!selectedMessage.replied && (
                                    <div className="p-4 sm:p-6 bg-white border-t border-gray-200 shadow-[0_-4px_10px_rgba(0,0,0,0.02)]">
                                        <label className="block text-xs font-bold text-gray-400 uppercase tracking-widest mb-2">Sua Resposta</label>
                                        <textarea
                                            value={reply}
                                            onChange={(event) => setReply(event.target.value)}
                                            className="w-full h-32 p-4 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-blue-500 focus:bg-white outline-none transition-all resize-none text-base sm:text-sm"
                                            placeholder="Escreva sua resposta aqui... O cliente receberá um e-mail com este conteúdo."
                                        />
                                        <div className="flex justify-end mt-4">
                                            <Button
                                                onClick={handleReply}
                                                disabled={!reply.trim() || sending}
                                                className="w-full sm:w-auto px-10 flex items-center justify-center gap-2 shadow-lg shadow-indigo-500/20 uppercase font-black"
                                            >
                                                {sending ? <Spinner size={16} /> : <Send size={16} />} 
                                                Enviar Resposta
                                            </Button>
                                        </div>
                                    </div>
                                )}
                            </>
                        ) : (
                            <div className="flex-1 flex flex-col items-center justify-center text-gray-400 grayscale opacity-40">
                                <MessageCircle size={120} strokeWidth={1} />
                                <p className="text-xl mt-4">Selecione uma mensagem para visualizar</p>
                            </div>
                        )}
                    </div>
                )}

                {/* Review Detail */}
                {activeTab === 'reviews' && (
                    <div className={`flex-1 bg-gray-50 flex-col ${selectedReview ? 'flex' : 'hidden md:flex'}`}>
                        {selectedReview ? (
                            <>
                                <div className="flex items-center border-b border-gray-200 bg-white px-4 py-2 md:hidden">
                                    <button
                                        onClick={() => { setSelectedReview(null); setReply(''); }}
                                        className="inline-flex min-h-11 items-center gap-2 rounded-lg px-3 text-sm font-semibold text-gray-700 hover:bg-gray-100"
                                    >
                                        <ArrowLeft size={18} /> Voltar para a lista
                                    </button>
                                </div>
                                <div className="p-4 sm:p-8 flex-1 overflow-y-auto">
                                    <div className="bg-white p-4 sm:p-6 rounded-xl shadow-sm border border-gray-100 mb-6">
                                        <div className="flex flex-col gap-4 sm:flex-row sm:items-start sm:justify-between mb-8">
                                            <div className="flex items-center gap-4">
                                                {selectedReview.userPhotoUrl ? (
                                                    <img 
                                                        src={selectedReview.userPhotoUrl} 
                                                        alt={selectedReview.userName || 'Cliente'} 
                                                        className="w-12 h-12 rounded-full object-cover border-2 border-yellow-100"
                                                    />
                                                ) : (
                                                    <div className="w-12 h-12 bg-yellow-50 rounded-full flex items-center justify-center text-yellow-600">
                                                        <User size={24} />
                                                    </div>
                                                )}
                                                <div>
                                                    <h2 className="text-lg font-bold text-gray-800">{selectedReview.userName}</h2>
                                                    <div className="flex items-center gap-1 mt-1">
                                                        {[...Array(5)].map((_unused, _index) => (
                                                            <Star key={_index} size={14} className={_index < selectedReview.rating ? 'text-yellow-400 fill-yellow-400' : 'text-gray-300'} />
                                                        ))}
                                                        <span className="text-xs text-gray-400 ml-2">{new Date(selectedReview.createdAt).toLocaleString()}</span>
                                                    </div>
                                                </div>
                                            </div>
                                            
                                            <div className="flex flex-wrap gap-2">
                                                {!selectedReview.approved && (
                                                    <Button 
                                                        onClick={() => handleApproveReview(selectedReview.id)}
                                                        className="flex min-h-11 flex-1 items-center justify-center gap-2 bg-green-600 px-4 uppercase font-black text-white shadow-lg shadow-green-500/20 hover:bg-green-700 sm:flex-none sm:px-6"
                                                        disabled={sending}
                                                    >
                                                        <ThumbsUp size={16} /> Aprovar Agora
                                                    </Button>
                                                )}
                                                <Button 
                                                    variant="danger"
                                                    onClick={() => handleDeleteReview(selectedReview.id)}
                                                    className="flex min-h-11 flex-1 items-center justify-center gap-2 px-4 uppercase font-black shadow-lg shadow-red-500/20 sm:flex-none sm:px-6"
                                                    disabled={sending}
                                                >
                                                    <Trash2 size={16} /> Recusar
                                                </Button>
                                            </div>
                                        </div>

                                        {/* Product Info Card */}
                                        <div className="flex items-center gap-4 p-4 bg-gray-50 rounded-lg border border-gray-100 mb-6 group cursor-default">
                                            <div className="w-16 h-16 bg-white rounded-md border border-gray-200 p-1 flex items-center justify-center overflow-hidden">
                                                {selectedReview.productImage ? (
                                                    <img 
                                                        src={getImageUrl(selectedReview.productImage)} 
                                                        alt={selectedReview.productName || 'Produto'}
                                                        className="max-w-full max-h-full object-contain"
                                                    />
                                                ) : (
                                                    <ImageIcon className="text-gray-300" />
                                                )}
                                            </div>
                                            <div>
                                                <h4 className="text-sm font-bold text-gray-800">{selectedReview.productName || 'Produto'}</h4>
                                                <p className="text-xs text-gray-500">Avaliado pelo cliente neste pedido</p>
                                            </div>
                                        </div>

                                        {/* Comment */}
                                        <div className="mb-6">
                                            <label className="block text-[10px] font-black text-gray-400 uppercase tracking-widest mb-2">Comentário do Cliente</label>
                                            <div className="bg-gray-50 p-4 rounded-lg border border-gray-200 text-sm text-gray-700 leading-relaxed italic">
                                                "{selectedReview.comment}"
                                            </div>
                                        </div>

                                        {/* Media Attached */}
                                        {selectedReview.mediaUrls && selectedReview.mediaUrls.length > 0 && (
                                            <div>
                                                <label className="block text-[10px] font-black text-gray-400 uppercase tracking-widest mb-3">Fotos Anexadas</label>
                                                <div className="flex flex-wrap gap-2">
                                                    {selectedReview.mediaUrls.map((url, _index) => (
                                                        <div 
                                                            key={_index} 
                                                            className="w-24 h-24 rounded-lg border border-gray-200 overflow-hidden cursor-zoom-in group relative"
                                                            onClick={() => setViewerImage(getImageUrl(url))}
                                                        >
                                                            <img src={getImageUrl(url)} alt="Review attachment" className="w-full h-full object-cover transition-transform group-hover:scale-110" />
                                                        </div>
                                                    ))}
                                                </div>
                                            </div>
                                        )}
                                    </div>

                                    {selectedReview.reply && (
                                        <div className="bg-blue-50 p-6 rounded-xl border border-blue-100 animate-in fade-in slide-in-from-bottom-2">
                                            <div className="flex items-center gap-2 text-blue-700 font-bold text-xs uppercase tracking-widest mb-4">
                                                <CheckCircle size={14} /> Resposta Oficial do Ateliê
                                            </div>
                                            <p className="text-sm text-gray-700 whitespace-pre-wrap">
                                                {selectedReview.reply}
                                            </p>
                                        </div>
                                    )}
                                </div>

                                {!selectedReview.reply && (
                                    <div className="p-4 sm:p-6 bg-white border-t border-gray-200 shadow-[0_-4px_10px_rgba(0,0,0,0.02)]">
                                        <label className="block text-xs font-bold text-gray-400 uppercase tracking-widest mb-2">Responder Avaliação</label>
                                        <textarea
                                            value={reply}
                                            onChange={(event) => setReply(event.target.value)}
                                            className="w-full h-24 p-4 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-blue-500 focus:bg-white outline-none transition-all resize-none text-base sm:text-sm"
                                            placeholder="Agradeça ao cliente ou comente sobre a experiência... Isso ficará visível publicamente."
                                        />
                                        <div className="flex justify-end mt-4">
                                            <Button
                                                onClick={handleReplyReview}
                                                disabled={!reply.trim() || sending}
                                                className="w-full sm:w-auto px-10 flex items-center justify-center gap-2 shadow-lg shadow-indigo-500/20 uppercase font-black"
                                            >
                                                {sending ? <Spinner size={16} /> : <ThumbsUp size={16} />} 
                                                Aprovar & Responder
                                            </Button>
                                        </div>
                                    </div>
                                )}
                            </>
                        ) : (
                            <div className="flex-1 flex flex-col items-center justify-center text-gray-400 grayscale opacity-40">
                                <Star size={120} strokeWidth={1} />
                                <p className="text-xl mt-4">Selecione uma avaliação para gerenciar</p>
                            </div>
                        )}
                    </div>
                )}
            </div>

            {/* Image Viewer Modal */}
            {viewerImage && (
                <div 
                    className="fixed inset-0 z-[10000] bg-black/90 backdrop-blur-sm flex items-center justify-center p-4 animate-in fade-in duration-300"
                    onClick={() => setViewerImage(null)}
                >
                    <button 
                        className="absolute top-6 right-6 bg-black/50 hover:bg-black/80 text-white p-2 rounded-full transition-all border border-white/20 shadow-xl"
                        onClick={() => setViewerImage(null)}
                    >
                        <X size={24} />
                    </button>
                    <img 
                        src={viewerImage} 
                        alt="Full size" 
                        className="max-w-full max-h-full object-contain rounded-lg shadow-2xl animate-in zoom-in-95 duration-300"
                        onClick={(event) => event.stopPropagation()}
                    />
                </div>
            )}
        </div>
    );
};

export default MessagesPage;
