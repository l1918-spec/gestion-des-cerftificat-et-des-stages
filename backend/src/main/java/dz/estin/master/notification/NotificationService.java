package dz.estin.master.notification;

import dz.estin.master.auth.UserAccount;
import dz.estin.master.auth.UserAccountRepository;
import dz.estin.master.common.api.PageParams;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private static final Map<String, String> SORTABLE = Map.of("createdAt", "createdAt");

    private final NotificationRepository notifications;
    private final UserAccountRepository users;
    private final MailService mailService;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, UserAccountRepository users,
                               MailService mailService, Clock clock) {
        this.notifications = notifications;
        this.users = users;
        this.mailService = mailService;
        this.clock = clock;
    }

    @Transactional
    public void dossierDecided(Dossier dossier, DossierStatus newStatus, String reason, boolean revised) {
        UserAccount account = users.findByStudent_Id(dossier.getStudent().getId()).orElse(null);
        if (account == null) {
            return;
        }
        NotificationType type = typeFor(newStatus, revised);
        String title = titleFor(type, dossier);
        String message = messageFor(newStatus, reason);
        notifications.save(new Notification(account.getId(), type, title, message, dossier.getId()));
        mailService.sendAfterCommit(account.getEmail(), "ESTIN-Master : " + title, message
                + "\n\nConsultez votre espace ESTIN-Master pour plus de détails.");
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(UUID userId, boolean unreadOnly, Integer page, Integer pageSize) {
        Pageable pageable = PageParams.of(page, pageSize, "createdAt", "desc", SORTABLE, "createdAt");
        Page<Notification> result = unreadOnly
                ? notifications.findByUserIdAndReadAtIsNull(userId, pageable)
                : notifications.findByUserId(userId, pageable);
        return result.map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(UUID userId) {
        return notifications.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationResponse markRead(UUID userId, UUID notificationId) {
        Notification notification = notifications.findByIdAndUserId(notificationId, userId)
                .orElseThrow(() -> ApiException.notFound("Notification introuvable."));
        notification.markRead(clock.instant());
        return NotificationResponse.from(notification);
    }

    @Transactional
    public int markAllRead(UUID userId) {
        return notifications.markAllRead(userId, clock.instant());
    }

    private static NotificationType typeFor(DossierStatus status, boolean revised) {
        if (revised) {
            return NotificationType.DECISION_REVISED;
        }
        return switch (status) {
            case APPROVED -> NotificationType.DOSSIER_APPROVED;
            case REJECTED -> NotificationType.DOSSIER_REJECTED;
            default -> NotificationType.CORRECTION_REQUESTED;
        };
    }

    private static String titleFor(NotificationType type, Dossier dossier) {
        String subject = dossier.getType().getLabel() + " « " + dossier.getTitle() + " »";
        return switch (type) {
            case DOSSIER_APPROVED -> subject + " validé(e)";
            case DOSSIER_REJECTED -> subject + " refusé(e)";
            case CORRECTION_REQUESTED -> subject + " : correction demandée";
            case DECISION_REVISED -> subject + " : décision modifiée";
        };
    }

    private static String messageFor(DossierStatus status, String reason) {
        StringBuilder message = new StringBuilder("Nouveau statut de votre dossier : ")
                .append(status.getLabel()).append('.');
        if (reason != null && !reason.isBlank()) {
            message.append("\nMotif : ").append(reason);
        }
        if (status == DossierStatus.NEEDS_COMPLETION) {
            message.append("\nModifiez le dossier puis soumettez-le de nouveau.");
        }
        return message.toString();
    }

    public record NotificationResponse(UUID id, NotificationType type, String title, String message, UUID dossierId,
                                       boolean read, Instant createdAt) {
        static NotificationResponse from(Notification notification) {
            return new NotificationResponse(notification.getId(), notification.getType(), notification.getTitle(),
                    notification.getMessage(), notification.getDossierId(), notification.getReadAt() != null,
                    notification.getCreatedAt());
        }
    }
}
