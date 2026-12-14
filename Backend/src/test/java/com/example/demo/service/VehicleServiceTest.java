package com.example.demo.service;

import com.example.demo.dto.vehicle.VehicleRequest;
import com.example.demo.dto.vehicle.VehicleResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Vehicle;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.VehicleType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.VehicleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Issue #20: thêm / sửa / xóa / lọc phương tiện. */
@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock private VehicleRepository vehicleRepository;
    @Mock private ApartmentRepository apartmentRepository;

    @InjectMocks
    private VehicleService vehicleService;

    @Test
    void createNormalizesPlateAndApartmentNumber() {
        when(vehicleRepository.findByPlateKey("30A12345")).thenReturn(List.of());
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(apartment("A0001", ApartmentStatus.OCCUPIED));
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        VehicleResponse saved = vehicleService.create(request(" 30a-123.45 ", VehicleType.O_TO, "a0001", "  xe của chủ hộ "));

        assertThat(saved.licensePlate()).isEqualTo("30A-123.45");
        assertThat(saved.apartmentNumber()).isEqualTo("A0001");
        assertThat(saved.typeLabel()).isEqualTo("Ô tô");
        assertThat(saved.note()).isEqualTo("xe của chủ hộ");
    }

    @Test
    void duplicatePlateIsRejectedWithOwnerApartment() {
        when(vehicleRepository.findByPlateKey("30A12345")).thenReturn(List.of(vehicle(7L, "30A-123.45", "A0002")));

        assertThatThrownBy(() -> vehicleService.create(request("30a-123.45", VehicleType.XE_MAY, "A0001", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Biển số 30A-123.45 đã được đăng ký cho căn hộ A0002");
        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void samePlateWrittenDifferentlyIsTheSameVehicle() {
        when(vehicleRepository.findByPlateKey("30A12345")).thenReturn(List.of(vehicle(7L, "30A-123.45", "A0002")));

        for (String typed : List.of("30A123.45", "30a-12345", " 30A 123.45 ", "30A12345")) {
            assertThatThrownBy(() -> vehicleService.create(request(typed, VehicleType.XE_MAY, "A0001", null)))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageEndingWith("trùng với xe 30A-123.45 đã đăng ký cho căn hộ A0002");
        }
        verify(vehicleRepository, never()).save(any());
    }

    @Test
    void updateCanReformatOwnPlate() {
        Vehicle existing = vehicle(5L, "30A12345", "A0001");
        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(vehicleRepository.findByPlateKey("30A12345")).thenReturn(List.of(existing));
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(apartment("A0001", ApartmentStatus.OCCUPIED));
        when(vehicleRepository.save(existing)).thenReturn(existing);

        assertThat(vehicleService.update(5L, request("30A-123.45", VehicleType.XE_MAY, "A0001", null)).licensePlate())
                .isEqualTo("30A-123.45");
    }

    @Test
    void updateIsRejectedWhenAnotherVehicleHasSamePlateKey() {
        Vehicle existing = vehicle(5L, "29B1-555.55", "A0001");
        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(vehicleRepository.findByPlateKey("30A12345")).thenReturn(List.of(vehicle(7L, "30A-123.45", "A0002")));

        assertThatThrownBy(() -> vehicleService.update(5L, request("30A12345", VehicleType.XE_MAY, "A0001", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Biển số 30A12345 trùng với xe 30A-123.45 đã đăng ký cho căn hộ A0002");
    }

    @Test
    void invalidPlateIsRejected() {
        assertThatThrownBy(() -> vehicleService.create(request("30A@12", VehicleType.XE_MAY, "A0001", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessageStartingWith("Biển số chỉ gồm chữ, số");
        assertThatThrownBy(() -> vehicleService.create(request("A1", VehicleType.XE_MAY, "A0001", null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void unknownApartmentIs404() {
        when(vehicleRepository.findByPlateKey("29B155555")).thenReturn(List.of());

        assertThatThrownBy(() -> vehicleService.create(request("29B1-555.55", VehicleType.XE_MAY, "A999", null)))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy căn hộ A999");
    }

    @Test
    void vacantApartmentCannotRegisterVehicle() {
        when(vehicleRepository.findByPlateKey("29B155555")).thenReturn(List.of());
        when(apartmentRepository.findByApartmentNumber("A0003")).thenReturn(apartment("A0003", ApartmentStatus.VACANT));

        assertThatThrownBy(() -> vehicleService.create(request("29B1-555.55", VehicleType.XE_MAY, "A0003", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Căn hộ A0003 đang trống, không đăng ký phương tiện được");
    }

    @Test
    void updateKeepsOwnPlateAndMovesToAnotherApartment() {
        Vehicle existing = vehicle(5L, "30A-123.45", "A0001");
        when(vehicleRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(vehicleRepository.findByPlateKey("30A12345")).thenReturn(List.of(existing));
        when(apartmentRepository.findByApartmentNumber("A0002")).thenReturn(apartment("A0002", ApartmentStatus.RENT));
        when(vehicleRepository.save(existing)).thenReturn(existing);

        VehicleResponse updated = vehicleService.update(5L, request("30A-123.45", VehicleType.XE_MAY, "A0002", null));

        assertThat(updated.apartmentNumber()).isEqualTo("A0002");
        assertThat(updated.type()).isEqualTo(VehicleType.XE_MAY);
    }

    @Test
    void deleteUnknownVehicleIs404() {
        when(vehicleRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> vehicleService.delete(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy phương tiện có mã 99");
    }

    @Test
    void searchNormalizesFilters() {
        when(vehicleRepository.search("A0001", VehicleType.XE_MAY, "30A123")).thenReturn(List.of(vehicle(1L, "30A-123.45", "A0001")));

        // Gõ "30a-123" hay "30A123" đều tìm ra xe 30A-123.45
        assertThat(vehicleService.search(" a0001 ", VehicleType.XE_MAY, " 30a-123 ")).hasSize(1);
        verify(vehicleRepository).search("A0001", VehicleType.XE_MAY, "30A123");
    }

    @Test
    void searchWithoutFiltersPassesNulls() {
        when(vehicleRepository.search(null, null, null)).thenReturn(List.of());

        assertThat(vehicleService.search("", null, " ")).isEmpty();
        assertThat(vehicleService.search(null, null, " - . ")).isEmpty();
        verify(vehicleRepository, times(2)).search(null, null, null);
    }

    private static VehicleRequest request(String plate, VehicleType type, String apartment, String note) {
        VehicleRequest request = new VehicleRequest();
        request.setLicensePlate(plate);
        request.setType(type);
        request.setApartmentNumber(apartment);
        request.setNote(note);
        return request;
    }

    static Apartment apartment(String number, ApartmentStatus status) {
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber(number);
        apartment.setStatus(status);
        return apartment;
    }

    static Vehicle vehicle(Long id, String plate, String apartment) {
        Vehicle vehicle = new Vehicle();
        vehicle.setId(id);
        vehicle.setLicensePlate(plate);
        vehicle.setType(VehicleType.O_TO);
        vehicle.setApartmentNumber(apartment);
        return vehicle;
    }
}
