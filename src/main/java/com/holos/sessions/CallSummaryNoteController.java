package com.holos.sessions;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}/calls/{sessionId}")
public class CallSummaryNoteController {
    private final CallSummaryNoteService service;
    public CallSummaryNoteController(CallSummaryNoteService service) { this.service = service; }
    @GetMapping("/summary") public List<CallSummaryNote> summary(@PathVariable String tenantId, @PathVariable String sessionId) { return service.list(tenantId, sessionId); }
    @PutMapping("/summary") public CallSummaryNote updateSummary(@PathVariable String tenantId, @PathVariable String sessionId, @RequestBody CallSummaryNoteService.SummaryRequest request) { return service.upsertSummary(tenantId, sessionId, request); }
    @PostMapping("/summary/generate") public CallSummaryNote generate(@PathVariable String tenantId, @PathVariable String sessionId, @RequestParam(defaultValue = "holos") String author) { return service.generate(tenantId, sessionId, author); }
    @PostMapping("/notes") public CallSummaryNote addNote(@PathVariable String tenantId, @PathVariable String sessionId, @RequestBody CallSummaryNoteService.SummaryRequest request) { return service.addNote(tenantId, sessionId, request); }
}
