package com.sanatorium.infosys.model;

import lombok.Getter;

@Getter
public enum ProcedureType {
    MASSAGE("Массаж"),
    PHYSIOTHERAPY("Физиотерапия"),
    MINERAL_BATH("Минеральная ванна"),
    INHALATION("Ингаляция"),
    SALT_ROOM("Соляная пещера"),
    HYDROTHERAPY("Гидротерапия"),
    THERAPEUTIC_GYM("Лечебная физкультура"),
    CONSULTATION("Консультация врача");

    private final String title;

    ProcedureType(String title) {
        this.title = title;
    }
}

