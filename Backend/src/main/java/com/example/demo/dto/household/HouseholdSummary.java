package com.example.demo.dto.household;

import java.util.List;

/**
 * Tóm tắt một hộ để hiện trên danh sách căn hộ: chủ hộ và số nhân khẩu.
 * memberNames xếp chủ hộ trước, sau đó theo mã cư dân. Căn chưa có ai dùng {@link #EMPTY}.
 */
public record HouseholdSummary(Long headId, String headName, int memberCount, List<String> memberNames) {

    public static final HouseholdSummary EMPTY = new HouseholdSummary(null, null, 0, List.of());
}
