package com.sanatorium.infosys.web;

import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.service.RegistrationService;
import com.sanatorium.infosys.web.dto.PatientRegistrationDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

@Controller
@RequiredArgsConstructor
public class PatientController {

    private static final Set<String> SORTABLE = Set.of("fullName", "email", "insurancePolicy", "dateOfBirth");

    private final PatientRepository patientRepository;

    private final RegistrationService registrationService;

    @GetMapping("/patients")
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(defaultValue = "fullName") String sort,
                       @RequestParam(defaultValue = "asc") String dir,
                       @RequestParam(defaultValue = "0") @Min(0) int page,
                       Model model) {
        Sort.Direction direction = "desc".equalsIgnoreCase(dir) ? Sort.Direction.DESC : Sort.Direction.ASC;
        String field = SORTABLE.contains(sort) ? sort : "fullName";
        Pageable pageable = PageRequest.of(page, 10, Sort.by(direction, field));

        Page<Patient> patients = patientRepository.search(q.trim(), pageable);

        model.addAttribute("patients", patients);
        model.addAttribute("q", q);
        model.addAttribute("sortField", field);
        model.addAttribute("dir", dir);
        return "patients";
    }

    @GetMapping("/patients/new")
    @PreAuthorize("hasRole('REGISTRAR')")
    public String createForm(Model model) {
        model.addAttribute("form", new PatientRegistrationDto());
        return "patient-new";
    }

    @PostMapping("/patients/new")
    @PreAuthorize("hasRole('REGISTRAR')")
    public String create(@Valid @ModelAttribute("form") PatientRegistrationDto form,
                         BindingResult binding) {
        if (binding.hasErrors()) {
            return "patient-new";
        }
        try {
            registrationService.registerPatient(form);
        } catch (IllegalArgumentException e) {
            binding.rejectValue("email", "duplicate", e.getMessage());
            return "patient-new";
        }
        return "redirect:/patients";
    }

    @GetMapping("/patient/{id}")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR','ADMINISTRATOR') or @patientAccess.canView(#id, authentication)")
    public String card(@PathVariable Long id, Model model) {
        Patient patient = patientRepository.findById(id).orElseThrow();
        model.addAttribute("patient", patient);
        return "patient-card";
    }
}

