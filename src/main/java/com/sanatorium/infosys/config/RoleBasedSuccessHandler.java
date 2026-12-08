package com.sanatorium.infosys.config;

import com.sanatorium.infosys.repository.PatientRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class RoleBasedSuccessHandler implements AuthenticationSuccessHandler {

    private final PatientRepository patientRepository;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException {
        response.sendRedirect(request.getContextPath() + targetFor(authentication));
    }

    private String targetFor(Authentication auth) {
        if (hasRole(auth, "ADMINISTRATOR")) return "/admin/menu";
        if (hasRole(auth, "REGISTRAR") || hasRole(auth, "DOCTOR")) return "/patients";
        if (hasRole(auth, "PATIENT")) {
            return patientRepository.findByEmail(auth.getName())
                    .map(p -> "/patient/" + p.getId())
                    .orElse("/welcome");
        }
        return "/welcome";
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_" + role));
    }
}

