package com.sanatorium.infosys.web;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.model.Employee;
import com.sanatorium.infosys.service.EmployeeService;
import com.sanatorium.infosys.service.StatisticsService;
import com.sanatorium.infosys.web.dto.EmployeeCreateDto;
import com.sanatorium.infosys.web.dto.EmployeeEditDto;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final EmployeeService employeeService;

    private final StatisticsService statisticsService;

    @GetMapping("/menu")
    public String menu(Model model) {
        model.addAttribute("employees", employeeService.findAll());
        return "admin-menu";
    }

    @GetMapping("/employees/new")
    public String createForm(Model model) {
        model.addAttribute("form", new EmployeeCreateDto());
        model.addAttribute("editMode", false);
        return "employee-form";
    }

    @PostMapping("/employees/new")
    public String create(@Valid @ModelAttribute("form") EmployeeCreateDto form,
                         BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("editMode", false);
            return "employee-form";
        }
        try {
            employeeService.create(form);
        } catch (DuplicateEmailException e) {
            binding.rejectValue("email", "duplicate", e.getMessage());
            model.addAttribute("editMode", false);
            return "employee-form";
        }
        return "redirect:/admin/menu?created";
    }

    @GetMapping("/employees/{id}/edit")
    public String editForm(@PathVariable Long id, Model model) {
        Employee e = employeeService.getEmployee(id);
        EmployeeEditDto form = new EmployeeEditDto();
        form.setFullName(e.getFullName());
        form.setSpecialty(e.getSpecialty());
        form.setRole(e.getRole());
        model.addAttribute("form", form);
        model.addAttribute("editMode", true);
        model.addAttribute("employeeId", e.getId());
        return "employee-form";
    }

    @PostMapping("/employees/{id}/edit")
    public String edit(@PathVariable Long id,
                       @Valid @ModelAttribute("form") EmployeeEditDto form,
                       BindingResult binding, Authentication auth, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("editMode", true);
            model.addAttribute("employeeId", id);
            return "employee-form";
        }
        employeeService.update(id, form, auth.getName());
        return "redirect:/admin/menu?updated";
    }

    @PostMapping("/employees/{id}/toggle")
    public String toggleActive(@PathVariable Long id, Authentication auth) {
        employeeService.toggleActive(id, auth.getName());
        return "redirect:/admin/menu";
    }

    @GetMapping("/statistic")
    public String statistic(Model model) {
        model.addAttribute("stats", statisticsService.collect());
        return "admin-statistic";
    }
}

