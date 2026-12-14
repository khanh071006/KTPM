package com.example.demo.config;

import com.example.demo.enums.BillType;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.SystemFee;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hibernate (ddl-auto=update) tạo cột enum của MySQL theo danh sách giá trị lúc tạo bảng, nhưng không bao giờ
 * sửa lại cột đã có. Thêm giá trị mới vào enum Java (VD BillType.PARKING) thì MySQL báo
 * "Data truncated for column" khi lưu. Khi khởi động, bổ sung các giá trị còn thiếu (giữ nguyên giá trị cũ).
 * Chạy trước các CommandLineRunner khác (SystemFeeInitializer cần lưu khoản thu PARKING).
 */
@Slf4j
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
public class EnumColumnMigration implements CommandLineRunner {

    private static final Pattern ENUM_VALUE = Pattern.compile("'((?:[^']|'')*)'");

    private final JdbcTemplate jdbcTemplate;

    /** Bảng, cột và enum Java tương ứng cần giữ đồng bộ. */
    private static final List<Object[]> COLUMNS = List.of(
            new Object[]{"bills", "bill_type", BillType.class},
            new Object[]{"fees", "system_fee", SystemFee.class},
            new Object[]{"fees", "calculation_method", CalculationMethod.class});

    @Override
    public void run(String... args) {
        if (!isMySql()) {
            return;
        }
        for (Object[] column : COLUMNS) {
            @SuppressWarnings("unchecked")
            Class<? extends Enum<?>> enumClass = (Class<? extends Enum<?>>) column[2];
            syncColumn((String) column[0], (String) column[1], enumClass);
        }
    }

    void syncColumn(String table, String column, Class<? extends Enum<?>> enumClass) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT DATA_TYPE, COLUMN_TYPE, IS_NULLABLE FROM information_schema.COLUMNS "
                        + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?", table, column);
        if (rows.isEmpty() || !"enum".equalsIgnoreCase(String.valueOf(rows.get(0).get("DATA_TYPE")))) {
            return; // chưa có bảng, hoặc cột là varchar: không cần nâng cấp
        }
        Set<String> values = parseEnumValues(String.valueOf(rows.get(0).get("COLUMN_TYPE")));
        List<String> missing = new ArrayList<>();
        for (Enum<?> constant : enumClass.getEnumConstants()) {
            if (values.add(constant.name())) {
                missing.add(constant.name());
            }
        }
        if (missing.isEmpty()) {
            return;
        }
        String nullable = "YES".equalsIgnoreCase(String.valueOf(rows.get(0).get("IS_NULLABLE"))) ? "NULL" : "NOT NULL";
        String sql = "ALTER TABLE `" + table + "` MODIFY `" + column + "` " + toEnumType(values) + " " + nullable;
        log.info("Bổ sung giá trị {} cho cột {}.{}", missing, table, column);
        jdbcTemplate.execute(sql);
    }

    static Set<String> parseEnumValues(String columnType) {
        Set<String> values = new LinkedHashSet<>();
        Matcher m = ENUM_VALUE.matcher(columnType);
        while (m.find()) {
            values.add(m.group(1).replace("''", "'"));
        }
        return values;
    }

    static String toEnumType(Set<String> values) {
        return "enum(" + String.join(",", values.stream().map(v -> "'" + v.replace("'", "''") + "'").toList()) + ")";
    }

    private boolean isMySql() {
        try {
            String product = jdbcTemplate.execute((Connection c) -> c.getMetaData().getDatabaseProductName());
            return product != null && product.toLowerCase().contains("mysql");
        } catch (Exception e) {
            log.warn("Không xác định được loại CSDL, bỏ qua nâng cấp cột enum: {}", e.getMessage());
            return false;
        }
    }
}
