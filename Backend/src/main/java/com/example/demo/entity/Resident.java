package com.example.demo.entity;

import com.example.demo.enums.ResidentStatus;
import jakarta.persistence.*;
import com.example.demo.enums.Role;
import lombok.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "residents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class Resident {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fullName;

    @Column(nullable = false, unique = true)
    private String email;
    private String phone;
    private Long age;
    private String gender;

    private LocalDate dateOfBirth;  
    @Column(name = "citizen_id", unique = true, length = 12)
    private String citizenId;

    @Column(name = "household_head", nullable = false)
    private boolean householdHead = false;

    @Column(name = "relationship_to_head", length = 50)
    private String relationshipToHead;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "resident_apartment_numbers", joinColumns = @JoinColumn(name = "resident_id"))
    @Column(name = "apartment_number")
    private Set<String> apartmentNumbers = Set.of();

    @Enumerated(EnumType.STRING)
    private Role role = Role.RESIDENT;

    @Enumerated(EnumType.STRING)
    private ResidentStatus status;

    /*
    @ManyToOne
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;
    */
}

