package com.example.demo.service;

import com.example.demo.entity.Feedback;
import com.example.demo.entity.Resident;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.FeedbackRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Phản ánh: cư dân chỉ gửi cho căn của mình; Ban quản lý trả lời thì cư dân nhận thông báo. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FeedbackServiceTest {

    @Mock private FeedbackRepository repository;
    @Mock private ResidentAccessService access;
    @Mock private NotificationService notificationService;

    private FeedbackService service;

    @BeforeEach
    void setUp() {
        service = new FeedbackService(repository, access, notificationService);
        Resident me = new Resident();
        me.setId(11L);
        me.setFullName("Nguyễn Văn A");
        when(access.currentResident("p1")).thenReturn(me);
        when(access.belongsTo("p1", "a0002")).thenReturn(true);
        when(access.belongsTo("p1", "A0003")).thenReturn(false);
        when(repository.save(any(Feedback.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void residentSubmitsForOwnApartment() {
        Feedback f = service.submit("p1", Map.of("apartmentNumber", "a0002", "category", "repair",
                "title", " Vòi nước rò rỉ ", "content", "Vòi bếp bị rò từ hôm qua"));

        assertThat(f.getApartmentNumber()).isEqualTo("A0002");
        assertThat(f.getCategory()).isEqualTo("REPAIR");
        assertThat(f.getTitle()).isEqualTo("Vòi nước rò rỉ");
        assertThat(f.getStatus()).isEqualTo("NEW");
        assertThat(f.getResidentId()).isEqualTo(11L);
    }

    @Test
    void cannotSubmitForAnotherApartmentOrWithoutContent() {
        assertThatThrownBy(() -> service.submit("p1", Map.of("apartmentNumber", "A0003", "category", "REPAIR",
                "title", "x", "content", "y"))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.submit("p1", Map.of("apartmentNumber", "a0002", "category", "REPAIR",
                "title", "x", "content", " "))).isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> service.submit("p1", Map.of("apartmentNumber", "a0002", "category", "SPAM",
                "title", "x", "content", "y"))).isInstanceOf(BusinessException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void resolvingNeedsReplyAndNotifiesResident() {
        Feedback f = new Feedback();
        f.setId(5L);
        f.setResidentId(11L);
        f.setTitle("Vòi nước rò rỉ");
        f.setStatus("NEW");
        when(repository.findById(5L)).thenReturn(Optional.of(f));

        assertThatThrownBy(() -> service.respond(5L, Map.of("status", "RESOLVED"), "quanly"))
                .isInstanceOf(BusinessException.class);
        verify(notificationService, never()).createNotification(anyLong(), anyString(), any(), any());

        service.respond(5L, Map.of("status", "RESOLVED", "reply", "Đã cử thợ sửa sáng nay"), "quanly");

        assertThat(f.getStatus()).isEqualTo("RESOLVED");
        assertThat(f.getRepliedBy()).isEqualTo("quanly");
        verify(notificationService).createNotification(eq(11L), contains("Đã cử thợ sửa sáng nay"), any(), any());
    }

    @Test
    void inProgressWithoutReplyIsAllowed() {
        Feedback f = new Feedback();
        f.setId(6L);
        f.setResidentId(11L);
        f.setTitle("Góp ý");
        when(repository.findById(6L)).thenReturn(Optional.of(f));

        service.respond(6L, Map.of("status", "in_progress"), "quanly");

        assertThat(f.getStatus()).isEqualTo("IN_PROGRESS");
        assertThat(f.getReply()).isNull();
        verify(notificationService).createNotification(eq(11L), contains("Đang xử lý"), any(), any());
    }
}
