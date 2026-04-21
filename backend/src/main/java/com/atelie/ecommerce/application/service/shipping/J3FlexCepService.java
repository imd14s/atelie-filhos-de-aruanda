package com.atelie.ecommerce.application.service.shipping;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.HashSet;
import java.util.Set;

@Service
public class J3FlexCepService {

    private static final Logger logger = LoggerFactory.getLogger(J3FlexCepService.class);
    private final Set<String> validCeps = new HashSet<>();
    private final ResourceLoader resourceLoader;
    private static final String CSV_PATH = "classpath:J3Flex.csv";

    public J3FlexCepService(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    @PostConstruct
    public void initialize() {
        loadCeps();
    }

    private void loadCeps() {
        Resource resource = resourceLoader.getResource(CSV_PATH);
        if (!resource.exists()) {
            logger.error("Arquivo J3Flex.csv não encontrado no classpath: {}", CSV_PATH);
            return;
        }

        logger.info("Carregando CEPs do J3 Flex a partir do classpath: {}", CSV_PATH);
        int count = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(resource.getInputStream()))) {
            String line;
            boolean firstLine = true;
            while ((line = br.readLine()) != null) {
                if (firstLine) {
                    firstLine = false;
                    continue; // Pular cabeçalho
                }
                String[] parts = line.split(",");
                if (parts.length >= 2) {
                    String postalCode = normalizeCep(parts[1]);
                    if (!postalCode.isEmpty()) {
                        validCeps.add(postalCode);
                        count++;
                    }
                }
            }
            logger.info("J3 Flex: {} CEPs carregados com sucesso.", count);
        } catch (Exception e) {
            logger.error("Erro ao ler o arquivo J3Flex.csv do classpath", e);
        }
    }

    public boolean isEligible(String postalCode) {
        if (postalCode == null)
            return false;
        return validCeps.contains(normalizeCep(postalCode));
    }

    private String normalizeCep(String postalCode) {
        if (postalCode == null)
            return "";
        return postalCode.trim().replaceAll("\\D+", "");
    }
}
