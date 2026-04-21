package com.atelie.ecommerce.api.marketing;
import com.atelie.ecommerce.application.service.marketing.EmailConfigService;
import com.atelie.ecommerce.domain.marketing.model.EmailConfig;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;




@RestController
@RequestMapping("/api/marketing/email-settings")
@RequiredArgsConstructor
public class EmailConfigController {

    private final EmailConfigService emailConfigService;

    @GetMapping
    public ResponseEntity<EmailConfig> getConfig() {
        EmailConfig config = emailConfigService.getConfig();
        if (config == null) {
            return ResponseEntity.ok(new EmailConfig());
        }
        return ResponseEntity.ok(config);
    }

    @PostMapping
    public ResponseEntity<EmailConfig> saveConfig(@RequestBody EmailConfig config) {
        return ResponseEntity.ok(emailConfigService.saveConfig(config));
    }
}
