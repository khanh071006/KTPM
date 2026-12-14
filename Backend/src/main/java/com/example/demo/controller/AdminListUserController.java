package com.example.demo.controller;

import com.example.demo.security.Roles;

import com.example.demo.dto.ManualUserDTO;
import com.example.demo.dto.ResidentDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.service.ApartmentService;
import com.example.demo.service.ResidentService;
import com.example.demo.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/users")
@CrossOrigin
public class AdminListUserController {

    @Autowired
    private UserService userService;

    @Autowired
    private ResidentService residentService;

    @Autowired
    private ApartmentService apartmentService;

    @Autowired
    private com.example.demo.service.NotificationService notificationService;

    @Autowired
    private com.example.demo.service.ManualNotificationService manualNotificationService;

    /** Gửi thông báo cho các tài khoản đã chọn ở màn Quản lý cư dân (nút "Gửi thông báo"). */
    @PostMapping("/batch/notify")
    public ResponseEntity<?> batchNotify(@RequestBody Map<String, Object> request) {
        Object rawIds = request.get("ids");
        String message = request.get("message") == null ? null : String.valueOf(request.get("message")).trim();
        if (!(rawIds instanceof List<?> idList) || idList.isEmpty()) {
            return ResponseEntity.badRequest().body("Vui lòng chọn ít nhất một tài khoản");
        }
        if (message == null || message.isBlank()) {
            return ResponseEntity.badRequest().body("Vui lòng nhập nội dung thông báo");
        }
        List<Long> residentIds = new java.util.ArrayList<>();
        for (Object o : idList) {
            User u = userService.findById(Long.valueOf(String.valueOf(o)));
            if (u != null && u.getResidentId() != null && !residentIds.contains(u.getResidentId())) {
                residentIds.add(u.getResidentId());
            }
        }
        if (residentIds.isEmpty()) {
            return ResponseEntity.badRequest().body("Các tài khoản đã chọn chưa gắn hồ sơ cư dân");
        }
        for (Long residentId : residentIds) {
            notificationService.createNotification(residentId, message, null, null);
        }
        manualNotificationService.createManualNotification(residentIds, message);
        return ResponseEntity.ok(Map.of("sent", residentIds.size()));
    }

    private boolean isCurrentUserSuperAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = authentication.getName();
        return "admin".equals(currentUsername);
    }

    /** Chỉ quản trị hệ thống được tạo hoặc đổi tài khoản nhân viên; Ban quản lý chỉ quản lý tài khoản cư dân. */
    private boolean isCurrentUserSystemAdmin() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> Roles.ROLE_ADMIN.equals(a.getAuthority()));
    }

    /** Trả lỗi nếu vai trò không hợp lệ hoặc người đang đăng nhập không được gán vai trò đó; null nếu hợp lệ. */
    private ResponseEntity<String> checkRoleChange(String requestedRole, User target) {
        if (requestedRole != null && !Roles.isValid(requestedRole)) {
            return ResponseEntity.badRequest().body("Vai trò không hợp lệ: " + requestedRole);
        }
        if (isCurrentUserSystemAdmin()) {
            return null;
        }
        boolean wantsStaffRole = requestedRole != null && !Roles.USER.equals(requestedRole);
        boolean targetIsStaff = target != null && Roles.STAFF.contains(target.getRole());
        if (wantsStaffRole || targetIsStaff) {
            return ResponseEntity.status(403).body("Chỉ quản trị hệ thống được gán vai trò nhân viên.");
        }
        return null;
    }

    /** Thống kê tài khoản cho trang tổng quan của quản trị hệ thống. */
    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getUserStats() {
        List<User> users = userService.allUsers();
        Map<String, Long> byRole = new java.util.LinkedHashMap<>();
        for (String role : Roles.ALL) {
            byRole.put(role, users.stream().filter(u -> role.equals(u.getRole())).count());
        }
        List<Map<String, Object>> roleList = new java.util.ArrayList<>();
        for (String role : Roles.ALL) {
            Map<String, Object> r = new HashMap<>();
            r.put("role", role);
            r.put("label", Roles.label(role));
            r.put("count", byRole.get(role));
            roleList.add(r);
        }
        long active = users.stream().filter(User::isActivation).count();
        Map<String, Object> body = new HashMap<>();
        body.put("total", users.size());
        body.put("active", active);
        body.put("inactive", users.size() - active);
        body.put("staff", users.stream().filter(u -> Roles.STAFF.contains(u.getRole())).count());
        body.put("residents", byRole.get(Roles.USER));
        body.put("byRole", roleList);
        return ResponseEntity.ok(body);
    }

    /** Danh sách vai trò để giao diện hiển thị ô chọn. */
    @GetMapping("/roles")
    public ResponseEntity<List<Map<String, String>>> getRoles() {
        boolean sysAdmin = isCurrentUserSystemAdmin();
        List<Map<String, String>> list = new java.util.ArrayList<>();
        for (String role : Roles.ALL) {
            if (!sysAdmin && !Roles.USER.equals(role)) {
                continue;
            }
            list.add(Map.of("value", role, "label", Roles.label(role)));
        }
        return ResponseEntity.ok(list);
    }

    private User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String currentUsername = authentication.getName();
        return userService.findByName(currentUsername);
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> getAllUsers() {
        List<User> users = userService.allUsers();
        User currentUser = getCurrentUser();
        boolean isSuperAdmin = isCurrentUserSuperAdmin();

        List<Map<String, Object>> result = users.stream().map(user -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", user.getId());
            item.put("name", user.getName());
            item.put("role", user.getRole());
            item.put("activation", user.isActivation());

            boolean canEdit = (isSuperAdmin || !"ADMIN".equals(user.getRole())) &&
                              !user.getId().equals(currentUser.getId()) &&
                              (isCurrentUserSystemAdmin() || !Roles.STAFF.contains(user.getRole()));
            item.put("roleLabel", Roles.label(user.getRole()));
            item.put("canEdit", canEdit);

            if (user.getResidentId() != null) {
                Resident resident = residentService.findById(user.getResidentId());
                if (resident != null) {
                    item.put("fullName", resident.getFullName());
                    item.put("apartmentNumbers", resident.getApartmentNumbers());
                    item.put("email", resident.getEmail());
                    item.put("phone", resident.getPhone());
                    item.put("age", resident.getAge());
                    item.put("status", resident.getStatus());
                    item.put("gender", resident.getGender());
                    item.put("dateOfBirth", resident.getDateOfBirth());
                    item.put("citizenId", resident.getCitizenId());
                    item.put("householdHead", resident.isHouseholdHead());
                    item.put("relationshipToHead", resident.getRelationshipToHead());
                }
            }

            return item;
        }).collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    @PostMapping("/add")
    public ResponseEntity<?> addUser(@Valid @RequestBody ManualUserDTO manualUserDTO, BindingResult result) {
        if (result.hasErrors()) {
            Map<String, String> errors = new HashMap<>();

            for (FieldError error : result.getFieldErrors()) {
                String fieldName = error.getField();
                String errorMessage = error.getDefaultMessage();
                errors.put(fieldName, errorMessage);
            }

            return ResponseEntity.badRequest().body(errors);
        }

        if (manualUserDTO.getRole() == null || manualUserDTO.getRole().isBlank()) {
            manualUserDTO.setRole(Roles.USER);
        }
        ResponseEntity<String> roleError = checkRoleChange(manualUserDTO.getRole(), null);
        if (roleError != null) {
            return roleError;
        }
        try {
            userService.addUser(manualUserDTO);
            return ResponseEntity.ok("User added successfully");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
    @PostMapping("/delete/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable Long id) {
        try {
            boolean deleted = userService.deleteUserAndResident(id);
            return deleted ? ResponseEntity.ok("success") : ResponseEntity.status(404).body("Không tìm thấy cư dân");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/deactivate/{id}")
    public ResponseEntity<String> deactivateUser(@PathVariable Long id) {
        User user = userService.findById(id);
        if (user == null || user.getResidentId() == null) return ResponseEntity.status(404).body("User not found");
        Resident resident = residentService.findById(user.getResidentId());
        boolean result = userService.deactivateUser(id);
        return result ? ResponseEntity.ok("success") : ResponseEntity.status(500).body("error");
    }

    @PostMapping("/edit/{id}")
    public ResponseEntity<String> editUser(@PathVariable Long id, @Valid @RequestBody ResidentDTO dto) {
        User user = userService.findById(id);
        if (user == null || user.getResidentId() == null) return ResponseEntity.status(404).body("User not found");
        if (dto.getRole() == null || dto.getRole().isBlank()) {
            dto.setRole(user.getRole());
        }
        ResponseEntity<String> roleError = checkRoleChange(dto.getRole(), user);
        if (roleError != null) {
            return roleError;
        }
        Resident resident = residentService.findById(user.getResidentId());
        try {
            residentService.validateResidentRules(user.getResidentId(), dto);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
        apartmentService.updateResident(resident, dto);
        boolean updated = userService.updateUser(id, dto) && residentService.updateResident(user.getResidentId(), dto);
        return updated ? ResponseEntity.ok("updated") : ResponseEntity.status(500).body("error");
    }
    @GetMapping("/edit/{id}")
    public ResponseEntity<?> getUserDetails(@PathVariable Long id) {
        User user = userService.findById(id);
        if (user == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("User not found");
        }

        Resident resident = residentService.findById(user.getResidentId());
        if (resident == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Resident not found");
        }

        ResidentDTO respDTO = new ResidentDTO();
        respDTO.setFullName(resident.getFullName());
        respDTO.setAge(resident.getAge());
        respDTO.setPhone(resident.getPhone());
        respDTO.setRole(user.getRole());
        respDTO.setApartmentNumbers(resident.getApartmentNumbers());
        respDTO.setStatus(resident.getStatus());
        respDTO.setGender(resident.getGender());
        respDTO.setDateOfBirth(resident.getDateOfBirth());
        respDTO.setCitizenId(resident.getCitizenId());
        respDTO.setHouseholdHead(resident.isHouseholdHead());
        respDTO.setRelationshipToHead(resident.getRelationshipToHead());


        List<String> apartmentNumbers = apartmentService.getApartmentNumbers();

        // Tạo response chứa cả thông tin resident và danh sách căn hộ
        Map<String, Object> response = new HashMap<>();
        response.put("resident", respDTO);
        // System.out.println("check res " + respDTO);
        // response.put("id", id);
        // response.put("apartmentNumbers", apartmentNumbers);

        return ResponseEntity.ok(response);
    }


    @PostMapping("/activate/{id}")
    public ResponseEntity<String> activateUser(@PathVariable Long id) {
        boolean activated = userService.activateUser(id);
        User user = userService.findById(id);
        Resident resident = residentService.findById(user.getResidentId());
        apartmentService.updateResident(resident);
        return activated ? ResponseEntity.ok("success") : ResponseEntity.status(500).body("error");
    }

    @GetMapping("/resident-info/{userId}")
    public ResponseEntity<?> getResidentInfo(@PathVariable Long userId) {
        User user = userService.findById(userId);
        if (user == null || user.getResidentId() == null) return ResponseEntity.status(404).body("Không tìm thấy cư dân");
        Resident resident = residentService.findById(user.getResidentId());
        if (resident == null) return ResponseEntity.status(404).body("Không tìm thấy cư dân");
        return ResponseEntity.ok(resident);
    }

    @PostMapping("/batch/delete")
    public ResponseEntity<Map<String, Object>> batchDelete(@RequestBody Map<String, List<Long>> payload) {
        List<Long> ids = payload.get("ids");
        Map<String, Object> result = new HashMap<>();

        if (ids == null || ids.isEmpty()) {
            result.put("success", false);
            result.put("message", "No users selected");
            return ResponseEntity.badRequest().body(result);
        }

        int count = 0;
        List<Long> failed = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        // Mỗi tài khoản xóa trong giao dịch riêng: một chủ hộ bị chặn không làm hỏng các tài khoản khác
        for (Long id : ids) {
            try {
                if (userService.deleteUserAndResident(id)) {
                    count++;
                } else {
                    failed.add(id);
                    errors.add("Không tìm thấy tài khoản " + id);
                }
            } catch (IllegalArgumentException e) {
                failed.add(id);
                errors.add(e.getMessage());
            }
        }

        result.put("success", failed.isEmpty());
        result.put("deletedCount", count);
        result.put("failedIds", failed);
        result.put("errors", errors);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/batch/activate")
    public ResponseEntity<Map<String, Object>> batchActivate(@RequestBody Map<String, List<Long>> payload) {
        List<Long> ids = payload.get("ids");
        Map<String, Object> result = new HashMap<>();

        if (ids == null || ids.isEmpty()) {
            result.put("success", false);
            result.put("message", "No users selected");
            return ResponseEntity.badRequest().body(result);
        }

        int count = 0;
        List<Long> failed = new ArrayList<>();

        for (Long id : ids) {
            try {
                User user = userService.findById(id);
                if (user != null) {
                    user.setActivation(true);
                    userService.save(user);
                    Resident resident = residentService.findById(user.getResidentId());
                    if (resident != null) apartmentService.updateResident(resident);
                    count++;
                } else failed.add(id);
            } catch (Exception e) {
                failed.add(id);
            }
        }

        result.put("success", count > 0);
        result.put("activatedCount", count);
        result.put("failedIds", failed);
        return ResponseEntity.ok(result);
    }
}
