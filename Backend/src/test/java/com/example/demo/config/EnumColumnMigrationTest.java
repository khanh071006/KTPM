package com.example.demo.config;

import com.example.demo.enums.BillType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Bổ sung giá trị enum mới (VD BillType.PARKING) vào cột enum đã có của MySQL. */
@ExtendWith(MockitoExtension.class)
class EnumColumnMigrationTest {

    private static final String QUERY = "SELECT DATA_TYPE, COLUMN_TYPE, IS_NULLABLE FROM information_schema.COLUMNS "
            + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?";

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private EnumColumnMigration migration;

    @Test
    void addsMissingValuesAndKeepsOldOnes() {
        when(jdbcTemplate.queryForList(QUERY, "bills", "bill_type")).thenReturn(List.of(Map.of(
                "DATA_TYPE", "enum",
                "COLUMN_TYPE", "enum('CONTRIBUTION','ELECTRICITY','FIXED_COST','OTHER','SERVICE_COST','WATER','LEGACY')",
                "IS_NULLABLE", "YES")));

        migration.syncColumn("bills", "bill_type", BillType.class);

        verify(jdbcTemplate).execute("ALTER TABLE `bills` MODIFY `bill_type` enum('CONTRIBUTION','ELECTRICITY',"
                + "'FIXED_COST','OTHER','SERVICE_COST','WATER','LEGACY','PARKING','INTERNET') NULL");
    }

    @Test
    void keepsNotNull() {
        when(jdbcTemplate.queryForList(QUERY, "bills", "bill_type")).thenReturn(List.of(Map.of(
                "DATA_TYPE", "enum", "COLUMN_TYPE", "enum('OTHER')", "IS_NULLABLE", "NO")));

        migration.syncColumn("bills", "bill_type", BillType.class);

        verify(jdbcTemplate).execute(argThat((String sql) -> sql.endsWith(" NOT NULL") && sql.contains("'PARKING'")));
    }

    @Test
    void doesNothingWhenColumnAlreadyHasAllValues() {
        String all = "enum('FIXED_COST','SERVICE_COST','CONTRIBUTION','ELECTRICITY','WATER','OTHER','PARKING','INTERNET')";
        when(jdbcTemplate.queryForList(QUERY, "bills", "bill_type")).thenReturn(List.of(Map.of(
                "DATA_TYPE", "enum", "COLUMN_TYPE", all, "IS_NULLABLE", "YES")));

        migration.syncColumn("bills", "bill_type", BillType.class);

        verify(jdbcTemplate, never()).execute(anyString());
    }

    @Test
    void doesNothingForVarcharOrMissingColumn() {
        when(jdbcTemplate.queryForList(QUERY, "bills", "bill_type")).thenReturn(List.of(Map.of(
                "DATA_TYPE", "varchar", "COLUMN_TYPE", "varchar(255)", "IS_NULLABLE", "YES")));
        when(jdbcTemplate.queryForList(QUERY, "fees", "system_fee")).thenReturn(List.of());

        migration.syncColumn("bills", "bill_type", BillType.class);
        migration.syncColumn("fees", "system_fee", BillType.class);

        verify(jdbcTemplate, never()).execute(anyString());
    }

    @Test
    void parsesAndRebuildsEnumType() {
        Set<String> values = EnumColumnMigration.parseEnumValues("enum('A','B''C')");
        assertThat(values).containsExactly("A", "B'C");
        assertThat(EnumColumnMigration.toEnumType(values)).isEqualTo("enum('A','B''C')");
    }
}
