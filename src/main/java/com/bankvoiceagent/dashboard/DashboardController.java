package com.bankvoiceagent.dashboard;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin/dashboard")
    public String dashboard() {
        return "redirect:/dashboard.html";
    }

    @ResponseBody
    @GetMapping("/api/v1/admin/dashboard")
    public DashboardSummary summary() {
        return dashboardService.summary();
    }
}
