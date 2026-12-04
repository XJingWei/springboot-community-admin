package org.community.communityadmin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    record NewReport(@NotBlank @Size(max = 100) String subject,
                     @NotBlank @Size(max = 80) String sourceRef,
                     @NotBlank @Size(max = 500) String reason) {}

    record Review(@NotNull @Min(0) Integer version,
                  @NotNull ReportService.Outcome outcome,
                  @NotBlank @Size(max = 40) String reviewer,
                  @NotBlank @Size(max = 500) String note) {}

    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReportService.Report create(@Valid @RequestBody NewReport report) {
        return reports.create(report);
    }

    @GetMapping
    public ReportService.Page list(@RequestParam(required = false) ReportService.State state,
                                   @RequestParam(required = false) @Positive Long before,
                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int limit) {
        return reports.list(state, before, limit);
    }

    @GetMapping("/{id}")
    public ReportService.Report report(@PathVariable @Positive long id) {
        return reports.report(id);
    }

    @PostMapping("/{id}/decisions")
    public ReportService.Report review(@PathVariable @Positive long id, @Valid @RequestBody Review decision) {
        return reports.review(id, decision);
    }

    @GetMapping("/{id}/history")
    public List<ReportService.AuditEvent> history(@PathVariable @Positive long id) {
        return reports.history(id);
    }
}
