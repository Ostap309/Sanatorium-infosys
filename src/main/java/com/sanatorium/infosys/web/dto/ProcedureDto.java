package com.sanatorium.infosys.web.dto;

import com.sanatorium.infosys.model.ProcedureType;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Data
public class ProcedureDto {
    private Long id;
    private ProcedureType typeTitle;

    @NotNull(message = "Укажите время начала")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime startAt;

    @NotNull(message = "Укажите время окончания")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime endAt;

    private String room;
    private Long doctorId;
    private String result;
}

