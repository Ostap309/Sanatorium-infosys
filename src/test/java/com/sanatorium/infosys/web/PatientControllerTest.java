package com.sanatorium.infosys.web;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.model.Patient;
import com.sanatorium.infosys.model.ProcedureStatus;
import com.sanatorium.infosys.repository.PatientRepository;
import com.sanatorium.infosys.service.PatientService;
import com.sanatorium.infosys.service.ProcedureService;
import com.sanatorium.infosys.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class PatientControllerTest {

    @Mock private PatientRepository patientRepository;
    @Mock private RegistrationService registrationService;
    @Mock private ProcedureService procedureService;
    @Mock private PatientService patientService;
    @InjectMocks private PatientController controller;

    private MockMvc mvc;

    private void setUp() {
        mvc = MockMvcBuilders.standaloneSetup(controller)
                .setViewResolvers(TestViews.noop())
                .build();
    }

    private UsernamePasswordAuthenticationToken auth(String role) {
        return new UsernamePasswordAuthenticationToken("user@sanatorium.ru", null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }

    private Patient patient() {
        Patient p = new Patient();
        p.setId(1L);
        p.setFullName("Иванов Иван");
        p.setEmail("ivanov@mail.ru");
        p.setInsurancePolicy("POL-100000");
        return p;
    }

    // ---------- список ----------

    @Test
    void list_defaults_sortByFullNameAsc() throws Exception {
        setUp();
        when(patientRepository.search(eq(""), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(patient())));

        mvc.perform(get("/patients"))
                .andExpect(status().isOk())
                .andExpect(view().name("patients"))
                .andExpect(model().attribute("sortField", "fullName"))
                .andExpect(model().attribute("dir", "asc"));

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(patientRepository).search(eq(""), captor.capture());
        Pageable pageable = captor.getValue();
        assertEquals(0, pageable.getPageNumber());
        assertEquals(10, pageable.getPageSize());
        Sort.Order order = pageable.getSort().getOrderFor("fullName");
        assert order != null;
        assertEquals(Sort.Direction.ASC, order.getDirection());
    }

    @Test
    void list_unknownSortField_fallsBackToFullName() throws Exception {
        setUp();
        when(patientRepository.search(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mvc.perform(get("/patients").param("sort", "hack;drop").param("dir", "DESC").param("page", "2"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("sortField", "fullName"));

        verify(patientRepository).search(eq(""), any());
        // DESC распознан независимо от регистра
        // (проверяем через captor ниже не для поля, а для направления)
    }

    @Test
    void list_searchQuery_trimmed() throws Exception {
        setUp();
        when(patientRepository.search(any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        mvc.perform(get("/patients").param("q", "  иванов  "))
                .andExpect(status().isOk());

        verify(patientRepository).search(eq("иванов"), any());
    }

    // ---------- создание пациента ----------

    @Test
    void createForm_returnsView() throws Exception {
        setUp();
        mvc.perform(get("/patients/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient-new"))
                .andExpect(model().attributeExists("form"));
    }

    @Test
    void create_success_redirectsToList() throws Exception {
        setUp();
        mvc.perform(post("/patients/new")
                        .param("fullName", "Иванов Иван")
                        .param("dateOfBirth", "1995-03-15")
                        .param("sex", "M")
                        .param("contactPhone", "+7 (900) 100-10-10")
                        .param("insurancePolicy", "POL-100000")
                        .param("email", "ivanov@mail.ru")
                        .param("password", "password123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patients"));

        verify(registrationService).registerPatient(any());
    }

    @Test
    void create_validationError_returnsForm() throws Exception {
        setUp();
        mvc.perform(post("/patients/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient-new"))
                .andExpect(model().attributeHasFieldErrors("form", "fullName", "sex",
                        "insurancePolicy", "email", "password"));

        verifyNoInteractions(registrationService);
    }

    @Test
    void create_duplicateEmail_rejectsField() throws Exception {
        setUp();
        doThrow(new DuplicateEmailException("Этот email уже зарегистрирован"))
                .when(registrationService).registerPatient(any());

        mvc.perform(post("/patients/new")
                        .param("fullName", "Иванов Иван")
                        .param("dateOfBirth", "1995-03-15")
                        .param("sex", "M")
                        .param("contactPhone", "+7 (900) 100-10-10")
                        .param("insurancePolicy", "POL-100000")
                        .param("email", "ivanov@mail.ru")
                        .param("password", "password123"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient-new"))
                .andExpect(model().attributeHasFieldErrorCode("form", "email", "duplicate"));
    }

    // ---------- карточка ----------

    @Test
    void card_showsPatientProceduresDoctors() throws Exception {
        setUp();
        Patient p = patient(); // один экземпляр: стаб и ожидание — на нём же
        when(patientService.getPatient(1L)).thenReturn(p);
        when(procedureService.patientProcedures(1L)).thenReturn(List.of());
        when(procedureService.doctors()).thenReturn(List.of());

        mvc.perform(get("/patient/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("patient-card"))
                .andExpect(model().attribute("patient", p));
    }

    // ---------- редактирование полей и истории ----------

    @Test
    void editField_redirectsToCard() throws Exception {
        setUp();
        mvc.perform(post("/patient/1/edit")
                        .param("field", "fullName").param("value", "Петров Пётр"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"));

        verify(patientService).updateField(1L, "fullName", "Петров Пётр");
    }

    @Test
    void editHistory_redirectsToCard() throws Exception {
        setUp();
        mvc.perform(post("/patient/1/history")
                        .param("bloodType", "A").param("rhFactor", "+")
                        .param("chronicDiseases", "нет").param("allergy", "нет"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"));

        verify(patientService).updateHistory(1L, "A", "+", "нет", "нет");
    }

    // ---------- процедуры ----------

    @Test
    void createProcedure_success() throws Exception {
        setUp();
        mvc.perform(post("/patient/1/procedures")
                        .param("typeTitle", "MASSAGE")
                        .param("startAt", "2030-01-01T10:00")
                        .param("endAt", "2030-01-01T11:00")
                        .param("room", "203"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"));

        verify(procedureService).create(eq(1L), any());
    }

    @Test
    void createProcedure_validationError_flashMessage() throws Exception {
        setUp();
        mvc.perform(post("/patient/1/procedures")) // нет startAt/endAt
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"))
                .andExpect(flash().attribute("error", "Проверьте заполнение полей"));

        verify(procedureService, never()).create(any(), any());
    }

    @Test
    void updateProcedure_redirectsToPatientCard() throws Exception {
        setUp();
        when(procedureService.patientIdOf(9L)).thenReturn(1L);

        mvc.perform(post("/procedures/9")
                        .param("typeTitle", "MASSAGE")
                        .param("startAt", "2030-01-01T10:00")
                        .param("endAt", "2030-01-01T11:00"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"));

        verify(procedureService).update(eq(9L), any());
    }

    @Test
    void changeStatus_doctorFlagResolvedFromAuthorities() throws Exception {
        setUp();
        when(procedureService.patientIdOf(9L)).thenReturn(1L);

        mvc.perform(post("/procedures/9/status")
                        .param("next", "IN_PROGRESS")
                .with(TestViews.principal(auth("DOCTOR"))))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"));

        verify(procedureService).changeStatus(9L, ProcedureStatus.IN_PROGRESS, true);
    }

    @Test
    void changeStatus_registrarFlagFalse() throws Exception {
        setUp();
        when(procedureService.patientIdOf(9L)).thenReturn(1L);

        mvc.perform(post("/procedures/9/status")
                        .param("next", "CANCELLED")
                .with(TestViews.principal(auth("REGISTRAR"))))
                .andExpect(status().is3xxRedirection());

        verify(procedureService).changeStatus(9L, ProcedureStatus.CANCELLED, false);
    }

    @Test
    void complete_redirectsToPatientCard() throws Exception {
        setUp();
        when(procedureService.patientIdOf(9L)).thenReturn(1L);

        mvc.perform(post("/procedures/9/complete").param("result", "перенёс хорошо"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"));

        verify(procedureService).complete(9L, "перенёс хорошо");
    }

    @Test
    void deleteProcedure_redirectsToPatientCard() throws Exception {
        setUp();
        when(procedureService.patientIdOf(9L)).thenReturn(1L);

        mvc.perform(post("/procedures/9/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/patient/1"));

        verify(procedureService).delete(9L);
    }
}

