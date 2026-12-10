package com.sanatorium.infosys.web;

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
        model.addAttribute("procedures", procedureService.patientProcedures(id));
        model.addAttribute("doctors", procedureService.doctors());
        return "patient-card";
    }

    @PostMapping("/patient/{id}/edit")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String editField(@PathVariable Long id, @RequestParam String field,
                            @RequestParam String value, RedirectAttributes ra) {
        try {
            patientService.updateField(id, field, value);
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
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
        if (!binding.hasErrors()) {
            try {
                procedureService.create(id, dto);
            } catch (IllegalArgumentException e) {
                ra.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/patient/" + id;
    }

    @PostMapping("/procedures/{id}")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String updateProcedure(@PathVariable Long id, @Valid ProcedureDto dto,
                                  BindingResult binding, RedirectAttributes ra) {
        if (!binding.hasErrors()) {
            try {
                procedureService.update(id, dto);
            } catch (IllegalArgumentException e) {
                ra.addFlashAttribute("error", e.getMessage());
            }
        }
        return "redirect:/patient/" + procedureService.patientIdOf(id);
    }

    @PostMapping("/procedures/{id}/status")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String changeStatus(@PathVariable Long id, @RequestParam ProcedureStatus next,
                               Authentication auth, RedirectAttributes ra) {
        boolean isDoctor = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_DOCTOR"));
        try {
            Long patientId = procedureService.patientIdOf(id);
            if (!isDoctor && next != ProcedureStatus.CANCELLED) {
                ra.addFlashAttribute("error", "Переводить в работу и завершать процедуры может только врач");
                return "redirect:/patient/" + patientId;
            }
            procedureService.changeStatus(id, next);
            return "redirect:/patient/" + patientId;
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/patient/" + procedureService.patientIdOf(id);
        }
    }


    @PostMapping("/procedures/{id}/complete")
    @PreAuthorize("hasRole('DOCTOR')")
    public String complete(@PathVariable Long id, @RequestParam String result,
                           RedirectAttributes ra) {
        try {
            procedureService.complete(id, result);
            return "redirect:/patient/" + procedureService.patientIdOf(id);
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/patient/" + procedureService.patientIdOf(id);
        }
    }

    @PostMapping("/procedures/{id}/delete")
    @PreAuthorize("hasAnyRole('REGISTRAR','DOCTOR')")
    public String deleteProcedure(@PathVariable Long id, RedirectAttributes ra) {
        try {
            Long patientId = procedureService.patientIdOf(id);
            procedureService.delete(id);
            return "redirect:/patient/" + patientId;
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/patients";
        }
    }
}

