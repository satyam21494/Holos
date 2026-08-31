package com.holos.status;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Same redirect-to-static-page shape {@code ConsoleController}/{@code DashboardController}
 * already use. */
@Controller
public class StatusPageController {

    @GetMapping("/status")
    public String status() {
        return "redirect:/status.html";
    }
}
