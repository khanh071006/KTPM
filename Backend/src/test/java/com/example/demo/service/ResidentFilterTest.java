package com.example.demo.service;

import com.example.demo.entity.Resident;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Lọc cư dân theo CCCD (#18): cả kiểu AND (mặc định) và OR. */
@ExtendWith(MockitoExtension.class)
class ResidentFilterTest {

    @Mock private ResidentRepository residentRepository;
    @Mock private UserRepository userRepository;
    @Mock private ApartmentRepository apartmentRepository;

    @InjectMocks
    private ResidentService residentService;

    private static Resident resident(Long id, String name, String citizenId) {
        Resident r = new Resident();
        r.setId(id);
        r.setFullName(name);
        r.setCitizenId(citizenId);
        return r;
    }

    private static Map<String, Object> params(String logic, String... pairs) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            map.put(pairs[i], pairs[i + 1]);
        }
        map.put("filterLogic", logic);
        return map;
    }

    @Test
    void andFilterPassesCitizenIdToQueryTogetherWithName() {
        Resident an = resident(1L, "Nguyễn Văn An", "001090000001");
        when(residentRepository.findByFilters("An", null, "0900")).thenReturn(List.of(an));

        List<Resident> result = residentService.filterResidents(params("AND", "fullName", "An", "citizenId", "0900"));

        assertThat(result).containsExactly(an);
    }

    @Test
    void andFilterWithoutCitizenIdKeepsOldBehaviour() {
        when(residentRepository.findByFilters("An", null, null)).thenReturn(List.of());

        residentService.filterResidents(params("AND", "fullName", "An"));

        verify(residentRepository).findByFilters("An", null, null);
        verify(residentRepository, never()).findByCitizenIdContaining(any());
    }

    @Test
    void orFilterMergesCitizenIdMatchesWithoutDuplicates() {
        Resident an = resident(1L, "Nguyễn Văn An", "001090000001");
        Resident binh = resident(2L, "Trần Thị Bình", "001090000002");
        when(residentRepository.findByFullNameContainingIgnoreCase("An")).thenReturn(List.of(an));
        when(residentRepository.findByCitizenIdContaining("00109")).thenReturn(List.of(an, binh));

        List<Resident> result = residentService.filterResidents(params("OR", "fullName", "An", "citizenId", "00109"));

        assertThat(result).containsExactlyInAnyOrder(an, binh);
    }
}
