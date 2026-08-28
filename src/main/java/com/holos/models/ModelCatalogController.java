package com.holos.models;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Not tenant-scoped ({@code /api/v1/models}, not {@code /api/v1/tenants/{tenantId}/models}) --
 * unlike most of this codebase's API surface, the model catalog is the same for every tenant; see
 * {@code SecurityConfig} for the authenticated-but-not-tenant-context role rule this route takes,
 * matching the tenant-facing product pages ({@code /console}, {@code /billing}, etc.).
 */
@RestController
@RequestMapping("/api/v1/models")
public class ModelCatalogController {

    private final ModelCatalogService catalogService;

    public ModelCatalogController(ModelCatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @GetMapping
    public ModelCatalogResponse list() {
        return catalogService.catalog();
    }
}
