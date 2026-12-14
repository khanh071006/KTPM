package com.example.demo.service;

import com.example.demo.entity.*;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.ResidentChangeType;
import com.example.demo.enums.VehicleType;
import com.example.demo.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.*;

/**
 * Số liệu tổng quan tòa nhà cho Ban quản lý: căn hộ theo tình trạng, loại, tầng; hộ và nhân khẩu;
 * biến động 6 tháng gần nhất; phương tiện; tài chính (đã thu tháng này, còn nợ, nợ quá hạn theo tuổi nợ, căn nợ nhiều nhất).
 */
@Service
public class BuildingOverviewService {

    private final ApartmentRepository apartmentRepository;
    private final ResidentRepository residentRepository;
    private final ResidentChangeRepository residentChangeRepository;
    private final VehicleRepository vehicleRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;

    public BuildingOverviewService(ApartmentRepository apartmentRepository, ResidentRepository residentRepository,
                                   ResidentChangeRepository residentChangeRepository, VehicleRepository vehicleRepository,
                                   BillRepository billRepository, PaymentRepository paymentRepository) {
        this.apartmentRepository = apartmentRepository;
        this.residentRepository = residentRepository;
        this.residentChangeRepository = residentChangeRepository;
        this.vehicleRepository = vehicleRepository;
        this.billRepository = billRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> overview(LocalDate today) {
        Map<String, Object> body = new LinkedHashMap<>();
        List<Apartment> apartments = apartmentRepository.findAll();
        body.put("apartments", apartmentStats(apartments));
        body.put("residents", residentStats(apartments));
        body.put("movements", movements(today));
        body.put("vehicles", vehicleStats());
        body.put("finance", finance(today));
        return body;
    }

    private Map<String, Object> apartmentStats(List<Apartment> apartments) {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApartmentStatus s : ApartmentStatus.values()) byStatus.put(s.name(), 0L);
        Map<String, Long> byType = new TreeMap<>();
        Map<Integer, long[]> byFloor = new TreeMap<>();
        long households = 0, withOwner = 0;
        for (Apartment a : apartments) {
            ApartmentStatus status = a.getStatus() == null ? ApartmentStatus.VACANT : a.getStatus();
            byStatus.merge(status.name(), 1L, Long::sum);
            byType.merge(a.getType() == null ? "UNKNOWN" : a.getType().name(), 1L, Long::sum);
            long[] f = byFloor.computeIfAbsent(a.getFloor() == null ? 0 : a.getFloor(), k -> new long[4]);
            f[0]++;
            f[status == ApartmentStatus.OCCUPIED ? 1 : status == ApartmentStatus.RENT ? 2 : 3]++;
            if (a.getResidentIds() != null && !a.getResidentIds().isEmpty()) households++;
            if (a.getOwnerName() != null) withOwner++;
        }
        List<Map<String, Object>> floors = new ArrayList<>();
        byFloor.forEach((floor, f) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("floor", floor);
            m.put("total", f[0]);
            m.put("occupied", f[1]);
            m.put("rent", f[2]);
            m.put("vacant", f[3]);
            floors.add(m);
        });
        long total = apartments.size();
        long inUse = byStatus.get("OCCUPIED") + byStatus.get("RENT");
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", total);
        m.put("households", households);
        m.put("occupancyRate", total == 0 ? 0 : Math.round(inUse * 1000.0 / total) / 10.0);
        m.put("withOwnerInfo", withOwner);
        m.put("byStatus", byStatus);
        m.put("byType", byType);
        m.put("byFloor", floors);
        return m;
    }

    private Map<String, Object> residentStats(List<Apartment> apartments) {
        Set<Long> inApartments = new HashSet<>();
        apartments.forEach(a -> { if (a.getResidentIds() != null) inApartments.addAll(a.getResidentIds()); });
        Map<String, Long> byStatus = new TreeMap<>();
        Map<String, Long> byGender = new TreeMap<>();
        long total = 0, heads = 0;
        for (Resident r : residentRepository.findAll()) {
            boolean lives = inApartments.contains(r.getId())
                    || (r.getApartmentNumbers() != null && !r.getApartmentNumbers().isEmpty());
            if (!lives) continue; // tài khoản nhân viên có hồ sơ nhưng không thuộc căn nào
            total++;
            if (r.isHouseholdHead()) heads++;
            byStatus.merge(r.getStatus() == null ? "UNKNOWN" : r.getStatus().name(), 1L, Long::sum);
            byGender.merge(r.getGender() == null || r.getGender().isBlank() ? "Khác" : r.getGender(), 1L, Long::sum);
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", total);
        m.put("householdHeads", heads);
        m.put("byStatus", byStatus);
        m.put("byGender", byGender);
        return m;
    }

    private List<Map<String, Object>> movements(LocalDate today) {
        YearMonth current = YearMonth.from(today);
        Map<YearMonth, Map<String, Long>> months = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            Map<String, Long> counts = new LinkedHashMap<>();
            for (ResidentChangeType t : ResidentChangeType.values()) counts.put(t.name(), 0L);
            months.put(current.minusMonths(i), counts);
        }
        for (ResidentChange c : residentChangeRepository.findAll()) {
            if (c.getStartDate() == null || c.getChangeType() == null) continue;
            Map<String, Long> counts = months.get(YearMonth.from(c.getStartDate()));
            if (counts != null) counts.merge(c.getChangeType().name(), 1L, Long::sum);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        months.forEach((month, counts) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("month", month.toString());
            m.putAll(counts);
            list.add(m);
        });
        return list;
    }

    private Map<String, Object> vehicleStats() {
        long cars = 0, bikes = 0;
        for (Vehicle v : vehicleRepository.findAll()) {
            if (v.getType() == VehicleType.O_TO) cars++; else bikes++;
        }
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("total", cars + bikes);
        m.put("cars", cars);
        m.put("motorbikes", bikes);
        return m;
    }

    private Map<String, Object> finance(LocalDate today) {
        double unpaidTotal = 0, overdueTotal = 0;
        long unpaidCount = 0, overdueCount = 0, pending = 0;
        String[] bucketNames = {"1-30", "31-60", "61-90", ">90"};
        double[] bucketAmount = new double[4];
        long[] bucketCount = new long[4];
        Map<String, double[]> byApartment = new HashMap<>();
        for (Bill b : billRepository.findByStatus(BillStatus.UNPAID)) {
            double amount = b.getAmount() == null ? 0 : b.getAmount();
            unpaidTotal += amount;
            unpaidCount++;
            if (b.isTransferPending()) pending++;
            if (b.getApartmentNumber() != null) {
                double[] a = byApartment.computeIfAbsent(b.getApartmentNumber(), k -> new double[3]);
                a[0] += amount;
                a[1]++;
            }
            if (b.getDueDate() != null && b.getDueDate().isBefore(today)) {
                long days = ChronoUnit.DAYS.between(b.getDueDate(), today);
                int i = days <= 30 ? 0 : days <= 60 ? 1 : days <= 90 ? 2 : 3;
                bucketAmount[i] += amount;
                bucketCount[i]++;
                overdueTotal += amount;
                overdueCount++;
                if (b.getApartmentNumber() != null) byApartment.get(b.getApartmentNumber())[2] += amount;
            }
        }
        List<Map<String, Object>> aging = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("range", bucketNames[i]);
            m.put("count", bucketCount[i]);
            m.put("amount", bucketAmount[i]);
            aging.add(m);
        }
        List<Map<String, Object>> topDebtors = byApartment.entrySet().stream()
                .sorted((x, y) -> Double.compare(y.getValue()[0], x.getValue()[0]))
                .limit(5)
                .map(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("apartmentNumber", e.getKey());
                    m.put("amount", e.getValue()[0]);
                    m.put("bills", (long) e.getValue()[1]);
                    m.put("overdueAmount", e.getValue()[2]);
                    return m;
                }).toList();

        double collectedThisMonth = paymentRepository.search(null, null, today.withDayOfMonth(1), today).stream()
                .mapToDouble(p -> p.getAmount() == null ? 0 : p.getAmount()).sum();

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("collectedThisMonth", collectedThisMonth);
        m.put("unpaidTotal", unpaidTotal);
        m.put("unpaidCount", unpaidCount);
        m.put("overdueTotal", overdueTotal);
        m.put("overdueCount", overdueCount);
        m.put("pendingTransfers", pending);
        m.put("overdueAging", aging);
        m.put("topDebtors", topDebtors);
        return m;
    }
}
