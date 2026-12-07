package com.atelie.ecommerce.domain.marketing.model;

import java.time.LocalDateTime;
import java.util.UUID;

public class EmailTemplate {

    private UUID id;
    private String name;
    private String subject;
    private String content;
    /** Inbox preview text written by the admin (blank = extracted from the body). */
    private String preheader;
    private UUID signatureId;
    private AutomationType automationType;
    private String automationDescription;
    private boolean active;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EmailTemplate() {}

    public EmailTemplate(UUID id, String name, String subject, String content, UUID signatureId,
            AutomationType automationType, String automationDescription, boolean active,
            LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.name = name;
        this.subject = subject;
        this.content = content;
        this.signatureId = signatureId;
        this.automationType = automationType;
        this.automationDescription = automationDescription;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getTitle() { return name; }
    public void setTitle(String title) { this.name = title; }
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getPreheader() { return preheader; }
    public void setPreheader(String preheader) { this.preheader = preheader; }
    public UUID getSignatureId() { return signatureId; }
    public void setSignatureId(UUID signatureId) { this.signatureId = signatureId; }
    public AutomationType getAutomationType() { return automationType; }
    public void setAutomationType(AutomationType automationType) { this.automationType = automationType; }
    public String getAutomationDescription() { return automationDescription; }
    public void setAutomationDescription(String automationDescription) { this.automationDescription = automationDescription; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public static EmailTemplateBuilder builder() { return new EmailTemplateBuilder(); }

    public static class EmailTemplateBuilder {
        private UUID id;
        private String name;
        private String subject;
        private String content;
        private String preheader;
        private UUID signatureId;
        private AutomationType automationType;
        private String automationDescription;
        private boolean active;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;

        public EmailTemplateBuilder id(UUID id) { this.id = id; return this; }
        public EmailTemplateBuilder name(String name) { this.name = name; return this; }
        public EmailTemplateBuilder title(String title) { this.name = title; return this; }
        public EmailTemplateBuilder subject(String subject) { this.subject = subject; return this; }
        public EmailTemplateBuilder content(String content) { this.content = content; return this; }
        public EmailTemplateBuilder preheader(String preheader) { this.preheader = preheader; return this; }
        public EmailTemplateBuilder signatureId(UUID signatureId) { this.signatureId = signatureId; return this; }
        public EmailTemplateBuilder automationType(AutomationType automationType) { this.automationType = automationType; return this; }
        public EmailTemplateBuilder automationDescription(String automationDescription) { this.automationDescription = automationDescription; return this; }
        public EmailTemplateBuilder active(boolean active) { this.active = active; return this; }
        public EmailTemplateBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public EmailTemplateBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public EmailTemplate build() {
            EmailTemplate template = new EmailTemplate(id, name, subject, content, signatureId, automationType,
                    automationDescription, active, createdAt, updatedAt);
            template.setPreheader(preheader);
            return template;
        }
    }
}
