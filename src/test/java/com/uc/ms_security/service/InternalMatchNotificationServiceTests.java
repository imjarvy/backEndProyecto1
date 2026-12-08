package com.uc.ms_security.service;

import com.uc.ms_security.dto.notification.InternalMatchEventRequestDTO;
import com.uc.ms_security.entity.User;
import com.uc.ms_security.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InternalMatchNotificationServiceTests {

    @Mock
    private UserRepository userRepository;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private InternalMatchNotificationService service;

    @Test
    void forwardsAnnotationContextToNotificationService() {
        User user = new User();
        user.setId(17L);
        user.setEmail("fan@example.com");
        when(userRepository.findAllById(List.of(17L))).thenReturn(List.of(user));

        Map<String, Object> context = Map.of(
                "homeTeamName", "Local",
                "awayTeamName", "Visitante",
                "annotationId", 10,
                "annotationText", "Gol"
        );
        InternalMatchEventRequestDTO request = new InternalMatchEventRequestDTO();
        request.setEventType("ANNOTATION_REGISTERED");
        request.setMatchId(12L);
        request.setRecipientUserIds(List.of(17L));
        request.setContext(context);

        service.processMatchEvent(request);

        verify(notificationService).sendMatchEvent(
                "ANNOTATION_REGISTERED",
                12L,
                List.of(new NotificationService.MatchEventRecipient(
                        17L,
                        "fan@example.com"
                )),
                context
        );
    }
}
