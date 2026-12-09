package com.sanatorium.infosys.security;

import com.sanatorium.infosys.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component("patientAccess")
@RequiredArgsConstructor
public class PatientAccess {

    private final PatientRepository patientRepository;

    public boolean canView(Long patientId, Authentication auth) {
        return patientRepository.findByEmail(auth.getName())
                .map(p -> p.getId().equals(patientId))
                .orElse(false);
    }
}

