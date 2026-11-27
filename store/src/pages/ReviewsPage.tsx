import React, { useState, useEffect, useCallback } from 'react';
import { Star, X } from 'lucide-react';
import SEO from '../components/SEO';
import { useOutletContext } from 'react-router-dom';
import ReviewForm from '../components/ReviewForm';
import api from '../services/api';
import { getImageUrl, resolveMainMedia } from '../utils/imageUtils';
import { buildProductPath } from '../utils/productUtils';
import { User, Review } from '../types';

interface UserContext {
    user: User | null;
}

interface PendingReviewItem {
    id: string;
    orderId: string;
    name: string;
    slug?: string;
    images?: string[];
}

const ReviewsPage: React.FC = () => {
    const { user } = useOutletContext<UserContext>();
    const [activeTab, setActiveTab] = useState<'pending' | 'completed'>('pending');
    const [pendingReviews, setPendingReviews] = useState<PendingReviewItem[]>([]);
    const [completedReviews, setCompletedReviews] = useState<Review[]>([]);
    const [loading, setLoading] = useState<boolean>(true);
    const [reviewItem, setReviewItem] = useState<PendingReviewItem | null>(null);

    const fetchReviews = useCallback(() => {
        setLoading(true);
        const endpoint = activeTab === 'pending'
            ? `/catalog/reviews/me/pending`
            : `/catalog/reviews/me`;

  api.get(endpoint)
      .then(response => {
        if (activeTab === 'pending') {
          setPendingReviews(Array.isArray(response.data) ? response.data : []);
        } else {
          const reviewData = Array.isArray(response.data) ? response.data : (response.data?.content || []);
          setCompletedReviews(reviewData);
        }
        setLoading(false);
      })
      .catch(error => {
        console.error(error);
        if (activeTab === 'pending') {
          setPendingReviews([]);
        } else {
          setCompletedReviews([]);
        }
        setLoading(false);
      });
    }, [activeTab]);

    useEffect(() => {
        const init = async () => {
            if (user) {
                fetchReviews();
            } else {
                setLoading(false);
            }
        };
        init();
    }, [user, activeTab, fetchReviews]);

    if (!user) return null;

    const handleReviewSubmitted = (itemId: string, orderId: string) => {
        setPendingReviews(prev => prev.filter(item => item.id !== itemId || item.orderId !== orderId));
        setReviewItem(null);
    };

    return (
        <div className="w-full pb-12 font-lato">
            <SEO title="Minhas Opiniões" description="Suas opiniões sobre os produtos comprados." noIndex={true} />

            {/* Modal de Avaliação Reaproveitado */}
            {reviewItem && (
                <div className="fixed inset-0 z-[1000] bg-[#0f2A44]/60 flex items-center justify-center p-4 backdrop-blur-sm">
                    <div className="bg-[#F7F7F4] w-full max-w-xl rounded-sm shadow-2xl relative max-h-[90vh] overflow-y-auto font-lato">
                        <button
                            onClick={() => setReviewItem(null)}
                            className="absolute top-4 right-4 text-[#0f2A44]/40 hover:text-[#0f2A44] transition-colors p-2"
                        >
                            <X size={20} />
                        </button>
                        <div className="p-8 md:p-10">
                            <div className="mb-6 flex items-center gap-4 border-b border-[#0f2A44]/10 pb-6">
                                <div className="w-16 h-16 shrink-0 border border-[#0f2A44]/10 rounded-sm p-1 flex items-center justify-center bg-white shadow-sm">
                                    <img
                                        src={getImageUrl(resolveMainMedia({ images: reviewItem.images || [] }))}
                                        alt={reviewItem.name}
                                        onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => {
                                            const target = event.target as HTMLImageElement;
                                            target.src = '/images/default.webp';
                                        }}
                                        className="max-w-full max-h-full object-contain mix-blend-multiply"
                                    />
                                </div>
                                <div>
                                    <h3 className="font-playfair text-2xl text-[#0f2A44] mb-1">Avaliar Produto</h3>
                                    <p className="font-lato text-xs uppercase tracking-widest text-[#C9A24D] line-clamp-1">{reviewItem.name}</p>
                                </div>
                            </div>
                            <ReviewForm
                                productId={reviewItem.id}
                                orderId={reviewItem.orderId}
                                onReviewSubmitted={() => handleReviewSubmitted(reviewItem.id, reviewItem.orderId)}
                            />
                        </div>
                    </div>
                </div>
            )}

            <div className="max-w-4xl mx-auto px-4 pt-8">
                <h1 className="text-2xl font-bold text-gray-800 mb-6 font-playfair">Opiniões</h1>

                {/* Tabs */}
                <div className="flex border-b border-gray-200 mb-6">
                    <button
                        onClick={() => setActiveTab('pending')}
                        className={`px-6 py-3 text-sm font-semibold transition-colors border-b-2 ${activeTab === 'pending'
                            ? 'border-blue-500 text-blue-500'
                            : 'border-transparent text-gray-500 hover:text-gray-700'
                            }`}
                    >
                        Pendentes
                    </button>
                    <button
                        onClick={() => setActiveTab('completed')}
                        className={`px-6 py-3 text-sm font-semibold transition-colors border-b-2 ${activeTab === 'completed'
                            ? 'border-blue-500 text-blue-500'
                            : 'border-transparent text-gray-500 hover:text-gray-700'
                            }`}
                    >
                        Realizadas
                    </button>
                </div>

                {/* Content */}
                {loading ? (
                    <div className="flex justify-center py-20">
                        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-blue-500"></div>
                    </div>
                ) : activeTab === 'pending' ? (
                    <div>
                        <div className="flex justify-between items-center mb-4">
                            <h2 className="text-sm font-semibold text-gray-600">Dê sua opinião e ajude a mais pessoas</h2>
                            <span className="text-sm text-gray-400">
                                {pendingReviews.length} opiniões pendentes
                            </span>
                        </div>

                        <div className="space-y-4">
                            {pendingReviews.length === 0 ? (
                                <div className="text-center py-12 bg-white rounded-md border border-gray-200">
                                    <p className="text-gray-500">Você não tem produtos pendentes de avaliação!</p>
                                </div>
                            ) : (
                                pendingReviews.map((item) => (
                                    <div 
                                        key={item.id} 
                                        className="bg-white rounded-md border border-gray-200 p-6 flex flex-col md:flex-row items-center gap-6 shadow-sm hover:shadow-md transition-all cursor-pointer group/card"
                                        onClick={() => setReviewItem(item)}
                                    >

                                        {/* Imagem e Nome */}
                                        <div className="flex items-center gap-4 flex-1 w-full">
                                            <a 
                                                href={buildProductPath(item.slug)}
                                                className="w-16 h-16 shrink-0 border border-gray-200 rounded p-1 flex items-center justify-center overflow-hidden bg-gray-50 hover:border-blue-300 transition-colors"
                                                onClick={(event) => event.stopPropagation()}
                                            >
                                                <img
                                                    src={getImageUrl(resolveMainMedia({ images: item.images || [] }))}
                                                    alt={item.name}
                                                    onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => {
                                                        const target = event.target as HTMLImageElement;
                                                        target.src = '/images/default.webp';
                                                    }}
                                                    className="max-w-full max-h-full object-contain mix-blend-multiply"
                                                />
                                            </a>
                                            <div className="flex-1">
                                                <a 
                                                    href={buildProductPath(item.slug)}
                                                    className="text-sm font-semibold text-gray-800 hover:text-blue-600 transition-colors block mb-0.5"
                                                    onClick={(event) => event.stopPropagation()}
                                                >
                                                    {item.name}
                                                </a>
                                            </div>
                                        </div>

                                        {/* Estrelas para Avaliar */}
                                        <div className="flex items-center gap-1">
                                            {[1, 2, 3, 4, 5].map((star) => (
                                                <Star
                                                    key={star}
                                                    size={28}
                                                    strokeWidth={1}
                                                    className="text-gray-300 group-hover/card:text-blue-500 group-hover/card:fill-blue-100 transition-colors"
                                                />
                                            ))}
                                        </div>
                                    </div>
                                ))
                            )}
                        </div>
                    </div>
                ) : (
                    <div className="space-y-4">
                        {completedReviews.length === 0 ? (
                            <div className="text-center py-12 bg-white rounded-md border border-gray-200">
                                <p className="text-gray-500">Você ainda não avaliou nenhum produto.</p>
                            </div>
                        ) : (
                            completedReviews.map((review) => (
                                <div key={review.id} className="bg-white rounded-md border border-gray-200 p-6 shadow-sm hover:shadow-md transition-all">
                                    <div className="flex items-center gap-4 mb-4">
                                        <a 
                                            href={buildProductPath(review.productSlug)}
                                            className="w-16 h-16 shrink-0 border border-gray-100 rounded p-1 flex items-center justify-center bg-gray-50 hover:border-blue-300 transition-colors"
                                        >
                                            <img
                                                src={getImageUrl(resolveMainMedia({ imageUrl: review.productImage, images: [] }))} 
                                                alt={review.productName || 'Produto'}
                                                onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => {
                                                    const target = event.target as HTMLImageElement;
                                                    target.src = '/images/default.webp';
                                                }}
                                                className="max-w-full max-h-full object-contain mix-blend-multiply"
                                            />
                                        </a>
                                        <div className="flex-1">
                                            <a 
                                                href={buildProductPath(review.productSlug)}
                                                className="text-sm font-bold text-gray-800 hover:text-blue-600 transition-colors block line-clamp-1"
                                            >
                                                {review.productName || 'Produto'}
                                            </a>
                                            <div className="flex items-center gap-1 mt-1">
                                                {[...Array(5)].map((_item, index) => (
                                                    <Star
                                                        key={index}
                                                        size={14}
                                                        fill={index < review.rating ? "#EAB308" : "none"}
                                                        className={index < review.rating ? "text-yellow-500" : "text-gray-300"}
                                                    />
                                                ))}
                                            </div>
                                        </div>
                                        <div className="text-xs text-gray-400">
                                            {new Date(review.createdAt).toLocaleDateString('pt-BR')}
                                        </div>
                                    </div>
                                    <p className="text-sm text-gray-600 italic">"{review.comment}"</p>
                                </div>
                            ))
                        )}
                    </div>
                )}
            </div>
        </div>
    );
};

export default ReviewsPage;
