package org.community.communityadmin;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ReportService {
    public enum State { PENDING, RESOLVED, DISMISSED }
    public enum Outcome { RESOLVED, DISMISSED }
    public record Report(long id, String subject, String sourceRef, String reason, State state, int version,
                         OffsetDateTime createdAt) {}
    public record Page(List<Report> items, Long nextCursor) {}
    public record AuditEvent(long id, State previousState, State newState, String reviewer, String note,
                             OffsetDateTime occurredAt) {}

    private static final RowMapper<Report> REPORT = (row, number) ->
            new Report(row.getLong("id"), row.getString("subject"), row.getString("source_ref"),
                    row.getString("reason"), State.valueOf(row.getString("state")), row.getInt("version"),
                    row.getObject("created_at", OffsetDateTime.class));

    private final JdbcClient db;

    public ReportService(JdbcClient db) {
        this.db = db;
    }

    @Transactional
    public Report create(ReportController.NewReport report) {
        var key = new GeneratedKeyHolder();
        db.sql("INSERT INTO reports (subject, source_ref, reason) VALUES (?, ?, ?)")
                .params(report.subject().strip(), report.sourceRef().strip(), report.reason().strip())
                .update(key, "ID");
        return report(Objects.requireNonNull(key.getKey()).longValue());
    }

    public Page list(State state, Long before, int limit) {
        long boundary = before == null ? Long.MAX_VALUE : before;
        List<Report> rows = state == null
                ? db.sql("SELECT * FROM reports WHERE id < ? ORDER BY id DESC LIMIT ?")
                    .params(boundary, limit + 1).query(REPORT).list()
                : db.sql("SELECT * FROM reports WHERE state = ? AND id < ? ORDER BY id DESC LIMIT ?")
                    .params(state.name(), boundary, limit + 1).query(REPORT).list();
        if (rows.size() <= limit) return new Page(rows, null);
        return new Page(List.copyOf(rows.subList(0, limit)), rows.get(limit - 1).id());
    }

    public Report report(long id) {
        return db.sql("SELECT * FROM reports WHERE id = ?").param(id).query(REPORT).optional()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Report not found"));
    }

    @Transactional
    public Report review(long id, ReportController.Review decision) {
        int updated = db.sql("""
                UPDATE reports SET state = ?, version = version + 1
                WHERE id = ? AND state = 'PENDING' AND version = ?
                """).params(decision.outcome().name(), id, decision.version()).update();
        if (updated == 0) {
            report(id);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Report already reviewed or version changed");
        }
        db.sql("""
                INSERT INTO review_events (report_id, previous_state, new_state, reviewer, note)
                VALUES (?, 'PENDING', ?, ?, ?)
                """).params(id, decision.outcome().name(), decision.reviewer().strip(), decision.note().strip())
                .update();
        return report(id);
    }

    public List<AuditEvent> history(long id) {
        report(id);
        return db.sql("SELECT * FROM review_events WHERE report_id = ? ORDER BY id")
                .param(id).query((row, number) -> new AuditEvent(
                        row.getLong("id"), State.valueOf(row.getString("previous_state")),
                        State.valueOf(row.getString("new_state")), row.getString("reviewer"), row.getString("note"),
                        row.getObject("occurred_at", OffsetDateTime.class))).list();
    }
}
