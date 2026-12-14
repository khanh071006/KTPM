package com.example.demo.service;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Notification;
import com.example.demo.entity.Resident;
import com.example.demo.entity.ResidentChange;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.ResidentChangeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;

/**
 * Dữ liệu trang chủ và trang "Hộ của tôi" của cư dân: căn hộ, thành viên, xe và chỗ đỗ,
 * hóa đơn (chưa nộp, quá hạn, chờ xác nhận), biến động nhân khẩu và thông báo gần đây.
 * Chỉ lấy dữ liệu các căn cư dân thuộc về.
 */
@Service
public class HouseholdSummaryService {

    private final ResidentAccessService access;
    private final ApartmentService apartmentService;
    private final ResidentService residentService;
    private final BillRepository billRepository;
    private final VehicleService vehicleService;
    private final ResidentChangeRepository residentChangeRepository;
    private final NotificationService notificationService;

    public HouseholdSummaryService(ResidentAccessService access, ApartmentService apartmentService,
                                   ResidentService residentService, BillRepository billRepository,
                                   VehicleService vehicleService, ResidentChangeRepository residentChangeRepository,
                                   NotificationService notificationService) {
        this.access = access;
        this.apartmentService = apartmentService;
        this.residentService = residentService;
        this.billRepository = billRepository;
        this.vehicleService = vehicleService;
        this.residentChangeRepository = residentChangeRepository;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> summary(String username) {
        Resident me = access.currentResident(username);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", me == null ? username : me.getFullName());
        body.put("householdHead", me != null && me.isHouseholdHead());

        LocalDate today = LocalDate.now();
        double unpaidTotal = 0;
        int unpaidCount = 0, overdueCount = 0, pendingCount = 0;
        List<Map<String, Object>> apartments = new ArrayList<>();

        for (String number : access.apartmentNumbersOf(username)) {
            Apartment apartment = apartmentService.getApartmentByNumber(number);
            if (apartment == null) {
                continue;
            }
            Map<String, Object> a = new LinkedHashMap<>();
            a.put("apartmentNumber", apartment.getApartmentNumber());
            a.put("floor", apartment.getFloor());
            a.put("area", apartment.getArea());
            a.put("type", apartment.getType());
            a.put("status", apartment.getStatus());
            a.put("members", members(apartment, me));
            a.put("vehicles", vehicleService.byApartments(List.of(apartment.getApartmentNumber())));

            List<Map<String, Object>> bills = new ArrayList<>();
            double aptUnpaid = 0;
            for (Bill b : billRepository.findByApartmentNumberOrderByDueDateDescIdDesc(apartment.getApartmentNumber())) {
                boolean overdue = !b.isPaid() && b.getDueDate() != null && b.getDueDate().isBefore(today);
                if (!b.isPaid()) {
                    double amount = b.getAmount() == null ? 0 : b.getAmount();
                    aptUnpaid += amount;
                    unpaidTotal += amount;
                    unpaidCount++;
                    if (overdue) overdueCount++;
                    if (b.isTransferPending()) pendingCount++;
                }
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", b.getId());
                row.put("description", b.getDescription() != null ? b.getDescription()
                        : (b.getFee() != null ? b.getFee().getName() : String.valueOf(b.getBillType())));
                row.put("billType", b.getBillType());
                row.put("billingPeriod", b.getBillingPeriod());
                row.put("amount", b.getAmount());
                row.put("dueDate", b.getDueDate());
                row.put("status", b.isPaid() ? "PAID" : (b.isTransferPending() ? "PENDING" : "UNPAID"));
                row.put("overdue", overdue);
                bills.add(row);
            }
            a.put("bills", bills);
            a.put("unpaidTotal", aptUnpaid);

            List<Map<String, Object>> changes = new ArrayList<>();
            for (ResidentChange c : residentChangeRepository.search(null, apartment.getApartmentNumber(), null)) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("changeType", c.getChangeType());
                row.put("residentName", c.getResident() == null ? null : c.getResident().getFullName());
                row.put("startDate", c.getStartDate());
                row.put("endDate", c.getEndDate());
                row.put("reason", c.getReason());
                changes.add(row);
            }
            a.put("changes", changes);
            apartments.add(a);
        }

        body.put("apartments", apartments);
        body.put("unpaidTotal", unpaidTotal);
        body.put("unpaidCount", unpaidCount);
        body.put("overdueCount", overdueCount);
        body.put("pendingCount", pendingCount);

        List<Map<String, Object>> notes = new ArrayList<>();
        int unread = 0;
        if (me != null) {
            List<Notification> all = notificationService.getResidentNotifications(me);
            for (Notification n : all) {
                if (!n.isRead()) unread++;
            }
            all.stream().limit(5).forEach(n -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("message", n.getMessage());
                row.put("createdAt", n.getCreatedAt());
                row.put("read", n.isRead());
                notes.add(row);
            });
        }
        body.put("unreadNotifications", unread);
        body.put("recentNotifications", notes);
        return body;
    }

    /** Thành viên trong căn; chỉ thông tin cần cho hộ, không trả CCCD. */
    private List<Map<String, Object>> members(Apartment apartment, Resident me) {
        Set<Long> ids = new LinkedHashSet<>();
        if (apartment.getResidentIds() != null) {
            ids.addAll(apartment.getResidentIds());
        }
        if (me != null && me.getApartmentNumbers() != null
                && me.getApartmentNumbers().stream().anyMatch(n -> n != null && n.equalsIgnoreCase(apartment.getApartmentNumber()))) {
            ids.add(me.getId());
        }
        List<Map<String, Object>> list = new ArrayList<>();
        if (ids.isEmpty()) {
            return list;
        }
        List<Resident> residents = new ArrayList<>(residentService.findByIdIn(ids));
        residents.sort(Comparator.comparing((Resident r) -> !r.isHouseholdHead())
                .thenComparing(r -> r.getFullName() == null ? "" : r.getFullName()));
        for (Resident r : residents) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.getId());
            m.put("fullName", r.getFullName());
            m.put("householdHead", r.isHouseholdHead());
            m.put("relationshipToHead", r.getRelationshipToHead());
            m.put("gender", r.getGender());
            m.put("dateOfBirth", r.getDateOfBirth());
            m.put("status", r.getStatus());
            m.put("isMe", me != null && Objects.equals(me.getId(), r.getId()));
            list.add(m);
        }
        return list;
    }
}
