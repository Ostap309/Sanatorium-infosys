package com.sanatorium.infosys.web;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.model.ProcedureStatus;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.service.PatientService;
import com.sanatorium.infosys.service.ProcedureService;
import com.sanatorium.infosys.service.RegistrationService;
import com.sanatorium.infosys.web.dto.PatientRegistrationDto;
import com.sanatorium.infosys.web.dto.ProcedureDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
@RequiredArgsConstructor
public class PatientController {

    private static final Set<String> SORTABLE = Set.of("fullName", "email", "insurancePolicy", "dateOfBirth");

    private final PatientRepository patientRepository;

    private final RegistrationService registrationService;

    private final ProcedureService procedureService;

    private final PatientService patientService;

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
        } catch (DuplicateEmailException e) {
            binding.rejectValue("email", "duplicate", e.getMessage());
            return "patient-new";
        }
        return "redirect:/patients";
    }

    @GetMapping("/patient/{id}")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR','ADMINISTRATOR') or @patientAccess.canView(#id, authentication)")
    public String card(@PathVariable Long id, Model model) {
        Patient patient = patientService.getPatient(id);
        model.addAttribute("patient", patient);
        model.addAttribute("procedures", procedureService.patientProcedures(id));
        model.addAttribute("doctors", procedureService.doctors());
        return "patient-card";
    }

    @PostMapping("/patient/{id}/edit")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String editField(@PathVariable Long id, @RequestParam String field,
                            @RequestParam String value) {
        patientService.updateField(id, field, value);
        return "redirect:/patient/" + id;
    }

    @PostMapping("/patient/{id}/history")
    @PreAuthorize("hasRole('DOCTOR')")
    public String editHistory(@PathVariable Long id,
                              @RequestParam String bloodType, @RequestParam String rhFactor,
                              @RequestParam String chronicDiseases, @RequestParam String allergy,
                              RedirectAttributes ra) {
        patientService.updateHistory(id, bloodType, rhFactor, chronicDiseases, allergy);
        return "redirect:/patient/" + id;
    }

    @PostMapping("/patient/{id}/procedures")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String createProcedure(@PathVariable Long id, @Valid ProcedureDto dto,
                                  BindingResult binding, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", "Проверьте заполнение полей");
        } else {
            procedureService.create(id, dto);
        }
        return "redirect:/patient/" + id;
    }


    @PostMapping("/procedures/{id}")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String updateProcedure(@PathVariable Long id, @Valid ProcedureDto dto,
                                  BindingResult binding, RedirectAttributes ra) {
        if (binding.hasErrors()) {
            ra.addFlashAttribute("error", "Проверьте заполнение полей");
        } else {
            procedureService.update(id, dto);
        }
        return "redirect:/patient/" + procedureService.patientIdOf(id);
    }

    @PostMapping("/procedures/{id}/status")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String changeStatus(@PathVariable Long id, @RequestParam ProcedureStatus next,
                               Authentication auth) {
        boolean isDoctor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DOCTOR"));
        Long patientId = procedureService.patientIdOf(id);
        procedureService.changeStatus(id, next, isDoctor);
        return "redirect:/patient/" + patientId;
    }


    @PostMapping("/procedures/{id}/complete")
    @PreAuthorize("hasRole('DOCTOR')")
    public String complete(@PathVariable Long id, @RequestParam String result) {
        Long patientId = procedureService.patientIdOf(id);
        procedureService.complete(id, result);
        return "redirect:/patient/" + patientId;
    }

    @PostMapping("/procedures/{id}/delete")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String deleteProcedure(@PathVariable Long id, RedirectAttributes ra) {
        Long patientId = procedureService.patientIdOf(id);
        procedureService.delete(id);
        return "redirect:/patient/" + patientId;
    }
}

