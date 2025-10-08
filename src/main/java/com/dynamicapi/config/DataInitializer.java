package com.dynamicapi.config;

import com.dynamicapi.model.*;
import com.dynamicapi.repository.ApiContextRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {
    
    private final ApiContextRepository contextRepository;
    
    @Override
    public void run(String... args) {
        log.info("Initializing sample data...");
        
        contextRepository.deleteAll();
        
        ApiContext v1Context = new ApiContext();
        v1Context.setContextPath("/api/v1");
        v1Context.setVersion("1.0.0");
        v1Context.setDescription("Version 1 API");
        v1Context.setActive(true);
        
        EndpointConfig getUserEndpoint = new EndpointConfig();
        getUserEndpoint.setId(UUID.randomUUID().toString());
        getUserEndpoint.setPath("/users/{userId}");
        getUserEndpoint.setHttpMethod(EndpointConfig.HttpMethod.GET);
        getUserEndpoint.setDescription("Get user by ID");
        getUserEndpoint.setActive(true);
        getUserEndpoint.setProxyPassThrough(false);
        
        PathParameter userIdParam = new PathParameter();
        userIdParam.setName("userId");
        userIdParam.setRequired(true);
        userIdParam.setValidationRegex("^[0-9]+$");
        userIdParam.setValidationErrorMessage("User ID must be a positive number");
        userIdParam.setDescription("Numeric user identifier");
        getUserEndpoint.getPathParameters().add(userIdParam);
        
        QueryParameter includeDetailsParam = new QueryParameter();
        includeDetailsParam.setName("includeDetails");
        includeDetailsParam.setRequired(false);
        includeDetailsParam.setValidationRegex("^(true|false)$");
        includeDetailsParam.setValidationErrorMessage("includeDetails must be true or false");
        includeDetailsParam.setDefaultValue("false");
        getUserEndpoint.getQueryParameters().add(includeDetailsParam);
        
        v1Context.getEndpoints().add(getUserEndpoint);
        
        EndpointConfig createUserEndpoint = new EndpointConfig();
        createUserEndpoint.setId(UUID.randomUUID().toString());
        createUserEndpoint.setPath("/users");
        createUserEndpoint.setHttpMethod(EndpointConfig.HttpMethod.POST);
        createUserEndpoint.setDescription("Create a new user");
        createUserEndpoint.setActive(true);
        createUserEndpoint.setProxyPassThrough(false);
        
        BodyFieldConfig emailField = new BodyFieldConfig();
        emailField.setFieldPath("email");
        emailField.setRequired(true);
        emailField.setValidationRegex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
        emailField.setValidationErrorMessage("Invalid email format");
        emailField.setFieldType("string");
        createUserEndpoint.getBodyFields().add(emailField);
        
        BodyFieldConfig nameField = new BodyFieldConfig();
        nameField.setFieldPath("name");
        nameField.setRequired(true);
        nameField.setValidationRegex("^[A-Za-z\\s]{2,50}$");
        nameField.setValidationErrorMessage("Name must be 2-50 characters and contain only letters and spaces");
        nameField.setFieldType("string");
        createUserEndpoint.getBodyFields().add(nameField);
        
        HeaderConfig contentTypeHeader = new HeaderConfig();
        contentTypeHeader.setName("Content-Type");
        contentTypeHeader.setRequired(true);
        contentTypeHeader.setValidationRegex("^application/json$");
        contentTypeHeader.setValidationErrorMessage("Content-Type must be application/json");
        createUserEndpoint.getHeaders().add(contentTypeHeader);
        
        v1Context.getEndpoints().add(createUserEndpoint);
        
        EndpointConfig proxyEndpoint = new EndpointConfig();
        proxyEndpoint.setId(UUID.randomUUID().toString());
        proxyEndpoint.setPath("/proxy/todos/{id}");
        proxyEndpoint.setHttpMethod(EndpointConfig.HttpMethod.GET);
        proxyEndpoint.setDescription("Proxy pass-through to JSONPlaceholder API");
        proxyEndpoint.setActive(true);
        proxyEndpoint.setProxyPassThrough(true);
        proxyEndpoint.setUpstreamUrl("https://jsonplaceholder.typicode.com/todos/{id}");
        
        PathParameter idParam = new PathParameter();
        idParam.setName("id");
        idParam.setRequired(true);
        idParam.setValidationRegex("^[1-9][0-9]*$");
        idParam.setValidationErrorMessage("ID must be a positive number");
        proxyEndpoint.getPathParameters().add(idParam);
        
        v1Context.getEndpoints().add(proxyEndpoint);
        
        contextRepository.save(v1Context);
        
        ApiContext v2Context = new ApiContext();
        v2Context.setContextPath("/api/v2");
        v2Context.setVersion("2.0.0");
        v2Context.setDescription("Version 2 API");
        v2Context.setActive(true);
        
        EndpointConfig searchProductsEndpoint = new EndpointConfig();
        searchProductsEndpoint.setId(UUID.randomUUID().toString());
        searchProductsEndpoint.setPath("/products/search");
        searchProductsEndpoint.setHttpMethod(EndpointConfig.HttpMethod.GET);
        searchProductsEndpoint.setDescription("Search products in v2 API");
        searchProductsEndpoint.setActive(true);
        searchProductsEndpoint.setProxyPassThrough(false);
        
        QueryParameter queryParam = new QueryParameter();
        queryParam.setName("q");
        queryParam.setRequired(true);
        queryParam.setValidationRegex("^[A-Za-z0-9\\s]{3,100}$");
        queryParam.setValidationErrorMessage("Search query must be 3-100 characters");
        searchProductsEndpoint.getQueryParameters().add(queryParam);
        
        QueryParameter limitParam = new QueryParameter();
        limitParam.setName("limit");
        limitParam.setRequired(false);
        limitParam.setValidationRegex("^[1-9][0-9]?$|^100$");
        limitParam.setValidationErrorMessage("Limit must be between 1 and 100");
        limitParam.setDefaultValue("10");
        searchProductsEndpoint.getQueryParameters().add(limitParam);
        
        v2Context.getEndpoints().add(searchProductsEndpoint);
        
        EndpointConfig transformEndpoint = new EndpointConfig();
        transformEndpoint.setId(UUID.randomUUID().toString());
        transformEndpoint.setPath("/posts/{postId}");
        transformEndpoint.setHttpMethod(EndpointConfig.HttpMethod.GET);
        transformEndpoint.setDescription("Endpoint with schema transformation capability");
        transformEndpoint.setActive(true);
        transformEndpoint.setProxyPassThrough(false);
        transformEndpoint.setUpstreamUrl("https://jsonplaceholder.typicode.com/posts/{postId}");
        transformEndpoint.setRequestMappingScript("");
        transformEndpoint.setResponseMappingScript("");
        
        PathParameter postIdParam = new PathParameter();
        postIdParam.setName("postId");
        postIdParam.setRequired(true);
        postIdParam.setValidationRegex("^[1-9][0-9]*$");
        postIdParam.setValidationErrorMessage("Post ID must be a positive number");
        transformEndpoint.getPathParameters().add(postIdParam);
        
        v2Context.getEndpoints().add(transformEndpoint);
        
        contextRepository.save(v2Context);
        
        log.info("Sample data initialized successfully!");
        log.info("Created {} contexts with {} endpoints total", 
            contextRepository.count(), 
            v1Context.getEndpoints().size() + v2Context.getEndpoints().size());
    }
}
