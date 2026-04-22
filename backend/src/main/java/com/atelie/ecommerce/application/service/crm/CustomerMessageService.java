package com.atelie.ecommerce.application.service.crm;


import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import com.atelie.ecommerce.domain.exception.NotFoundException;
import com.atelie.ecommerce.infrastructure.persistence.crm.CustomerMessageEntity;
import com.atelie.ecommerce.infrastructure.persistence.crm.JpaCustomerMessageRepository;
import lombok.RequiredArgsConstructor;
@Service
@RequiredArgsConstructor
public class CustomerMessageService {

    private final JpaCustomerMessageRepository messageRepository;
    private final com.atelie.ecommerce.application.service.marketing.CommunicationService communicationService;

    @Transactional
    public CustomerMessage receiveContactForm(CustomerMessage message) {
        CustomerMessageEntity entity = new CustomerMessageEntity();
        entity.setId(UUID.randomUUID());
        entity.setName(message.getName());
        entity.setEmail(message.getEmail());
        entity.setSubject(message.getSubject());
        entity.setMessage(message.getMessage());
        entity.setCreatedAt(LocalDateTime.now());
        entity.setReplied(false);
        
        CustomerMessageEntity saved = messageRepository.save(entity);

        // Notifica o administrador sobre o novo contato
        java.util.Map<String, Object> context = new java.util.HashMap<>();
        context.put("customer_name", saved.getName());
        context.put("customer_email", saved.getEmail());
        context.put("subject", saved.getSubject());
        context.put("message_content", saved.getMessage());

        communicationService.sendAutomation(
                com.atelie.ecommerce.domain.marketing.model.AutomationType.ADMIN_NEW_CONTACT,
                null, // null enviará para o e-mail padrão do admin configurado no serviço
                context
        );

        return toDomain(saved);
    }

    public List<CustomerMessage> getAllMessages() {
        return messageRepository.findAll().stream().map(this::toDomain).collect(Collectors.toList());
    }

    public List<CustomerMessage> getPendingMessages() {
        return messageRepository.findByReplied(false).stream().map(this::toDomain).collect(Collectors.toList());
    }

    @Transactional
    public CustomerMessage replyToMessage(String messageId, String reply) {
        CustomerMessageEntity entity = messageRepository.findById(UUID.fromString(messageId))
                .orElseThrow(() -> new NotFoundException("Mensagem não encontrada"));

        entity.setReply(reply);
        entity.setReplied(true);
        entity.setRepliedAt(LocalDateTime.now());

        CustomerMessageEntity saved = messageRepository.save(entity);

        // Dispara email para o cliente usando automação CRM_REPLY
        java.util.Map<String, Object> context = new java.util.HashMap<>();
        context.put("customer_name", saved.getName());
        context.put("subject", saved.getSubject());
        context.put("customer_message", saved.getMessage());
        context.put("reply_content", reply);

        communicationService.sendAutomation(
                com.atelie.ecommerce.domain.marketing.model.AutomationType.CRM_REPLY,
                saved.getEmail(),
                context
        );

        return toDomain(saved);
    }

    private CustomerMessage toDomain(CustomerMessageEntity entity) {
        return CustomerMessage.builder()
                .id(entity.getId().toString())
                .name(entity.getName())
                .email(entity.getEmail())
                .subject(entity.getSubject())
                .message(entity.getMessage())
                .reply(entity.getReply())
                .createdAt(entity.getCreatedAt())
                .repliedAt(entity.getRepliedAt())
                .replied(entity.isReplied())
                .build();
    }
}
