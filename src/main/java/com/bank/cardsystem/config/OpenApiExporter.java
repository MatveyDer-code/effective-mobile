package com.bank.cardsystem.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.io.File;
import java.util.Map;

@Slf4j
@Component
public class OpenApiExporter {

    private final RestTemplate restTemplate = new RestTemplate();
    private final String apiDocsUrl = "http://localhost:8080/v3/api-docs";
    private final File outputFile = new File("docs/openapi.yaml");

    @EventListener(ApplicationReadyEvent.class)
    public void exportOpenApi() {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> openApiMap = restTemplate.getForObject(apiDocsUrl, Map.class);

            if (openApiMap == null || openApiMap.isEmpty()) {
                log.warn("OpenAPI спецификация пустая, файл не будет создан");
                return;
            }

            File docsDir = outputFile.getParentFile();
            if (!docsDir.exists() && !docsDir.mkdirs()) {
                log.error("Не удалось создать директорию {}", docsDir.getAbsolutePath());
                return;
            }

            ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
            mapper.writeValue(outputFile, openApiMap);

            log.info("OpenAPI спецификация сохранена в {}", outputFile.getAbsolutePath());
        } catch (Exception e) {
            log.error("Ошибка при экспорте OpenAPI", e);
        }
    }
}