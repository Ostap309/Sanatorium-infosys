package com.sanatorium.infosys.web;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.service.RegistrationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock private RegistrationService registrationService;
    @InjectMocks private AuthController controller;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(TestViews.noop())
                .build();
    }

    @Test
    void loginPage_returnsView() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("login"));
    }

    @Test
    void registerPage_containsEmptyForm() throws Exception {
        mvc.perform(get("/register"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeExists("form"));
    }

    @Test
    void register_success_redirectsToLogin() throws Exception {
        mvc.perform(post("/register")
                        .param("fullName", "Иванов Иван")
                        .param("dateOfBirth", "1995-03-15")
                        .param("sex", "M")
                        .param("contactPhone", "+7 (900) 100-10-10")
                        .param("insurancePolicy", "POL-100000")
                        .param("email", "ivanov@mail.ru")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?registered"));

        verify(registrationService).registerPatient(any());
    }

    @Test
    void register_validationError_returnsForm() throws Exception {
        mvc.perform(post("/register")) // всё пусто
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrors("form", "fullName", "sex",
                        "insurancePolicy", "email", "password"));

        verifyNoInteractions(registrationService);
    }

    @Test
    void register_duplicateEmail_rejectsField() throws Exception {
        doThrow(new DuplicateEmailException("Этот email уже зарегистрирован"))
                .when(registrationService).registerPatient(any());

        mvc.perform(post("/register")
                        .param("fullName", "Иванов Иван")
                        .param("dateOfBirth", "1995-03-15")
                        .param("sex", "M")
                        .param("contactPhone", "+7 (900) 100-10-10")
                        .param("insurancePolicy", "POL-100000")
                        .param("email", "ivanov@mail.ru")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("register"))
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "duplicate"));
    }
}
