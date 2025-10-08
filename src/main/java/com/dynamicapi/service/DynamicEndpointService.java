package com.dynamicapi.service;

import com.dynamicapi.model.*;
import com.dynamicapi.repository.ApiContextRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class DynamicEndpointService {
    
    private final ApiContextRepository contextRepository;
    
    @PostConstruct
    public void logRegisteredEndpoints() {
        log.info("Loading dynamic endpoint configurations from database...");
        List<ApiContext> contexts = contextRepository.findAll();
        
        int totalEndpoints = 0;
        for (ApiContext context : contexts) {
            for (EndpointConfig endpoint : context.getEndpoints()) {
                if (endpoint.getActive()) {
                    String fullPath = context.getContextPath() + endpoint.getPath();
                    log.info("Loaded endpoint configuration: {} {}", endpoint.getHttpMethod(), fullPath);
                    totalEndpoints++;
                }
            }
        }
        
        log.info("Loaded {} dynamic endpoint configurations", totalEndpoints);
    }
    
    public void refreshEndpoints() {
        log.info("Refreshing dynamic endpoints...");
        logRegisteredEndpoints();
    }
}
