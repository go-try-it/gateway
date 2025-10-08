package com.dynamicapi.service;

import com.dynamicapi.model.*;
import com.dynamicapi.repository.ApiContextRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.client.RestTemplate;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Pattern;

@Controller
@RequiredArgsConstructor
@Slf4j
public class DynamicRequestHandler {
    
    private final ApiContextRepository contextRepository;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate = new RestTemplate();
    
    @RequestMapping("/**")
    public ResponseEntity<?> handleRequest(HttpServletRequest request) throws IOException {
        
        String requestPath = request.getRequestURI();
        String method = request.getMethod();
        
        log.info("Handling dynamic request: {} {}", method, requestPath);
        
        EndpointMatch match = findMatchingEndpoint(requestPath, method);
        
        if (match == null) {
            return ResponseEntity.notFound().build();
        }
        
        try {
            Map<String, String> pathVariables = extractPathVariables(match.context, match.endpoint, requestPath);
            Map<String, String> queryParams = extractQueryParams(request);
            Map<String, String> headers = extractHeaders(request);
            String body = extractBody(request);
            
            ValidationResult validation = validateRequest(match.endpoint, pathVariables, queryParams, headers, body);
            if (!validation.isValid()) {
                return ResponseEntity.badRequest().body(Map.of("errors", validation.getErrors()));
            }
            
            if (match.endpoint.getUpstreamUrl() != null && !match.endpoint.getUpstreamUrl().isEmpty()) {
                return forwardToUpstream(match.endpoint, pathVariables, queryParams, headers, body);
            } else {
                return handleLocalEndpoint(match.endpoint, pathVariables, queryParams, headers, body);
            }
            
        } catch (Exception e) {
            log.error("Error handling request", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("error", "Internal server error: " + e.getMessage()));
        }
    }
    
    private EndpointMatch findMatchingEndpoint(String requestPath, String method) {
        for (ApiContext context : contextRepository.findAll()) {
            for (EndpointConfig endpoint : context.getEndpoints()) {
                if (endpoint.getActive()) {
                    String fullPath = context.getContextPath() + endpoint.getPath();
                    if (pathMatches(fullPath, requestPath) && 
                        endpoint.getHttpMethod().name().equals(method)) {
                        return new EndpointMatch(context, endpoint);
                    }
                }
            }
        }
        return null;
    }
    
    private static class EndpointMatch {
        final ApiContext context;
        final EndpointConfig endpoint;
        
        EndpointMatch(ApiContext context, EndpointConfig endpoint) {
            this.context = context;
            this.endpoint = endpoint;
        }
    }
    
    private boolean pathMatches(String pattern, String path) {
        String regex = pattern.replaceAll("\\{[^}]+\\}", "[^/]+");
        return path.matches(regex);
    }
    
    private Map<String, String> extractPathVariables(ApiContext context, EndpointConfig endpoint, String requestPath) {
        Map<String, String> variables = new HashMap<>();
        String fullPath = context.getContextPath() + endpoint.getPath();
        String[] patternParts = fullPath.split("/");
        String[] pathParts = requestPath.split("/");
        
        for (int i = 0; i < patternParts.length && i < pathParts.length; i++) {
            if (patternParts[i].startsWith("{") && patternParts[i].endsWith("}")) {
                String varName = patternParts[i].substring(1, patternParts[i].length() - 1);
                variables.put(varName, pathParts[i]);
            }
        }
        
        return variables;
    }
    
    private Map<String, String> extractQueryParams(HttpServletRequest request) {
        Map<String, String> params = new HashMap<>();
        if (request.getQueryString() != null) {
            request.getParameterMap().forEach((key, values) -> {
                if (values.length > 0) {
                    params.put(key, values[0]);
                }
            });
        }
        return params;
    }
    
    private Map<String, String> extractHeaders(HttpServletRequest request) {
        Map<String, String> headers = new HashMap<>();
        java.util.Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String headerName = headerNames.nextElement();
            headers.put(headerName.toLowerCase(), request.getHeader(headerName));
        }
        return headers;
    }
    
    private String extractBody(HttpServletRequest request) throws IOException {
        if (request.getContentLength() > 0) {
            return new String(request.getInputStream().readAllBytes());
        }
        return null;
    }
    
    private ValidationResult validateRequest(
            EndpointConfig endpoint,
            Map<String, String> pathVariables,
            Map<String, String> queryParams,
            Map<String, String> headers,
            String body) {
        
        ValidationResult result = new ValidationResult();
        
        for (PathParameter param : endpoint.getPathParameters()) {
            String value = pathVariables.get(param.getName());
            if (param.getRequired() && (value == null || value.isEmpty())) {
                result.addError("Path parameter '" + param.getName() + "' is required");
            } else if (value != null && param.getValidationRegex() != null) {
                if (!Pattern.matches(param.getValidationRegex(), value)) {
                    result.addError(param.getValidationErrorMessage() != null ? 
                        param.getValidationErrorMessage() : 
                        "Path parameter '" + param.getName() + "' does not match required pattern");
                }
            }
        }
        
        for (QueryParameter param : endpoint.getQueryParameters()) {
            String value = queryParams.get(param.getName());
            if (param.getRequired() && (value == null || value.isEmpty())) {
                result.addError("Query parameter '" + param.getName() + "' is required");
            } else if (value != null && param.getValidationRegex() != null) {
                if (!Pattern.matches(param.getValidationRegex(), value)) {
                    result.addError(param.getValidationErrorMessage() != null ? 
                        param.getValidationErrorMessage() : 
                        "Query parameter '" + param.getName() + "' does not match required pattern");
                }
            }
        }
        
        for (HeaderConfig header : endpoint.getHeaders()) {
            String value = headers.get(header.getName().toLowerCase());
            if (header.getRequired() && (value == null || value.isEmpty())) {
                result.addError("Header '" + header.getName() + "' is required");
            } else if (value != null && header.getValidationRegex() != null) {
                if (!Pattern.matches(header.getValidationRegex(), value)) {
                    result.addError(header.getValidationErrorMessage() != null ? 
                        header.getValidationErrorMessage() : 
                        "Header '" + header.getName() + "' does not match required pattern");
                }
            }
        }
        
        if (body != null && !body.isEmpty() && !endpoint.getBodyFields().isEmpty()) {
            try {
                JsonNode jsonBody = objectMapper.readTree(body);
                for (BodyFieldConfig field : endpoint.getBodyFields()) {
                    JsonNode fieldNode = jsonBody.at("/" + field.getFieldPath().replace(".", "/"));
                    
                    if (field.getRequired() && (fieldNode.isMissingNode() || fieldNode.isNull())) {
                        result.addError("Body field '" + field.getFieldPath() + "' is required");
                    } else if (!fieldNode.isMissingNode() && !fieldNode.isNull() && field.getValidationRegex() != null) {
                        String value = fieldNode.asText();
                        if (!Pattern.matches(field.getValidationRegex(), value)) {
                            result.addError(field.getValidationErrorMessage() != null ? 
                                field.getValidationErrorMessage() : 
                                "Body field '" + field.getFieldPath() + "' does not match required pattern");
                        }
                    }
                }
            } catch (Exception e) {
                result.addError("Invalid JSON body: " + e.getMessage());
            }
        }
        
        return result;
    }
    
    private ResponseEntity<?> forwardToUpstream(
            EndpointConfig endpoint,
            Map<String, String> pathVariables,
            Map<String, String> queryParams,
            Map<String, String> headers,
            String body) {
        
        try {
            String url = buildUpstreamUrl(endpoint.getUpstreamUrl(), pathVariables, queryParams);
            
            HttpHeaders httpHeaders = new HttpHeaders();
            headers.forEach(httpHeaders::set);
            
            Object requestBody = body;
            if (!endpoint.getProxyPassThrough() && endpoint.getRequestMappingScript() != null) {
                requestBody = applyMapping(body, endpoint.getRequestMappingScript());
            }
            
            HttpEntity<Object> requestEntity = new HttpEntity<>(requestBody, httpHeaders);
            
            ResponseEntity<String> upstreamResponse = restTemplate.exchange(
                url,
                HttpMethod.valueOf(endpoint.getHttpMethod().name()),
                requestEntity,
                String.class
            );
            
            Object responseBody = upstreamResponse.getBody();
            if (!endpoint.getProxyPassThrough() && endpoint.getResponseMappingScript() != null) {
                responseBody = applyMapping(responseBody, endpoint.getResponseMappingScript());
            }
            
            return ResponseEntity.status(upstreamResponse.getStatusCode())
                .headers(upstreamResponse.getHeaders())
                .body(responseBody);
                
        } catch (Exception e) {
            log.error("Error forwarding to upstream", e);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "Failed to forward request to upstream: " + e.getMessage()));
        }
    }
    
    private String buildUpstreamUrl(String baseUrl, Map<String, String> pathVariables, Map<String, String> queryParams) {
        String url = baseUrl;
        for (Map.Entry<String, String> entry : pathVariables.entrySet()) {
            url = url.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        
        if (!queryParams.isEmpty()) {
            StringBuilder queryString = new StringBuilder("?");
            queryParams.forEach((key, value) -> 
                queryString.append(key).append("=").append(value).append("&")
            );
            url += queryString.substring(0, queryString.length() - 1);
        }
        
        return url;
    }
    
    private Object applyMapping(Object input, String mappingScript) {
        return input;
    }
    
    private ResponseEntity<?> handleLocalEndpoint(
            EndpointConfig endpoint,
            Map<String, String> pathVariables,
            Map<String, String> queryParams,
            Map<String, String> headers,
            String body) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("message", "Dynamic endpoint executed successfully");
        response.put("endpoint", endpoint.getPath());
        response.put("method", endpoint.getHttpMethod());
        response.put("pathVariables", pathVariables);
        response.put("queryParams", queryParams);
        response.put("body", body);
        
        return ResponseEntity.ok(response);
    }
    
    private static class ValidationResult {
        private final java.util.List<String> errors = new java.util.ArrayList<>();
        
        public boolean isValid() {
            return errors.isEmpty();
        }
        
        public void addError(String error) {
            errors.add(error);
        }
        
        public java.util.List<String> getErrors() {
            return errors;
        }
    }
}
