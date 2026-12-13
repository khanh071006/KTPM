package com.example.demo.service;

import com.example.demo.dto.ResidentDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.ManualNotification;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.enums.ResidentStatus;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ManualNotificationRepository;
import com.example.demo.repository.NotificationRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.ResidentChangeRepository;
import com.example.demo.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ResidentService {
    static final LocalDate MIN_DATE_OF_BIRTH = LocalDate.of(1900, 1, 1);
    /** Công dân Việt Nam được cấp CCCD từ 14 tuổi. */
    static final int CITIZEN_ID_REQUIRED_AGE = 14;

    /** Đồng hồ để tính tuổi; test thay bằng Clock.fixed. */
    Clock clock = Clock.systemDefaultZone();

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private ResidentChangeRepository residentChangeRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ManualNotificationRepository manualNotificationRepository;

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ApartmentRepository apartmentRepository;

    public List<Resident> findAll() {
        return residentRepository.findAll();
    }

    public Resident findById(Long id) {
        return residentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Resident not found"));
    }
    public List<Resident> findAllById(List<Long> id) {
        return residentRepository.findAllById(id);
    }
    public Resident findByIdWithApartments(Long id) {
        return residentRepository.findByIdWithApartments(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy resident với ID: " + id));
    }


    public Set<Resident> findByIdIn(Set<Long> residentIds) {
        return residentRepository.findByIdIn(residentIds);
    }

    /**
     * Xóa hồ sơ cư dân. Thông báo của cư dân (bảng notifications) và tên trong danh sách người nhận
     * thông báo thủ công trỏ khóa ngoại tới residents, nên phải gỡ trước, nếu không MySQL báo lỗi khóa ngoại.
     */
    @Transactional
    public boolean deleteResident(Long id) {
        Resident resident = residentRepository.findById(id).orElse(null);
        if (resident == null) {
            return false;
        }
        if (residentChangeRepository.existsByResidentId(id)) {
            throw new IllegalArgumentException("Cư dân đã có lịch sử biến đổi, hãy ghi Chuyển đi thay vì xóa");
        }
        notificationRepository.deleteByResidentId(id);
        for (ManualNotification sent : manualNotificationRepository.findByResidentId(id)) {
            sent.getResidents().removeIf(r -> id.equals(r.getId()));
        }
        resident.getApartmentNumbers().clear();
        residentRepository.saveAndFlush(resident);
        residentRepository.delete(resident);
        return true;
    }

    /**
     * Chủ hộ còn thành viên khác trong hộ thì không được xóa, vì hộ sẽ không còn chủ hộ.
     * Gọi trước khi xóa tài khoản / hồ sơ (lúc đó căn hộ của cư dân chưa bị gỡ).
     */
    public void checkCanDelete(Long residentId) {
        if (residentChangeRepository.existsByResidentId(residentId)) {
            throw new IllegalArgumentException("Cư dân đã có lịch sử biến đổi, hãy ghi Chuyển đi thay vì xóa");
        }
        Resident resident = residentRepository.findById(residentId).orElse(null);
        if (resident == null || !isHead(resident)) {
            return;
        }
        for (String apartmentNumber : sorted(resident.getApartmentNumbers())) {
            long others = countOtherMembers(apartmentNumber, residentId);
            if (others > 0) {
                throw new IllegalArgumentException("Không thể xóa chủ hộ " + resident.getFullName() + " vì căn hộ "
                        + apartmentNumber + " còn " + others + " thành viên. Hãy chuyển chủ hộ cho thành viên khác "
                        + "hoặc chuyển các thành viên đi trước.");
            }
        }
    }

    public void validateResidentRules(Long excludeId, ResidentDTO dto) {
        checkDateOfBirthAndCitizenId(dto);
        if (excludeId != null) {
            checkOldHouseholdsKeepHead(excludeId, dto);
        }

        String citizenId = dto.getCitizenId() != null ? dto.getCitizenId().trim() : null;
        if (citizenId != null && !citizenId.isEmpty()) {
            residentRepository.findByCitizenId(citizenId).ifPresent(existing -> {
                if (excludeId == null || !existing.getId().equals(excludeId)) {
                    throw new IllegalArgumentException("Số CCCD đã tồn tại trong hệ thống.");
                }
            });
        }


        String relationship = dto.getRelationshipToHead() != null ? dto.getRelationshipToHead().trim() : "";
        if (Boolean.TRUE.equals(dto.getHouseholdHead()) && !relationship.isEmpty() && !"chủ hộ".equalsIgnoreCase(relationship)) {
            throw new IllegalArgumentException("Đã đánh dấu là Chủ hộ thì quan hệ với chủ hộ phải là 'Chủ hộ'.");
        }
        if (!Boolean.TRUE.equals(dto.getHouseholdHead()) && "chủ hộ".equalsIgnoreCase(relationship)) {
            throw new IllegalArgumentException("Quan hệ là 'Chủ hộ' thì phải đánh dấu là Chủ hộ.");
        }

        boolean isHead = Boolean.TRUE.equals(dto.getHouseholdHead());
        if (dto.getApartmentNumbers() != null) {
            for (String aptNumber : dto.getApartmentNumbers()) {
                if (aptNumber != null && !aptNumber.trim().isEmpty()) {
                    boolean alreadyHasHead = residentRepository.existsHeadInApartment(aptNumber.trim(), excludeId);
                    if (isHead && alreadyHasHead) {
                        throw new IllegalArgumentException("Căn hộ " + aptNumber + " đã có chủ hộ. Mỗi hộ chỉ được có một chủ hộ.");
                    }
                    if (!isHead && !alreadyHasHead) {
                        throw new IllegalArgumentException("Căn hộ " + aptNumber + " chưa có chủ hộ. Mỗi hộ phải có đúng một chủ hộ.");
                    }
                }
            }
        }
    }

    /** Ngày sinh từ 01/01/1900; từ 14 tuổi trở lên phải có CCCD (trẻ dưới 14 tuổi chưa được cấp, cho để trống). */
    void checkDateOfBirthAndCitizenId(ResidentDTO dto) {
        LocalDate dateOfBirth = dto.getDateOfBirth();
        if (dateOfBirth == null) {
            return;
        }
        if (dateOfBirth.isBefore(MIN_DATE_OF_BIRTH)) {
            throw new IllegalArgumentException("Ngày sinh không được trước ngày 01/01/1900.");
        }
        boolean noCitizenId = dto.getCitizenId() == null || dto.getCitizenId().isBlank();
        int age = Period.between(dateOfBirth, LocalDate.now(clock)).getYears();
        if (noCitizenId && age >= CITIZEN_ID_REQUIRED_AGE) {
            throw new IllegalArgumentException("Cư dân từ " + CITIZEN_ID_REQUIRED_AGE
                    + " tuổi trở lên phải có số CCCD. Chỉ trẻ dưới " + CITIZEN_ID_REQUIRED_AGE + " tuổi được để trống.");
        }
    }

    /**
     * Khi sửa một chủ hộ: nếu người này rời căn hộ (chuyển sang căn khác) hoặc thôi làm chủ hộ
     * mà căn hộ cũ vẫn còn thành viên khác, thì hộ cũ sẽ mất chủ hộ, nên chặn lại.
     * Kiểm tra trên dữ liệu trước khi sửa, trước mọi thao tác cập nhật căn hộ.
     */
    void checkOldHouseholdsKeepHead(Long residentId, ResidentDTO dto) {
        Resident current = residentRepository.findById(residentId).orElse(null);
        if (current == null || !isHead(current)) {
            return;
        }
        String relationship = dto.getRelationshipToHead() != null ? dto.getRelationshipToHead().trim() : "";
        boolean staysHead = Boolean.TRUE.equals(dto.getHouseholdHead()) || "chủ hộ".equalsIgnoreCase(relationship);
        Set<String> newApartments = dto.getApartmentNumbers() == null ? Set.of()
                : dto.getApartmentNumbers().stream().filter(a -> a != null).map(String::trim).collect(Collectors.toSet());

        for (String apartmentNumber : sorted(current.getApartmentNumbers())) {
            boolean leaves = !newApartments.contains(apartmentNumber);
            if (!leaves && staysHead) {
                continue;
            }
            long others = countOtherMembers(apartmentNumber, residentId);
            if (others > 0) {
                throw new IllegalArgumentException("Căn hộ " + apartmentNumber + " còn " + others
                        + " thành viên nên phải có chủ hộ. Hãy chuyển chủ hộ cho thành viên khác trước khi "
                        + (leaves ? "chuyển " + current.getFullName() + " sang căn hộ khác."
                                  : "đổi quan hệ của " + current.getFullName() + "."));
            }
        }
    }

    private static boolean isHead(Resident resident) {
        String relationship = resident.getRelationshipToHead() != null ? resident.getRelationshipToHead().trim() : "";
        return resident.isHouseholdHead() || "chủ hộ".equalsIgnoreCase(relationship);
    }

    private long countOtherMembers(String apartmentNumber, Long residentId) {
        return residentRepository.findByApartmentNumber(apartmentNumber).stream()
                .filter(r -> !r.getId().equals(residentId))
                .count();
    }

    private static List<String> sorted(Set<String> apartmentNumbers) {
        return apartmentNumbers == null ? List.of() : apartmentNumbers.stream().sorted().toList();
    }

    public boolean updateResident(Long id, ResidentDTO user) {
        Resident resident = residentRepository.findById(id).orElse(null);
        if (resident == null) {
            return false;
        }
        validateResidentRules(id, user);
        if (resident.isHouseholdHead() && resident.getApartmentNumbers() != null) {
            Set<String> newApts = user.getApartmentNumbers() != null ? user.getApartmentNumbers() : Set.of();
            for (String oldApt : resident.getApartmentNumbers()) {
                if (oldApt != null && !newApts.contains(oldApt)) {
                    boolean hasOtherResidents = residentRepository.findByApartmentNumber(oldApt).stream()
                            .anyMatch(r -> !r.getId().equals(id));
                    boolean stillHasHead = residentRepository.existsHeadInApartment(oldApt, id);
                    if (hasOtherResidents && !stillHasHead) {
                        throw new IllegalArgumentException("Căn hộ " + oldApt + " vẫn còn cư dân nhưng sẽ bị mất chủ hộ. Vui lòng chọn chủ hộ mới cho căn hộ cũ trước khi chuyển.");
                    }
                }
            }
        }
        resident.setFullName(user.getFullName());
        resident.setGender(user.getGender());
        resident.setDateOfBirth(user.getDateOfBirth());
        if (user.getDateOfBirth() != null) {
            resident.setAge((long) Period.between(user.getDateOfBirth(), LocalDate.now()).getYears());
        } else {
            resident.setAge(user.getAge());
        }

        String citizenId = user.getCitizenId() != null ? user.getCitizenId().trim() : null;
        resident.setCitizenId((citizenId != null && !citizenId.isEmpty()) ? citizenId : null);

        String relationship = user.getRelationshipToHead() != null ? user.getRelationshipToHead().trim() : null;
        boolean isHead = Boolean.TRUE.equals(user.getHouseholdHead())
                || (relationship != null && "chủ hộ".equalsIgnoreCase(relationship));
        resident.setHouseholdHead(isHead);
        resident.setRelationshipToHead(isHead ? "Chủ hộ" : ((relationship != null && !relationship.isEmpty()) ? relationship : null));
        resident.setPhone(user.getPhone());
        resident.setApartmentNumbers(user.getApartmentNumbers());
        resident.setStatus(user.getStatus());
        residentRepository.save(resident);
        return true;
    }

    public List<Resident> filterResidents(Map<String, Object> filterParams) {
        String fullName = (String) filterParams.get("fullName");
        String username = (String) filterParams.get("username");
        String citizenId = (String) filterParams.get("citizenId");
        List<String> apartments = (List<String>) filterParams.get("apartments");
        Object floorObj = filterParams.get("floor");
        Object floorsObj = filterParams.get("floors");
        Boolean status = (Boolean) filterParams.get("status");
        List<ResidentStatus> residentStatuses = (List<ResidentStatus>) filterParams.get("residentStatus");
        String role = (String) filterParams.get("role");
        String filterLogic = (String) filterParams.get("filterLogic");
        
        Integer floor = null;
        if (floorObj != null) {
            if (floorObj instanceof String && !((String)floorObj).isEmpty()) {
                try {
                    floor = Integer.parseInt((String)floorObj);
                } catch (NumberFormatException e) {
                }
            } else if (floorObj instanceof Integer) {
                floor = (Integer)floorObj;
            }
        }
        
        List<Integer> floors = null;
        if (floorsObj != null) {
            if (floorsObj instanceof List) {
                floors = ((List<?>) floorsObj).stream()
                    .map(item -> {
                        if (item instanceof String) {
                            try {
                                return Integer.parseInt((String)item);
                            } catch (NumberFormatException e) {
                                return null;
                            }
                        } else if (item instanceof Integer) {
                            return (Integer)item;
                        }
                        return null;
                    })
                    .filter(item -> item != null)
                    .collect(Collectors.toList());
            }
        }

        if ("OR".equalsIgnoreCase(filterLogic)) {
            Set<Resident> results = new HashSet<>();
            
            if (fullName != null && !fullName.isEmpty()) {
                results.addAll(residentRepository.findByFullNameContainingIgnoreCase(fullName));
            }
            
            if (username != null && !username.isEmpty()) {
                results.addAll(residentRepository.findByUserNameContaining(username));
            }

            if (citizenId != null && !citizenId.isEmpty()) {
                results.addAll(residentRepository.findByCitizenIdContaining(citizenId));
            }
            
            if (apartments != null && !apartments.isEmpty()) {
                results.addAll(residentRepository.findByApartmentNumbersIn(apartments));
            }
            
            if (floor != null) {
                results.addAll(residentRepository.findByFloor(floor));
            }
            
            if (floors != null && !floors.isEmpty()) {
                results.addAll(residentRepository.findByFloors(floors));
            }
            
            if (role != null && !role.isEmpty()) {
                results.addAll(residentRepository.findByUserRole(role));
            }

            if (residentStatuses != null && !residentStatuses.isEmpty()) {
                results.addAll(residentRepository.findByStatusIn(residentStatuses));
            }

            if (status != null) {
                results.addAll(residentRepository.findByUserStatus(status));
            }
            
            return new ArrayList<>(results);
        } else {
            // Logic AND
            List<Resident> result = residentRepository.findByFilters(fullName, username, citizenId);
            
            if (apartments != null && !apartments.isEmpty()) {
                result = result.stream()
                    .filter(resident -> 
                        resident.getApartmentNumbers() != null && 
                        resident.getApartmentNumbers().stream()
                            .anyMatch(apt -> apartments.contains(apt))
                    )
                    .collect(Collectors.toList());
            }
            if (residentStatuses != null && !residentStatuses.isEmpty()) {
                result = result.stream().
                        filter(resident -> residentStatuses.contains(resident.getStatus())).toList();
            }
            if (floor != null) {
                List<String> apartmentNumbersByFloor = apartmentRepository.findByFloor(floor).stream()
                    .map(Apartment::getApartmentNumber)
                    .collect(Collectors.toList());
                
                result = result.stream()
                    .filter(resident -> 
                        resident.getApartmentNumbers() != null && 
                        resident.getApartmentNumbers().stream()
                            .anyMatch(apartmentNumbersByFloor::contains)
                    )
                    .collect(Collectors.toList());
            }
            
            if (floors != null && !floors.isEmpty()) {
                List<String> apartmentNumbersByFloors = apartmentRepository.findByFloorIn(floors).stream()
                    .map(Apartment::getApartmentNumber)
                    .collect(Collectors.toList());
                
                result = result.stream()
                    .filter(resident -> 
                        resident.getApartmentNumbers() != null && 
                        resident.getApartmentNumbers().stream()
                            .anyMatch(apartmentNumbersByFloors::contains)
                    )
                    .collect(Collectors.toList());
            }
            
            if (role != null && !role.isEmpty()) {
                Map<Long, User> userByResidentId = userRepository.findByRole(role).stream()
                    .filter(user -> user.getResidentId() != null)
                    .collect(Collectors.toMap(
                        User::getResidentId, 
                        user -> user,
                        (existing, replacement) -> existing
                    ));
                
                result = result.stream()
                    .filter(resident -> userByResidentId.containsKey(resident.getId()))
                    .collect(Collectors.toList());
            }


            
            if (status != null) {
                Map<Long, User> userByResidentId = userRepository.findByActivation(status).stream()
                    .filter(user -> user.getResidentId() != null)
                    .collect(Collectors.toMap(
                        User::getResidentId, 
                        user -> user,
                        (existing, replacement) -> existing
                    ));
                
                result = result.stream()
                    .filter(resident -> userByResidentId.containsKey(resident.getId()))
                    .collect(Collectors.toList());
            }

            return result;
        }
    }
}
