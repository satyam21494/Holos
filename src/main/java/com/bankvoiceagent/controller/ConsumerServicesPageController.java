package com.bankvoiceagent.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ConsumerServicesPageController {

    @GetMapping("/industries/consumer-services")
    public String consumerServicesPage() {
        return "forward:/consumer-services.html";
    }
}
