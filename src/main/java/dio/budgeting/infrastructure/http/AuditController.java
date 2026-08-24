package dio.budgeting.infrastructure.http;

import dio.budgeting.infrastructure.audit.AuditRecorder;
import dio.budgeting.infrastructure.http.response.AuditResponse;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Melhoria: histórico das interações com a IA, do mais recente para o mais antigo. */
@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private static final int MAX_LIMIT = 100;

    private final AuditRecorder audit;

    public AuditController(AuditRecorder audit) {
        this.audit = audit;
    }

    @GetMapping
    public List<AuditResponse> recent(@RequestParam(defaultValue = "20") int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), MAX_LIMIT);
        return audit.recent(safeLimit).stream().map(AuditResponse::from).toList();
    }
}
