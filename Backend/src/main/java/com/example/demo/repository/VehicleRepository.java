package com.example.demo.repository;

import com.example.demo.entity.Vehicle;
import com.example.demo.enums.VehicleType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    Optional<Vehicle> findByLicensePlate(String licensePlate);

    /** Lọc danh sách: tham số nào null thì bỏ qua. keyword tìm trong biển số. */
    @Query("SELECT v FROM Vehicle v WHERE (:apartmentNumber IS NULL OR v.apartmentNumber = :apartmentNumber) "
            + "AND (:type IS NULL OR v.type = :type) "
            + "AND (:keyword IS NULL OR v.licensePlate LIKE CONCAT('%', :keyword, '%')) "
            + "ORDER BY v.apartmentNumber, v.licensePlate")
    List<Vehicle> search(@Param("apartmentNumber") String apartmentNumber,
                         @Param("type") VehicleType type,
                         @Param("keyword") String keyword);

    List<Vehicle> findAllByOrderByApartmentNumberAscLicensePlateAsc();
}
