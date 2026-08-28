package com.holos.console;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Page routes for the tenant-facing console — the surface the 2026-08-20 frontend audit found
 * missing entirely (see {@code docs/frontend-gap-analysis.md}).
 *
 * <p>Before this, every tenant-scoped capability in the platform — signup, telephony credentials,
 * number/agent binding, knowledge bases — existed only as JSON endpoints with no page that called
 * them, so a customer could not complete a single step of onboarding in a browser.
 *
 * <p>Same redirect-to-static-page shape {@code DashboardController} and {@code GraphEditorController}
 * already use. {@code /signup} is deliberately unauthenticated for the same reason
 * {@code /api/v1/signup} is: there is no principal to authenticate as before the tenant exists.
 * {@code /console} requires a tenant role — see {@code SecurityConfig}.
 */
@Controller
public class ConsoleController {

    /**
     * Forwarded, not redirected, unlike every other route here: the sign-in page needs to keep the
     * {@code ?error} / {@code ?signedout} query Spring Security puts on the URL, and a redirect to
     * {@code /signin.html} would drop it — leaving a failed sign-in looking identical to a fresh
     * one.
     */
    @GetMapping("/signin")
    public String signIn() {
        return "forward:/signin.html";
    }

    @GetMapping("/signup")
    public String signup() {
        return "redirect:/signup.html";
    }

    @GetMapping("/console")
    public String console() {
        return "redirect:/console.html";
    }

    @GetMapping("/knowledge")
    public String knowledge() {
        return "redirect:/knowledge.html";
    }

    @GetMapping("/sms-registration")
    public String smsRegistration() {
        return "redirect:/sms-registration.html";
    }

    @GetMapping("/settings")
    public String settings() {
        return "redirect:/settings.html";
    }

    @GetMapping("/integrations")
    public String integrations() {
        return "redirect:/integrations.html";
    }

    @GetMapping("/operations")
    public String operations() {
        return "redirect:/operations.html";
    }

    @GetMapping("/live-calls")
    public String liveCalls() {
        return "redirect:/live-calls.html";
    }

    @GetMapping("/inbox")
    public String inbox() {
        return "redirect:/inbox.html";
    }

    @GetMapping("/billing")
    public String billing() {
        return "redirect:/billing.html";
    }

    @GetMapping("/models")
    public String models() {
        return "redirect:/models.html";
    }
}
