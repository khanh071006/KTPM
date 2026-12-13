package com.example.demo.service;

import com.example.demo.dto.household.ChangeHeadRequest;
import com.example.demo.dto.household.HouseholdResponse;
import com.example.demo.dto.household.HouseholdSummary;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Hộ gia đình theo căn hộ: xem thành viên và đổi chủ hộ.
 * Cờ chủ hộ (household_head) lưu trên hồ sơ cư dân, không theo từng căn, nên người thuộc nhiều căn
 * không đổi chủ hộ ở đây được (đổi cờ sẽ ảnh hưởng cả căn kia).
 */
@Service
@RequiredArgsConstructor
public class HouseholdService {

    static final String HEAD = "Chủ hộ";

    /** Chủ hộ đứng đầu, sau đó theo mã cư dân: dùng chung cho danh sách thành viên và tóm tắt hộ. */
    private static final Comparator<Resident> HEAD_FIRST =
            Comparator.comparing((Resident r) -> !isHead(r)).thenComparing(Resident::getId);

    private final ResidentRepository residentRepository;
    private final ApartmentRepository apartmentRepository;

    @Transactional(readOnly = true)
    public HouseholdResponse members(String apartmentNumber) {
        Apartment apartment = findApartment(apartmentNumber);
        return toResponse(apartment.getApartmentNumber(),
                residentRepository.findByApartmentNumber(apartment.getApartmentNumber()), null);
    }

    /**
     * Chủ hộ và số nhân khẩu của nhiều căn hộ, lấy bằng một truy vấn (dùng cho danh sách căn hộ).
     * Thành viên và cách xác định chủ hộ giống {@link #members(String)}, nên số liệu khớp với màn đổi chủ hộ.
     * Căn không có cư dân nào thì không có trong kết quả; tra mã căn không phân biệt hoa thường.
     */
    @Transactional(readOnly = true)
    public Map<String, HouseholdSummary> summaries(Collection<String> apartmentNumbers) {
        Map<String, HouseholdSummary> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (apartmentNumbers == null || apartmentNumbers.isEmpty()) {
            return result;
        }
        Map<String, Map<Long, Resident>> byApartment = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        for (Object[] row : residentRepository.findMembersOfApartments(apartmentNumbers)) {
            Resident resident = (Resident) row[1];
            byApartment.computeIfAbsent((String) row[0], key -> new LinkedHashMap<>()).put(resident.getId(), resident);
        }
        byApartment.forEach((number, residents) -> {
            List<Resident> sorted = residents.values().stream().sorted(HEAD_FIRST).toList();
            Resident head = sorted.stream().filter(HouseholdService::isHead).findFirst().orElse(null);
            result.put(number, new HouseholdSummary(
                    head == null ? null : head.getId(),
                    head == null ? null : head.getFullName(),
                    sorted.size(),
                    sorted.stream().map(Resident::getFullName).toList()));
        });
        return result;
    }

    /**
     * Đưa một thành viên lên làm chủ hộ; chủ hộ cũ (nếu có) chuyển thành quan hệ được chọn.
     * Cả hai thay đổi nằm trong một giao dịch: lỗi ở bước nào thì không thay đổi gì.
     */
    @Transactional
    public HouseholdResponse changeHead(String apartmentNumber, ChangeHeadRequest request) {
        Apartment apartment = findApartment(apartmentNumber);
        String number = apartment.getApartmentNumber();
        List<Resident> members = residentRepository.findByApartmentNumber(number);

        Resident newHead = members.stream()
                .filter(r -> r.getId().equals(request.getNewHeadId()))
                .findFirst()
                .orElseThrow(() -> notMember(request.getNewHeadId(), number));
        if (isHead(newHead)) {
            throw new BusinessException(newHead.getFullName() + " đã là chủ hộ của căn hộ " + number);
        }
        checkSingleApartment(newHead, number);

        List<Resident> oldHeads = members.stream()
                .filter(r -> !r.getId().equals(newHead.getId()) && isHead(r))
                .toList();
        String relationship = request.getOldHeadRelationship() == null ? "" : request.getOldHeadRelationship().trim();
        if (!oldHeads.isEmpty()) {
            String oldNames = oldHeads.stream().map(Resident::getFullName).collect(Collectors.joining(", "));
            if (relationship.isEmpty()) {
                throw new BusinessException("Vui lòng chọn quan hệ của chủ hộ cũ (" + oldNames + ") với chủ hộ mới");
            }
            if (HEAD.equalsIgnoreCase(relationship)) {
                throw new BusinessException("Mỗi hộ chỉ có một chủ hộ, hãy chọn quan hệ khác cho " + oldNames);
            }
            oldHeads.forEach(old -> checkSingleApartment(old, number));
        }

        List<Resident> changed = new ArrayList<>();
        for (Resident old : oldHeads) {
            old.setHouseholdHead(false);
            old.setRelationshipToHead(relationship);
            changed.add(old);
        }
        newHead.setHouseholdHead(true);
        newHead.setRelationshipToHead(HEAD);
        changed.add(newHead);
        residentRepository.saveAll(changed);

        String message = oldHeads.isEmpty()
                ? "Đã đặt " + newHead.getFullName() + " làm chủ hộ căn hộ " + number
                : "Đã chuyển chủ hộ căn hộ " + number + " từ "
                        + oldHeads.stream().map(Resident::getFullName).collect(Collectors.joining(", "))
                        + " sang " + newHead.getFullName() + "; "
                        + oldHeads.stream().map(Resident::getFullName).collect(Collectors.joining(", "))
                        + " nay là \"" + relationship + "\"";
        return toResponse(number, members, message);
    }

    private Apartment findApartment(String apartmentNumber) {
        String typed = apartmentNumber == null ? "" : apartmentNumber.trim();
        Apartment apartment = apartmentRepository.findByApartmentNumber(typed);
        if (apartment == null) {
            throw new ResourceNotFoundException("Không tìm thấy căn hộ " + typed);
        }
        return apartment;
    }

    private RuntimeException notMember(Long residentId, String apartmentNumber) {
        return residentRepository.findById(residentId)
                .<RuntimeException>map(r -> new BusinessException(r.getFullName() + " không thuộc căn hộ " + apartmentNumber
                        + ", chỉ chọn được thành viên trong hộ"))
                .orElseGet(() -> new ResourceNotFoundException("Không tìm thấy cư dân có mã " + residentId));
    }

    private static void checkSingleApartment(Resident resident, String apartmentNumber) {
        Set<String> apartments = resident.getApartmentNumbers();
        if (apartments != null && apartments.size() > 1) {
            throw new BusinessException(resident.getFullName() + " đang thuộc nhiều căn hộ ("
                    + apartments.stream().sorted().collect(Collectors.joining(", "))
                    + ") nên không đổi chủ hộ ở đây được. Hãy sửa hồ sơ để người này chỉ thuộc căn hộ "
                    + apartmentNumber + " trước");
        }
    }

    static boolean isHead(Resident resident) {
        String relationship = resident.getRelationshipToHead() == null ? "" : resident.getRelationshipToHead().trim();
        return resident.isHouseholdHead() || HEAD.equalsIgnoreCase(relationship);
    }

    private static HouseholdResponse toResponse(String apartmentNumber, List<Resident> residents, String message) {
        List<HouseholdResponse.Member> members = residents.stream()
                .sorted(HEAD_FIRST)
                .map(r -> new HouseholdResponse.Member(r.getId(), r.getFullName(), r.getRelationshipToHead(),
                        isHead(r), r.getDateOfBirth(), r.getStatus()))
                .toList();
        HouseholdResponse.Member head = members.stream().filter(HouseholdResponse.Member::householdHead)
                .findFirst().orElse(null);
        return new HouseholdResponse(apartmentNumber, head == null ? null : head.id(),
                head == null ? null : head.fullName(), members, message);
    }
}
