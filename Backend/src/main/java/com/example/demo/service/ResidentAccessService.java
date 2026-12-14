package com.example.demo.service;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import org.springframework.stereotype.Service;

import java.util.LinkedHashSet;
import java.util.Set;

/** Xác định cư dân đang đăng nhập thuộc những căn nào, để chỉ cho xem và thao tác dữ liệu của hộ mình. */
@Service
public class ResidentAccessService {

    private final UserService userService;
    private final ResidentService residentService;
    private final ApartmentService apartmentService;

    public ResidentAccessService(UserService userService, ResidentService residentService, ApartmentService apartmentService) {
        this.userService = userService;
        this.residentService = residentService;
        this.apartmentService = apartmentService;
    }

    /** Hồ sơ cư dân gắn với tài khoản; null nếu tài khoản không có hồ sơ. */
    public Resident currentResident(String username) {
        User user = userService.findByName(username);
        if (user == null || user.getResidentId() == null) {
            return null;
        }
        return residentService.findById(user.getResidentId());
    }

    /** Các mã căn mà cư dân thuộc về (theo hồ sơ cư dân), viết hoa, giữ thứ tự. */
    public Set<String> apartmentNumbersOf(String username) {
        Resident resident = currentResident(username);
        Set<String> result = new LinkedHashSet<>();
        if (resident != null && resident.getApartmentNumbers() != null) {
            for (String n : resident.getApartmentNumbers()) {
                if (n != null && !n.isBlank()) {
                    result.add(n.trim().toUpperCase());
                }
            }
        }
        return result;
    }

    public boolean belongsTo(String username, String apartmentNumber) {
        if (apartmentNumber == null) {
            return false;
        }
        if (apartmentNumbersOf(username).contains(apartmentNumber.trim().toUpperCase())) {
            return true;
        }
        Resident resident = currentResident(username);
        Apartment apartment = apartmentService.getApartmentByNumber(apartmentNumber);
        return resident != null && apartment != null && apartment.getResidentIds() != null
                && apartment.getResidentIds().contains(resident.getId());
    }
}
