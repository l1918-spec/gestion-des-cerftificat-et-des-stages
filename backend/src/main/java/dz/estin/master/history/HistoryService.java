package dz.estin.master.history;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.Role;
import dz.estin.master.auth.UserAccount;
import dz.estin.master.auth.UserAccountRepository;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HistoryService {

    private final DossierEventRepository events;
    private final UserAccountRepository users;
    private final ObjectMapper objectMapper;

    public HistoryService(DossierEventRepository events, UserAccountRepository users, ObjectMapper objectMapper) {
        this.events = events;
        this.users = users;
        this.objectMapper = objectMapper;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Dossier dossier, DossierAction action, DossierStatus from, DossierStatus to,
                       String reason, AuthenticatedUser actor, Object snapshot) {
        events.save(new DossierEvent(
                dossier.getId(),
                dossier.getStudent().getId(),
                action,
                from,
                to,
                reason,
                actor == null ? null : actor.id(),
                actor == null ? null : actor.role(),
                serialize(snapshot)));
    }

    @Transactional(readOnly = true)
    public List<DossierEventResponse> history(UUID dossierId, boolean staffView) {
        List<DossierEvent> list = events.findByDossierIdOrderByCreatedAtAsc(dossierId);
        Map<UUID, String> emails = staffView ? actorEmails(list) : Map.of();
        return list.stream()
                .map(event -> new DossierEventResponse(
                        event.getId(),
                        event.getAction(),
                        event.getFromStatus(),
                        event.getToStatus(),
                        event.getReason(),
                        staffView ? event.getActorId() : null,
                        staffView ? emails.get(event.getActorId()) : null,
                        event.getActorRole(),
                        event.getCreatedAt(),
                        event.getSnapshot()))
                .toList();
    }

    private Map<UUID, String> actorEmails(List<DossierEvent> list) {
        Set<UUID> ids = list.stream().map(DossierEvent::getActorId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return users.findAllById(ids).stream()
                .collect(Collectors.toMap(UserAccount::getId, UserAccount::getEmail, (a, b) -> a));
    }

    private String serialize(Object snapshot) {
        if (snapshot == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(snapshot);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialize dossier snapshot", ex);
        }
    }

    public record DossierEventResponse(
            UUID id,
            DossierAction action,
            DossierStatus fromStatus,
            DossierStatus toStatus,
            String reason,
            UUID actorId,
            String actorEmail,
            Role actorRole,
            Instant createdAt,
            @JsonRawValue String snapshot) {
    }
}
