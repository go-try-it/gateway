package com.dynamicapi.model;

import lombok.Data;

@Data
public class QueryParameter {
    private String name;
    
    private Boolean required = false;
    
    private String validationRegex;
    
    private String validationErrorMessage;
    
    private String defaultValue;
    
    private String description;
}
