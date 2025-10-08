package com.dynamicapi.controller;

import com.dynamicapi.model.ApiContext;
import com.dynamicapi.service.ConfigImportExportService;
import com.dynamicapi.service.OasImportExportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Slf4j
public class AdminController {
    
    private final ConfigImportExportService configService;
    private final OasImportExportService oasService;
    
    @GetMapping("/config/export")
    public ResponseEntity<String> exportConfig() {
        try {
            String json = configService.exportAllConfigurations();
            return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(json);
        } catch (Exception e) {
            log.error("Error exporting configuration", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }
    
    @PostMapping("/config/import")
    public ResponseEntity<?> importConfig(@RequestBody String json) {
        try {
            configService.importConfigurations(json);
            return ResponseEntity.ok()
                .body(Map.of("message", "Configuration imported successfully"));
        } catch (Exception e) {
            log.error("Error importing configuration", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage()));
        }
    }
    
    @GetMapping("/oas/export/{contextId}")
    public ResponseEntity<String> exportOas(@PathVariable String contextId) {
        try {
            String oas = oasService.exportContextAsOas(contextId);
            return ResponseEntity.ok()
                .contentType(MediaType.valueOf("application/json"))
                .body(oas);
        } catch (Exception e) {
            log.error("Error exporting OAS", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("{\"error\": \"" + e.getMessage() + "\"}");
        }
    }
    
    @PostMapping("/oas/import")
    public ResponseEntity<?> importOas(
            @RequestParam String contextPath,
            @RequestBody String oasJson) {
        try {
            ApiContext context = oasService.importFromOas(oasJson, contextPath);
            return ResponseEntity.ok()
                .body(Map.of(
                    "message", "OAS imported successfully", 
                    "contextId", context.getId(),
                    "contextPath", context.getContextPath(),
                    "endpointCount", context.getEndpoints().size()
                ));
        } catch (Exception e) {
            log.error("Error importing OAS", e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("error", e.getMessage()));
        }
    }
}
