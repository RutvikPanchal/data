package com.sample.sandbox.Service;

import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Configuration
public class SwaggerSummarySortConfig {

    @Bean
    public OpenApiCustomizer sortEndpointsBySummary() {
        return openApi -> {
            if (openApi.getPaths() == null) return;

            // Stream, sort, and collect into a LinkedHashMap to preserve order
            Map<String, PathItem> sortedPaths = openApi.getPaths().entrySet().stream()
                .sorted(Comparator.comparing(entry -> 
                    entry.getValue().readOperationsMap().values().stream()
                        .map(op -> op.getSummary() != null ? op.getSummary().toLowerCase() : "")
                        .findFirst().orElse("")))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, 
                    (e1, e2) -> e1, LinkedHashMap::new));

            Paths paths = new Paths();
            paths.addPathItem("null", null);
            paths.clear();
            openApi.setPaths(paths);
            sortedPaths.forEach((key, value) -> { 
                openApi.getPaths().addPathItem(key, (PathItem)value);
            });
        };
    }
}
