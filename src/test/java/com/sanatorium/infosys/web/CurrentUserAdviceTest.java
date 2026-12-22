package com.sanatorium.infosys.web;

import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.repository.PatientRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.ui.Model;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CurrentUserAdviceTest {

    @Mock private PatientRepository patientRepository;

    @InjectMocks private CurrentUserAdvice advice;

    private UsernamePasswordAuthenticationToken auth(String... roles) {
        return new UsernamePasswordAuthenticationToken("user@mail.ru", null,
                java.util.Arrays.stream(roles)
                        .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                        .toList());
    }

    /** Реальная Model (ModelMap), чтобы assertions читали значения напрямую. */
    private Model model() {
        return new org.springframework.ui.ConcurrentModel();
    }

    @Test
    void anonymous_notAuthenticated_onlyFlagSet() {
        AnonymousAuthenticationToken anonymous = new AnonymousAuthenticationToken(
                "key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")));
        Model model = model();

        advice.currentUser(model, anonymous);

        assertFalse((boolean) model.getAttribute("authenticated"));
        assertNull(model.getAttribute("isAdmin"));
        verifyNoInteractions(patientRepository);
    }

    @Test
    void nullAuth_notAuthenticated() {
        Model model = model();

        advice.currentUser(model, null);

        assertFalse((boolean) model.getAttribute("authenticated"));
        verifyNoInteractions(patientRepository);
    }

    @Test
    void registrar_flagsForStaff() {
        Model model = model();

        advice.currentUser(model, auth("REGISTRAR"));

        assertTrue((boolean) model.getAttribute("authenticated"));
        assertFalse((boolean) model.getAttribute("isAdmin"));
        assertTrue((boolean) model.getAttribute("isStaff"));
        assertTrue((boolean) model.getAttribute("isRegistrar"));
        assertFalse((boolean) model.getAttribute("isDoctor"));
        assertFalse((boolean) model.getAttribute("isPatient"));
        verifyNoInteractions(patientRepository);
    }

    @Test
    void admin_flagsOnlyAdmin() {
        Model model = model();

        advice.currentUser(model, auth("ADMINISTRATOR"));

        assertTrue((boolean) model.getAttribute("isAdmin"));
        assertFalse((boolean) model.getAttribute("isStaff"));
        assertFalse((boolean) model.getAttribute("isRegistrar"));
        assertFalse((boolean) model.getAttribute("isDoctor"));
        assertFalse((boolean) model.getAttribute("isPatient"));
    }

    @Test
    void doctor_withPatientIdResolved() {
        Model model = model();
        Patient p = new Patient();
        p.setId(7L);
        when(patientRepository.findByEmail("user@mail.ru")).thenReturn(Optional.of(p));

        advice.currentUser(model, auth("DOCTOR", "PATIENT"));

        assertTrue((boolean) model.getAttribute("isDoctor"));
        assertTrue((boolean) model.getAttribute("isPatient"));
        assertEquals(7L, model.getAttribute("patientId"));
    }

    @Test
    void patientWithoutRecord_noPatientIdAttribute() {
        Model model = model();
        when(patientRepository.findByEmail("user@mail.ru")).thenReturn(Optional.empty());

        advice.currentUser(model, auth("PATIENT"));

        assertTrue((boolean) model.getAttribute("isPatient"));
        assertNull(model.getAttribute("patientId"));
    }
}

