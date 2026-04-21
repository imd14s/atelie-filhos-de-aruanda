package com.atelie.ecommerce.api.crm;

import com.atelie.ecommerce.application.dto.crm.ContactRequest;
import com.atelie.ecommerce.application.service.crm.CustomerMessageService;
import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;




@RestController
@RequestMapping("/api/contact")
@RequiredArgsConstructor
public class ContactController {

    private final CustomerMessageService messageService;

    @PostMapping
    public ResponseEntity<Void> submit(@Valid @RequestBody ContactRequest request) {
        CustomerMessage message = CustomerMessage.builder()
                .name(request.name())
                .email(request.email())
                .subject(request.subject())
                .message(request.message())
                .build();
        messageService.receiveContactForm(message);
        return ResponseEntity.noContent().build();
    }
}
