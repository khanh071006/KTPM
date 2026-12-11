package com.example.demo.repository;

import com.example.demo.entity.Fee;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeeRepository extends JpaRepository<Fee, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    Optional<Fee> findBySystemFee(SystemFee systemFee);

    Optional<Fee> findByNameIgnoreCase(String name);

    List<Fee> findByFeeTypeOrderByStartDateDescIdDesc(FeeType feeType);

    /** Tìm kiếm khoản thu theo từ khóa (tên/mô tả), loại và trạng thái; tham số null thì bỏ qua. */
    @Query("SELECT f FROM Fee f WHERE "
            + "(:keyword IS NULL OR LOWER(f.name) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "   OR LOWER(f.description) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND "
            + "(:feeType IS NULL OR f.feeType = :feeType) AND "
            + "(:active IS NULL OR f.active = :active) "
            + "ORDER BY f.createdAt DESC")
    List<Fee> search(@Param("keyword") String keyword,
                     @Param("feeType") FeeType feeType,
                     @Param("active") Boolean active);
}
