package com.atelie.ecommerce.api.crm;

import java.util.List;
import java.util.stream.Collectors;

import com.atelie.ecommerce.application.dto.crm.MessageReplyRequest;
import com.atelie.ecommerce.application.dto.crm.MessageResponse;
import com.atelie.ecommerce.application.service.crm.CustomerMessageService;
import com.atelie.ecommerce.domain.crm.model.CustomerMessage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;





@RestController
@RequestMapping("/api/admin/messages")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class DashboardMessageController {

    private final CustomerMessageService messageService;

    @GetMapping
    public ResponseEntity<List<MessageResponse>> getAll(@RequestParam(required = false) Boolean replied) {
        List<CustomerMessage> messages;
        if (replied != null) {
            if (replied) {
                messages = messageService.getAllMessages().stream()
                        .filter(CustomerMessage::isReplied)
                        .collect(Collectors.toList());
            } else {
                messages = messageService.getPendingMessages();
            }
        } else {
            messages = messageService.getAllMessages();
        }
        
        return ResponseEntity.ok(messages.stream().map(this::toResponse).collect(Collectors.toList()));
    }

    @PostMapping("/{id}/reply")
    public ResponseEntity<MessageResponse> reply(@PathVariable String id, @Valid @RequestBody MessageReplyRequest body) {
        String reply = body.reply();
        CustomerMessage saved = messageService.replyToMessage(id, reply);
        return ResponseEntity.ok(toResponse(saved));
    }

    private MessageResponse toResponse(CustomerMessage domain) {
        return MessageResponse.builder()
                .id(domain.getId())
                .name(domain.getName())
                .email(domain.getEmail())
                .subject(domain.getSubject())
                .message(domain.getMessage())
                .reply(domain.getReply())
                .replied(domain.isReplied())
                .createdAt(domain.getCreatedAt())
                .repliedAt(domain.getRepliedAt())
                .build();
    }
}
