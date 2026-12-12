package com.example.demo.service;

import com.example.demo.dto.ManualUserDTO;
import com.example.demo.dto.ResidentDTO;
import com.example.demo.dto.UserDTO;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.validation.ValidPasswordValidator;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private ApartmentService apartmentService;

    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private ResidentService residentService;



    /**
     * Tự đăng ký ở trang công khai: căn hộ do người dùng tự khai nên tài khoản chưa được kích hoạt,
     * Ban quản trị kiểm tra rồi kích hoạt ở màn Quản lý người dùng. Nếu kích hoạt ngay thì ai cũng khai
     * được căn của người khác và xem được CCCD, SĐT của cư dân căn đó.
     */
    public void addUser(UserDTO request) {
        Resident resident = new Resident();
        resident.setFullName(request.getFullName());
        resident.setAge(request.getAge());
        resident.setPhone(request.getPhone());
        resident.setEmail(request.getEmail());
        resident.setApartmentNumbers(request.getApartmentNumbers());
        residentRepository.save(resident);

        User user = new User();
        user.setResidentId(resident.getId()); // Lấy ID sau khi lưu
        user.setName(request.getName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setActivation(false);
        userRepository.save(user);
    }

    public void addUser(ManualUserDTO request) {
        ResidentDTO checkDto = new ResidentDTO();
        checkDto.setCitizenId(request.getCitizenId());
        checkDto.setDateOfBirth(request.getDateOfBirth());
        checkDto.setHouseholdHead(request.getHouseholdHead());
        checkDto.setRelationshipToHead(request.getRelationshipToHead());
        checkDto.setApartmentNumbers(request.getApartmentNumbers());
        residentService.validateResidentRules(null, checkDto);

        Resident resident = new Resident();
        resident.setFullName(request.getFullName());
        resident.setGender(request.getGender());
        resident.setDateOfBirth(request.getDateOfBirth());
        if (request.getDateOfBirth() != null) {
            resident.setAge((long) Period.between(request.getDateOfBirth(), LocalDate.now()).getYears());
        } else {
            resident.setAge(request.getAge());
        }
        String citizenId = request.getCitizenId() != null ? request.getCitizenId().trim() : null;
        resident.setCitizenId((citizenId != null && !citizenId.isEmpty()) ? citizenId : null);

        String relationship = request.getRelationshipToHead() != null ? request.getRelationshipToHead().trim() : null;
        boolean isHead = Boolean.TRUE.equals(request.getHouseholdHead())
                || (relationship != null && "chủ hộ".equalsIgnoreCase(relationship));
        resident.setHouseholdHead(isHead);
        resident.setRelationshipToHead(isHead ? "Chủ hộ" : ((relationship != null && !relationship.isEmpty()) ? relationship : null));
        resident.setPhone(request.getPhone());
        resident.setEmail(request.getEmail());
        resident.setApartmentNumbers(request.getApartmentNumbers());
        resident.setStatus(request.getStatus());
        residentRepository.save(resident);

        User user = new User();
        user.setResidentId(resident.getId()); // Lấy ID sau khi lưu
        user.setName(request.getName());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setRole(request.getRole());
        userRepository.save(user);

        apartmentService.updateResident(resident);
    }
    public User save(User user) {
        return userRepository.save(user);
    }

    public boolean activateUser(Long id) {
        Optional<User> userOptional = userRepository.findById(id);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            if (!user.isActivation()) {  // Chỉ kích hoạt nếu chưa kích hoạt
                user.setActivation(true);
                userRepository.save(user);
                return true;
            }
        }
        return false;
    }

    public boolean deactivateUser(Long id) {
        Optional<User> userOptional = userRepository.findById(id);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            if (user.isActivation()) {
                user.setActivation(false);
//                System.out.println(user);
                userRepository.save(user);
//                System.out.println(user);
                return true;
            }
        }
        return false;
    }

    public boolean updateUser(Long id, ResidentDTO user) {
        Optional<User> userOptional = userRepository.findById(id);
        if (userOptional.isPresent()) {
            User userUpdate = userOptional.get();
            userUpdate.setRole(user.getRole());

            Resident resident = residentRepository.findById(userUpdate.getResidentId()).get();
            apartmentService.deleteResident(resident);
            resident.setApartmentNumbers(user.getApartmentNumbers());
            apartmentService.updateResident(resident);

            userRepository.save(userUpdate);
            residentRepository.save(resident);
            return true;
        }
        return false;
    }


    /**
     * Xóa tài khoản cùng hồ sơ cư dân trong một giao dịch: lỗi ở bước nào thì không xóa gì cả.
     * Chủ hộ còn thành viên thì bị chặn trước khi xóa (IllegalArgumentException).
     *
     * @return false nếu không tìm thấy tài khoản / hồ sơ cư dân
     */
    @Transactional
    public boolean deleteUserAndResident(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null || user.getResidentId() == null) {
            return false;
        }
        Long residentId = user.getResidentId();
        residentService.checkCanDelete(residentId);
        if (!deleteUser(userId) || !residentService.deleteResident(residentId)) {
            throw new IllegalStateException("Không xóa được cư dân có mã " + residentId);
        }
        return true;
    }

    public boolean deleteUser(Long id) {
        Optional<User> userOptional = userRepository.findById(id);
        if (userOptional.isPresent()) {
            User user = userOptional.get();
            Resident resident = residentRepository.findById(user.getResidentId()).orElse(null);
            if (resident == null) {
                return false;
            }
            apartmentService.deleteResident(resident);
            userRepository.delete(user);
            return true;
        }
        return false;
    }

    /** Đổi mật khẩu: phải đúng mật khẩu cũ và mật khẩu mới phải đủ mạnh như khi đăng ký. */
    public String changePassword(Long userId, String oldPassword, String newPassword) {
        User user = userRepository.findById(userId).orElse(null);

        if (user == null) {
            return "error_user_not_found";
        }

        if (oldPassword == null || !passwordEncoder.matches(oldPassword, user.getPassword())) {
            return "error_wrong_old_password";
        }

        if (!ValidPasswordValidator.isStrong(newPassword)) {
            return ValidPasswordValidator.WEAK_PASSWORD_MESSAGE;
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        return "success";
    }



    public User findById(Long id) {
        return userRepository.findById(id).orElse(null);
    }
    public List<User> findAllById(List<Long> ids) {
        return userRepository.findAllById(ids);
    }
    public User getUserByName(String username) {
        return userRepository.findByName(username);
    }

    public List<User> allUsers() {
        return userRepository.findAll();
    }

    public User findByName(String name) {
        return userRepository.findByName(name);
    }
}