package com.sanatorium.infosys.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "medical_histories")
@Getter @Setter @NoArgsConstructor
public class MedicalHistory {

    @Id
    private Long patientId;

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId
    @JoinColumn(name = "patient_id")
    private Patient patient;

    @Column(name = "blood_type", length = 10)
    private String bloodType;

    @Column(name = "rh_factor", length = 10)
    private String rhFactor;

    @Column(name = "chronic_diseases", columnDefinition = "text")
    private String chronicDiseases;

    @Column(columnDefinition = "text")
    private String allergy;
}

