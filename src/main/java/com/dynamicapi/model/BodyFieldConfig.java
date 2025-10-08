package com.dynamicapi.model;

import lombok.Data;

@Data
public class BodyFieldConfig {
    private String fieldPath;
    
    private Boolean required = false;
    
    private String validationRegex;
    
    private String validationErrorMessage;
    
    private String fieldType;
    
    private String description;
}
