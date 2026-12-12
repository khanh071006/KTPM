package com.example.demo.service;

import com.example.demo.dto.household.ChangeHeadRequest;
import com.example.demo.dto.household.HouseholdResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ResidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Đổi chủ hộ: một thành viên lên làm chủ hộ, chủ hộ cũ chuyển thành quan hệ được chọn. */
@ExtendWith(MockitoExtension.class)
class HouseholdServiceTest {

    @Mock private ResidentRepository residentRepository;
    @Mock private ApartmentRepository apartmentRepository;

    @InjectMocks
    private HouseholdService service;

    private Resident an;
    private Resident binh;
    private Resident cuc;

    @BeforeEach
    void setUp() {
        an = resident(1L, "Nguyễn Văn An", true, "Chủ hộ", "A0001");
        binh = resident(2L, "Trần Thị Bình", false, "Vợ", "A0001");
        cuc = resident(3L, "Nguyễn Thị Cúc", false, "Con", "A0001");
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber("A0001");
        lenient().when(apartmentRepository.findByApartmentNumber(any())).thenReturn(null);
        lenient().when(apartmentRepository.findByApartmentNumber("a0001")).thenReturn(apartment);
        lenient().when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(apartment);
        lenient().when(residentRepository.findByApartmentNumber("A0001")).thenReturn(List.of(an, binh, cuc));
    }

    private static Resident resident(Long id, String name, boolean head, String relationship, String... apartments) {
        Resident r = new Resident();
        r.setId(id);
        r.setFullName(name);
        r.setHouseholdHead(head);
        r.setRelationshipToHead(relationship);
        r.setApartmentNumbers(new HashSet<>(Set.of(apartments)));
        return r;
    }

    private static ChangeHeadRequest request(Long newHeadId, String oldHeadRelationship) {
        ChangeHeadRequest request = new ChangeHeadRequest();
        request.setNewHeadId(newHeadId);
        request.setOldHeadRelationship(oldHeadRelationship);
        return request;
    }

    @Test
    void changeHeadSwapsHeadAndSavesBothTogether() {
        HouseholdResponse result = service.changeHead(" a0001 ", request(2L, " Chồng "));

        assertThat(binh.isHouseholdHead()).isTrue();
        assertThat(binh.getRelationshipToHead()).isEqualTo("Chủ hộ");
        assertThat(an.isHouseholdHead()).isFalse();
        assertThat(an.getRelationshipToHead()).isEqualTo("Chồng");
        assertThat(cuc.getRelationshipToHead()).isEqualTo("Con");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Resident>> saved = ArgumentCaptor.forClass(List.class);
        verify(residentRepository).saveAll(saved.capture());
        assertThat(saved.getValue()).containsExactlyInAnyOrder(an, binh);

        assertThat(result.apartmentNumber()).isEqualTo("A0001");
        assertThat(result.headId()).isEqualTo(2L);
        assertThat(result.members()).extracting(HouseholdResponse.Member::id).containsExactly(2L, 1L, 3L);
        assertThat(result.message()).isEqualTo(
                "Đã chuyển chủ hộ căn hộ A0001 từ Nguyễn Văn An sang Trần Thị Bình; Nguyễn Văn An nay là \"Chồng\"");
    }

    @Test
    void oldHeadRelationshipIsRequiredAndCannotBeHead() {
        assertThatThrownBy(() -> service.changeHead("A0001", request(2L, "  ")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Vui lòng chọn quan hệ của chủ hộ cũ (Nguyễn Văn An) với chủ hộ mới");
        assertThatThrownBy(() -> service.changeHead("A0001", request(2L, "chủ hộ")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Mỗi hộ chỉ có một chủ hộ, hãy chọn quan hệ khác cho Nguyễn Văn An");
        assertUnchanged();
    }

    @Test
    void newHeadMustBeAMemberOfTheApartment() {
        when(residentRepository.findById(9L)).thenReturn(Optional.of(resident(9L, "Lê Văn Dũng", true, "Chủ hộ", "A0002")));
        when(residentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeHead("A0001", request(9L, "Vợ")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Lê Văn Dũng không thuộc căn hộ A0001, chỉ chọn được thành viên trong hộ");
        assertThatThrownBy(() -> service.changeHead("A0001", request(99L, "Vợ")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy cư dân có mã 99");
        assertUnchanged();
    }

    @Test
    void currentHeadCannotBeChosenAgain() {
        assertThatThrownBy(() -> service.changeHead("A0001", request(1L, "Chồng")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Nguyễn Văn An đã là chủ hộ của căn hộ A0001");
        assertUnchanged();
    }

    @Test
    void unknownApartmentIs404() {
        assertThatThrownBy(() -> service.changeHead("A999", request(2L, "Chồng")))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy căn hộ A999");
    }

    @Test
    void residentInSeveralApartmentsIsRejected() {
        an.setApartmentNumbers(new HashSet<>(Set.of("A0001", "A0002")));

        assertThatThrownBy(() -> service.changeHead("A0001", request(2L, "Chồng")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Nguyễn Văn An đang thuộc nhiều căn hộ (A0001, A0002) nên không đổi chủ hộ ở đây được. "
                        + "Hãy sửa hồ sơ để người này chỉ thuộc căn hộ A0001 trước");
        assertUnchanged();
    }

    @Test
    void householdWithoutHeadJustGetsOne() {
        an.setHouseholdHead(false);
        an.setRelationshipToHead("Anh");

        HouseholdResponse result = service.changeHead("A0001", request(2L, null));

        assertThat(binh.isHouseholdHead()).isTrue();
        assertThat(an.getRelationshipToHead()).isEqualTo("Anh");
        assertThat(result.message()).isEqualTo("Đã đặt Trần Thị Bình làm chủ hộ căn hộ A0001");
    }

    @Test
    void membersListsHeadFirst() {
        HouseholdResponse result = service.members("a0001");

        assertThat(result.headName()).isEqualTo("Nguyễn Văn An");
        assertThat(result.members()).extracting(HouseholdResponse.Member::fullName)
                .containsExactly("Nguyễn Văn An", "Trần Thị Bình", "Nguyễn Thị Cúc");
        assertThat(result.message()).isNull();
    }

    private void assertUnchanged() {
        assertThat(an.isHouseholdHead()).isTrue();
        assertThat(an.getRelationshipToHead()).isEqualTo("Chủ hộ");
        assertThat(binh.isHouseholdHead()).isFalse();
        assertThat(binh.getRelationshipToHead()).isEqualTo("Vợ");
        verify(residentRepository, never()).saveAll(any());
    }
}
