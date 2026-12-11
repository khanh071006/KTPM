package com.example.demo.service;

import com.example.demo.dto.ResidentDTO;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.enums.ResidentStatus;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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
    @Autowired
    private ResidentRepository residentRepository;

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

    public boolean deleteResident(Long id) {
        Resident resident = residentRepository.findById(id).orElse(null);
        if (resident == null) {
            return false;
        }
        resident.getApartmentNumbers().clear();
        residentRepository.saveAndFlush(resident);
        residentRepository.delete(resident);
        return true;
    }

    public void validateResidentRules(Long excludeId, ResidentDTO dto) {
        String citizenId = dto.getCitizenId() != null ? dto.getCitizenId().trim() : null;
        if (citizenId != null && !citizenId.isEmpty()) {
            residentRepository.findByCitizenId(citizenId).ifPresent(existing -> {
                if (excludeId == null || !existing.getId().equals(excludeId)) {
                    throw new IllegalArgumentException("Số CCCD đã tồn tại trong hệ thống.");
                }
            });
        }

        if (dto.getApartmentNumbers() == null || dto.getApartmentNumbers().stream().noneMatch(a -> a != null && !a.trim().isEmpty())) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất một căn hộ cho cư dân.");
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
            List<Resident> result = residentRepository.findByFilters(fullName, username);
            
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
