package com.example.demo.service;

import com.example.demo.entity.Feedback;
import com.example.demo.entity.Resident;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.FeedbackRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Cư dân gửi phản ánh cho căn của mình; Ban quản lý cập nhật trạng thái, trả lời và cư dân nhận thông báo. */
@Service
public class FeedbackService {

    private static final Map<String, String> STATUS_LABEL = Map.of(
            "NEW", "Mới", "IN_PROGRESS", "Đang xử lý", "RESOLVED", "Đã xử lý", "REJECTED", "Từ chối");

    private final FeedbackRepository repository;
    private final ResidentAccessService access;
    private final NotificationService notificationService;

    public FeedbackService(FeedbackRepository repository, ResidentAccessService access,
                           NotificationService notificationService) {
        this.repository = repository;
        this.access = access;
        this.notificationService = notificationService;
    }

    private static String text(Map<String, String> body, String key) {
        String v = body == null ? null : body.get(key);
        return v == null ? null : v.trim();
    }

    @Transactional
    public Feedback submit(String username, Map<String, String> body) {
        String apartment = text(body, "apartmentNumber");
        String category = text(body, "category");
        String title = text(body, "title");
        String content = text(body, "content");
        if (apartment == null || apartment.isEmpty() || !access.belongsTo(username, apartment)) {
            throw new BusinessException("Vui lòng chọn căn hộ của bạn");
        }
        category = category == null ? "" : category.toUpperCase(Locale.ROOT);
        if (!Feedback.CATEGORIES.contains(category)) {
            throw new BusinessException("Vui lòng chọn loại phản ánh");
        }
        if (title == null || title.isEmpty() || title.length() > 200) {
            throw new BusinessException("Tiêu đề bắt buộc, tối đa 200 ký tự");
        }
        if (content == null || content.isEmpty() || content.length() > 2000) {
            throw new BusinessException("Nội dung bắt buộc, tối đa 2000 ký tự");
        }
        Resident resident = access.currentResident(username);
        Feedback f = new Feedback();
        f.setUsername(username);
        f.setResidentId(resident == null ? null : resident.getId());
        f.setResidentName(resident == null ? username : resident.getFullName());
        f.setApartmentNumber(apartment.toUpperCase(Locale.ROOT));
        f.setCategory(category);
        f.setTitle(title);
        f.setContent(content);
        f.setStatus("NEW");
        return repository.save(f);
    }

    public List<Feedback> mine(String username) {
        return repository.findByUsernameOrderByCreatedAtDesc(username);
    }

    public List<Feedback> list(String status) {
        if (status == null || status.isBlank()) {
            return repository.findAllByOrderByCreatedAtDesc();
        }
        return repository.findByStatusOrderByCreatedAtDesc(status.trim().toUpperCase(Locale.ROOT));
    }

    public Map<String, Long> counts() {
        Map<String, Long> m = new LinkedHashMap<>();
        for (String s : Feedback.STATUSES) {
            m.put(s, repository.countByStatus(s));
        }
        return m;
    }

    /** Ban quản lý cập nhật trạng thái và (tùy chọn) trả lời; cư dân gửi phản ánh nhận thông báo. */
    @Transactional
    public Feedback respond(Long id, Map<String, String> body, String manager) {
        Feedback f = repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phản ánh #" + id));
        String status = text(body, "status");
        String reply = text(body, "reply");
        status = status == null ? "" : status.toUpperCase(Locale.ROOT);
        if (!Feedback.STATUSES.contains(status) || "NEW".equals(status)) {
            throw new BusinessException("Trạng thái không hợp lệ");
        }
        if (reply != null && reply.length() > 2000) {
            throw new BusinessException("Trả lời tối đa 2000 ký tự");
        }
        if (("RESOLVED".equals(status) || "REJECTED".equals(status)) && (reply == null || reply.isEmpty())) {
            throw new BusinessException("Vui lòng nhập nội dung trả lời cho cư dân");
        }
        f.setStatus(status);
        if (reply != null && !reply.isEmpty()) {
            f.setReply(reply);
            f.setRepliedBy(manager);
            f.setRepliedAt(LocalDateTime.now());
        }
        repository.save(f);
        if (f.getResidentId() != null) {
            notificationService.createNotification(f.getResidentId(),
                    "Phản ánh \"" + f.getTitle() + "\" của bạn: " + STATUS_LABEL.get(status)
                            + (reply != null && !reply.isEmpty() ? ". Ban quản lý trả lời: " + reply : ""),
                    null, null);
        }
        return f;
    }
}
