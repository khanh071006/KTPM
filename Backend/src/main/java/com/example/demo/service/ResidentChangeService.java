package com.example.demo.service;

import com.example.demo.dto.ResidentChangeRequest;
import com.example.demo.dto.ResidentChangeResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.entity.ResidentChange;
import com.example.demo.enums.ResidentChangeType;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ResidentChangeRepository;
import com.example.demo.repository.ResidentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ResidentChangeService {

    private static final LocalDate MIN_VALID_DATE = LocalDate.of(2000, 1, 1);

    @Autowired
    private ResidentChangeRepository residentChangeRepository;

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    public ResidentChangeResponse create(ResidentChangeRequest request, String createdBy) {
        Resident resident = residentRepository.findById(request.getResidentId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy cư dân"));

        String rawApt = request.getApartmentNumber().trim();
        Apartment apartment = apartmentRepository.findByApartmentNumber(rawApt);
        if (apartment == null) {
            apartment = apartmentRepository.findByApartmentNumber(rawApt.toUpperCase());
        }
        if (apartment == null) {
            throw new IllegalArgumentException("Không tìm thấy căn hộ " + rawApt);
        }
        String aptNumber = apartment.getApartmentNumber();

        ResidentChangeType type = request.getChangeType();
        Set<String> residentApts = resident.getApartmentNumbers();
        boolean livesInApt = residentApts != null && residentApts.contains(aptNumber);

        if (type == ResidentChangeType.MOVE_OUT
                || type == ResidentChangeType.TEMPORARY_RESIDENCE
                || type == ResidentChangeType.TEMPORARY_ABSENCE) {
            if (!livesInApt) {
                String actionLabel = switch (type) {
                    case MOVE_OUT -> "chuyển đi";
                    case TEMPORARY_RESIDENCE -> "tạm trú";
                    case TEMPORARY_ABSENCE -> "tạm vắng";
                    default -> "";
                };
                throw new IllegalArgumentException("Cư dân " + resident.getFullName()
                        + " hiện không ở căn hộ " + aptNumber + ", không thể ghi nhận " + actionLabel + ".");
            }
        } else if (type == ResidentChangeType.MOVE_IN && livesInApt) {
            throw new IllegalArgumentException("Cư dân " + resident.getFullName()
                    + " hiện đã ở căn hộ " + aptNumber + ", không thể ghi nhận chuyển đến.");
        }

        LocalDate maxValidDate = LocalDate.now().plusYears(10);
        if (request.getStartDate().isBefore(MIN_VALID_DATE) || request.getStartDate().isAfter(maxValidDate)) {
            throw new IllegalArgumentException("Ngày bắt đầu phải từ 01/01/2000 đến " + maxValidDate + ".");
        }
        if (request.getEndDate() != null
                && (request.getEndDate().isBefore(MIN_VALID_DATE) || request.getEndDate().isAfter(maxValidDate))) {
            throw new IllegalArgumentException("Ngày kết thúc phải từ 01/01/2000 đến " + maxValidDate + ".");
        }

        if ((type == ResidentChangeType.TEMPORARY_RESIDENCE || type == ResidentChangeType.TEMPORARY_ABSENCE)
                && request.getEndDate() == null) {
            throw new IllegalArgumentException("Tạm trú / tạm vắng bắt buộc phải có ngày kết thúc");
        }

        if (request.getEndDate() != null && request.getEndDate().isBefore(request.getStartDate())) {
            throw new IllegalArgumentException("Ngày kết thúc phải lớn hơn hoặc bằng ngày bắt đầu");
        }

        ResidentChange entity = new ResidentChange();
        entity.setResidentId(resident.getId());
        entity.setApartmentNumber(aptNumber);
        entity.setChangeType(type);
        entity.setStartDate(request.getStartDate());
        entity.setEndDate(request.getEndDate());
        entity.setReason(request.getReason() != null ? request.getReason().trim() : null);
        entity.setCreatedBy(createdBy != null && !createdBy.isBlank() ? createdBy : "admin");

        ResidentChange saved = residentChangeRepository.save(entity);
        return toResponse(saved, resident.getFullName());
    }

    public List<ResidentChangeResponse> getHistory(Long residentId, String apartmentNumber, ResidentChangeType changeType) {
        String apt = (apartmentNumber != null && !apartmentNumber.isBlank()) ? apartmentNumber.trim() : null;
        List<ResidentChange> list = residentChangeRepository.search(residentId, apt, changeType);

        Map<Long, String> residentNames = residentRepository.findAll().stream()
                .collect(Collectors.toMap(Resident::getId, Resident::getFullName, (a, b) -> a));

        return list.stream()
                .map(rc -> toResponse(rc, residentNames.getOrDefault(rc.getResidentId(), "Cư dân #" + rc.getResidentId())))
                .toList();
    }

    private ResidentChangeResponse toResponse(ResidentChange rc, String residentName) {
        return new ResidentChangeResponse(
                rc.getId(),
                rc.getResidentId(),
                residentName,
                rc.getApartmentNumber(),
                rc.getChangeType(),
                rc.getStartDate(),
                rc.getEndDate(),
                rc.getReason(),
                rc.getCreatedBy(),
                rc.getCreatedAt()
        );
    }
}