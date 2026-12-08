package com.uc.ms_security.service;

import com.uc.ms_security.dto.notification.InternalMatchEventRequestDTO;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class InternalMatchNotificationService {

    private static final Logger logger =
            LoggerFactory.getLogger(InternalMatchNotificationService.class);

    private final UserRepository userRepository;
    private final NotificationService notificationService;

    public void processMatchEvent(InternalMatchEventRequestDTO request) {
        List<Long> recipientIds = sanitizeIds(request.getRecipientUserIds());
        if (recipientIds.isEmpty()) {
            logger.info(
                    "Match event skipped: no valid recipient ids eventType={} matchId={}",
                    request.getEventType(),
                    request.getMatchId()
            );
            return;
        }

        List<User> users = userRepository.findAllById(recipientIds);
        Map<String, Object> context = request.getContext() == null
                ? Map.of()
                : new LinkedHashMap<>(request.getContext());

        Set<String> seenEmails = new LinkedHashSet<>();
        List<NotificationService.MatchEventRecipient> recipients = new ArrayList<>();
        for (User user : users) {
            String email = normalizeEmail(user.getEmail());
            if (email == null || !seenEmails.add(email)) {
                continue;
            }
            recipients.add(new NotificationService.MatchEventRecipient(user.getId(), email));
        }

        if (recipients.isEmpty()) {
            logger.info(
                    "Match event skipped: no deliverable recipients eventType={} matchId={} requestedIds={}",
                    request.getEventType(),
                    request.getMatchId(),
                    recipientIds.size()
            );
            return;
        }

        logger.info(
                "Dispatching match event eventType={} matchId={} requestedIds={} recipients={}",
                request.getEventType(),
                request.getMatchId(),
                recipientIds.size(),
                recipients.size()
        );
        notificationService.sendMatchEvent(
                request.getEventType(),
                request.getMatchId(),
                recipients,
                context
        );
    }

    private List<Long> sanitizeIds(List<Long> recipientUserIds) {
        if (recipientUserIds == null || recipientUserIds.isEmpty()) {
            return List.of();
        }
        LinkedHashSet<Long> ids = new LinkedHashSet<>();
        for (Long id : recipientUserIds) {
            if (id != null && id > 0) {
                ids.add(id);
            }
        }
        return new ArrayList<>(ids);
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return null;
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty() ? null : normalized;
    }
}
