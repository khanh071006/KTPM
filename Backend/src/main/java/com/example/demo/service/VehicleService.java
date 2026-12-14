package com.example.demo.service;

import com.example.demo.dto.vehicle.VehicleRequest;
import com.example.demo.dto.vehicle.VehicleResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Vehicle;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.VehicleType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Issue #20: quản lý phương tiện của các hộ. */
@Service
@RequiredArgsConstructor
public class VehicleService {

    /** Biển số sau chuẩn hóa: chữ in hoa, số, dấu gạch ngang, dấu chấm; 5–15 ký tự, VD 30A-123.45. */
    private static final String PLATE_PATTERN = "^[A-Z0-9][A-Z0-9.-]{3,13}[A-Z0-9]$";

    private final VehicleRepository vehicleRepository;
    private final ApartmentRepository apartmentRepository;

    @Transactional(readOnly = true)
    public List<VehicleResponse> search(String apartmentNumber, VehicleType type, String keyword) {
        String apartment = blankToNull(apartmentNumber) == null ? null : apartmentNumber.trim().toUpperCase(Locale.ROOT);
        String plate = blankToNull(keyword) == null ? null : blankToNull(plateKey(normalizePlate(keyword)));
        return vehicleRepository.search(apartment, type, plate).stream().map(VehicleResponse::of).toList();
    }

    @Transactional
    public VehicleResponse create(VehicleRequest request) {
        Vehicle vehicle = new Vehicle();
        apply(vehicle, request, null);
        return VehicleResponse.of(vehicleRepository.save(vehicle));
    }

    @Transactional
    public VehicleResponse update(Long id, VehicleRequest request) {
        Vehicle vehicle = getById(id);
        apply(vehicle, request, id);
        return VehicleResponse.of(vehicleRepository.save(vehicle));
    }

    /** Xóa phương tiện. Hóa đơn phí gửi xe đã tạo trước đó giữ nguyên. */
    @Transactional
    public void delete(Long id) {
        vehicleRepository.delete(getById(id));
    }

    private Vehicle getById(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy phương tiện có mã " + id));
    }

    private void apply(Vehicle vehicle, VehicleRequest request, Long currentId) {
        String plate = normalizePlate(request.getLicensePlate());
        if (!plate.matches(PLATE_PATTERN)) {
            throw new BusinessException("Biển số chỉ gồm chữ, số, dấu gạch ngang và dấu chấm (5 đến 15 ký tự), "
                    + "ví dụ 30A-123.45");
        }
        vehicleRepository.findByPlateKey(plateKey(plate)).stream()
                .filter(other -> !other.getId().equals(currentId))
                .findFirst()
                .ifPresent(other -> {
                    throw new BusinessException(other.getLicensePlate().equals(plate)
                            ? "Biển số " + plate + " đã được đăng ký cho căn hộ " + other.getApartmentNumber()
                            : "Biển số " + plate + " trùng với xe " + other.getLicensePlate()
                                    + " đã đăng ký cho căn hộ " + other.getApartmentNumber());
                });
        Apartment apartment = findOccupiedApartment(request.getApartmentNumber());

        String card = upperOrNull(request.getCardNumber());
        String zone = upperOrNull(request.getParkingZone());
        String slot = upperOrNull(request.getParkingSlot());
        if (card != null) {
            vehicleRepository.findByCardNumber(card).stream()
                    .filter(other -> !other.getId().equals(currentId)).findFirst()
                    .ifPresent(other -> {
                        throw new BusinessException("Thẻ " + card + " đang cấp cho xe " + other.getLicensePlate());
                    });
        }
        if (slot != null && zone == null) {
            throw new BusinessException("Vui lòng chọn khu đỗ trước khi nhập vị trí");
        }
        if (zone != null && slot != null) {
            vehicleRepository.findByParkingZoneAndParkingSlot(zone, slot).stream()
                    .filter(other -> !other.getId().equals(currentId)).findFirst()
                    .ifPresent(other -> {
                        throw new BusinessException("Vị trí " + zone + "-" + slot + " đang có xe "
                                + other.getLicensePlate() + " (căn " + other.getApartmentNumber() + ")");
                    });
        }

        vehicle.setCardNumber(card);
        vehicle.setParkingZone(zone);
        vehicle.setParkingSlot(slot);
        vehicle.setOwnerName(blankToNull(request.getOwnerName()) == null ? null : request.getOwnerName().trim());
        vehicle.setLicensePlate(plate);
        vehicle.setType(request.getType());
        vehicle.setApartmentNumber(apartment.getApartmentNumber());
        vehicle.setNote(blankToNull(request.getNote()) == null ? null : request.getNote().trim());
    }

    /** Lấy đúng mã căn theo bảng căn hộ (gửi "a0001" thì lưu "A0001"); căn trống không đăng ký xe. */
    private Apartment findOccupiedApartment(String apartmentNumber) {
        String number = apartmentNumber.trim().toUpperCase(Locale.ROOT);
        Apartment apartment = apartmentRepository.findByApartmentNumber(number);
        if (apartment == null) {
            throw new ResourceNotFoundException("Không tìm thấy căn hộ " + number);
        }
        if (apartment.getStatus() == ApartmentStatus.VACANT) {
            throw new BusinessException("Căn hộ " + apartment.getApartmentNumber()
                    + " đang trống, không đăng ký phương tiện được");
        }
        return apartment;
    }

    /** Viết hoa, bỏ mọi khoảng trắng: "30a 123.45" → "30A123.45", " 30a-123.45 " → "30A-123.45". */
    static String normalizePlate(String plate) {
        return plate == null ? "" : plate.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

    /** Khóa so khớp biển số: bỏ "-" và ".", "30A-123.45" → "30A12345". Biển số hiển thị vẫn giữ như người dùng nhập. */
    static String plateKey(String normalizedPlate) {
        return normalizedPlate.replace("-", "").replace(".", "");
    }

    private static String upperOrNull(String value) {
        return blankToNull(value) == null ? null : value.trim().toUpperCase(Locale.ROOT);
    }

    /** Xe của các căn cho trước (trang "Hộ của tôi" của cư dân). */
    @Transactional(readOnly = true)
    public List<VehicleResponse> byApartments(java.util.Collection<String> apartmentNumbers) {
        if (apartmentNumbers == null || apartmentNumbers.isEmpty()) {
            return List.of();
        }
        return vehicleRepository.findByApartmentNumberInOrderByApartmentNumberAscLicensePlateAsc(apartmentNumbers)
                .stream().map(VehicleResponse::of).toList();
    }

    /** Số liệu cho trang tổng quan nhà xe. */
    @Transactional(readOnly = true)
    public java.util.Map<String, Object> stats() {
        List<Vehicle> all = vehicleRepository.findAll();
        java.util.Map<String, java.util.Map<String, Object>> zones = new java.util.TreeMap<>();
        long motorbikes = 0, cars = 0, noCard = 0, noSlot = 0;
        for (Vehicle v : all) {
            boolean car = v.getType() == VehicleType.O_TO;
            if (car) cars++; else motorbikes++;
            if (v.getCardNumber() == null) noCard++;
            if (v.getParkingZone() == null || v.getParkingSlot() == null) noSlot++;
            String zone = v.getParkingZone() == null ? "Chưa xếp khu" : v.getParkingZone();
            java.util.Map<String, Object> z = zones.computeIfAbsent(zone, k -> {
                java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
                m.put("zone", k);
                m.put("motorbikes", 0L);
                m.put("cars", 0L);
                m.put("total", 0L);
                return m;
            });
            z.put(car ? "cars" : "motorbikes", (Long) z.get(car ? "cars" : "motorbikes") + 1);
            z.put("total", (Long) z.get("total") + 1);
        }
        java.util.Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("total", (long) all.size());
        body.put("motorbikes", motorbikes);
        body.put("cars", cars);
        body.put("withoutCard", noCard);
        body.put("withoutSlot", noSlot);
        body.put("apartmentsWithVehicles", all.stream().map(Vehicle::getApartmentNumber).distinct().count());
        body.put("byZone", List.copyOf(zones.values()));
        return body;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
