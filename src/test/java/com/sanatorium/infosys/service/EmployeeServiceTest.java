package com.sanatorium.infosys.service;

import com.sanatorium.infosys.exception.DuplicateEmailException;
import com.sanatorium.infosys.exception.NotFoundException;
import com.sanatorium.infosys.model.Employee;
import com.sanatorium.infosys.model.Role;
import com.sanatorium.infosys.repository.EmployeeRepository;
import com.sanatorium.infosys.web.dto.EmployeeCreateDto;
import com.sanatorium.infosys.web.dto.EmployeeEditDto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock private EmployeeRepository employeeRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private EmployeeService service;

    private EmployeeCreateDto createDto() {
        EmployeeCreateDto dto = new EmployeeCreateDto();
        dto.setFullName("Сидоров Пётр");
        dto.setEmail("sidorov@sanatorium.ru");
        dto.setSpecialty("терапевт");
        dto.setRole(Role.DOCTOR);
        dto.setPassword("password123");
        return dto;
    }

    /** Поля совпадают с использованием в update(): fullName, specialty, role, password. */
    private EmployeeEditDto editDto() {
        EmployeeEditDto dto = new EmployeeEditDto();
        dto.setFullName("Сидоров Пётр Юрьевич");
                dto.setSpecialty("кардиолог");
        dto.setRole(Role.ADMINISTRATOR);
        dto.setPassword(null);
        return dto;
    }

    private Employee employee() {
        Employee e = new Employee();
        e.setId(1L);
        e.setFullName("Сидоров Пётр");
        e.setEmail("sidorov@sanatorium.ru");
        e.setSpecialty("терапевт");
        e.setRole(Role.DOCTOR);
        e.setPassword("hash-old");
        e.setActive(true);
        return e;
    }

    // ---------- чтение ----------

    @Test
    void findAll_delegatesToRepository() {
        when(employeeRepository.findAll()).thenReturn(List.of(employee()));
        assertEquals(1, service.findAll().size());
        verify(employeeRepository).findAll();
    }

    @Test
    void getEmployee_returnsEmployee() {
        Employee e = employee();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));
        assertSame(e, service.getEmployee(1L));
    }

    @Test
    void getEmployee_notFound_throws() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());
        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> service.getEmployee(1L));
        assertEquals("Сотрудник не найден", ex.getMessage());
    }

    // ---------- create ----------

    @Test
    void create_success_encodesPasswordAndActivates() {
        when(employeeRepository.existsByEmail("sidorov@sanatorium.ru")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("bcrypt-hash");

        service.create(createDto());

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        Employee saved = captor.getValue();
        assertEquals("Сидоров Пётр", saved.getFullName());
        assertEquals("sidorov@sanatorium.ru", saved.getEmail());
        assertEquals("терапевт", saved.getSpecialty());
        assertEquals(Role.DOCTOR, saved.getRole());
        assertEquals("bcrypt-hash", saved.getPassword()); // не сырой пароль
        assertTrue(saved.isActive());                      // создаётся сразу активным
    }

    @Test
    void create_duplicateEmail_throws() {
        when(employeeRepository.existsByEmail("sidorov@sanatorium.ru")).thenReturn(true);

        DuplicateEmailException e = assertThrows(DuplicateEmailException.class,
                () -> service.create(createDto()));
        assertEquals("Этот Email уже занят", e.getMessage());
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void create_invalidEmail_throwsBeforeDuplicateCheck() {
        EmployeeCreateDto dto = createDto();
        dto.setEmail("a@b"); // правило PatientRules отклонит

        assertThrows(IllegalArgumentException.class, () -> service.create(dto));
        // правило бросает раньше, чем проверка занятости
        verify(employeeRepository, never()).existsByEmail(any());
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void create_invalidFullName_throws() {
        EmployeeCreateDto dto = createDto();
        dto.setFullName("сидоров пётр");

        assertThrows(IllegalArgumentException.class, () -> service.create(dto));
        verify(employeeRepository, never()).save(any());
    }

    // ---------- update ----------

    @Test
    void update_success_withoutPasswordKeepsOld() {
        Employee e = employee(); // email = sidorov@sanatorium.ru, другой админ редактирует
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));

        service.update(1L, editDto(), "chief@sanatorium.ru");

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertEquals("Сидоров Пётр Юрьевич", captor.getValue().getFullName());
        assertEquals("кардиолог", captor.getValue().getSpecialty());
        assertEquals(Role.ADMINISTRATOR, captor.getValue().getRole());
        assertEquals("hash-old", captor.getValue().getPassword()); // пароль не тронут
    }

    @Test
    void update_blankPassword_keepsOld() {
        Employee e = employee();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));
        EmployeeEditDto dto = editDto();
        dto.setPassword("   ");

        service.update(1L, dto, "chief@sanatorium.ru");

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertEquals("hash-old", captor.getValue().getPassword());
        verifyNoInteractions(passwordEncoder); // encode не вызывался вовсе
    }

    @Test
    void update_newPassword_encodes() {
        Employee e = employee();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));
        when(passwordEncoder.encode("newpass123")).thenReturn("bcrypt-new");
        EmployeeEditDto dto = editDto();
        dto.setPassword("newpass123");

        service.update(1L, dto, "chief@sanatorium.ru");

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertEquals("bcrypt-new", captor.getValue().getPassword());
    }

    @Test
    void update_selfDemotion_throws() {
        Employee e = employee(); // редактирует сам себя, снимая ADMIN
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));
        EmployeeEditDto dto = editDto();
        dto.setRole(Role.REGISTRAR);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, dto, "sidorov@sanatorium.ru"));
        assertEquals("Нельзя снять роль администратора с себя", ex.getMessage());
        verify(employeeRepository, never()).save(any());
    }

    @Test
    void update_selfKeepsAdmin_allowed() {
        // редактирует сам себя, но роль остаётся ADMIN — разрешено
        Employee e = employee();
        e.setRole(Role.ADMINISTRATOR);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));

        service.update(1L, editDto(), "sidorov@sanatorium.ru");
        verify(employeeRepository).save(e);
    }

    @Test
    void update_invalidFullName_throws() {
        Employee e = employee();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));
        EmployeeEditDto dto = editDto();
        dto.setFullName("сидоров");

        assertThrows(IllegalArgumentException.class, () -> service.update(1L, dto, "chief@sanatorium.ru"));
        verify(employeeRepository, never()).save(any());
    }

    // ---------- toggleActive ----------

    @Test
    void toggleActive_fromTrueToFalse() {
        Employee e = employee(); // active = true
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));

        service.toggleActive(1L, "chief@sanatorium.ru");

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertFalse(captor.getValue().isActive());
    }

    @Test
    void toggleActive_fromFalseToTrue() {
        Employee e = employee();
        e.setActive(false);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));

        service.toggleActive(1L, "chief@sanatorium.ru");

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertTrue(captor.getValue().isActive());
    }

    @Test
    void toggleActive_self_throws() {
        Employee e = employee();
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(e));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> service.toggleActive(1L, "sidorov@sanatorium.ru"));
        assertEquals("Нельзя отключить собственную учётную запись", ex.getMessage());
        verify(employeeRepository, never()).save(any());
    }
}
