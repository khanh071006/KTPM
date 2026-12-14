package com.example.demo.controller;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.service.ApartmentService;
import com.example.demo.service.BillService;
import com.example.demo.service.ResidentService;
import com.example.demo.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

/**
 * Chi tiết một căn hộ (thông tin căn, hóa đơn, cư dân) cho trang của cư dân.
 * Admin xem được mọi căn; cư dân chỉ xem được căn mình đang ở.
 */
@RestController
@RequestMapping("/api/user/apartment-detail")
@CrossOrigin
public class UserApartmentDetailController {

	@Autowired
	private ApartmentService apartmentService;

	@Autowired
	private BillService billService;

	@Autowired
	private ResidentService residentService;

	@Autowired
	private UserService userService;

	/** Trả chi tiết căn hộ; cư dân xem căn không thuộc về mình nhận 403. */
	@GetMapping
	public ResponseEntity<?> getApartmentDetail(@RequestParam("apartmentNumber") String apartmentNumber,
												Authentication authentication) {
		Apartment apartment = apartmentService.getApartmentByNumber(apartmentNumber);

		if (apartment == null) {
			return ResponseEntity.notFound().build();
		}

		if (!canView(authentication, apartment)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN)
					.body(Map.of("message", "Bạn chỉ được xem thông tin căn hộ của mình."));
		}

		// Lấy theo mã căn: hóa đơn sinh từ khoản thu, phí xe, điện nước không nằm trong apartment.billIds
		List<Bill> bills = billService.findByApartmentNumber(apartment.getApartmentNumber());

		// Lấy danh sách cư dân
		Set<Resident> residents = residentService.findByIdIn(apartment.getResidentIds());

		// Đóng gói dữ liệu vào một Map để trả về JSON
		Map<String, Object> response = new HashMap<>();
		response.put("apartment", apartment);
		response.put("bills", bills);
		response.put("residents", residents);

		return ResponseEntity.ok(response);
	}

	/** Admin xem mọi căn; cư dân chỉ xem căn có mình trong danh sách cư dân hoặc trong hồ sơ của mình. */
	private boolean canView(Authentication authentication, Apartment apartment) {
		if (authentication == null) {
			return false;
		}
		// Nhân viên nghiệp vụ (Ban quản lý, thu ngân, nhà xe) xem được mọi căn.
		boolean isAdmin = authentication.getAuthorities().stream()
				.anyMatch(a -> com.example.demo.security.Roles.ROLE_MANAGER.equals(a.getAuthority())
						|| com.example.demo.security.Roles.ROLE_CASHIER.equals(a.getAuthority())
						|| com.example.demo.security.Roles.ROLE_PARKING.equals(a.getAuthority()));
		if (isAdmin) {
			return true;
		}
		User user = userService.findByName(authentication.getName());
		if (user == null || user.getResidentId() == null) {
			return false;
		}
		if (apartment.getResidentIds() != null && apartment.getResidentIds().contains(user.getResidentId())) {
			return true;
		}
		Resident resident = residentService.findById(user.getResidentId());
		return resident != null && resident.getApartmentNumbers() != null
				&& resident.getApartmentNumbers().stream()
						.anyMatch(n -> n != null && n.equalsIgnoreCase(apartment.getApartmentNumber()));
	}
}
