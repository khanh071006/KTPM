package com.example.demo.dto.vehicle;

import com.example.demo.entity.Vehicle;
import com.example.demo.enums.VehicleType;

import java.time.LocalDateTime;

public record VehicleResponse(
        Long id,
        String licensePlate,
        VehicleType type,
        String typeLabel,
        String apartmentNumber,
        String note,
        LocalDateTime createdAt,
        String cardNumber,
        String parkingZone,
        String parkingSlot,
        String ownerName) {

    public static VehicleResponse of(Vehicle v) {
        return new VehicleResponse(v.getId(), v.getLicensePlate(), v.getType(), v.getType().getLabel(),
                v.getApartmentNumber(), v.getNote(), v.getCreatedAt(),
                v.getCardNumber(), v.getParkingZone(), v.getParkingSlot(), v.getOwnerName());
    }
}
