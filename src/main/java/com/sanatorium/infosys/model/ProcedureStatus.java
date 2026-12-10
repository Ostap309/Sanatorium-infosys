package com.sanatorium.infosys.model;

import lombok.Getter;

@Getter
public enum ProcedureStatus {
    SCHEDULED("Планируется"),
    IN_PROGRESS("В прогрессе"),
    COMPLETED("Завершена"),
    CANCELLED("Отменена");

    private final String title;

    ProcedureStatus(String title) {
        this.title = title;
    }
}

