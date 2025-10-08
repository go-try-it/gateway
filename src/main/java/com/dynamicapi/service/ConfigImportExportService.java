package com.dynamicapi.service;

import com.dynamicapi.model.ApiContext;
import com.dynamicapi.repository.ApiContextRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ConfigImportExportService {
    
    private final ApiContextRepository contextRepository;
    private final ObjectMapper objectMapper;
    
    public String exportAllConfigurations() throws JsonProcessingException {
        log.info("Exporting all configurations");
        List<ApiContext> contexts = contextRepository.findAll();
        return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(contexts);
    }
    
    public void importConfigurations(String json) throws JsonProcessingException {
        log.info("Importing configurations");
        List<ApiContext> contexts = objectMapper.readValue(json, 
            new TypeReference<List<ApiContext>>() {});
        
        for (ApiContext context : contexts) {
            Optional<ApiContext> existing = contextRepository.findByContextPath(context.getContextPath());
            if (existing.isPresent()) {
                log.info("Updating existing context: {}", context.getContextPath());
                context.setId(existing.get().getId());
            } else {
                log.info("Creating new context: {}", context.getContextPath());
            }
            contextRepository.save(context);
        }
        
        log.info("Successfully imported {} contexts", contexts.size());
    }
}
