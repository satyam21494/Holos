package com.bankvoiceagent.industry;

import jakarta.annotation.PostConstruct;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class IndustryModuleCatalog {

    private final List<IndustryModule> discoveredModules;
    private final Map<IndustryType, IndustryModule> modules = new EnumMap<>(IndustryType.class);

    public IndustryModuleCatalog(List<IndustryModule> discoveredModules) {
        this.discoveredModules = discoveredModules;
    }

    @PostConstruct
    void indexModules() {
        modules.clear();
        discoveredModules.forEach(module -> {
            IndustryModule previous = modules.put(module.type(), module);
            if (previous != null) {
                throw new IllegalStateException("Duplicate industry module: " + module.type());
            }
        });
        if (modules.size() != IndustryType.values().length) {
            throw new IllegalStateException("Every industry must have a registered Holos module.");
        }
    }

    public IndustryModule moduleFor(IndustryType type) {
        IndustryModule module = modules.get(type);
        if (module == null) {
            throw new IllegalArgumentException("Industry module is not registered: " + type.slug());
        }
        return module;
    }

    public List<IndustryModuleSummary> summaries() {
        return modules.values().stream()
                .sorted(Comparator.comparing(module -> module.type().slug()))
                .map(IndustryModuleSummary::from)
                .toList();
    }
}
