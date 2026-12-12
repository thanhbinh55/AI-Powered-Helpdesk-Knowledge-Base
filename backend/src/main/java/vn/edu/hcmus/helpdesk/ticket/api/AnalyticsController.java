package vn.edu.hcmus.helpdesk.ticket.api;

import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import vn.edu.hcmus.helpdesk.common.api.ApiResponse;
import vn.edu.hcmus.helpdesk.common.security.ActorPrincipal;
import vn.edu.hcmus.helpdesk.common.security.CurrentActor;
import vn.edu.hcmus.helpdesk.ticket.application.TicketAnalyticsDto;
import vn.edu.hcmus.helpdesk.ticket.application.TicketApplicationService;

@RestController
@RequiredArgsConstructor
public class AnalyticsController {
    private final TicketApplicationService service;

    @GetMapping("/api/v1/admin/analytics/tickets/summary")
    ResponseEntity<ApiResponse<TicketAnalyticsDto>> getTicketSummary(@CurrentActor ActorPrincipal actor) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(ApiResponse.of(service.getTicketSummary(actor)));
    }
}
