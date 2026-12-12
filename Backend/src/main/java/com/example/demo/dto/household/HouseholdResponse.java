package com.example.demo.dto.household;

import com.example.demo.enums.ResidentStatus;

import java.time.LocalDate;
import java.util.List;

/** Các thành viên của một hộ (căn hộ), chủ hộ đứng đầu. message chỉ có sau khi đổi chủ hộ. */
public record HouseholdResponse(
        String apartmentNumber,
        Long headId,
        String headName,
        List<Member> members,
        String message) {

    public record Member(
            Long id,
            String fullName,
            String relationshipToHead,
            boolean householdHead,
            LocalDate dateOfBirth,
            ResidentStatus status) {
    }
}
