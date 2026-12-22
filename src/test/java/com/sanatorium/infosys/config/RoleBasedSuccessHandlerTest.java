package com.sanatorium.infosys.config;

import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.repository.PatientRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RoleBasedSuccessHandlerTest {

    @Mock private PatientRepository patientRepository;

    @InjectMocks private RoleBasedSuccessHandler handler;

    private UsernamePasswordAuthenticationToken authWith(String... roles) {
        return new UsernamePasswordAuthenticationToken("user@mail.ru", null,
                java.util.Arrays.stream(roles)
                        .map(r -> new SimpleGrantedAuthority("ROLE_" + r))
                        .toList());
    }

    private MockHttpServletResponse send(UsernamePasswordAuthenticationToken auth) throws IOException {
        HttpServletRequest request = new MockHttpServletRequest(null, "/login");
        HttpServletResponse response = new MockHttpServletResponse();
        handler.onAuthenticationSuccess(request, response, auth);
        return (MockHttpServletResponse) response;
    }

    @Test
    void administratorGoesToAdminMenu() throws Exception {
        assertEquals("/admin/menu", send(authWith("ADMINISTRATOR")).getRedirectedUrl());
    }

    @Test
    void registrarGoesToPatients() throws Exception {
        assertEquals("/patients", send(authWith("REGISTRAR")).getRedirectedUrl());
    }

    @Test
    void doctorGoesToPatients() throws Exception {
        assertEquals("/patients", send(authWith("DOCTOR")).getRedirectedUrl());
    }

    @Test
    void patientWithFoundAccountGoesToCard() throws Exception {
        Patient p = new Patient();
        p.setId(7L);
        when(patientRepository.findByEmail("user@mail.ru")).thenReturn(Optional.of(p));

        assertEquals("/patient/7", send(authWith("PATIENT")).getRedirectedUrl());
    }

    @Test
    void patientWithoutAccountGoesToWelcome() throws Exception {
        when(patientRepository.findByEmail("user@mail.ru")).thenReturn(Optional.empty());

        assertEquals("/welcome", send(authWith("PATIENT")).getRedirectedUrl());
    }

    @Test
    void unknownRoleGoesToWelcome() throws Exception {
        assertEquals("/welcome", send(authWith("SOMEBODY")).getRedirectedUrl());
    }

    @Test
    void adminWinsOverOtherRoles() throws Exception {
        // приоритет ролей: админ-ветка должна сработать первой
        assertEquals("/admin/menu", send(authWith("DOCTOR", "ADMINISTRATOR")).getRedirectedUrl());
    }
}
