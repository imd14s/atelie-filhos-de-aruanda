import { useState, useEffect, useCallback } from 'react';
import {
    LayoutDashboard, Mail, PenTool, Settings,
    RefreshCcw, AlertCircle, CheckCircle, Clock,
    Trash2, Save, Plus, X, Edit2, Server,
    User, Send, Upload, Eye, Info, XCircle, Zap, Lock
} from 'lucide-react';
import { api } from '../../api/axios';
import { RichTextEditor } from '../../components/common/RichTextEditor';
import { MediaService } from '../../services/MediaService';
import clsx from 'clsx';

// --- Types ---
interface EmailMetric {
    totalSent: number;
    failed: number;
    pending: number;
    verifiedUsers: number;
    totalNewsletter: number;
}

interface EmailQueued {
    id: string;
    recipient: string;
    subject: string;
    status: 'PENDING' | 'PROCESSING' | 'SENT' | 'FAILED' | 'CANCELLED';
    type: string;
    scheduledAt: string;
    sentAt?: string;
    lastAttemptAt?: string;
    retryCount: number;
    lastError?: string;
}

interface EmailTemplate {
    id: string;
    name: string;
    subject: string;
    content: string;
    signatureId: string | null;
    // Identifica o gatilho/evento ao qual este template responde. É o único
    // campo que liga template ↔ gatilho — o `slug` antigo não existe no
    // backend (o response devolve apenas automationType).
    automationType: string;
    active: boolean;
}

interface EmailCampaign {
    id?: string;
    name: string;
    subject: string;
    content: string;
    status: 'PENDING' | 'SENDING' | 'PAUSED' | 'COMPLETED' | 'FAILED';
    totalRecipients: number;
    sentCount: number;
    audience: string;
    signatureId: string | null;
    createdAt?: string;
}

interface Signature {
    id?: string;
    name: string;
    ownerName: string;
    role: string;
    storeName: string;
    whatsapp: string;
    email: string;
    storeUrl: string;
    logoUrl: string;
    motto: string;
}

interface SMTPConfig {
  id: string;
  mailHost: string;
  mailPort: number;
  mailSenderAddress: string;
  mailSenderName: string;
}

const AUTOMATION_TYPES = [
    { id: 'USER_VERIFY', label: 'Verificação de Conta', icon: '👤' },
    { id: 'ORDER_CONFIRM', label: 'Confirmação de Pedido', icon: '🛍️' },
    { id: 'ORDER_PAYMENT_CONFIRMED', label: 'Pagamento Confirmado', icon: '💰' },
    { id: 'PASSWORD_RESET', label: 'Troca de Senha', icon: '🔑' },
    { id: 'PASSWORD_CHANGE', label: 'Aviso de Senha Alterada', icon: '🛡️' },
    { id: 'NEWSLETTER_CONFIRM', label: 'Boas-vindas Newsletter', icon: '✨' },
    { id: 'ORDER_OUT_FOR_DELIVERY', label: 'Saiu para Entrega', icon: '🚚' },
    { id: 'ORDER_SHIPPED', label: 'Pedido Enviado', icon: '📦' },
    { id: 'PRODUCT_PRICE_DROP', label: 'Alerta de Preço', icon: '🏷️' },
    { id: 'ORDER_DELIVERED', label: 'Pedido Entregue', icon: '✅' },
    { id: 'ORDER_CANCELLED', label: 'Pedido Cancelado', icon: '❌' },
    { id: 'PAYMENT_REJECTED', label: 'Pagamento Rejeitado', icon: '💳' },
    { id: 'CRM_REPLY', label: 'Resposta de Suporte', icon: '💬' },
    { id: 'BLOG_COMMENT_REPLY', label: 'Resposta a Comentário', icon: '✍️' },
    { id: 'AFFILIATE_INVITE', label: 'Convite p/ Afiliado', icon: '🤝' },
    { id: 'CAMPAIGN', label: 'Campanha Manual', icon: '🚀' },
    { id: 'ADMIN_NEW_CONTACT', label: 'Novo Contato (Admin)', icon: '📧', isStaff: true },
    { id: 'STAFF_ORDER_PLACED', label: 'Equipe: Novo Pedido', icon: '👥', isStaff: true },
    { id: 'STAFF_ORDER_CANCELLED', label: 'Equipe: Pedido Cancelado', icon: '🚫', isStaff: true },
    { id: 'STAFF_BLOG_COMMENT', label: 'Equipe: Novo Comentário', icon: '💬', isStaff: true },
    { id: 'STAFF_PRODUCT_REVIEW', label: 'Equipe: Nova Avaliação', icon: '⭐', isStaff: true },
    { id: 'STAFF_ORDER_PAYMENT_CONFIRMED', label: 'Equipe: Pagamento Confirmado', icon: '🛒', isStaff: true },
    { id: 'STAFF_ORDER_SHIPPED', label: 'Equipe: Pedido Enviado', icon: '📬', isStaff: true },
    { id: 'STAFF_ORDER_OUT_FOR_DELIVERY', label: 'Equipe: Saiu p/ Entrega', icon: '🚚', isStaff: true },
    { id: 'STAFF_ORDER_DELIVERED', label: 'Equipe: Pedido Entregue', icon: '✅', isStaff: true }
];

const DEFAULT_TEMPLATES: Record<string, { subject: string, content: string }> = {
    USER_VERIFY: {
        subject: 'Seu código de verificação: {{{code}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Olá, {{{name}}}!</h2>
                <p>Use o código abaixo para verificar seu cadastro no Ateliê:</p>
                <div style="background: #f7f7f4; padding: 20px; border-radius: 12px; text-align: center; margin: 20px 0;">
                    <h1 style="letter-spacing: 8px; color: #C9A24D; margin: 0;">{{{code}}}</h1>
                </div>
                <p style="font-size: 12px; color: #777;">O código expira em 15 minutos.</p>
            </div>
        `
    },
    ORDER_CONFIRM: {
        subject: 'Pedido Recebido! - {{{product_name}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Obrigado pelo seu pedido, {{{customer_name}}}!</h2>
                <p>Recebemos seu pedido do produto <strong>{{{product_name}}}</strong> e ele já está sendo processado.</p>
                <p>Assim que o pagamento for confirmado, iniciaremos a preparação com todo carinho.</p>
                <div style="margin-top: 30px; border-top: 1px solid #eee; pt: 20px;">
                    <p style="font-size: 12px; color: #777;">Acompanhe o status na sua área do cliente.</p>
                </div>
            </div>
        `
    },
    ORDER_PAYMENT_CONFIRMED: {
        subject: 'Pagamento Confirmado! - {{{product_name}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Seu pagamento foi confirmado, {{{customer_name}}}!</h2>
                <p>O pagamento do produto <strong>{{{product_name}}}</strong> foi processado com sucesso.</p>
                <p>Já estamos preparando sua encomenda para o envio!</p>
                <div style="margin-top: 30px; border-top: 1px solid #eee; pt: 20px;">
                    <p style="font-size: 12px; color: #777;">Você receberá um novo aviso assim que o objeto for postado.</p>
                </div>
            </div>
        `
    },
    PASSWORD_RESET: {
        subject: 'Recuperação de Senha - Ateliê Filhos de Aruanda',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Olá, {{{name}}}!</h2>
                <p>Recebemos uma solicitação para redefinir a senha da sua conta.</p>
                <p>Clique no botão abaixo para escolher uma nova senha:</p>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="{{{reset_link}}}" style="background: #C9A24D; color: white; padding: 12px 24px; text-decoration: none; border-radius: 8px; font-weight: bold;">REDEFINIR MINHA SENHA</a>
                </div>
                <p style="font-size: 12px; color: #777;">Se você não solicitou isso, pode ignorar este e-mail.</p>
            </div>
        `
    },
    PASSWORD_CHANGE: {
        subject: 'Segurança: Sua senha foi alterada com sucesso',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Aviso de Segurança</h2>
                <p>Olá, {{{name}}}! Informamos que a senha da sua conta foi alterada recentemente.</p>
                <p>Se foi você quem fez a alteração, não é necessário agir.</p>
                <p style="background: #fff5f5; padding: 15px; border-radius: 8px; border-left: 4px solid #f56565; color: #c53030;">
                    Caso não tenha solicitado esta mudança, entre em contato imediatamente com nosso suporte.
                </p>
            </div>
        `
    },
    ORDER_OUT_FOR_DELIVERY: {
        subject: 'Seu pedido está saindo para entrega! 🚚',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Ótimas notícias, {{{customer_name}}}!</h2>
                <p>Seu pedido <strong>#{{{order_id}}}</strong> está saindo para entrega e deve chegar em breve.</p>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="{{{tracking_url}}}" style="background: #0f2A44; color: white; padding: 12px 24px; text-decoration: none; border-radius: 8px; font-weight: bold;">ACOMPANHAR ENTREGA</a>
                </div>
            </div>
        `
    },
    ORDER_SHIPPED: {
        subject: 'Pedido Enviado: #{{{order_id}}} 📦',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Oba! Seu pedido já está a caminho!</h2>
                <p>Olá, {{{customer_name}}}. Passamos para avisar que o seu pedido <strong>#{{{order_id}}}</strong> foi postado.</p>
                <p>Você pode acompanhar o trajeto clicando no link abaixo:</p>
                <p>Código/Rastreio: <strong>{{{tracking_url}}}</strong></p>
            </div>
        `
    },
    PRODUCT_PRICE_DROP: {
        subject: 'O preço baixou! {{{product_name}}} com {{{discount_percentage}}}% OFF',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #C9A24D;">Uma oferta que você vai amar!</h2>
                <p>Olá! O produto que você favoritou, <strong>{{{product_name}}}</strong>, acabou de baixar de preço!</p>
                <div style="text-align: center; margin: 30px 0;">
                    <p style="text-decoration: line-through; color: #999; margin: 0;">De: R$ {{{old_price}}}</p>
                    <p style="font-size: 24px; font-weight: bold; color: #C9A24D; margin: 5px 0;">Por: R$ {{{new_price}}}</p>
                    <a href="{{{product_link}}}" style="background: #0f2A44; color: white; padding: 12px 24px; text-decoration: none; border-radius: 8px; font-weight: bold; display: inline-block; margin-top: 15px;">APROVEITAR AGORA</a>
                </div>
            </div>
        `
    },
    NEWSLETTER_CONFIRM: {
        subject: '✨ Bem-vindo ao Ateliê Filhos de Aruanda!',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Seja muito bem-vindo(a)!</h2>
                <p>É uma alegria ter você em nossa lista de novidades.</p>
                <p>A partir de agora, você receberá em primeira mão:</p>
                <ul style="color: #555;">
                    <li>Lançamentos exclusivos de guias e ferramentas</li>
                    <li>Cupons de desconto para assinantes</li>
                    <li>Conteúdos sobre espiritualidade e arte</li>
                </ul>
                <p>Fique de olho na sua caixa de entrada!</p>
            </div>
        `
    },
    ORDER_DELIVERED: {
        subject: 'Pedido Entregue: #{{{order_id}}} ✅',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Seu pedido chegou!</h2>
                <p>Olá, {{{customer_name}}}. Informamos que seu pedido <strong>#{{{order_id}}}</strong> foi entregue.</p>
                <p>Esperamos que você ame cada detalhe. Se puder, nos conte o que achou nas redes sociais!</p>
            </div>
        `
    },
    ORDER_CANCELLED: {
        subject: 'Pedido Cancelado: #{{{order_id}}} ❌',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Aviso de Cancelamento</h2>
                <p>Olá, {{{customer_name}}}. Informamos que o seu pedido <strong>#{{{order_id}}}</strong> foi cancelado.</p>
                <p><strong>Motivo:</strong> {{{reason}}}</p>
                <p>Se tiver dúvidas, entre em contato com nosso suporte.</p>
            </div>
        `
    },
    PAYMENT_REJECTED: {
        subject: 'Problema com o Pagamento: Pedido #{{{order_id}}} 💳',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Ops! Tivemos um problema com seu pagamento</h2>
                <p>Olá, {{{customer_name}}}. Informamos que houve um problema no processamento do pagamento do seu pedido <strong>#{{{order_id}}}</strong>.</p>
                <div style="background: #fff5f5; padding: 15px; border-radius: 8px; border-left: 4px solid #f56565; color: #c53030; margin: 20px 0;">
                    <strong>Status:</strong> {{{status_message}}}
                </div>
                <p>Mas não se preocupe, seu pedido ainda está reservado! Você pode tentar realizar o pagamento novamente clicando no botão abaixo:</p>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="{{{checkout_link}}}" style="background: #C9A24D; color: white; padding: 12px 24px; text-decoration: none; border-radius: 8px; font-weight: bold; display: inline-block;">TENTAR NOVAMENTE</a>
                </div>
                <p style="font-size: 12px; color: #777;">Se precisar de ajuda, responda a este e-mail ou entre em contato com nosso suporte.</p>
            </div>
        `
    },
    CRM_REPLY: {
        subject: 'Resposta ao seu contato: {{{subject}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Olá, {{{customer_name}}}!</h2>
                <p>Temos uma resposta para a sua mensagem sobre: <strong>{{{subject}}}</strong></p>
                <div style="background: #fdfaf3; padding: 20px; border-radius: 12px; border: 1px solid #eee; margin: 20px 0;">
                    <p style="font-style: italic;">“{{{reply_content}}}”</p>
                </div>
                <p>Qualquer outra dúvida, estamos à disposição!</p>
            </div>
        `
    },
    CAMPAIGN: {
        subject: 'Novidade especial do Ateliê Filhos de Aruanda!',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Temos algo novo para você!</h2>
                <p>Olá! Passamos para compartilhar as últimas novidades e ofertas especiais do nosso Ateliê.</p>
                <div style="background: #fdfaf3; padding: 20px; border-radius: 12px; border: 1px dashed #C9A24D; margin: 20px 0;">
                    <p style="text-align: center; font-style: italic;">Escreva sua mensagem de campanha aqui...</p>
                </div>
                <p>Clique no botão abaixo para conferir tudo:</p>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="https://AtelieFilhosDeAruanda-.com.br" style="background: #0f2A44; color: white; padding: 12px 24px; text-decoration: none; border-radius: 8px; font-weight: bold; display: inline-block;">VER NO SITE</a>
                </div>
            </div>
        `
    },
    BLOG_COMMENT_REPLY: {
        subject: 'Seu comentário no Blog foi respondido! ✍️',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Olá! Seu comentário recebeu uma resposta.</h2>
                <p>Ficamos felizes com sua interação em nosso blog. Confira o que responderam:</p>
                <div style="background: #f7f7f4; padding: 20px; border-radius: 12px; border: 1px solid #eee; margin: 20px 0;">
                    <p style="font-style: italic; color: #555;">“{{{reply_content}}}”</p>
                </div>
                <div style="text-align: center; margin: 30px 0;">
                    <a href="{{{post_link}}}" style="background: #C9A24D; color: white; padding: 12px 24px; text-decoration: none; border-radius: 8px; font-weight: bold;">VER NO BLOG</a>
                </div>
            </div>
        `
    },
    AFFILIATE_INVITE: {
        subject: 'Convite Especial: Seja um Afiliado do Ateliê! 🤝',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Olá, {{{name}}}!</h2>
                <p>Você foi convidado para participar do nosso programa de parceiros exclusivos.</p>
                <p>Como afiliado, você terá acesso a cupons personalizados e comissões especiais em cada venda.</p>
                <div style="background: #fdfaf3; padding: 20px; border-radius: 12px; border: 1px solid #C9A24D; text-align: center; margin: 30px 0;">
                    <p>Clique no link abaixo para ativar sua conta e começar agora:</p>
                    <a href="{{{invite_link}}}" style="background: #0f2A44; color: white; padding: 12px 24px; text-decoration: none; border-radius: 8px; font-weight: bold; display: inline-block; margin-top: 10px;">ATIVAR MINHA CONTA</a>
                </div>
            </div>
        `
    },
    ADMIN_NEW_CONTACT: {
        subject: '🔔 Nova Mensagem de Contato: {{{subject}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #e53e3e;">Nova Mensagem Recebida</h2>
                <p>Um novo contato foi enviado pelo formulário do site:</p>
                <div style="background: #f7fafc; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0;">
                    <p><strong>Nome:</strong> {{{name}}}</p>
                    <p><strong>E-mail:</strong> {{{email}}}</p>
                    <p><strong>Assunto:</strong> {{{subject}}}</p>
                    <hr style="border: 0; border-top: 1px solid #edf2f7; margin: 15px 0;" />
                    <p><strong>Mensagem:</strong></p>
                    <p>{{{message}}}</p>
                </div>
            </div>
        `
    },
    STAFF_ORDER_PLACED: {
        subject: '🆕 Novo Pedido: #{{{order_id}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Novo Pedido Recebido</h2>
                <p>Um novo pedido foi realizado no site e está aguardando processamento.</p>
                <div style="background: #f7fafc; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0;">
                    <p><strong>Pedido:</strong> #{{{order_id}}}</p>
                    <p><strong>Cliente:</strong> {{{customer_name}}}</p>
                    <p><strong>Valor Total:</strong> {{{total_amount}}}</p>
                </div>
                <p style="font-size: 12px; color: #777;">Acesse o dashboard para ver os detalhes completos do pedido.</p>
            </div>
        `
    },
    STAFF_ORDER_CANCELLED: {
        subject: '🚫 Pedido Cancelado: #{{{order_id}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #e53e3e;">Pedido Cancelado</h2>
                <p>O pedido abaixo foi cancelado:</p>
                <div style="background: #fff5f5; padding: 20px; border-radius: 8px; border: 1px solid #fed7d7;">
                    <p><strong>Pedido:</strong> #{{{order_id}}}</p>
                    <p><strong>Cliente:</strong> {{{customer_name}}}</p>
                    <p><strong>Valor:</strong> {{{total_amount}}}</p>
                    <p><strong>Motivo:</strong> {{{reason}}}</p>
                </div>
            </div>
        `
    },
    STAFF_ORDER_PAYMENT_CONFIRMED: {
        subject: '💰 Pagamento Confirmado - Pedido #{{{order_id}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #38a169;">Pagamento Confirmado</h2>
                <p>O pagamento do pedido abaixo foi confirmado:</p>
                <div style="background: #f0fff4; padding: 20px; border-radius: 8px; border: 1px solid #c6f6d5;">
                    <p><strong>Pedido:</strong> #{{{order_id}}}</p>
                    <p><strong>Cliente:</strong> {{{customer_name}}}</p>
                    <p><strong>Valor Pago:</strong> {{{total_amount}}}</p>
                </div>
                <p style="font-size: 12px; color: #777;">O pedido já pode ser separado para envio.</p>
            </div>
        `
    },
    STAFF_ORDER_SHIPPED: {
        subject: '📦 Pedido Enviado: #{{{order_id}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Pedido Enviado</h2>
                <p>O pedido abaixo foi postado e está a caminho do cliente:</p>
                <div style="background: #f7fafc; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0;">
                    <p><strong>Pedido:</strong> #{{{order_id}}}</p>
                    <p><strong>Cliente:</strong> {{{customer_name}}}</p>
                    <p><strong>Código de Rastreio:</strong> {{{tracking_code}}}</p>
                </div>
            </div>
        `
    },
    STAFF_ORDER_OUT_FOR_DELIVERY: {
        subject: '🚚 Saiu para Entrega: #{{{order_id}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Pedido Saiu para Entrega</h2>
                <p>O pedido abaixo saiu para entrega ao cliente:</p>
                <div style="background: #f7fafc; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0;">
                    <p><strong>Pedido:</strong> #{{{order_id}}}</p>
                    <p><strong>Cliente:</strong> {{{customer_name}}}</p>
                </div>
            </div>
        `
    },
    STAFF_ORDER_DELIVERED: {
        subject: '✅ Pedido Entregue: #{{{order_id}}}',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #38a169;">Pedido Entregue</h2>
                <p>O cliente recebeu o pedido abaixo:</p>
                <div style="background: #f0fff4; padding: 20px; border-radius: 8px; border: 1px solid #c6f6d5;">
                    <p><strong>Pedido:</strong> #{{{order_id}}}</p>
                    <p><strong>Cliente:</strong> {{{customer_name}}}</p>
                </div>
            </div>
        `
    },
    STAFF_BLOG_COMMENT: {
        subject: '💬 Novo Comentário no Blog',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Novo Comentário no Blog</h2>
                <p>Um novo comentário foi publicado no blog e precisa de moderação:</p>
                <div style="background: #f7fafc; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0;">
                    <p><strong>Autor:</strong> {{{author}}}</p>
                    <p><strong>Post:</strong> {{{post_title}}}</p>
                    <hr style="border: 0; border-top: 1px solid #edf2f7; margin: 15px 0;" />
                    <p><em>{{{comment_content}}}</em></p>
                </div>
                <p style="font-size: 12px; color: #777;">Acesse o dashboard para moderar este comentário.</p>
            </div>
        `
    },
    STAFF_PRODUCT_REVIEW: {
        subject: '⭐ Nova Avaliação de Produto',
        content: `
            <div style="font-family: Arial, sans-serif; color: #333; padding: 20px;">
                <h2 style="color: #0f2A44;">Nova Avaliação Recebida</h2>
                <p>Um cliente avaliou um produto:</p>
                <div style="background: #f7fafc; padding: 20px; border-radius: 8px; border: 1px solid #e2e8f0;">
                    <p><strong>Produto:</strong> {{{product_name}}}</p>
                    <p><strong>Avaliação:</strong> {{{rating}}}/5 estrelas</p>
                    <hr style="border: 0; border-top: 1px solid #edf2f7; margin: 15px 0;" />
                    <p><em>{{{review_comment}}}</em></p>
                </div>
            </div>
        `
    }
};

const SMTP_PROVIDERS = [
  { name: 'Gmail', host: 'smtp.gmail.com', port: 587 },
  { name: 'Outlook', host: 'smtp-mail.outlook.com', port: 587 },
  { name: 'SendGrid', host: 'smtp.sendgrid.net', port: 587 },
  { name: 'Mailgun', host: 'smtp.mailgun.org', port: 587 },
  { name: 'AWS SES', host: 'email-smtp.us-east-1.amazonaws.com', port: 587 },
  { name: 'Mailtrap', host: 'sandbox.smtp.mailtrap.io', port: 2525 },
  { name: 'Personalizado', host: '', port: 587 }
];

import { getImageUrl } from '../../utils/imageUtils';

export default function EmailMarketingHub() {
    const [activeTab, setActiveTab] = useState<'analytics' | 'design' | 'config'>('analytics');
    const [activeDesignSubTab, setActiveDesignSubTab] = useState<'templates' | 'signatures' | 'campaigns' | 'automations'>('templates');

    // --- State: Analytics ---
    const [metrics, setMetrics] = useState<EmailMetric>({ totalSent: 0, failed: 0, pending: 0, verifiedUsers: 0, totalNewsletter: 0 });
    const [queue, setQueue] = useState<EmailQueued[]>([]);
    const [loadingAnalytics, setLoadingAnalytics] = useState(true);
    const [queueFilter, setQueueFilter] = useState<string>('ALL');

    // --- State: Design (Templates) ---
    const [templates, setTemplates] = useState<EmailTemplate[]>([]);
    const [signatures, setSignatures] = useState<Signature[]>([]);
    const [editingTemplate, setEditingTemplate] = useState<EmailTemplate | null>(null);
    const [isSavingTemplate, setIsSavingTemplate] = useState(false);
    const [isCreatingTemplate, setIsCreatingTemplate] = useState(false);
    const [newTemplate, setNewTemplate] = useState({
        name: '',
        automationType: '',
        subject: '',
        content: '',
        signatureId: null as string | null,
        active: true
    });

    // --- State: Campaigns ---
    const [campaigns, setCampaigns] = useState<EmailCampaign[]>([]);
    const [isCreatingCampaign, setIsCreatingCampaign] = useState(false);
    const [isSavingCampaign, setIsSavingCampaign] = useState(false);
    const [newCampaign, setNewCampaign] = useState<EmailCampaign>({
        name: '',
        subject: '',
        content: '',
        status: 'PENDING',
        totalRecipients: 0,
        sentCount: 0,
        audience: 'NEWSLETTER_SUBSCRIBERS',
        signatureId: null
    });

    // --- State: Design (Signatures) ---
    const [isSavingSignature, setIsSavingSignature] = useState(false);
    const [isUploading, setIsUploading] = useState(false);
    const [uploadProgress, setUploadProgress] = useState(0);
    // Upload diferido (mesmo padrão do ProductForm): segura o File no estado e só
    // sobe pro storage no momento do save da assinatura, evitando mídia órfã caso
    // o usuário troque a logo e nunca clique em salvar.
    const [pendingLogoFile, setPendingLogoFile] = useState<File | null>(null);
    const [pendingLogoPreview, setPendingLogoPreview] = useState<string | null>(null);
    const [selectedSignatureId, setSelectedSignatureId] = useState<string | null>(null);
    const [signatureForm, setSignatureForm] = useState<Signature>({
        name: 'Assinatura Principal',
        ownerName: '',
        role: 'Direção',
        storeName: 'Ateliê Filhos de Aruanda',
        whatsapp: '',
        email: '',
        storeUrl: 'https://www.atelie.com.br',
        logoUrl: '',
        motto: 'Arte e Espiritualidade guiando nossos caminhos.'
    });

// --- State: Config (SMTP) ---
const [smtpConfig, setSmtpConfig] = useState<SMTPConfig>({
  id: '',
  mailHost: '',
  mailPort: 587,
  mailSenderAddress: '',
  mailSenderName: ''
});
    const [isSavingSMTP, setIsSavingSMTP] = useState(false);

    // --- State: Template Preview ---
    const [showPreview, setShowPreview] = useState(false);
    const [previewHtml, setPreviewHtml] = useState<string>('');
    const [isLoadingPreview, setIsLoadingPreview] = useState(false);

    // --- Utils ---
    const formatPhone = (value: string) => {
        if (!value) return value;
        const phone = value.replace(/\D/g, '');
        if (phone.length <= 10) {
            return phone.replace(/(\d{2})(\d{4})(\d{4})/, '($1) $2-$3');
        }
        return phone.replace(/(\d{2})(\d{5})(\d{4})/, '($1) $2-$3');
    };

    // --- Effects: Data Loading ---


    // --- Logic: Analytics ---
const loadAnalytics = useCallback(async (showLoading = true) => {
    if (showLoading) setLoadingAnalytics(true);
    try {
      const [metricsRes, queueRes] = await Promise.all([
        api.get('/marketing/metrics'),
        api.get<{ content: EmailQueued[] }>('/marketing/email-queue')
      ]);
      const rawMetrics = metricsRes.data;
      const queueContent = queueRes.data.content || [];
      setMetrics({
        totalSent: rawMetrics.emailsSent || 0,
        failed: queueContent.filter((_event: EmailQueued) => _event.status === 'FAILED').length,
        pending: queueContent.filter((_event: EmailQueued) => _event.status === 'PENDING').length,
        verifiedUsers: rawMetrics.verifiedUsers || 0,
        totalNewsletter: rawMetrics.totalNewsletter || 0
      });
      setQueue(queueContent.reverse());
    } catch (error) {
      console.error('Error loading analytics:', error);
    } finally {
      setLoadingAnalytics(false);
    }
  }, []);

    const handleRetryEmail = async (id: string) => {
        try {
            await api.post(`/marketing/email-queue/${id}/retries`);
            loadAnalytics(false);
        } catch (error) {
            console.error('Error retrying email:', error);
        }
    };

    const handleRetryAllFailed = async () => {
        if (!confirm('Deseja reenviar todos os e-mails com falha?')) return;
        try {
            await api.post('/marketing/email-queue/retry-failed');
            loadAnalytics(false);
        } catch (error) {
            console.error('Error retrying failed emails:', error);
        }
    };

    const handleDeleteEmail = async (id: string) => {
        if (!confirm('Deseja remover este e-mail da fila permanentemente?')) return;
        try {
            await api.delete(`/marketing/email-queue/${id}`);
            loadAnalytics(false);
        } catch (error) {
            console.error('Error deleting email:', error);
        }
    };

// --- Logic: Design (Templates) ---
  const loadDesignData = useCallback(async () => {
    try {
      const [templatesRes, signaturesRes] = await Promise.all([
        api.get<{ content: EmailTemplate[] }>('/marketing/email-templates'),
        api.get<{ content: Signature[] }>('/marketing/signatures')
      ]);

const templatesContent = templatesRes.data.content || [];
    const signaturesContent = signaturesRes.data.content || [];

    // Normalizar templates para evitar warnings de valor null em inputs controlados
    const normalizedTemplates: EmailTemplate[] = templatesContent.map((_template) => ({
      id: _template.id!,
      name: _template.name || '',
      subject: _template.subject || '',
      content: _template.content || '',
      automationType: _template.automationType || '',
      signatureId: _template.signatureId || null,
      active: _template.active ?? true
    }));

    // Normalizar assinaturas
    const normalizedSignatures: Signature[] = signaturesContent.map((_signature) => ({
      id: _signature.id!,
      name: _signature.name || '',
      ownerName: _signature.ownerName || '',
      role: _signature.role || '',
      storeName: _signature.storeName || '',
      whatsapp: _signature.whatsapp || '',
      email: _signature.email || '',
      storeUrl: _signature.storeUrl || '',
      logoUrl: _signature.logoUrl || '',
      motto: _signature.motto || ''
    }));

    setTemplates(normalizedTemplates);
    setSignatures(normalizedSignatures);

            // Usa updater funcional para checar selectedSignatureId atual sem precisar
            // dele no array de deps — evitar dep instável que reidentifica o callback
            // e provoca chamadas duplicadas ao /marketing/email-templates e /marketing/signatures.
            if (normalizedSignatures.length > 0) {
                setSelectedSignatureId(prevSelected => {
                    if (!prevSelected) {
                        setSignatureForm(normalizedSignatures[0]);
                        return normalizedSignatures[0].id || null;
                    }
                    return prevSelected;
                });
            }
        } catch (error) {
            console.error('Error loading design data:', error);
        }
    }, []);

    const handleSaveTemplate = async () => {
        if (!editingTemplate) return;
        setIsSavingTemplate(true);
        try {
            await api.put(`/marketing/email-templates/${editingTemplate.id}`, editingTemplate);
            setTemplates(prev => prev.map(_template => _template.id === editingTemplate.id ? editingTemplate : _template));
            setEditingTemplate(null);
            alert('Template salvo com sucesso!');
        } catch (error: unknown) {
            const axiosError = error as { response?: { data?: { detail?: string; message?: string } } };
            console.error('Error saving template:', axiosError.response?.data || error);
            alert(`Erro ao salvar template: ${axiosError.response?.data?.detail || axiosError.response?.data?.message || 'Erro desconhecido'}`);
        } finally {
            setIsSavingTemplate(false);
        }
    };

    const loadPreview = async () => {
        if (!editingTemplate) return;
        setIsLoadingPreview(true);
        setShowPreview(true);
        try {
            const response = await api.get(`/marketing/email-templates/${editingTemplate.id}/preview`, {
                responseType: 'text'
            });
            setPreviewHtml(response.data);
        } catch (error) {
            console.error('Error loading preview:', error);
            alert('Erro ao carregar preview.');
            setShowPreview(false);
        } finally {
            setIsLoadingPreview(false);
        }
    };

    const handleCreateTemplate = async (event: React.FormEvent) => {
        event.preventDefault();

        if (!newTemplate.automationType) {
            alert('Por favor, selecione um Tipo de Automação');
            return;
        }

        setIsSavingTemplate(true);
        const payload = {
            ...newTemplate,
            signatureId: newTemplate.signatureId || null
        };
        try {
            const response = await api.post('/marketing/email-templates', payload);
            setTemplates(prev => [...prev, response.data]);
            setIsCreatingTemplate(false);
            setNewTemplate({ name: '', automationType: '', subject: '', content: '', signatureId: null, active: true });
            alert('Template criado com sucesso!');
        } catch (error: unknown) {
            const axiosError = error as { response?: { data?: { detail?: string; message?: string } } };
            console.error('Error creating template:', axiosError.response?.data || error);
            alert(`Erro ao criar template: ${axiosError.response?.data?.detail || axiosError.response?.data?.message || 'Erro do servidor'}`);
        } finally {
            setIsSavingTemplate(false);
        }
    };

    const handleDeleteTemplate = async (id: string) => {
        if (!confirm('Excluir este template permanentemente?')) return;
        try {
            await api.delete(`/marketing/email-templates/${id}`);
            setTemplates(prev => prev.filter(_template => _template.id !== id));
            if (editingTemplate?.id === id) setEditingTemplate(null);
        } catch (error) {
            console.error('Error deleting template:', error);
        }
    };

    /**
     * Associa um template existente a um gatilho de automação.
     * Espera: id do template alvo (vazio = nenhum) e id do gatilho (USER_VERIFY, etc).
     * Retorna: void. Faz PUT no template alvo trocando seu automationType para o
     * gatilho informado e recarrega a lista. Se o template alvo já é o atual do
     * gatilho, ignora silenciosamente.
     */
    const handleAssignTemplateToTrigger = async (templateId: string, triggerId: string) => {
        if (!templateId) return;
        const target = templates.find(_template => _template.id === templateId);
        if (!target || target.automationType === triggerId) return;

        try {
            const payload = { ...target, automationType: triggerId };
            await api.put(`/marketing/email-templates/${templateId}`, payload);
            setTemplates(prev => prev.map(_template =>
                _template.id === templateId ? { ..._template, automationType: triggerId } : _template
            ));
        } catch (error: unknown) {
            const axiosError = error as { response?: { data?: { detail?: string; message?: string } } };
            console.error('Error assigning template to trigger:', axiosError.response?.data || error);
            alert(`Erro ao associar template: ${axiosError.response?.data?.detail || axiosError.response?.data?.message || 'Erro desconhecido'}`);
        }
    };

    // --- Logic: Campaigns ---
const loadCampaigns = useCallback(async () => {
    try {
      const response = await api.get<{ content: EmailCampaign[] }>('/marketing/campaigns');
      const campaignsContent = response.data.content || [];
      // Normalizar campanhas para garantir que estados controlados não recebam null
      const normalizedCampaigns: EmailCampaign[] = campaignsContent.map((_campaign) => ({
        id: _campaign.id!,
        name: _campaign.name || '',
        subject: _campaign.subject || '',
        content: _campaign.content || '',
        audience: _campaign.audience || '',
        status: _campaign.status ?? 'PENDING',
        signatureId: _campaign.signatureId || null,
        totalRecipients: _campaign.totalRecipients || 0,
        sentCount: _campaign.sentCount || 0
      }));
      setCampaigns(normalizedCampaigns);
    } catch (error) {
      console.error('Error loading campaigns:', error);
    }
  }, []);

    const handleCreateCampaign = async (event: React.FormEvent) => {
        event.preventDefault();
        setIsSavingCampaign(true);
        try {
            if (newCampaign.id) {
                await api.put(`/marketing/campaigns/${newCampaign.id}`, newCampaign);
            } else {
                await api.post('/marketing/campaigns', newCampaign);
            }
            loadCampaigns();
            setIsCreatingCampaign(false);
            setNewCampaign({ name: '', subject: '', content: '', status: 'PENDING', totalRecipients: 0, sentCount: 0, audience: 'NEWSLETTER_SUBSCRIBERS', signatureId: null });
            alert(newCampaign.id ? 'Campanha atualizada!' : 'Campanha criada com sucesso!');
        } catch (error: unknown) {
            const axiosError = error as { response?: { data?: { detail?: string; message?: string } } };
            console.error('Error saving campaign:', axiosError.response?.data || error);
            alert(`Erro ao salvar campaign: ${axiosError.response?.data?.detail || axiosError.response?.data?.message || 'Erro interno'}`);
        } finally {
            setIsSavingCampaign(false);
        }
    };

    const handleEditCampaign = (campaign: EmailCampaign) => {
        if (campaign.status !== 'PENDING') {
            alert('Apenas campanhas em rascunho (PENDING) podem ser editadas.');
            return;
        }
        setNewCampaign(campaign);
        setIsCreatingCampaign(true);
    };

    const handleCancelCampaign = async (id: string) => {
        if (!confirm('Deseja interromper o envio desta campanha?')) return;
        try {
            await api.patch(`/marketing/campaigns/${id}/status`, { action: 'CANCEL' });
            loadCampaigns();
            alert('Envio interrompido.');
        } catch (error) {
            console.error('Error cancelling campaign:', error);
            alert('Erro ao cancelar campanha.');
        }
    };

    const handleStartCampaign = async (id: string) => {
        if (!confirm('Deseja enviar esta campanha agora? Essa ação disparará os emails imediatamente para todos os contatos do público alvo selecionado.')) return;
        try {
            await api.patch(`/marketing/campaigns/${id}/status`, { action: 'START' });
            loadCampaigns();
            alert('Campanha iniciada com sucesso! Você pode acompanhar o progresso na aba "Monitoramento".');
        } catch (error) {
            console.error('Error starting campaign:', error);
            alert('Erro ao iniciar a campanha.');
        }
    };

    const handleDeleteCampaign = async (id: string) => {
        if (!confirm('Excluir esta campanha? Histórico de envios será mantido nos relatórios, porém o registro da campanha será apagado.')) return;
        try {
            await api.delete(`/marketing/campaigns/${id}`);
            loadCampaigns();
        } catch (error) {
            console.error('Error deleting campaign:', error);
        }
    };

    // --- Logic: Design (Signatures) ---
    const clearPendingLogo = () => {
        if (pendingLogoPreview) URL.revokeObjectURL(pendingLogoPreview);
        setPendingLogoFile(null);
        setPendingLogoPreview(null);
    };

    const handleSelectSignature = (_signature: Signature) => {
        clearPendingLogo();
        setSelectedSignatureId(_signature.id || null);
        setSignatureForm(_signature);
    };

    const handleNewSignature = () => {
        clearPendingLogo();
        setSelectedSignatureId(null);
        setSignatureForm({
            name: 'Nova Assinatura',
            ownerName: '',
            role: 'Direção',
            storeName: 'Ateliê Filhos de Aruanda',
            whatsapp: '',
            email: '',
            storeUrl: 'https://www.atelie.com.br',
            logoUrl: '',
            motto: ''
        });
    }

    /**
     * Salva a assinatura. Se houver logo pendente, faz upload primeiro e só
     * então envia o POST/PUT — espelhando o padrão do ProductForm. Evita que
     * uma mídia seja persistida no storage quando o save da assinatura falha
     * ou nunca acontece (usuário troca a logo e sai da tela sem salvar).
     * Espera: evento de submit do form. Retorna: void.
     */
    const handleSaveSignature = async (event: React.FormEvent) => {
        event.preventDefault();
        setIsSavingSignature(true);
        let finalLogoUrl = signatureForm.logoUrl;
        try {
            if (pendingLogoFile) {
                setIsUploading(true);
                setUploadProgress(0);
                const response = await MediaService.upload(pendingLogoFile, (_progress) => setUploadProgress(_progress));
                finalLogoUrl = response.url;
                setIsUploading(false);
                setUploadProgress(0);
            }

            const payload: Signature = { ...signatureForm, logoUrl: finalLogoUrl };
            if (selectedSignatureId) {
                await api.put(`/marketing/signatures/${selectedSignatureId}`, payload);
            } else {
                await api.post('/marketing/signatures', payload);
            }

            if (pendingLogoPreview) URL.revokeObjectURL(pendingLogoPreview);
            setPendingLogoFile(null);
            setPendingLogoPreview(null);
            loadDesignData();
            alert('Assinatura salva!');
        } catch (error: unknown) {
            const axiosError = error as { response?: { data?: { detail?: string; message?: string } } };
            console.error('Error saving signature:', axiosError.response?.data || error);
            alert(`Erro ao salvar assinatura: ${axiosError.response?.data?.detail || axiosError.response?.data?.message || 'Erro desconhecido'}`);
        } finally {
            setIsSavingSignature(false);
            setIsUploading(false);
            setUploadProgress(0);
        }
    };

    const handleDeleteSignature = async (id: string) => {
        if (!confirm('Deseja excluir esta assinatura?')) return;
        try {
            await api.delete(`/marketing/signatures/${id}`);
            loadDesignData();
            handleNewSignature();
        } catch (error) {
            console.error('Error deleting signature:', error);
        }
    };

    /**
     * Trata a seleção de uma nova imagem de logo. NÃO faz upload imediato —
     * apenas registra o File e gera um blob URL para preview. O upload real
     * acontece no handleSaveSignature, garantindo que arquivos descartados
     * (usuário troca e não salva) nunca cheguem ao storage.
     * Espera: evento de change do input file. Retorna: void.
     */
    const handleLogoUpload = (event: React.ChangeEvent<HTMLInputElement>) => {
        const file = event.target.files?.[0];
        if (!file) return;

        if (pendingLogoPreview) URL.revokeObjectURL(pendingLogoPreview);

        const previewUrl = URL.createObjectURL(file);
        setPendingLogoFile(file);
        setPendingLogoPreview(previewUrl);
        setSignatureForm(prev => ({ ...prev, logoUrl: previewUrl }));
    };


    const renderSignaturePreviewById = (signatureId: string | null) => {
        const _signature = signatures.find(_sig => _sig.id === signatureId);
        if (!_signature) return (
            <div className="p-4 bg-gray-50 border-2 border-dashed rounded-xl text-center text-gray-400 text-xs italic">
                Nenhuma assinatura selecionada para este template.
            </div>
        );

        const storeUrlLabel = _signature.storeUrl?.replace(/https?:\/\//, '').replace('www.', '') || '';

        return (
            <div className="bg-white border p-4 rounded-xl shadow-inner scale-90 origin-top">
                <table cellPadding="0" cellSpacing="0" border={0} style={{ fontFamily: 'Arial, sans-serif', color: '#1B2B42', width: '100%', maxWidth: '500px' }}>
                    <tbody>
                        <tr>
                            <td width="100" style={{ paddingRight: '15px', borderRight: '2px solid #D4AF37' }}>
                                <img src={getImageUrl(_signature.logoUrl)} alt="Logo" width="80" style={{ display: 'block', borderRadius: '50%', border: '1px solid #EBEBEB' }} />
                            </td>
                            <td style={{ paddingLeft: '15px' }}>
                                <h2 style={{ margin: '0 0 2px 0', color: '#1B2B42', fontSize: '16px', fontWeight: 'bold' }}>{_signature.ownerName}</h2>
                                <p style={{ margin: '0 0 8px 0', color: '#555555', fontSize: '12px' }}>
                                    {_signature.role} | <strong style={{ color: '#1B2B42' }}>{_signature.storeName}</strong>
                                </p>
                                <p style={{ margin: '0', fontSize: '11px', lineHeight: '1.4', color: '#333333' }}>
                                    <strong>WhatsApp:</strong> {_signature.whatsapp}<br />
                                    <strong>E-mail:</strong> {_signature.email}<br />
                                    <strong>Loja:</strong> <span style={{ color: '#D4AF37', fontWeight: 'bold' }}>{storeUrlLabel}</span>
                                </p>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        );
    };

    const renderSignaturePreview = () => {
        const storeUrlLabel = signatureForm.storeUrl?.replace(/https?:\/\//, '').replace('www.', '') || '';
        return (
            <div className="bg-white border p-8 rounded-xl shadow-inner min-h-[200px] flex items-center justify-center">
                <table cellPadding="0" cellSpacing="0" border={0} style={{ fontFamily: 'Arial, sans-serif', color: '#1B2B42', width: '100%', maxWidth: '500px' }}>
                    <tbody>
                        <tr>
                            <td width="130" style={{ paddingRight: '20px', borderRight: '2px solid #D4AF37' }}>
                                <img src={getImageUrl(signatureForm.logoUrl)} alt="Logo" width="110" style={{ display: 'block', borderRadius: '50%', border: '1px solid #EBEBEB' }} />
                            </td>
                            <td style={{ paddingLeft: '20px' }}>
                                <h2 style={{ margin: '0 0 4px 0', color: '#1B2B42', fontSize: '20px', fontWeight: 'bold' }}>{signatureForm.ownerName || '[Seu Nome]'}</h2>
                                <p style={{ margin: '0 0 12px 0', color: '#555555', fontSize: '14px' }}>
                                    {signatureForm.role} | <strong style={{ color: '#1B2B42' }}>{signatureForm.storeName}</strong>
                                </p>
                                <p style={{ margin: '0', fontSize: '13px', lineHeight: '1.6', color: '#333333' }}>
                                    <span style={{ color: '#D4AF37' }}>✦</span> <strong>WhatsApp:</strong> {signatureForm.whatsapp || '(00) 00000-0000'}<br />
                                    <span style={{ color: '#D4AF37' }}>✦</span> <strong>E-mail:</strong> <span style={{ color: '#1B2B42' }}>{signatureForm.email || 'contato@empresa.com'}</span><br />
                                    <span style={{ color: '#D4AF37' }}>✦</span> <strong>Loja:</strong> <span style={{ color: '#D4AF37', fontWeight: 'bold' }}>{storeUrlLabel || 'www.loja.com.br'}</span>
                                </p>
                            </td>
                        </tr>
                        <tr>
                            <td colSpan={2} style={{ paddingTop: '15px' }}>
                                <p style={{ margin: '0', fontSize: '12px', color: '#777777', fontStyle: 'italic', borderTop: '1px solid #EEEEEE', paddingTop: '8px' }}>
                                    {signatureForm.motto || 'Sua frase de efeito aqui.'}
                                </p>
                            </td>
                        </tr>
                    </tbody>
                </table>
            </div>
        );
    };

// --- Logic: Config (SMTP) ---
const loadSMTPConfigs = useCallback(async () => {
  try {
    const response = await api.get('/marketing/email-settings');
    if (response.data) {
      const normalized = {
        ...response.data,
        mailHost: response.data.mailHost || '',
        mailSenderAddress: response.data.mailSenderAddress || '',
        mailSenderName: response.data.mailSenderName || ''
      };
      setSmtpConfig(normalized);
    }
  } catch (error) {
    console.error('Error loading SMTP configs:', error);
  }
}, []);

const handleApplyProvider = (provider: typeof SMTP_PROVIDERS[0]) => {
  if (provider.name === 'Personalizado') {
    setSmtpConfig(prev => ({ ...prev, mailHost: '', mailPort: 587 }));
  } else {
    setSmtpConfig(prev => ({ ...prev, mailHost: provider.host, mailPort: provider.port }));
  }
};

    const handleSaveSMTP = async (event: React.FormEvent) => {
        event.preventDefault();
        setIsSavingSMTP(true);
        try {
            await api.post('/marketing/email-settings', smtpConfig);
            alert('Configurações SMTP salvas!');
        } catch (error) {
            console.error('Error saving SMTP settings:', error);
            alert('Erro ao salvar SMTP.');
        } finally {
            setIsSavingSMTP(false);
        }
    };

    // --- Helper UI ---
    const getStatusIcon = (status: string) => {
        switch (status) {
            case 'SENT': return <CheckCircle className="w-4 h-4 text-green-500" />;
            case 'FAILED': return <AlertCircle className="w-4 h-4 text-red-500" />;
            case 'PENDING': return <Clock className="w-4 h-4 text-amber-500" />;
            default: return <Mail className="w-4 h-4 text-gray-400" />;
        }
    };

    const filteredQueue = queue.filter(_event => queueFilter === 'ALL' || _event.status === queueFilter);

    // --- Effects: Data Loading ---
    useEffect(() => {
        if (activeTab === 'analytics') loadAnalytics();
        if (activeTab === 'design') {
            loadDesignData();
            if (activeDesignSubTab === 'campaigns') loadCampaigns();
        }
        if (activeTab === 'config') loadSMTPConfigs();
    }, [activeTab, activeDesignSubTab, loadAnalytics, loadDesignData, loadCampaigns, loadSMTPConfigs]);

    useEffect(() => {
        const interval = setInterval(() => {
            if (activeTab === 'analytics') loadAnalytics(false);
        }, 30000);
        return () => clearInterval(interval);
    }, [activeTab, loadAnalytics]);

    useEffect(() => {
        if (showPreview && editingTemplate) {
            loadPreview();
        }
    }, [editingTemplate?.id, showPreview]); // eslint-disable-line react-hooks/exhaustive-deps

    // --- RENDERS ---

    const renderAnalytics = () => (
        <div className="space-y-6 animate-in fade-in duration-300">
            <div className="grid grid-cols-1 md:grid-cols-4 gap-6">
                {[
                    { label: 'Total Enviado', value: metrics.totalSent, icon: Send, color: 'indigo' },
                    { label: 'Assinantes Newsletter', value: metrics.totalNewsletter, icon: User, color: 'blue' },
                    { label: 'Em Pendência', value: metrics.pending, icon: Clock, color: 'amber' },
                    { label: 'Falhas de Envio', value: metrics.failed, icon: AlertCircle, color: 'red' },
                    { label: 'Usuários Verificados', value: metrics.verifiedUsers, icon: CheckCircle, color: 'green' },
                ].map(card => (
                    <div key={card.label} className="bg-white p-6 rounded-2xl shadow-sm border border-gray-100 flex items-center gap-4">
                        <div className={`p-3 bg-${card.color}-100 rounded-xl text-${card.color}-600`}>
                            <card.icon size={24} />
                        </div>
                        <div>
                            <p className="text-sm text-gray-500 font-medium">{card.label}</p>
                            <h3 className="text-2xl font-bold text-gray-800">{card.value}</h3>
                        </div>
                    </div>
                ))}
            </div>

            <div className="bg-white rounded-2xl shadow-sm border overflow-hidden">
                <div className="px-6 py-4 border-b bg-gray-50 flex justify-between items-center">
                    <h2 className="font-bold text-gray-800 flex items-center gap-2">
                        <RefreshCcw size={18} className={loadingAnalytics ? "animate-spin text-indigo-500" : ""} />
                        Fila de Processamento
                    </h2>
                    <div className="flex gap-2 items-center">
                        {metrics.failed > 0 && (
                            <button
                                onClick={handleRetryAllFailed}
                                className="mr-4 px-3 py-1 bg-red-50 text-red-600 text-xs font-black rounded-lg border border-red-100 hover:bg-red-100 transition flex items-center gap-2"
                            >
                                <RefreshCcw size={12} /> REENVIAR TODAS AS FALHAS
                            </button>
                        )}
                        {['ALL', 'PENDING', 'SENT', 'FAILED'].map((_fParam) => (
                            <button
                                key={_fParam}
                                onClick={() => setQueueFilter(_fParam as 'ALL' | 'PENDING' | 'SENT' | 'FAILED')}
                                className={clsx(
                                    "px-3 py-1 text-xs font-bold rounded-full transition",
                                    queueFilter === _fParam ? "bg-indigo-600 text-white shadow-md shadow-indigo-100" : "bg-gray-100 text-gray-600 hover:bg-gray-200"
                                )}
                            >
                                {_fParam === 'ALL' ? 'Tudo' : _fParam === 'PENDING' ? 'Pendentes' : _fParam === 'SENT' ? 'Enviados' : 'Falhas'}
                            </button>
                        ))}
                    </div>
                </div>
                <div className="overflow-x-auto max-h-[500px] overflow-y-auto">
                    <table className="w-full text-left">
                        <thead className="bg-gray-50 text-xs text-gray-500 uppercase font-bold sticky top-0">
                            <tr>
                                <th className="px-6 py-3">Destinatário</th>
                                <th className="px-6 py-3">Assunto</th>
                                <th className="px-6 py-3">Tempo de Envio</th>
                                <th className="px-6 py-3">Status</th>
                                <th className="px-6 py-3 text-right">Ação</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y text-sm">
                            {filteredQueue.length === 0 ? (
                                <tr><td colSpan={4} className="px-6 py-12 text-center text-gray-400 italic">Nenhum e-mail na fila.</td></tr>
                            ) : filteredQueue.map(email => (
                                <tr key={email.id} className="hover:bg-gray-50 group">
                                    <td className="px-6 py-4 font-semibold text-gray-700">{email.recipient}</td>
                                    <td className="px-6 py-4 text-gray-500 max-w-[200px] truncate">{email.subject}</td>
                                    <td className="px-6 py-4">
                                        <div className="text-xs text-gray-500">
                                            {email.sentAt ? (
                                                <span className="text-green-600">Enviado: {new Date(email.sentAt).toLocaleString('pt-BR')}</span>
                                            ) : email.lastAttemptAt ? (
                                                <span className="text-amber-600">Última tentativa: {new Date(email.lastAttemptAt).toLocaleString('pt-BR')}</span>
                                            ) : (
                                                <span>Agendado: {new Date(email.scheduledAt).toLocaleString('pt-BR')}</span>
                                            )}
                                        </div>
                                    </td>
                                    <td className="px-6 py-4">
                                        <div className="flex items-center gap-2">
                                            {getStatusIcon(email.status)}
                                            <span className={clsx(
                                                "text-xs font-bold",
                                                email.status === 'SENT' && "text-green-600",
                                                email.status === 'FAILED' && "text-red-600",
                                                email.status === 'PENDING' && "text-amber-600",
                                                email.status === 'PROCESSING' && "text-blue-600"
                                            )}>
                                                {email.status === 'PENDING' || email.status === 'PROCESSING' ? `TENTATIVA ${email.retryCount + 1}` : email.status}
                                            </span>
                                        </div>
                                    </td>
                                    <td className="px-6 py-4 text-right">
                                        <div className="flex justify-end gap-2">
                                            {email.status === 'FAILED' && (
                                                <button
                                                    onClick={() => handleRetryEmail(email.id)}
                                                    className="p-1.5 bg-gray-100 rounded-lg text-indigo-600 hover:bg-indigo-50 transition"
                                                    title="Reenviar"
                                                >
                                                    <RefreshCcw size={14} />
                                                </button>
                                            )}
                                            <button
                                                onClick={() => handleDeleteEmail(email.id)}
                                                className="p-1.5 bg-gray-100 rounded-lg text-red-500 hover:bg-red-50 transition"
                                                title="Remover da fila"
                                            >
                                                <Trash2 size={14} />
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    );

    const renderDesign = () => (
        <div className="space-y-6 animate-in fade-in duration-300">
            <div className="flex gap-4 p-1 bg-gray-100 rounded-xl w-fit">
                {[
                    { id: 'templates', label: 'Templates de E-mail', icon: Mail },
                    { id: 'signatures', label: 'Assinaturas Digitais', icon: PenTool },
                    { id: 'campaigns', label: 'Campanhas em Massa', icon: Send },
                    { id: 'automations', label: 'Automações', icon: Zap }
                ].map((_stParam) => (
                    <button
                        key={_stParam.id}
                        onClick={() => setActiveDesignSubTab(_stParam.id as 'templates' | 'signatures' | 'campaigns' | 'automations')}
                        className={clsx(
                            "px-4 py-2 rounded-lg text-sm font-bold flex items-center gap-2 transition",
                            activeDesignSubTab === _stParam.id ? "bg-white text-indigo-600 shadow-sm" : "text-gray-500 hover:text-gray-700"
                        )}
                    >
                        <_stParam.icon size={16} /> {_stParam.label}
                    </button>
                ))}
            </div>

            {activeDesignSubTab === 'templates' ? (
                <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                    <div className="space-y-3">
                        <button
                            onClick={() => {
                                setIsCreatingTemplate(true);
                                setEditingTemplate(null);
                            }}
                            className={clsx(
                                "w-full p-4 border-2 border-dashed rounded-2xl font-bold flex items-center justify-center gap-2 transition",
                                isCreatingTemplate ? "bg-indigo-600 border-indigo-600 text-white shadow-lg" : "bg-indigo-50 border-indigo-200 text-indigo-600 hover:bg-indigo-100"
                            )}
                        >
                            <Plus size={20} /> Novo Template
                        </button>
                        {templates.map((_templateItem) => (
                            <div
                                key={_templateItem.id}
                                onClick={() => {
                                    setEditingTemplate(_templateItem);
                                    setIsCreatingTemplate(false);
                                }}
                                className={clsx(
                                    "p-4 rounded-xl border-2 transition-all cursor-pointer group",
                                    editingTemplate?.id === _templateItem.id ? "border-indigo-600 bg-indigo-50" : "bg-white border-transparent hover:border-gray-200 shadow-sm"
                                )}
                            >
                                <div className="flex justify-between items-start">
                                    <div>
                                        <h4 className="font-bold text-gray-800">{_templateItem.name}</h4>
                                        <span className="text-[10px] uppercase font-bold text-gray-400 tracking-tighter">{_templateItem.automationType}</span>
                                    </div>
                                    <div className="flex items-center gap-2">
                                        <button onClick={(event) => { event.stopPropagation(); handleDeleteTemplate(_templateItem.id); }} className="opacity-0 group-hover:opacity-100 p-1 text-red-400 hover:text-red-600 transition">
                                            <Trash2 size={14} />
                                        </button>
                                        <div className={clsx("w-2 h-2 rounded-full", _templateItem.active ? "bg-green-500" : "bg-gray-300")} />
                                    </div>
                                </div>
                            </div>
                        ))}
                    </div>

                    <div className="md:col-span-2">
                        {isCreatingTemplate ? (
                            <div className="bg-white rounded-2xl border shadow-xl p-8 space-y-6 animate-in slide-in-from-right-4 duration-300">
                                <div className="flex justify-between items-center mb-4">
                                    <h3 className="text-xl font-black text-gray-900 flex items-center gap-2">
                                        <Plus className="text-indigo-600" size={24} /> Criar Novo Template
                                    </h3>
                                    <button onClick={() => setIsCreatingTemplate(false)} className="p-2 text-gray-400 hover:text-gray-600"><X /></button>
                                </div>
                                <form onSubmit={handleCreateTemplate} className="space-y-6">
                                    <div className="grid grid-cols-2 gap-6">
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Tipo de Automação</label>
                                            <select
                                                id="automation-type-select"
                                                className="w-full p-4 border-2 rounded-xl bg-gray-50 outline-none focus:border-indigo-600 font-bold text-sm text-gray-700 transition-all"
                                                value={newTemplate.automationType || ""}
                                                onChange={event => {
                                                    const typeId = event.target.value;
                                                    const selected = AUTOMATION_TYPES.find(_type => _type.id === typeId);
                                                    const defaults = DEFAULT_TEMPLATES[typeId] || { subject: '', content: '' };

                                                    if (newTemplate.automationType && newTemplate.content && newTemplate.content.length > 50) {
                                                        if (!confirm('Trocar o tipo de automação irá carregar o modelo padrão e substituir seu texto atual. Continuar?')) return;
                                                    }

                                                    setNewTemplate(prev => ({
                                                        ...prev,
                                                        automationType: typeId,
                                                        name: selected?.label || '',
                                                        subject: defaults.subject,
                                                        content: defaults.content
                                                    }));

                                                    event.target.setCustomValidity("");
                                                }}
                                                required
                                            >
                                                <option value="">Selecione um evento...</option>
                                                {AUTOMATION_TYPES.map(type => (
                                                    <option key={type.id} value={type.id}>{type.icon} {type.label}</option>
                                                ))}
                                            </select>
                                        </div>
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Assunto do E-mail</label>
                                            <input
                                                className="w-full p-4 border rounded-xl outline-none focus:ring-2 focus:ring-indigo-500 font-medium"
                                                placeholder="Ex: Boas-vindas ao Ateliê!"
                                                value={newTemplate.subject || ''}
                                                onChange={event => setNewTemplate(prev => ({ ...prev, subject: event.target.value }))}
                                                required
                                            />
                                        </div>
                                    </div>

                                    <div className="grid grid-cols-2 gap-6">
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Assinatura Digital</label>
                                            <select
                                                className="w-full p-3 border rounded-xl outline-none"
                                                value={newTemplate.signatureId || ''}
                                                onChange={event => setNewTemplate(prev => ({ ...prev, signatureId: event.target.value || null }))}
                                            >
                                                <option value="">Nenhuma</option>
                                                {signatures.map(_signature => <option key={_signature.id} value={_signature.id}>{_signature.name}</option>)}
                                            </select>
                                        </div>
                                        <div className="flex flex-col justify-end">
                                            <label className="block text-[10px] font-bold text-gray-400 uppercase mb-1">Pré-visualização do Rodapé</label>
                                            {renderSignaturePreviewById(newTemplate.signatureId)}
                                        </div>
                                    </div>

                                    <div className="space-y-2">
                                        <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Corpo do E-mail</label>
                                        <div className="min-h-[400px] border rounded-2xl overflow-hidden bg-white">
                                            <RichTextEditor value={newTemplate.content} onChange={_contentParam => setNewTemplate(prev => ({ ...prev, content: _contentParam }))} />
                                        </div>
                                    </div>

                                    <div className="flex justify-end pt-6">
                                        <button
                                            type="submit"
                                            disabled={isSavingTemplate}
                                            className="px-10 py-4 bg-indigo-600 text-white font-black rounded-2xl shadow-xl hover:bg-indigo-700 transition active:scale-95 disabled:bg-indigo-300"
                                        >
                                            {isSavingTemplate ? 'CRIANDO...' : 'CRIAR TEMPLATE AGORA'}
                                        </button>
                                    </div>
                                </form>
                            </div>
                        ) : editingTemplate ? (
                            <div className="bg-white rounded-2xl border shadow-sm p-8 space-y-6">
                                <div className="flex justify-between items-center mb-2">
                                    <h3 className="text-xl font-black text-gray-900 flex items-center gap-2">
                                        <Edit2 size={24} className="text-indigo-600" /> {editingTemplate.name}
                                    </h3>
                                    <div className="flex gap-2">
                                        <button
                                            onClick={handleSaveTemplate}
                                            disabled={isSavingTemplate}
                                            className="px-6 py-3 bg-indigo-600 text-white font-black rounded-xl text-sm hover:bg-indigo-700 disabled:bg-indigo-400 flex items-center gap-2 shadow-lg"
                                        >
                                            <Save size={18} /> {isSavingTemplate ? 'SALVANDO...' : 'SALVAR ALTERAÇÕES'}
                                        </button>
                                        <button
                                            onClick={() => setEditingTemplate(null)}
                                            className="p-2 text-gray-400 hover:text-gray-600"
                                        >
                                            <X size={24} />
                                        </button>
                                    </div>
                                </div>
                                <div className="space-y-4">
                                    <div className="grid grid-cols-2 gap-4">
                                        <div>
                                            <label className="text-[10px] font-bold text-gray-400 uppercase">Nome do Template</label>
                                            <input
                                                className="w-full px-4 py-3 border rounded-xl outline-none focus:ring-2 focus:ring-indigo-500 text-sm font-semibold"
                                                value={editingTemplate.name}
                                                onChange={event => setEditingTemplate(prev => prev ? ({ ...prev, name: event.target.value }) : null)}
                                            />
                                        </div>
                                        <div>
                                            <label className="text-[10px] font-bold text-gray-400 uppercase">Tipo de Automação</label>
                                            <input
                                                className="w-full px-4 py-3 border rounded-xl bg-gray-50 text-gray-500 text-sm font-bold uppercase"
                                                value={editingTemplate.automationType}
                                                readOnly
                                            />
                                        </div>
                                    </div>
                                    <div>
                                        <label className="text-[10px] font-bold text-gray-400 uppercase">Assunto do E-mail</label>
                                        <input
                                            className="w-full px-4 py-3 border rounded-xl outline-none focus:ring-2 focus:ring-indigo-500 text-sm font-medium"
                                            value={editingTemplate.subject || ''}
                                            onChange={event => setEditingTemplate(prev => prev ? ({ ...prev, subject: event.target.value }) : null)}
                                        />
                                    </div>

                                    <div className="space-y-2">
                                        <div className="flex justify-between items-center">
                                            <label className="text-[10px] font-bold text-gray-400 uppercase">Preview</label>
                                            <button
                                                onClick={() => showPreview ? setShowPreview(false) : loadPreview()}
                                                disabled={isLoadingPreview}
                                                className="flex items-center gap-1 px-3 py-1 text-xs font-medium text-indigo-600 bg-indigo-50 rounded-lg hover:bg-indigo-100 transition disabled:opacity-50"
                                            >
                                                {isLoadingPreview ? (
                                                    <div className="w-3 h-3 border border-indigo-300 border-t-indigo-600 rounded-full animate-spin" />
                                                ) : (
                                                    <Eye className="w-3 h-3" />
                                                )}
                                                {showPreview ? 'Ocultar Preview' : 'Ver como Cliente'}
                                            </button>
                                        </div>
                                        {showPreview && (
                                            <div className="border rounded-xl overflow-hidden bg-gray-50">
                                                <div className="max-h-[350px] overflow-auto">
                                                    <iframe
                                                        srcDoc={previewHtml}
                                                        title="Email Preview"
                                                        className="w-full min-h-[300px] border-0"
                                                        sandbox="allow-same-origin"
                                                    />
                                                </div>
                                            </div>
                                        )}
                                    </div>

                                    <div className="grid grid-cols-2 gap-4">
                                        <div>
                                            <label className="text-[10px] font-bold text-gray-400 uppercase">Assinatura no E-mail</label>
                                            <select
                                                className="w-full px-4 py-3 border rounded-xl outline-none focus:ring-2 focus:ring-indigo-500 text-sm"
                                                value={editingTemplate.signatureId || ''}
                                                onChange={event => setEditingTemplate(prev => prev ? ({ ...prev, signatureId: event.target.value || null }) : null)}
                                            >
                                                <option value="">Sem Assinatura</option>
                                                {signatures.map(_signature => <option key={_signature.id} value={_signature.id}>{_signature.name}</option>)}
                                            </select>
                                            <p className="mt-2 text-[10px] text-gray-400 italic">
                                                * A assinatura será anexada automaticamente no final do e-mail.
                                            </p>
                                        </div>
                                        <div className="border-l pl-4">
                                            <label className="text-[10px] font-bold text-gray-400 uppercase mb-2 block">Prévia da Assinatura</label>
                                            {renderSignaturePreviewById(editingTemplate.signatureId)}
                                        </div>
                                    </div>

                                    <div className="space-y-2">
                                        <label className="block text-[10px] font-bold text-gray-500 uppercase">Corpo do E-mail</label>
                                        <div className="min-h-[450px] border rounded-2xl overflow-hidden bg-gray-50">
                                            <RichTextEditor
                                                value={editingTemplate.content}
                                                onChange={_valueParam => setEditingTemplate({ ...editingTemplate, content: _valueParam })}
                                            />
                                        </div>
                                    </div>

                                    <div className="p-4 bg-blue-50 border border-blue-100 rounded-2xl flex items-start gap-4">
                                        <Info size={20} className="text-blue-500 mt-1" />
                                        <p className="text-xs text-blue-700 leading-relaxed font-medium">
                                            <strong>Tags Dinâmicas:</strong> Use chaves triplas para dados automáticos: <br />
                                            <code className="bg-white/50 px-2 py-0.5 rounded mr-2 mt-1 inline-block">{"{{{customer_name}}}"}</code>
                                            <code className="bg-white/50 px-2 py-0.5 rounded mr-2 mt-1 inline-block">{"{{{order_id}}}"}</code>
                                            <code className="bg-white/50 px-2 py-0.5 rounded mr-2 mt-1 inline-block">{"{{{verification_link}}}"}</code>
                                        </p>
                                    </div>
                                </div>
                            </div>
                        ) : (
                            <div className="h-full flex flex-col items-center justify-center bg-gray-50 border-2 border-dashed rounded-2xl p-12 text-gray-400">
                                <Mail size={48} className="mb-4 opacity-20" />
                                <p className="font-bold">Selecione um template para editar</p>
                                <p className="text-xs">Escolha na lista lateral para ajustar os textos automáticos.</p>
                            </div>
                        )}
                    </div>
                </div>
            ) : activeDesignSubTab === 'campaigns' ? (
                <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                    <div className="space-y-3">
                        <button
                            onClick={() => setIsCreatingCampaign(true)}
                            className={clsx(
                                "w-full p-4 border-2 border-dashed rounded-2xl font-bold flex items-center justify-center gap-2 transition",
                                isCreatingCampaign ? "bg-indigo-600 border-indigo-600 text-white shadow-lg" : "bg-indigo-50 border-indigo-200 text-indigo-600 hover:bg-indigo-100"
                            )}
                        >
                            <Plus size={20} /> Nova Campanha Manual
                        </button>
                        {campaigns.map((_campaignItem) => (
                            <div
                                key={_campaignItem.id}
                                className="p-4 rounded-xl border bg-white shadow-sm group relative flex flex-col gap-2"
                            >
                                <div className="flex justify-between items-start">
                                    <div>
                                        <h4 className="font-bold text-gray-800 line-clamp-1" title={_campaignItem.name}>{_campaignItem.name}</h4>
                                        <div className="flex items-center gap-2 mt-1">
                                            {_campaignItem.status === 'PENDING' && <span className="px-2 pe-3 text-[10px] bg-amber-100 text-amber-700 font-bold rounded flex items-center gap-1"><Clock size={10} /> Rascunho</span>}
                                            {_campaignItem.status === 'SENDING' && <span className="px-2 text-[10px] bg-blue-100 text-blue-700 font-bold rounded animate-pulse w-fit">Enviando {_campaignItem.sentCount}/{_campaignItem.totalRecipients || '?'}</span>}
                                            {_campaignItem.status === 'COMPLETED' && <span className="px-2 text-[10px] bg-green-100 text-green-700 font-bold rounded flex items-center gap-1"><CheckCircle size={10} /> Concluída</span>}
                                        </div>
                                    </div>
                                    <div className="flex gap-2">
                                        {_campaignItem.status === 'PENDING' && (
                                            <>
                                                <button onClick={() => handleEditCampaign(_campaignItem)} className="text-indigo-400 hover:text-indigo-600 p-1"><PenTool size={16} /></button>
                                                <button onClick={() => handleDeleteCampaign(_campaignItem.id!)} className="text-red-400 hover:text-red-600 p-1"><Trash2 size={16} /></button>
                                            </>
                                        )}
                                        {_campaignItem.status === 'SENDING' && (
                                            <button onClick={() => handleCancelCampaign(_campaignItem.id!)} className="text-amber-500 hover:text-amber-700 p-1 flex items-center gap-1 font-bold text-[10px]"><XCircle size={14} /> CANCELAR</button>
                                        )}
                                    </div>
                                </div>
                                <div className="text-[10px] text-gray-400 uppercase tracking-widest mt-2 border-t pt-2">
                                    Atinge: {_campaignItem.audience === 'ALL_CUSTOMERS' ? 'Todos os Clientes' :
                                        _campaignItem.audience === 'NEWSLETTER_SUBSCRIBERS' ? 'Inscritos na Newsletter' :
                                            _campaignItem.audience.startsWith('PRODUCT:') ? 'Interessados no Produto' : _campaignItem.audience}
                                </div>
                                {_campaignItem.status === 'PENDING' && (
                                    <button
                                        onClick={() => handleStartCampaign(_campaignItem.id!)}
                                        className="mt-2 w-full py-2 bg-indigo-600 text-white font-bold rounded-lg text-xs hover:bg-indigo-700 transition flex items-center justify-center gap-2"
                                    >
                                        <Send size={14} /> INICIAR ENVIO EM MASSA
                                    </button>
                                )}
                            </div>
                        ))}
                    </div>
                    <div className="md:col-span-2">
                        {isCreatingCampaign ? (
                            <div className="bg-white rounded-2xl border shadow-xl p-8 space-y-6">
                                <form onSubmit={handleCreateCampaign} className="space-y-6">
                                    <div className="flex justify-between items-center pb-4 border-b">
                                        <h3 className="text-xl font-black text-gray-900 flex items-center gap-2">
                                            <Send className="text-indigo-600" size={24} /> {newCampaign.id ? 'Editar Campanha' : 'Criar Envio em Massa'}
                                        </h3>
                                        <button type="button" onClick={() => {
                                            setIsCreatingCampaign(false);
                                            setNewCampaign({ name: '', subject: '', content: '', status: 'PENDING', totalRecipients: 0, sentCount: 0, audience: 'NEWSLETTER_SUBSCRIBERS', signatureId: null });
                                        }} className="text-gray-400 hover:text-gray-600"><X /></button>
                                    </div>

                                    <div className="grid grid-cols-2 gap-6">
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Nome Interno</label>
                                            <input required value={newCampaign.name} onChange={event => setNewCampaign({ ...newCampaign, name: event.target.value })} className="w-full p-4 border-2 rounded-xl outline-none focus:border-indigo-600" placeholder="Ex: Black Friday 2026" />
                                        </div>
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Público Alvo</label>
                                            <select required value={newCampaign.audience} onChange={event => setNewCampaign({ ...newCampaign, audience: event.target.value })} className="w-full p-4 border-2 rounded-xl bg-gray-50 text-indigo-700 font-bold outline-none focus:border-indigo-600">
                                                <option value="NEWSLETTER_SUBSCRIBERS">Inscritos na Newsletter</option>
                                                <option value="ALL_CUSTOMERS">Todos os Clientes (Emails salvos)</option>
                                            </select>
                                        </div>
                                    </div>

                                    <div className="bg-indigo-50/50 p-4 border border-indigo-100 rounded-xl space-y-4">
                                        <div className="flex justify-between items-center cursor-pointer">
                                            <label className="block text-[10px] font-bold text-indigo-600 uppercase">Preencher com Template Pronto (Opcional)</label>
                                        </div>
                                        <select
                                            value=""
                                            className="w-full p-3 border rounded-xl text-sm outline-none"
                                            onChange={(event) => {
                                                const _templateId = event.target.value;
                                                const selectedTemplate = templates.find(_template => _template.id === _templateId);
                                                if (selectedTemplate) {
                                                    setNewCampaign(prev => ({
                                                        ...prev,
                                                        subject: selectedTemplate.subject,
                                                        content: selectedTemplate.content,
                                                        signatureId: selectedTemplate.signatureId
                                                    }));
                                                }
                                            }}
                                        >
                                            <option value="">-- Selecione para preencher os dados abaixo --</option>
                                            {templates.map(_template => <option key={_template.id} value={_template.id}>{_template.name} (Assunto: {_template.subject})</option>)}
                                        </select>
                                    </div>

                                    <div className="grid grid-cols-2 gap-6">
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Assunto do E-mail</label>
                                            <input required value={newCampaign.subject} onChange={event => setNewCampaign({ ...newCampaign, subject: event.target.value })} className="w-full p-4 border rounded-xl outline-none focus:ring-2 focus:ring-indigo-500" placeholder="Novas Guias com Desconto!" />
                                        </div>
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-2">Assinatura no Rodapé</label>
                                            <select value={newCampaign.signatureId || ''} onChange={event => setNewCampaign({ ...newCampaign, signatureId: event.target.value || null })} className="w-full p-4 border rounded-xl outline-none">
                                                <option value="">Sem Assinatura</option>
                                                {signatures.map(_signature => <option key={_signature.id} value={_signature.id}>{_signature.name}</option>)}
                                            </select>
                                        </div>
                                    </div>

                                    <div className="space-y-2">
                                        <label className="block text-[10px] font-bold text-gray-500 uppercase">Conteúdo HTML / Visual</label>
                                        <div className="min-h-[400px] border border-gray-200 rounded-2xl overflow-hidden shadow-sm">
                                            <RichTextEditor value={newCampaign.content} onChange={value => setNewCampaign({ ...newCampaign, content: value })} />
                                        </div>
                                    </div>

                                    <div className="flex justify-end pt-6 border-t">
                                        <button type="submit" disabled={isSavingCampaign} className="px-10 py-4 bg-indigo-600 text-white font-black rounded-xl shadow-xl hover:bg-indigo-700 transition disabled:bg-indigo-300">
                                            {isSavingCampaign ? 'SALVANDO...' : newCampaign.id ? 'ATUALIZAR CAMPANHA' : 'CRIAR CAMPANHA PENDENTE'}
                                        </button>
                                    </div>
                                </form>
                            </div>
                        ) : (
                            <div className="space-y-6">
                                <div className="h-64 flex flex-col items-center justify-center bg-gray-50 border-2 border-dashed rounded-2xl p-12 text-gray-400">
                                    <Send size={48} className="mb-4 opacity-20" />
                                    <p className="font-bold">Nenhuma campanha selecionada</p>
                                    <p className="text-xs">Crie uma nova ou clique em iniciar nas campanhas laterais.</p>
                                </div>

                                <div className="bg-amber-50 border border-amber-200 rounded-2xl p-6">
                                    <h4 className="text-amber-800 font-black text-sm uppercase flex items-center gap-2 mb-3">
                                        <Info size={18} /> Dicas para Suas Campanhas
                                    </h4>
                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4 text-xs text-amber-700 leading-relaxed">
                                        <div className="space-y-2">
                                            <p><strong>Tags Dinâmicas:</strong> Use <code>{"{{{customer_name}}}"}</code> para personalizar o e-mail com o primeiro nome do cliente.</p>
                                            <p><strong>Links Úteis:</strong> Use <code>{"{{{store_url}}}"}</code> para inserir o link da sua loja automaticamente.</p>
                                        </div>
                                        <div className="space-y-2">
                                            <p><strong>Baixa de Preço:</strong> Campanhas automáticas são enviadas quando o preço do produto cai para quem o favoritou.</p>
                                            <p><strong>Assinaturas:</strong> Certifique-se de vincular uma assinatura para transmitir profissionalismo e segurança.</p>
                                        </div>
                                    </div>
                                </div>
                            </div>
                        )}
                    </div>
                </div>
            ) : activeDesignSubTab === 'automations' ? (
                <div className="space-y-6 animate-in slide-in-from-bottom-4 duration-300">
                    <div className="bg-white rounded-2xl border shadow-sm overflow-hidden">
                        <div className="px-6 py-4 bg-indigo-50 border-b flex justify-between items-center">
                            <div className="flex items-center gap-2">
                                <Zap size={20} className="text-indigo-600" />
                                <h3 className="font-bold text-gray-800">Gatilhos de E-mail Automático</h3>
                            </div>
                            <span className="text-[10px] bg-indigo-100 text-indigo-700 px-2 py-1 rounded font-black uppercase">Configuração do Sistema</span>
                        </div>
                        <div className="overflow-x-auto">
                            <table className="w-full text-left">
                                <thead className="bg-gray-50 border-b text-[10px] uppercase font-black text-gray-400">
                                    <tr>
                                        <th className="px-6 py-4">Gatilho (Evento)</th>
                                        <th className="px-6 py-4">Template Selecionado</th>
                                        <th className="px-6 py-4">Assinatura</th>
                                        <th className="px-6 py-4 text-center">Status</th>
                                        <th className="px-6 py-4 text-right">Ações</th>
                                    </tr>
                                </thead>
                                <tbody className="divide-y">
                                    {AUTOMATION_TYPES.map(type => {
                                        const currentTpl = templates.find(_template => _template.automationType === type.id);
                                        const isStaffType = type.isStaff;
                                        // Templates elegíveis para serem associados a este gatilho:
                                        // todos os não-staff disponíveis, excluindo os já vinculados
                                        // a OUTROS gatilhos (mantém o atual visível como selecionado).
                                        const eligibleTemplates = templates.filter(_template =>
                                            !_template.automationType ||
                                            _template.automationType === type.id ||
                                            !AUTOMATION_TYPES.some(_other => _other.id === _template.automationType && _other.id !== type.id)
                                        );

                                        return (
                                            <tr key={type.id} className="hover:bg-gray-50/50 transition-colors">
                                                <td className="px-6 py-4">
                                                    <div className="flex items-center gap-3">
                                                        <div className={clsx("p-2 rounded-lg", isStaffType ? "bg-amber-100 text-amber-600" : "bg-gray-100 text-gray-600")}>
                                                            <Zap size={14} />
                                                        </div>
                                                        <div>
                                                            <div className="flex items-center gap-2">
                                                                <p className="font-bold text-sm text-gray-800">{type.label}</p>
                                                                {isStaffType && <span className="text-[9px] bg-amber-50 text-amber-700 px-1.5 py-0.5 rounded border border-amber-100 font-black uppercase">Equipe</span>}
                                                            </div>
                                                            <p className="text-[10px] text-gray-400 font-medium">{type.id}</p>
                                                        </div>
                                                    </div>
                                                </td>
                                                <td className="px-6 py-4">
                                                    <select
                                                        data-testid={`trigger-select-${type.id}`}
                                                        value={currentTpl?.id || ''}
                                                        onChange={event => handleAssignTemplateToTrigger(event.target.value, type.id)}
                                                        className="text-xs px-2 py-1 rounded-lg border border-gray-200 bg-white font-medium text-gray-700 focus:border-indigo-500 outline-none"
                                                    >
                                                        <option value="">— Padrão do sistema —</option>
                                                        {eligibleTemplates.map(template => (
                                                            <option key={template.id} value={template.id}>{template.name}</option>
                                                        ))}
                                                    </select>
                                                </td>
                                                <td className="px-6 py-4">
                                                    {currentTpl?.signatureId ? (
                                                        <span className="text-xs font-bold text-gray-700">
                                                            {signatures.find(_sig => _sig.id === currentTpl.signatureId)?.name || 'Carregando...'}
                                                        </span>
                                                    ) : (
                                                        <span className="text-xs text-gray-400">Sem assinatura</span>
                                                    )}
                                                </td>
                                                <td className="px-6 py-4 text-center">
                                                    <div className={clsx(
                                                        "w-2 h-2 rounded-full mx-auto",
                                                        currentTpl ? "bg-green-500 shadow-[0_0_8px_rgba(34,197,94,0.5)]" : "bg-gray-300"
                                                    )} />
                                                </td>
                                                <td className="px-6 py-4 text-right">
                                                    <button
                                                        onClick={() => {
                                                            if (currentTpl) {
                                                                setEditingTemplate(currentTpl);
                                                                setActiveDesignSubTab('templates');
                                                            } else {
                                                                setIsCreatingTemplate(true);
                                                                setNewTemplate(prev => ({
                                                                    ...prev,
                                                                    automationType: type.id,
                                                                    name: type.label,
                                                                    subject: DEFAULT_TEMPLATES[type.id]?.subject || '',
                                                                    content: DEFAULT_TEMPLATES[type.id]?.content || ''
                                                                }));
                                                                setActiveDesignSubTab('templates');
                                                            }
                                                        }}
                                                        className={clsx(
                                                            "px-4 py-2 text-xs font-black rounded-lg transition shadow-sm",
                                                            "bg-gray-100 text-indigo-600 hover:bg-indigo-600 hover:text-white"
                                                        )}
                                                    >
                                                        {currentTpl ? 'EDITAR TEMPLATE' : 'CRIAR NOVO'}
                                                    </button>
                                                </td>
                                            </tr>
                                        );
                                    })}
                                </tbody>
                            </table>
                        </div>
                    </div>

                    <div className="flex items-center gap-4 p-4 bg-blue-50 border border-blue-100 rounded-2xl">
                        <div className="p-3 bg-white rounded-xl shadow-sm">
                            <Info size={24} className="text-blue-500" />
                        </div>
                        <div>
                            <h4 className="font-black text-blue-900 text-sm uppercase">Como funciona?</h4>
                            <p className="text-xs text-blue-700 font-medium">Os gatilhos configurados aqui substituem os e-mails padrões do sistema. <br />Se um gatilho não tiver um template personalizado ativo, o sistema usará o conteúdo padrão interno.</p>
                        </div>
                    </div>
                </div>
            ) : (
                <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
                    <div className="lg:col-span-1 space-y-4">
                        <button
                            onClick={handleNewSignature}
                            className="w-full p-4 bg-indigo-50 border-2 border-dashed border-indigo-200 rounded-2xl text-indigo-600 font-bold flex items-center justify-center gap-2 hover:bg-indigo-100 transition"
                        >
                            <Plus size={20} /> Nova Assinatura
                        </button>
                        <div className="space-y-2">
                            {signatures.map((_signatureItem) => {
                                const isSelected = selectedSignatureId === _signatureItem.id;
                                return (
                                    <div
                                        key={_signatureItem.id}
                                        data-testid={`signature-item-${_signatureItem.id}`}
                                        className={clsx(
                                            "w-full p-4 rounded-xl border transition-all flex justify-between items-center gap-2",
                                            isSelected ? 'border-indigo-600 bg-indigo-50 shadow-md' : 'bg-white border-transparent hover:border-gray-200 shadow-sm'
                                        )}
                                    >
                                        <button
                                            type="button"
                                            data-testid={`signature-select-${_signatureItem.id}`}
                                            onClick={() => handleSelectSignature(_signatureItem)}
                                            className="flex-1 min-w-0 text-left"
                                        >
                                            <p className="font-bold text-sm text-gray-700 truncate">{_signatureItem.name}</p>
                                            <p className="text-xs text-gray-500 truncate">{_signatureItem.ownerName || 'Sem dono'}</p>
                                        </button>
                                        <div className="flex items-center gap-1 shrink-0">
                                            {isSelected && <CheckCircle size={16} className="text-indigo-600" aria-hidden="true" />}
                                            <button
                                                type="button"
                                                data-testid={`signature-edit-${_signatureItem.id}`}
                                                onClick={() => handleSelectSignature(_signatureItem)}
                                                aria-label="Editar assinatura"
                                                className="p-1.5 rounded-lg text-gray-400 hover:text-indigo-600 hover:bg-indigo-50 transition"
                                            >
                                                <Edit2 size={14} />
                                            </button>
                                            <button
                                                type="button"
                                                data-testid={`signature-delete-${_signatureItem.id}`}
                                                onClick={() => handleDeleteSignature(_signatureItem.id!)}
                                                aria-label="Excluir assinatura"
                                                className="p-1.5 rounded-lg text-red-400 hover:text-red-600 hover:bg-red-50 transition"
                                            >
                                                <Trash2 size={14} />
                                            </button>
                                        </div>
                                    </div>
                                );
                            })}
                        </div>
                    </div>

                    <div className="lg:col-span-2 space-y-6">
                        <div className="bg-white rounded-2xl border shadow-sm overflow-hidden">
                            <div className="px-6 py-4 bg-gray-50 border-b flex items-center gap-2">
                                <Eye size={18} className="text-gray-400" />
                                <span className="text-sm font-bold text-gray-600">Visualização em Tempo Real</span>
                            </div>
                            <div className="p-6 bg-gray-100">
                                {renderSignaturePreview()}
                            </div>
                        </div>

                        <form onSubmit={handleSaveSignature} className="bg-white rounded-2xl border shadow-sm p-6 space-y-6">
                            <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                                <div className="space-y-4">
                                    <h4 className="font-bold text-gray-800 border-b pb-2">Informações Pessoais</h4>
                                    <div className="space-y-3">
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-1">Nome Interno</label>
                                            <input type="text" required value={signatureForm.name || ''} onChange={event => setSignatureForm({ ...signatureForm, name: event.target.value })} className="w-full px-4 py-2 border rounded-lg text-sm" />
                                        </div>
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-1">Seu Nome (Exibido)</label>
                                            <input type="text" required value={signatureForm.ownerName || ''} onChange={event => setSignatureForm({ ...signatureForm, ownerName: event.target.value })} className="w-full px-4 py-2 border rounded-lg text-sm" />
                                        </div>
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-1">Cargo / Função</label>
                                            <input type="text" required value={signatureForm.role || ''} onChange={event => setSignatureForm({ ...signatureForm, role: event.target.value })} className="w-full px-4 py-2 border rounded-lg text-sm" />
                                        </div>
                                    </div>
                                </div>
                                <div className="space-y-4">
                                    <h4 className="font-bold text-gray-800 border-b pb-2">Contato e Branding</h4>
                                    <div className="space-y-3">
                                        <div className="space-y-2">
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase">Logo da Assinatura</label>
                                            <div className="flex items-center gap-4 p-3 border rounded-xl bg-gray-50">
                                                <div className="w-12 h-12 rounded-full border bg-white overflow-hidden relative">
                                                    <img src={getImageUrl(signatureForm.logoUrl)} className="w-full h-full object-cover" />
                                                    {isUploading && <div className="absolute inset-0 bg-white/80 flex items-center justify-center"><RefreshCcw size={14} className="animate-spin text-indigo-600" /></div>}
                                                </div>
                                                <label className="cursor-pointer px-3 py-1.5 bg-white border rounded-lg text-xs font-bold hover:bg-gray-100 transition shadow-sm flex items-center gap-2">
                                                    <Upload size={14} /> {isUploading ? `${uploadProgress}%` : 'Alterar'}
                                                    <input type="file" className="hidden" accept="image/*" onChange={handleLogoUpload} disabled={isUploading} />
                                                </label>
                                            </div>
                                        </div>
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-1">WhatsApp</label>
                                            <input
                                                type="text" required
                                                value={signatureForm.whatsapp || ''}
                                                onChange={event => setSignatureForm({ ...signatureForm, whatsapp: formatPhone(event.target.value) })}
                                                className="w-full px-4 py-2 border rounded-lg text-sm"
                                                placeholder="(00) 00000-0000"
                                            />
                                        </div>
                                        <div>
                                            <label className="block text-[10px] font-bold text-gray-500 uppercase mb-1">E-mail de Contato</label>
                                            <input type="email" required value={signatureForm.email || ''} onChange={event => setSignatureForm({ ...signatureForm, email: event.target.value })} className="w-full px-4 py-2 border rounded-lg text-sm" />
                                        </div>
                                    </div>
                                </div>
                            </div>
                            <div className="space-y-4">
                                <h4 className="font-bold text-gray-800 border-b pb-2">Detalhes da Loja</h4>
                                <div className="grid grid-cols-2 gap-4">
                                    <div>
                                        <label className="block text-[10px] font-bold text-gray-500 uppercase mb-1">Nome da Loja</label>
                                        <input type="text" required value={signatureForm.storeName || ''} onChange={event => setSignatureForm({ ...signatureForm, storeName: event.target.value })} className="w-full px-4 py-2 border rounded-lg text-sm" />
                                    </div>
                                    <div>
                                        <label className="block text-[10px] font-bold text-gray-500 uppercase mb-1">URL da Loja</label>
                                        <input type="url" required value={signatureForm.storeUrl || ''} onChange={event => setSignatureForm({ ...signatureForm, storeUrl: event.target.value })} className="w-full px-4 py-2 border rounded-lg text-sm" />
                                    </div>
                                </div>
                                <input type="text" required placeholder="Lema / Frase de efeito" value={signatureForm.motto || ''} onChange={event => setSignatureForm({ ...signatureForm, motto: event.target.value })} className="w-full px-4 py-2 border rounded-lg text-sm" />
                            </div>
                            <div className="flex justify-end pt-4 border-t">
                                <button type="submit" disabled={isSavingSignature} className="px-8 py-2 bg-indigo-600 text-white font-bold rounded-lg shadow-lg hover:bg-indigo-700 transition flex items-center gap-2">
                                    <Save size={18} /> {isSavingSignature ? 'Salvando...' : 'Salvar Assinatura'}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );

    const renderConfig = () => (
        <div className="max-w-4xl mx-auto animate-in fade-in duration-300">
            <div className="bg-white rounded-3xl shadow-xl border border-gray-100 overflow-hidden">
                <div className="p-8 bg-indigo-600 text-white text-center">
                    <div className="flex flex-col items-center mb-6">
                        <div className="p-4 bg-white/20 rounded-full mb-4">
                            <Server size={40} />
                        </div>
                        <h1 className="text-2xl font-bold">Servidor SMTP</h1>
                        <p className="text-white/70 text-sm max-w-sm">Configure o motor para envios automáticos e campanhas.</p>
                    </div>

                    <div className="flex flex-wrap justify-center gap-3">
                        {SMTP_PROVIDERS.map((_provider) => (
                            <button
                                key={_provider.name}
                                type="button"
                                onClick={() => handleApplyProvider(_provider)}
                                className={clsx(
                                    "px-5 py-2.5 rounded-xl text-sm font-bold transition-all border",
                                    smtpConfig.mailHost === _provider.host && _provider.host !== '' ? "bg-white text-indigo-600 border-white shadow-lg" : "bg-white/10 text-white border-white/20 hover:bg-white/20"
                                )}
                            >
                                {_provider.name}
                            </button>
                        ))}
                    </div>
                </div>

                <form onSubmit={handleSaveSMTP} className="p-8 space-y-8">
                    <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
                        <div className="space-y-6">
                            <h3 className="font-bold text-gray-400 text-[10px] uppercase tracking-widest border-b pb-2">Identidade</h3>
                            <div className="space-y-4">
                                <div>
                                    <label className="block text-xs font-bold text-gray-600 uppercase mb-2">Nome Exibido</label>
                                    <div className="relative">
                                        <User className="absolute left-3 top-2.5 text-gray-300" size={18} />
                                        <input className="w-full pl-10 pr-4 py-2 border rounded-xl" placeholder="Ateliê Filhos de Aruanda" value={smtpConfig.mailSenderName} onChange={event => setSmtpConfig({ ...smtpConfig, mailSenderName: event.target.value })} />
                                    </div>
                                </div>
                                <div>
                                    <label className="block text-xs font-bold text-gray-600 uppercase mb-2">E-mail Remetente</label>
                                    <div className="relative">
                                        <Mail className="absolute left-3 top-2.5 text-gray-300" size={18} />
                                        <input type="email" className="w-full pl-10 pr-4 py-2 border rounded-xl" placeholder="contato@atelie.com.br" value={smtpConfig.mailSenderAddress} onChange={event => setSmtpConfig({ ...smtpConfig, mailSenderAddress: event.target.value })} />
                                    </div>
                                </div>
                            </div>
                        </div>

                        <div className="space-y-6">
                            <h3 className="font-bold text-gray-400 text-[10px] uppercase tracking-widest border-b pb-2">Servidor</h3>
<div className="grid grid-cols-3 gap-3">
  <div className="col-span-2">
    <label className="block text-xs font-bold text-gray-600 uppercase mb-2">Host</label>
    <input className="w-full px-3 py-2 border rounded-xl" placeholder="smtp.servidor.com" value={smtpConfig.mailHost} onChange={event => setSmtpConfig({ ...smtpConfig, mailHost: event.target.value })} />
  </div>
  <div>
    <label className="block text-xs font-bold text-gray-600 uppercase mb-2">Porta</label>
    <input type="number" className="w-full px-3 py-2 border rounded-xl text-center" value={smtpConfig.mailPort} onChange={event => setSmtpConfig({ ...smtpConfig, mailPort: parseInt(event.target.value) })} />
  </div>
</div>
<div className="p-4 bg-amber-50 border border-amber-200 rounded-xl">
  <p className="text-[10px] font-black text-amber-800 uppercase flex items-center gap-1.5 mb-1">
    <Lock size={12} /> Credenciais no Servidor
  </p>
  <p className="text-[11px] text-amber-700 leading-tight">
    Por segurança, <b>Usuário e Senha</b> de conexão não são salvos no banco de dados.
    Configure-os no arquivo <code className="bg-amber-100 px-1 rounded">.env</code> (<code>MAIL_USERNAME</code> e <code>MAIL_PASSWORD</code>) do servidor.
  </p>
</div>
                        </div>
                    </div>

                    <div className="pt-8 border-t flex justify-end">
                        <button type="submit" disabled={isSavingSMTP} className="px-12 py-4 bg-indigo-600 text-white font-black rounded-2xl shadow-xl hover:bg-indigo-700 transition active:scale-95 disabled:bg-indigo-300">
                            {isSavingSMTP ? 'SALVANDO...' : 'SALVAR E ATATIVAR'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    );

    return (
        <div className="space-y-8 pb-20">
            <div className="flex flex-col md:flex-row md:items-end justify-between gap-6">
                <div>
                    <h1 className="text-3xl font-black text-gray-900 tracking-tight">E-mail Marketing</h1>
                    <p className="text-gray-500 font-medium mt-1">Sua central unificada de automação e comunicações.</p>
                </div>

                <div className="flex p-1.5 bg-white rounded-2xl shadow-sm border border-gray-100">
                    {[
                        { id: 'analytics', label: 'Monitoramento', icon: LayoutDashboard },
                        { id: 'design', label: 'Criação', icon: PenTool },
                        { id: 'config', label: 'Infraestrutura', icon: Settings },
                    ].map((_tabItem) => (
                        <button
                            key={_tabItem.id}
                            onClick={() => setActiveTab(_tabItem.id as 'analytics' | 'design' | 'config')}
                            className={clsx(
                                "flex items-center gap-2 px-5 py-2.5 rounded-xl text-sm font-bold transition-all",
                                activeTab === _tabItem.id ? "bg-indigo-600 text-white shadow-lg" : "text-gray-500 hover:bg-gray-50"
                            )}
                        >
                            <_tabItem.icon size={18} />
                            {_tabItem.label}
                        </button>
                    ))}
                </div>
            </div>

            <div className="min-h-[500px]">
                {activeTab === 'analytics' && renderAnalytics()}
                {activeTab === 'design' && renderDesign()}
                {activeTab === 'config' && renderConfig()}
            </div>

        </div>
    );
}
