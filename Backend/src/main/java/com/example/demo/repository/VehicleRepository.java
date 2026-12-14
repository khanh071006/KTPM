package com.example.demo.repository;

import com.example.demo.entity.Vehicle;
import com.example.demo.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    /** Biển số khi so khớp: bỏ dấu "-" và "." (khoảng trắng đã bỏ lúc lưu), "30A-123.45" → "30A12345". */
    String PLATE_KEY = "replace(replace(v.licensePlate, '-', ''), '.', '')";

    /**
     * Các xe có cùng biển số sau khi bỏ "-" và ".": "30A-123.45", "30A123.45", "30A-12345" là một xe.
     * Trả danh sách vì dữ liệu tạo trước khi có quy tắc này có thể đã trùng.
     */
    @Query("SELECT v FROM Vehicle v WHERE " + PLATE_KEY + " = :plateKey ORDER BY v.id")
    List<Vehicle> findByPlateKey(@Param("plateKey") String plateKey);

    /** Lọc danh sách: tham số nào null thì bỏ qua. keyword (đã bỏ "-" và ".") tìm trong biển số. */
    @Query("SELECT v FROM Vehicle v WHERE (:apartmentNumber IS NULL OR v.apartmentNumber = :apartmentNumber) "
            + "AND (:type IS NULL OR v.type = :type) "
            + "AND (:keyword IS NULL OR " + PLATE_KEY + " LIKE CONCAT('%', :keyword, '%')) "
            + "ORDER BY v.apartmentNumber, v.licensePlate")
    List<Vehicle> search(@Param("apartmentNumber") String apartmentNumber,
                         @Param("type") VehicleType type,
                         @Param("keyword") String keyword);

    List<Vehicle> findAllByOrderByApartmentNumberAscLicensePlateAsc();

    List<Vehicle> findByCardNumber(String cardNumber);

    List<Vehicle> findByParkingZoneAndParkingSlot(String parkingZone, String parkingSlot);

    List<Vehicle> findByApartmentNumberInOrderByApartmentNumberAscLicensePlateAsc(java.util.Collection<String> apartmentNumbers);
}
