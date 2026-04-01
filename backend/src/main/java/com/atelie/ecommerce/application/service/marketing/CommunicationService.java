package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailQueue;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import com.atelie.ecommerce.infrastructure.persistence.marketing.JpaEmailQueueRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class CommunicationService {

    private final JpaEmailQueueRepository emailQueueRepository;
    private final EmailTemplateService templateService;
    private final EmailService emailService;

    @Transactional
    public void sendAutomation(AutomationType type, String recipient, Map<String, Object> context) {
        EmailQueue.EmailPriority priority = (type == AutomationType.USER_VERIFY
                || type == AutomationType.PASSWORD_RESET
                || type == AutomationType.ORDER_CONFIRM
                || type == AutomationType.ORDER_SHIPPED
                || type == AutomationType.ORDER_OUT_FOR_DELIVERY
                || type == AutomationType.ORDER_PAYMENT_CONFIRMED
                || type == AutomationType.PAYMENT_REJECTED)
                        ? EmailQueue.EmailPriority.HIGH
                        : EmailQueue.EmailPriority.MEDIUM;
        sendAutomation(type, recipient, context, priority);
    }

    @Transactional
    public void sendAutomation(AutomationType type, String recipient, Map<String, Object> context,
            EmailQueue.EmailPriority priority) {
        log.info("Processando automação {} para {} com prioridade {}", type, recipient, priority);

        EmailTemplate template = templateService.getByAutomationType(type);

        String subject;
        String content;
        UUID signatureId = null;

        if (template != null) {
            subject = template.getSubject();
            content = template.getContent();
            signatureId = template.getSignatureId();
        } else {
            log.info("Caindo no fallback (padrão) para o tipo de automação: {}", type);
            DefaultTemplate defaultTpl = getDefaultTemplate(type);
            if (defaultTpl == null) {
                log.warn("Nenhum template ativo e NENHUM FALLBACK encontrado para a automação: {}. O e-mail não será enviado.", type);
                return;
            }
            subject = defaultTpl.subject;
            content = defaultTpl.content;
        }

        if (context != null) {
            for (Map.Entry<String, Object> entry : context.entrySet()) {
                String value = entry.getValue() != null ? entry.getValue().toString() : "";
                subject = subject.replace("{{{" + entry.getKey() + "}}}", value);
                subject = subject.replace("{{" + entry.getKey() + "}}", value);
            }
        }

        if (emailQueueRepository.existsByRecipientAndSubject(recipient, subject)) {
            log.warn("E-mail com assunto '{}' já existe para {}. Ignorando duplicata.", subject, recipient);
            return;
        }

        if (context != null) {
            for (Map.Entry<String, Object> entry : context.entrySet()) {
                String value = entry.getValue() != null ? entry.getValue().toString() : "";
                content = content.replace("{{{" + entry.getKey() + "}}}", value);
                content = content.replace("{{" + entry.getKey() + "}}", value);
            }
        }

        EmailQueue email = EmailQueue.builder()
                .recipient(recipient)
                .subject(subject)
                .content(content)
                .priority(priority != null ? priority : EmailQueue.EmailPriority.LOW)
                .status(priority == EmailQueue.EmailPriority.HIGH ? EmailQueue.EmailStatus.PROCESSING : EmailQueue.EmailStatus.PENDING)
                .type(type.name())
                .signatureId(signatureId)
                .build();

        // Need to convert to entity to save via repository or use EmailQueueService
        // I'll keep the repository here for idempotency check convenience for now, 
        // but it should ideally go through EmailQueueService.
        var savedEntity = emailQueueRepository.save(
            com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailQueueEntity.builder()
                .recipient(email.getRecipient())
                .subject(email.getSubject())
                .content(email.getContent())
                .priority(email.getPriority())
                .status(email.getStatus())
                .type(email.getType())
                .signatureId(email.getSignatureId())
                .build()
        );
        
        email.setId(savedEntity.getId());
        log.info("E-mail de automação {} enfileirado para {} com ID {}", type, recipient, email.getId());

        if (email.getPriority() == EmailQueue.EmailPriority.HIGH) {
            try {
                log.info("Iniciando envio síncrono imediato para {}", recipient);
                email.setLastAttemptAt(java.time.LocalDateTime.now());
                emailService.sendEmail(email);
                
                savedEntity.setStatus(EmailQueue.EmailStatus.SENT);
                savedEntity.setSentAt(java.time.LocalDateTime.now());
                savedEntity.setLastAttemptAt(email.getLastAttemptAt());
                emailQueueRepository.save(savedEntity);
                log.info("Envio síncrono imediato concluído para {}", recipient);
            } catch (Exception e) {
                log.error("Falha no envio imediato para {}: {}. O e-mail voltará para PENDING para o Job.", recipient, e.getMessage());
                savedEntity.setStatus(EmailQueue.EmailStatus.PENDING);
                savedEntity.setLastError(e.getMessage());
                emailQueueRepository.save(savedEntity);
            }
        }
    }

    private record DefaultTemplate(String subject, String content) {}

    private DefaultTemplate getDefaultTemplate(AutomationType type) {
        return switch (type) {
            case USER_VERIFY -> new DefaultTemplate(
                "Bem-vindo! Verifique seu e-mail",
                "Olá {{{name}}},<br><br>Obrigado por se cadastrar no Ateliê Filhos de Aruanda!<br><br>Seu código de verificação é: <b>{{{code}}}</b><br><br>Insira este código no site para ativar sua conta.<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case ORDER_CONFIRM -> new DefaultTemplate(
                "Pedido Recebido: #{{{order_id}}}",
                "Olá {{{customer_name}}},<br><br>Recebemos o seu pedido <b>#{{{order_id}}}</b> com sucesso!<br><br><b>Itens:</b> {{{product_name}}}<br><b>Total:</b> {{{total_amount}}}<br><br>Assim que o pagamento for confirmado, iniciaremos o preparo para envio.<br><br>Obrigado por comprar conosco!<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case ORDER_PAYMENT_CONFIRMED -> new DefaultTemplate(
                "Pagamento Confirmado: Pedido #{{{order_id}}}",
                "Olá {{{customer_name}}},<br><br>Seu pagamento para o pedido <b>#{{{order_id}}}</b> foi confirmado com sucesso!<br><br><b>Itens:</b> {{{product_name}}}<br><b>Total:</b> {{{total_amount}}}<br><br>Já estamos preparando tudo com muito carinho e você receberá atualizações sobre o envio em breve.<br><br>Obrigado por escolher o Ateliê Filhos de Aruanda!"
            );
            case PASSWORD_RESET -> new DefaultTemplate(
                "Recuperação de Acesso",
                "Olá {{{name}}},<br><br>Recebemos uma solicitação para redefinir a senha da sua conta.<br><br>Clique no link abaixo para escolher uma nova senha:<br><a href=\"{{{reset_link}}}\">Redefinir Minha Senha</a><br><br>Este link é válido por 2 horas.<br><br>Se você não solicitou esta alteração, ignore este e-mail.<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case PASSWORD_CHANGE -> new DefaultTemplate(
                "Segurança: Sua senha foi alterada com sucesso",
                "Olá {{{name}}},<br><br>Este é um aviso de segurança para informar que a senha da sua conta no Ateliê Filhos de Aruanda foi alterada recentemente.<br><br>Se foi você quem realizou esta alteração, não é necessário tomar nenhuma ação.<br><br><b>Caso você não tenha solicitado esta mudança, entre em contato imediatamente com nosso suporte.</b><br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case NEWSLETTER_CONFIRM -> new DefaultTemplate(
                "Bem-vindo à nossa Newsletter!",
                "Olá {{{name}}},<br><br>Ficamos felizes em ter você conosco! Agora você receberá em primeira mão nossas novidades, promoções e conteúdos exclusivos.<br><br>Fique de olho na sua caixa de entrada!<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case ORDER_OUT_FOR_DELIVERY -> new DefaultTemplate(
                "Seu pedido está saindo para entrega!",
                "Olá {{{customer_name}}},<br><br>Ótimas notícias! Seu pedido <b>#{{{order_id}}}</b> está saindo para entrega e deve chegar em breve.<br><br>Prepare o coração (e o espaço na estante)!<br><br>Se houver um código de rastreio atualizado, você pode acompanhá-lo aqui: {{{tracking_url}}}<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case ORDER_SHIPPED -> new DefaultTemplate(
                "Pedido Enviado: #{{{order_id}}}",
                "Olá {{{customer_name}}},<br><br>Seu pedido <b>#{{{order_id}}}</b> foi postado e já está a caminho!<br><br>Você pode acompanhar a entrega através do código de rastreio: <b>{{{tracking_url}}}</b><br><br>Obrigado por comprar conosco!<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case PRODUCT_PRICE_DROP -> new DefaultTemplate(
                "O preço baixou! {{{product_name}}} com {{{discount_percentage}}}% OFF",
                "<h1>O preço baixou!</h1><p>Olá {{{customer_name}}},</p><p>O item que você favoritou, <strong>{{{product_name}}}</strong>, agora está saindo por apenas <strong>{{{new_price}}}</strong>!</p><p><a href=\"{{{product_link}}}\">Aproveite agora clicando aqui!</a></p><p>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda</p>"
            );
            case ORDER_DELIVERED -> new DefaultTemplate(
                "Pedido Entregue: #{{{order_id}}}",
                "Olá {{{customer_name}}},<br><br>Seu pedido <b>#{{{order_id}}}</b> foi entregue com sucesso!<br><br>Esperamos que você ame sua nova aquisição. Se puder, nos conte o que achou!<br><br>Obrigado por comprar conosco!<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case ORDER_CANCELLED -> new DefaultTemplate(
                "Pedido Cancelado: #{{{order_id}}}",
                "Olá {{{customer_name}}},<br><br>Informamos que o seu pedido <b>#{{{order_id}}}</b> foi cancelado.<br><br><b>Motivo:</b> {{{reason}}}<br><br>Se você tiver alguma dúvida ou acredita que houve um erro, entre em contato conosco.<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case CRM_REPLY -> new DefaultTemplate(
                "Resposta ao seu contato: {{{subject}}}",
                "Olá {{{customer_name}}},<br><br>Recebemos sua mensagem e aqui está nossa resposta:<br><br><b>Sua Mensagem:</b><br>\"{{{customer_message}}}\"<br><br><b>Nossa Resposta:</b><br>{{{reply_content}}}<br><br>Esperamos ter ajudado! Se precisar de mais alguma coisa, estamos à disposição.<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case PAYMENT_REJECTED -> new DefaultTemplate(
                "Problema com o Pagamento: Pedido #{{{order_id}}}",
                "Olá {{{customer_name}}},<br><br>Gostaríamos de informar que houve um problema com o processamento do pagamento do seu pedido <b>#{{{order_id}}}</b>.<br><br><b>Status:</b> {{{status_message}}}<br><br>Não se preocupe! Seu pedido ainda está reservado, mas você precisará tentar realizar o pagamento novamente ou utilizar outro método.<br><br><a href=\"{{{checkout_link}}}\" style=\"display: inline-block; padding: 10px 20px; background-color: #C9A24D; color: white; text-decoration: none; border-radius: 5px;\">Tentar Novamente</a><br><br>Se precisar de ajuda, entre em contato com nosso suporte.<br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case BLOG_COMMENT_REPLY -> new DefaultTemplate(
                "Ateliê Filhos de Aruanda: Resposta ao seu comentário!",
                "Olá {{{user_name}}},<br><br>Recebemos uma resposta ao seu comentário no post <b>{{{article_title}}}</b>!<br><br><b>Seu Comentário:</b><br>\"{{{comment_content}}}\"<br><br><b>Nossa Resposta:</b><br>{{{reply_content}}}<br><br>Ficamos felizes com sua interação! Confira o post completo aqui: <a href=\"{{{article_link}}}\">{{{article_title}}}</a><br><br>Atenciosamente,<br>Equipe Ateliê Filhos de Aruanda"
            );
            case STAFF_ORDER_PLACED -> new DefaultTemplate(
                "Alerta de Equipe: Novo Pedido Realizado",
                "Olá,<br><br>Um novo pedido foi realizado no Ateliê Filhos de Aruanda.<br><br><b>ID do Pedido:</b> #{{{order_id}}}<br><b>Cliente:</b> {{{customer_name}}}<br><b>Total:</b> {{{total_amount}}}<br><br>Este é um e-mail informativo automático."
            );
            case STAFF_ORDER_CANCELLED -> new DefaultTemplate(
                "Alerta de Equipe: Pedido Cancelado",
                "Olá,<br><br>O pedido <b>#{{{order_id}}}</b> foi cancelado no sistema.<br><br><b>Cliente:</b> {{{customer_name}}}<br><b>Motivo do Cancelamento:</b> {{{reason}}}<br><br>Este é um e-mail informativo automático."
            );
            case STAFF_BLOG_COMMENT -> new DefaultTemplate(
                "Alerta de Equipe: Novo Comentário no Blog",
                "Olá,<br><br>Um novo comentário foi recebido no blog.<br><br><b>Artigo:</b> {{{article_title}}}<br><b>Autor:</b> {{{author_name}}}<br><b>Comentário:</b><br>\"{{{comment_content}}}\"<br><br>Este comentário está pendente de moderação no dashboard.<br><br>Este é um e-mail informativo automático."
            );
            case STAFF_PRODUCT_REVIEW -> new DefaultTemplate(
                "Alerta de Equipe: Nova Avaliação de Produto",
                "Olá,<br><br>Uma nova avaliação de produto foi recebida.<br><br><b>Produto:</b> {{{product_name}}}<br><b>Cliente:</b> {{{customer_name}}}<br><b>Nota:</b> {{{rating}}} estrelas<br><b>Comentário:</b><br>\"{{{comment_content}}}\"<br><br>Este é um e-mail informativo automático."
            );
            default -> null;
        };
    }
}
