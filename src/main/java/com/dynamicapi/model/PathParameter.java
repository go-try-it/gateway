package com.dynamicapi.model;

import lombok.Data;

@Data
public class PathParameter {
    private String name;
    
    private Boolean required = true;
    
    private String validationRegex;
    
    private String validationErrorMessage;
    
    private String description;
}
