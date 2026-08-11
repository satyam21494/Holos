package com.bankvoiceagent.controller;

import java.util.Set;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class IndustrySolutionPageController {

    private static final Set<String> SUPPORTED_INDUSTRIES = Set.of(
            "financial-services",
            "healthcare",
            "hotels",
            "insurance",
            "restaurants",
            "retail",
            "telecom",
            "utilities"
    );

    @GetMapping("/industries/{industry}")
    public String industryPage(@PathVariable String industry) {
        if (!SUPPORTED_INDUSTRIES.contains(industry)) {
            return "redirect:/";
        }
        // Bespoke pages are self-contained, so forward internally to keep the
        // canonical /industries/{industry} URL in the address bar (no redirect).
        if ("financial-services".equals(industry)) {
            return "forward:/financial-services.html";
        }
        if ("healthcare".equals(industry)) {
            return "forward:/healthcare.html";
        }
        if ("telecom".equals(industry)) {
            return "forward:/telecom.html";
        }
        if ("hotels".equals(industry)) {
            return "forward:/hotels.html";
        }
        if ("insurance".equals(industry)) {
            return "forward:/insurance.html";
        }
        if ("retail".equals(industry)) {
            return "forward:/retail.html";
        }
        if ("utilities".equals(industry)) {
            return "forward:/utilities.html";
        }
        if ("restaurants".equals(industry)) {
            return "forward:/restaurants.html";
        }
        // The shared template reads its ?industry= param on the client, so keep
        // the redirect for those to preserve the query string.
        return "redirect:/industry-solution.html?industry=" + industry;
    }
}
