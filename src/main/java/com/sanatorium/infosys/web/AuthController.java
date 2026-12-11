package com.sanatorium.infosys.web;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.service.RegistrationService;
import com.sanatorium.infosys.web.dto.PatientRegistrationDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final RegistrationService registrationService;

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("form", new PatientRegistrationDto());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("form") PatientRegistrationDto form,
                           BindingResult binding) {
        if (binding.hasErrors()) {
            return "register";
        }
        try {
            registrationService.registerPatient(form);
        } catch (DuplicateEmailException e) {
            binding.rejectValue("email", "duplicate", e.getMessage());
            return "register";
        }
        return "redirect:/login?registered";
    }
}

