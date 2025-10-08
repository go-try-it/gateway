package com.dynamicapi.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.index.Indexed;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Document(collection = "api_contexts")
@Data
public class ApiContext {
    @Id
    private String id;
    
    @Indexed(unique = true)
    private String contextPath;
    
    private String version;
    
    private String description;
    
    private Boolean active = true;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    private List<EndpointConfig> endpoints = new ArrayList<>();
}
