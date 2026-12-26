package dz.estin.master.student;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.api.ApiResponse;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.DossierSummary;
import dz.estin.master.dossier.dto.DossierDtos.QuotaResponse;
import dz.estin.master.dossier.service.DossierService;
import dz.estin.master.eligibility.EligibilityResponse;
import dz.estin.master.notification.NotificationService;
import dz.estin.master.notification.NotificationService.NotificationResponse;
import dz.estin.master.student.StudentSpaceService.StudentDashboard;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Espace étudiant")
public class MeController {

    private final StudentSpaceService studentSpaceService;
    private final DossierService dossierService;
    private final NotificationService notificationService;

    public MeController(StudentSpaceService studentSpaceService, DossierService dossierService,
                        NotificationService notificationService) {
        this.studentSpaceService = studentSpaceService;
        this.dossierService = dossierService;
        this.notificationService = notificationService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Tableau de bord étudiant : admissibilité, quotas, statuts, remarques")
    public ApiResponse<StudentDashboard> dashboard(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.ok(studentSpaceService.dashboard(user));
    }

    @GetMapping("/eligibility")
    @Operation(summary = "Détail du calcul d'admissibilité au Master")
    public ApiResponse<EligibilityResponse> eligibility(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.ok(studentSpaceService.eligibility(user));
    }

    @GetMapping("/quotas")
    @Operation(summary = "Places utilisées et restantes par type de dossier")
    public ApiResponse<List<QuotaResponse>> quotas(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.ok(studentSpaceService.quotas(user));
    }

    @GetMapping("/records")
    @Operation(summary = "Liste paginée de mes dossiers")
    public ApiResponse<List<DossierSummary>> records(@AuthenticationPrincipal AuthenticatedUser user,
                                                     @RequestParam(required = false) DossierType type,
                                                     @RequestParam(required = false) DossierStatus status,
                                                     @RequestParam(required = false) Integer page,
                                                     @RequestParam(required = false) Integer pageSize,
                                                     @RequestParam(required = false) String sort,
                                                     @RequestParam(required = false) String order) {
        return ApiResponse.page(dossierService.listMine(user, type, status, page, pageSize, sort, order));
    }

    @GetMapping("/notifications")
    @Operation(summary = "Mes notifications")
    public ApiResponse<List<NotificationResponse>> notifications(@AuthenticationPrincipal AuthenticatedUser user,
                                                                 @RequestParam(defaultValue = "false") boolean unreadOnly,
                                                                 @RequestParam(required = false) Integer page,
                                                                 @RequestParam(required = false) Integer pageSize) {
        return ApiResponse.page(notificationService.list(user.id(), unreadOnly, page, pageSize));
    }

    @PostMapping("/notifications/{id}/read")
    @Operation(summary = "Marquer une notification comme lue")
    public ApiResponse<NotificationResponse> markRead(@AuthenticationPrincipal AuthenticatedUser user,
                                                      @PathVariable UUID id) {
        return ApiResponse.ok(notificationService.markRead(user.id(), id));
    }

    @PostMapping("/notifications/read-all")
    @Operation(summary = "Marquer toutes les notifications comme lues")
    public ApiResponse<Map<String, Integer>> markAllRead(@AuthenticationPrincipal AuthenticatedUser user) {
        return ApiResponse.ok(Map.of("updated", notificationService.markAllRead(user.id())));
    }
}
