package com.dynamicapi.model;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
public class EndpointConfig {
    private String id;
    
    private String path;
    
    private HttpMethod httpMethod;
    
    private String description;
    
    private Boolean active = true;
    
    private String upstreamUrl;
    
    private String requestMappingScript;
    
    private String responseMappingScript;
    
    private Boolean proxyPassThrough = false;
    
    private LocalDateTime createdAt = LocalDateTime.now();
    
    private LocalDateTime updatedAt = LocalDateTime.now();
    
    private List<PathParameter> pathParameters = new ArrayList<>();
    
    private List<QueryParameter> queryParameters = new ArrayList<>();
    
    private List<HeaderConfig> headers = new ArrayList<>();
    
    private List<BodyFieldConfig> bodyFields = new ArrayList<>();
    
    public enum HttpMethod {
        GET, POST, PUT, DELETE, PATCH, HEAD, OPTIONS
    }
}
