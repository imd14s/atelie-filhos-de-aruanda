package com.atelie.ecommerce.application.service.crm;

import com.atelie.ecommerce.application.service.marketing.CommunicationService;
import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import com.atelie.ecommerce.domain.crm.repository.CustomerMessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@Service
@RequiredArgsConstructor
public class CustomerMessageService {

    private final CustomerMessageRepository messageRepository;
    private final CommunicationService communicationService;

    @Transactional
    public CustomerMessage receiveContactForm(CustomerMessage message) {
        CustomerMessage toSave = CustomerMessage.builder()
                .name(message.getName())
                .email(message.getEmail())
                .subject(message.getSubject())
                .message(message.getMessage())
                .createdAt(LocalDateTime.now())
                .replied(false)
                .build();
        
        CustomerMessage saved = messageRepository.save(toSave);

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

        return saved;
    }

    public List<CustomerMessage> getAllMessages() {
        return messageRepository.findAll();
    }

    public List<CustomerMessage> getPendingMessages() {
        return messageRepository.findByReplied(false);
    }

    @Transactional
    public CustomerMessage replyToMessage(String id, String reply) {
        CustomerMessage message = messageRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Mensagem não encontrada"));

        CustomerMessage repliedMessage = CustomerMessage.builder()
                .id(message.getId())
                .name(message.getName())
                .email(message.getEmail())
                .subject(message.getSubject())
                .message(message.getMessage())
                .reply(reply)
                .replied(true)
                .createdAt(message.getCreatedAt())
                .repliedAt(LocalDateTime.now())
                .build();

        CustomerMessage saved = messageRepository.save(repliedMessage);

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

        return saved;
    }
}
