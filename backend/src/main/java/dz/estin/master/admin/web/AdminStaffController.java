package dz.estin.master.admin.web;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.Authorities;
import dz.estin.master.auth.StaffService;
import dz.estin.master.auth.dto.AuthDtos.StaffCreateRequest;
import dz.estin.master.auth.dto.AuthDtos.StaffResponse;
import dz.estin.master.auth.dto.AuthDtos.StaffStatusRequest;
import dz.estin.master.common.api.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/staff")
@PreAuthorize(Authorities.SUPER_ADMIN)
@Tag(name = "Administration : comptes du personnel")
public class AdminStaffController {

    private final StaffService staffService;

    public AdminStaffController(StaffService staffService) {
        this.staffService = staffService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un compte examinateur ou administrateur")
    public ApiResponse<StaffResponse> create(@AuthenticationPrincipal AuthenticatedUser user,
                                             @Valid @RequestBody StaffCreateRequest request) {
        return ApiResponse.ok(staffService.create(user, request), "Compte créé.");
    }

    @GetMapping
    @Operation(summary = "Lister les comptes du personnel")
    public ApiResponse<List<StaffResponse>> list(@RequestParam(required = false) Integer page,
                                                 @RequestParam(required = false) Integer pageSize,
                                                 @RequestParam(required = false) String sort,
                                                 @RequestParam(required = false) String order) {
        return ApiResponse.page(staffService.list(page, pageSize, sort, order));
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Activer ou désactiver un compte")
    public ApiResponse<StaffResponse> changeStatus(@AuthenticationPrincipal AuthenticatedUser user,
                                                   @PathVariable UUID id,
                                                   @Valid @RequestBody StaffStatusRequest request) {
        return ApiResponse.ok(staffService.changeStatus(user, id, request.status()), "Statut du compte modifié.");
    }
}
