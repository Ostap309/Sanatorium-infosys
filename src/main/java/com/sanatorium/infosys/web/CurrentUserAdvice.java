package com.sanatorium.infosys.web;

import com.sanatorium.infosys.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import java.util.Set;
import java.util.stream.Collectors;

@ControllerAdvice
@RequiredArgsConstructor
public class CurrentUserAdvice {

    private final PatientRepository patientRepository;

    @ModelAttribute
    public void currentUser(Model model, Authentication auth) {
        boolean authenticated = auth != null && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken);
        model.addAttribute("authenticated", authenticated);
        if (!authenticated) return;

        Set<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
        model.addAttribute("isAdmin", roles.contains("ROLE_ADMINISTRATOR"));
        model.addAttribute("isStaff", roles.contains("ROLE_REGISTRAR") || roles.contains("ROLE_DOCTOR"));
        model.addAttribute("isRegistrar", roles.contains("ROLE_REGISTRAR"));
        model.addAttribute("isDoctor", roles.contains("ROLE_DOCTOR"));
        model.addAttribute("isPatient", roles.contains("ROLE_PATIENT"));
        if (roles.contains("ROLE_PATIENT")) {
            patientRepository.findByEmail(auth.getName())
                    .ifPresent(p -> model.addAttribute("patientId", p.getId()));
        }
    }
}

