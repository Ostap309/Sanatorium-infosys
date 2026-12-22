package com.sanatorium.infosys.web;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.model.Employee;
import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.service.EmployeeService;
import com.sanatorium.infosys.service.StatisticsService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AdminControllerTest {

    @Mock private EmployeeService employeeService;
    @Mock private StatisticsService statisticsService;
    @InjectMocks private AdminController controller;

    private MockMvc mvc;

    private void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(TestViews.noop())
                .build();
    }

    private UsernamePasswordAuthenticationToken admin() {
        return new UsernamePasswordAuthenticationToken("chief@sanatorium.ru", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR")));
    }

    @Test
    void menu_showsEmployees() throws Exception {
        setUp();
        when(employeeService.findAll()).thenReturn(List.of(new Employee()));

        mvc.perform(get("/admin/menu"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-menu"))
                .andExpect(model().attributeExists("employees"));
    }

    @Test
    void createForm_showsEmptyForm() throws Exception {
        setUp();
        mvc.perform(get("/admin/employees/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("employee-form"))
                .andExpect(model().attributeExists("form"))
                .andExpect(model().attribute("editMode", false));
    }

    @Test
    void create_success_redirects() throws Exception {
        setUp();
        mvc.perform(post("/admin/employees/new")
                        .param("fullName", "Сидоров Пётр")
                        .param("email", "sidorov@sanatorium.ru")
                        .param("specialty", "терапевт")
                        .param("role", "DOCTOR")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/menu?created"));
    }

    @Test
    void create_validationError_returnsForm() throws Exception {
        setUp();
        mvc.perform(post("/admin/employees/new")) // всё пусто
                .andExpect(status().isOk())
                .andExpect(view().name("employee-form"))
                .andExpect(model().attribute("editMode", false))
                .andExpect(model().attributeHasFieldErrors("form", "fullName", "role",
                        "email", "password"));
    }

    @Test
    void create_duplicateEmail_rejectsField() throws Exception {
        setUp();
        doThrow(new DuplicateEmailException("Этот Email уже занят"))
                .when(employeeService).create(any());

        mvc.perform(post("/admin/employees/new")
                        .param("fullName", "Сидоров Пётр")
                        .param("email", "sidorov@sanatorium.ru")
                        .param("specialty", "терапевт")
                        .param("role", "DOCTOR")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("employee-form"))
                .andExpect(model().attribute("editMode", false))
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "duplicate"));
    }

    @Test
    void editForm_prefillsFromEmployee() throws Exception {
        setUp();
        Employee e = new Employee();
        e.setId(1L);
        e.setFullName("Сидоров Пётр");
        e.setSpecialty("терапевт");
        e.setRole(Role.DOCTOR);
        when(employeeService.getEmployee(1L)).thenReturn(e);

        mvc.perform(get("/admin/employees/1/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("employee-form"))
                .andExpect(model().attribute("editMode", true))
                .andExpect(model().attribute("employeeId", 1L))
                .andExpect(model().attributeExists("form"));
    }

    @Test
    void edit_success_passesCurrentUserEmail() throws Exception {
        setUp();
        mvc.perform(post("/admin/employees/1/edit").with(TestViews.principal(admin()))
                        .param("fullName", "Сидоров Пётр Юрьевич")
                        .param("specialty", "кардиолог")
                        .param("role", "ADMINISTRATOR"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/menu?updated"));

        // в сервис передаётся email текущего пользователя из Authentication
        verify(employeeService).update(eq(1L), any(), eq("chief@sanatorium.ru"));
    }

    @Test
    void edit_validationError_returnsForm() throws Exception {
        setUp();
        mvc.perform(post("/admin/employees/1/edit").with(TestViews.principal(admin())))
                .andExpect(status().isOk())
                .andExpect(view().name("employee-form"))
                .andExpect(model().attribute("editMode", true))
                .andExpect(model().attribute("employeeId", 1L));

        verify(employeeService, never()).update(any(), any(), any());
    }

    @Test
    void toggleActive_passesCurrentUserEmail() throws Exception {
        setUp();
        mvc.perform(post("/admin/employees/1/toggle").with(TestViews.principal(admin())))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/menu"));

        verify(employeeService).toggleActive(1L, "chief@sanatorium.ru");
    }

    @Test
    void statistic_showsStats() throws Exception {
        setUp();
        mvc.perform(get("/admin/statistic"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin-statistic"))
                .andExpect(model().attributeExists("stats"));

        verify(statisticsService).collect();
    }
}
