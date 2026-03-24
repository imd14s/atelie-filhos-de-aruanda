package com.atelie.ecommerce.api.marketing;

import com.atelie.ecommerce.application.service.marketing.EmailTemplateService;
import com.atelie.ecommerce.domain.marketing.model.AutomationType;
import com.atelie.ecommerce.domain.marketing.model.EmailTemplate;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/marketing/email-templates")
@RequiredArgsConstructor
public class EmailTemplateController {

    private final EmailTemplateService templateService;

    @GetMapping
    public ResponseEntity<List<EmailTemplate>> listAll() {
        return ResponseEntity.ok(templateService.getAllTemplates());
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmailTemplate> getById(@PathVariable UUID id) {
        try {
            return ResponseEntity.ok(templateService.getTemplateById(id));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PostMapping
    public ResponseEntity<EmailTemplate> create(@RequestBody EmailTemplate template) {
        if (template.getSlug() == null || template.getSlug().trim().isEmpty()) {
            if (template.getAutomationType() != null) {
                template.setSlug(template.getAutomationType().name());
            } else {
                return ResponseEntity.badRequest().build();
            }
        }

        if (template.getAutomationType() == null) {
            try {
                template.setAutomationType(AutomationType.valueOf(template.getSlug().toUpperCase()));
            } catch (Exception e) {
                // Slug manual
            }
        }

        template.setId(null);
        return ResponseEntity.ok(templateService.saveTemplate(template));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmailTemplate> update(@PathVariable UUID id, @RequestBody EmailTemplate template) {
        try {
            EmailTemplate existing = templateService.getTemplateById(id);
            existing.setName(template.getName());
            existing.setSubject(template.getSubject());
            existing.setContent(template.getContent());
            existing.setSignatureId(template.getSignatureId());
            existing.setAutomationType(template.getAutomationType());
            existing.setActive(template.isActive());

            if (template.getAutomationType() != null) {
                existing.setSlug(template.getAutomationType().name());
            } else if (template.getSlug() != null) {
                existing.setSlug(template.getSlug().toUpperCase());
                try {
                    existing.setAutomationType(AutomationType.valueOf(template.getSlug().toUpperCase()));
                } catch (Exception e) {
                    // Slug manual
                }
            }
            return ResponseEntity.ok(templateService.saveTemplate(existing));
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        try {
            templateService.deleteTemplate(id);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.notFound().build();
        }
    }
}
