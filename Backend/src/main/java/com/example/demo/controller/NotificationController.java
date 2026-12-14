package com.example.demo.controller;

import com.example.demo.entity.Notification;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.repository.NotificationRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.service.NotificationService;
import com.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private UserService userService;

    private Resident getCurrentResident(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            return null;
        }
        User user = userService.findByName(authentication.getName());
        if (user == null || user.getResidentId() == null) {
            return null;
        }
        return residentRepository.findById(user.getResidentId()).orElse(null);
    }

    private Map<String, Object> toDto(Notification n) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", n.getId());
        map.put("message", n.getMessage());
        map.put("linkHeader", n.getLinkHeader());
        map.put("linkAPI", n.getLinkAPI());
        map.put("read", n.isRead());
        map.put("createdAt", n.getCreatedAt());
        return map;
    }

    @GetMapping("/check")
    public ResponseEntity<?> checkNotifications(Authentication authentication) {
        Resident resident = getCurrentResident(authentication);
        if (resident == null) {
            return ResponseEntity.ok(Map.of(
                    "unreadNotifications", List.of(),
                    "readNotifications", List.of(),
                    "unreadCount", 0
            ));
        }

        List<Notification> all = notificationService.getResidentNotifications(resident);
        List unread = new ArrayList();
        List read = new ArrayList();
        for (Notification n : all) {
            if (n.isRead()) {
                read.add(toDto(n));
            } else {
                unread.add(toDto(n));
            }
        }

        Map<String, Object> body = new HashMap<>();
        body.put("unreadNotifications", unread);
        body.put("readNotifications", read);
        body.put("unreadCount", unread.size());
        return ResponseEntity.ok(body);
    }

    @PostMapping("/mark-as-read")
    public ResponseEntity<?> markAllAsRead(Authentication authentication) {
        Resident resident = getCurrentResident(authentication);
        if (resident != null) {
            notificationService.markAllAsRead(resident);
        }
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PutMapping("/mark-as-read/{id}")
    public ResponseEntity<?> markAsRead(@PathVariable Long id, Authentication authentication) {
        Resident resident = getCurrentResident(authentication);
        Notification notification = notificationRepository.findById(id).orElse(null);
        if (notification == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Không tìm thấy thông báo"));
        }
        if (resident == null || !notification.getResident().getId().equals(resident.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Không có quyền thao tác thông báo này"));
        }
        notificationService.markAsReadById(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteNotification(@PathVariable Long id, Authentication authentication) {
        Resident resident = getCurrentResident(authentication);
        Notification notification = notificationRepository.findById(id).orElse(null);
        if (notification == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", "Không tìm thấy thông báo"));
        }
        if (resident == null || !notification.getResident().getId().equals(resident.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", "Không có quyền xóa thông báo này"));
        }
        notificationService.deleteNotificationById(id);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
