package com.dynamicapi.service;

import com.dynamicapi.model.*;
import com.dynamicapi.repository.ApiContextRepository;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import io.swagger.v3.core.util.Json;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class OasImportExportService {
    
    private final ApiContextRepository contextRepository;
    
    public String exportContextAsOas(String contextId) {
        log.info("Exporting context {} as OAS", contextId);
        ApiContext context = contextRepository.findById(contextId)
            .orElseThrow(() -> new RuntimeException("Context not found: " + contextId));
        
        OpenAPI openAPI = new OpenAPI();
        openAPI.setInfo(new Info()
            .title(context.getDescription())
            .version(context.getVersion())
            .description("Generated from Dynamic API Service configuration"));
        
        Paths paths = new Paths();
        for (EndpointConfig endpoint : context.getEndpoints()) {
            if (endpoint.getActive()) {
                PathItem pathItem = createPathItem(endpoint);
                paths.addPathItem(endpoint.getPath(), pathItem);
            }
        }
        openAPI.setPaths(paths);
        
        return Json.pretty(openAPI);
    }
    
    public ApiContext importFromOas(String oasJson, String contextPath) {
        log.info("Importing OAS to context path: {}", contextPath);
        SwaggerParseResult result = new OpenAPIV3Parser().readContents(oasJson, null, null);
        
        if (result.getMessages() != null && !result.getMessages().isEmpty()) {
            log.warn("OAS parse warnings: {}", result.getMessages());
        }
        
        OpenAPI openAPI = result.getOpenAPI();
        if (openAPI == null) {
            throw new RuntimeException("Failed to parse OAS: " + result.getMessages());
        }
        
        ApiContext context = new ApiContext();
        context.setContextPath(contextPath);
        context.setVersion(openAPI.getInfo() != null ? openAPI.getInfo().getVersion() : "1.0");
        context.setDescription(openAPI.getInfo() != null ? openAPI.getInfo().getTitle() : "Imported API");
        context.setActive(true);
        
        if (openAPI.getPaths() != null) {
            for (Map.Entry<String, PathItem> entry : openAPI.getPaths().entrySet()) {
                String path = entry.getKey();
                PathItem pathItem = entry.getValue();
                
                if (pathItem.getGet() != null) {
                    context.getEndpoints().add(createEndpoint(path, "GET", pathItem.getGet()));
                }
                if (pathItem.getPost() != null) {
                    context.getEndpoints().add(createEndpoint(path, "POST", pathItem.getPost()));
                }
                if (pathItem.getPut() != null) {
                    context.getEndpoints().add(createEndpoint(path, "PUT", pathItem.getPut()));
                }
                if (pathItem.getDelete() != null) {
                    context.getEndpoints().add(createEndpoint(path, "DELETE", pathItem.getDelete()));
                }
                if (pathItem.getPatch() != null) {
                    context.getEndpoints().add(createEndpoint(path, "PATCH", pathItem.getPatch()));
                }
            }
        }
        
        return contextRepository.save(context);
    }
    
    private PathItem createPathItem(EndpointConfig endpoint) {
        PathItem pathItem = new PathItem();
        Operation operation = new Operation();
        
        operation.setSummary(endpoint.getDescription());
        operation.setOperationId(endpoint.getId());
        
        List<Parameter> parameters = new ArrayList<>();
        for (PathParameter param : endpoint.getPathParameters()) {
            Parameter oasParam = new Parameter();
            oasParam.setName(param.getName());
            oasParam.setIn("path");
            oasParam.setRequired(param.getRequired());
            oasParam.setDescription(param.getDescription());
            if (param.getValidationRegex() != null) {
                Schema schema = new Schema();
                schema.setType("string");
                schema.setPattern(param.getValidationRegex());
                oasParam.setSchema(schema);
            }
            parameters.add(oasParam);
        }
        
        for (QueryParameter param : endpoint.getQueryParameters()) {
            Parameter oasParam = new Parameter();
            oasParam.setName(param.getName());
            oasParam.setIn("query");
            oasParam.setRequired(param.getRequired());
            oasParam.setDescription(param.getDescription());
            if (param.getValidationRegex() != null) {
                Schema schema = new Schema();
                schema.setType("string");
                schema.setPattern(param.getValidationRegex());
                oasParam.setSchema(schema);
            }
            parameters.add(oasParam);
        }
        
        for (HeaderConfig header : endpoint.getHeaders()) {
            Parameter oasParam = new Parameter();
            oasParam.setName(header.getName());
            oasParam.setIn("header");
            oasParam.setRequired(header.getRequired());
            oasParam.setDescription(header.getDescription());
            if (header.getValidationRegex() != null) {
                Schema schema = new Schema();
                schema.setType("string");
                schema.setPattern(header.getValidationRegex());
                oasParam.setSchema(schema);
            }
            parameters.add(oasParam);
        }
        
        if (!parameters.isEmpty()) {
            operation.setParameters(parameters);
        }
        
        switch (endpoint.getHttpMethod()) {
            case GET:
                pathItem.setGet(operation);
                break;
            case POST:
                pathItem.setPost(operation);
                break;
            case PUT:
                pathItem.setPut(operation);
                break;
            case DELETE:
                pathItem.setDelete(operation);
                break;
            case PATCH:
                pathItem.setPatch(operation);
                break;
            default:
                pathItem.setGet(operation);
        }
        
        return pathItem;
    }
    
    private EndpointConfig createEndpoint(String path, String method, Operation operation) {
        EndpointConfig endpoint = new EndpointConfig();
        endpoint.setId(UUID.randomUUID().toString());
        endpoint.setPath(path);
        endpoint.setHttpMethod(EndpointConfig.HttpMethod.valueOf(method));
        endpoint.setDescription(operation.getSummary() != null ? operation.getSummary() : 
            operation.getDescription() != null ? operation.getDescription() : "Imported endpoint");
        endpoint.setActive(true);
        
        if (operation.getParameters() != null) {
            for (Parameter param : operation.getParameters()) {
                if ("path".equals(param.getIn())) {
                    PathParameter pathParam = new PathParameter();
                    pathParam.setName(param.getName());
                    pathParam.setRequired(param.getRequired() != null ? param.getRequired() : false);
                    pathParam.setDescription(param.getDescription());
                    if (param.getSchema() != null && param.getSchema().getPattern() != null) {
                        pathParam.setValidationRegex(param.getSchema().getPattern());
                    }
                    endpoint.getPathParameters().add(pathParam);
                } else if ("query".equals(param.getIn())) {
                    QueryParameter queryParam = new QueryParameter();
                    queryParam.setName(param.getName());
                    queryParam.setRequired(param.getRequired() != null ? param.getRequired() : false);
                    queryParam.setDescription(param.getDescription());
                    if (param.getSchema() != null && param.getSchema().getPattern() != null) {
                        queryParam.setValidationRegex(param.getSchema().getPattern());
                    }
                    endpoint.getQueryParameters().add(queryParam);
                } else if ("header".equals(param.getIn())) {
                    HeaderConfig headerConfig = new HeaderConfig();
                    headerConfig.setName(param.getName());
                    headerConfig.setRequired(param.getRequired() != null ? param.getRequired() : false);
                    headerConfig.setDescription(param.getDescription());
                    if (param.getSchema() != null && param.getSchema().getPattern() != null) {
                        headerConfig.setValidationRegex(param.getSchema().getPattern());
                    }
                    endpoint.getHeaders().add(headerConfig);
                }
            }
        }
        
        if (operation.getRequestBody() != null) {
            RequestBody requestBody = operation.getRequestBody();
            if (requestBody.getContent() != null) {
                Content content = requestBody.getContent();
                for (Map.Entry<String, MediaType> entry : content.entrySet()) {
                    MediaType mediaType = entry.getValue();
                    if (mediaType.getSchema() != null) {
                        Schema schema = mediaType.getSchema();
                        if (schema.getProperties() != null) {
                            for (Map.Entry<String, Schema> propEntry : ((Map<String, Schema>) schema.getProperties()).entrySet()) {
                                BodyFieldConfig bodyField = new BodyFieldConfig();
                                bodyField.setFieldPath(propEntry.getKey());
                                bodyField.setFieldType(propEntry.getValue().getType() != null ? 
                                    propEntry.getValue().getType() : "string");
                                bodyField.setDescription(propEntry.getValue().getDescription());
                                
                                List<String> required = schema.getRequired();
                                bodyField.setRequired(required != null && required.contains(propEntry.getKey()));
                                
                                if (propEntry.getValue().getPattern() != null) {
                                    bodyField.setValidationRegex(propEntry.getValue().getPattern());
                                }
                                
                                endpoint.getBodyFields().add(bodyField);
                            }
                        }
                    }
                }
            }
        }
        
        return endpoint;
    }
}
