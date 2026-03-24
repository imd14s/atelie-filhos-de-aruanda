package com.atelie.ecommerce.application.service.marketing;

import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.NewsletterSubscriber;
import com.atelie.ecommerce.domain.marketing.repository.NewsletterSubscriberRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.JpaUserRepository;
import com.atelie.ecommerce.infrastructure.persistence.auth.entity.UserEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsletterService {

    private final NewsletterSubscriberRepository subscriberRepository;
    private final CommunicationService communicationService;
    private final JpaUserRepository userRepository;

    @Transactional
    public void subscribe(String email) {
        // 1. Sincronizar na entidade User
        UserEntity user = userRepository.findByEmail(email).orElse(null);
        String subscriberName = user != null ? user.getName() : "Inscrito";
        if (user != null) {
            user.setSubscribedNewsletter(true);
            userRepository.save(user);
        }

        // 2. Garantir registro no NewsletterSubscriber
        NewsletterSubscriber subscriber = subscriberRepository.findByEmail(email)
                .orElseGet(() -> NewsletterSubscriber.builder()
                        .email(email)
                        .active(true)
                        .emailVerified(true)
                        .verificationToken(UUID.randomUUID().toString())
                        .build());

        subscriber.setActive(true);
        subscriberRepository.save(subscriber);

        // 3. Agendar e-mail de boas-vindas
        try {
            communicationService.sendAutomation(
                    AutomationType.NEWSLETTER_CONFIRM,
                    email,
                    Map.of("email", email, "name", subscriberName));
        } catch (Exception e) {
            log.error("Erro ao enviar e-mail de boas-vindas para {}: {}", email, e.getMessage());
        }
    }

    @Transactional
    public String verify(String token) {
        NewsletterSubscriber subscriber = subscriberRepository.findByVerificationToken(token)
                .orElseThrow(() -> new NoSuchElementException("Token inválido ou expirado."));

        if (Boolean.TRUE.equals(subscriber.getEmailVerified())) {
            return "E-mail já verificado anteriormente.";
        }

        subscriber.setEmailVerified(true);
        subscriber.setActive(true);
        subscriberRepository.save(subscriber);
        return "Inscrição confirmada com sucesso!";
    }

    @Transactional
    public String unsubscribe(String token) {
        NewsletterSubscriber subscriber = subscriberRepository.findByVerificationToken(token)
                .orElseThrow(() -> new NoSuchElementException("Assinatura não encontrada."));

        if (Boolean.FALSE.equals(subscriber.getActive())) {
            return "Sua inscrição já estava cancelada.";
        }

        subscriber.setActive(false);
        subscriberRepository.save(subscriber);
        return "Inscrição cancelada com sucesso.";
    }

    @Transactional(readOnly = true)
    public Page<NewsletterSubscriber> getAllSubscribers(Pageable pageable) {
        return subscriberRepository.findAll(pageable);
    }

    @Transactional
    public void deleteSubscriber(UUID id) {
        if (!subscriberRepository.existsById(id)) {
            throw new NoSuchElementException("Inscrito não encontrado.");
        }
        subscriberRepository.deleteById(id);
    }
}
