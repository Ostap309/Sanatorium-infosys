CREATE TABLE medical_histories (
                                   patient_id       BIGINT PRIMARY KEY REFERENCES patients (id) ON DELETE CASCADE,
                                   blood_type       VARCHAR(10),
                                   rh_factor        VARCHAR(10),
                                   chronic_diseases TEXT,
                                   allergy          TEXT
);

-- истории для уже существующих пациентов
INSERT INTO medical_histories (patient_id) SELECT id FROM patients;

CREATE TABLE procedures (
                            id         BIGSERIAL PRIMARY KEY,
                            type_title VARCHAR(50)  NOT NULL,
                            start_at   TIMESTAMP    NOT NULL,
                            end_at     TIMESTAMP    NOT NULL,
                            room       VARCHAR(20),
                            status     VARCHAR(20)  NOT NULL,
                            patient_id BIGINT       NOT NULL REFERENCES patients (id) ON DELETE CASCADE,
                            doctor_id  BIGINT       REFERENCES employees (id) ON DELETE SET NULL,
                            result     TEXT
);
