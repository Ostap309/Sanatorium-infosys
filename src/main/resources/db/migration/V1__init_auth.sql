CREATE TABLE employees (
                           id          BIGSERIAL PRIMARY KEY,
                           full_name   VARCHAR(100) NOT NULL,
                           specialty   VARCHAR(100),
                           email       VARCHAR(100) NOT NULL UNIQUE,
                           role        VARCHAR(20)  NOT NULL,
                           password    VARCHAR(100) NOT NULL
);

CREATE TABLE patients (
                          id               BIGSERIAL PRIMARY KEY,
                          full_name        VARCHAR(100) NOT NULL,
                          date_of_birth    DATE,
                          sex              CHAR(1),
                          contact_phone    VARCHAR(20),
                          insurance_policy VARCHAR(50)  NOT NULL UNIQUE,
                          email            VARCHAR(100) NOT NULL UNIQUE,
                          password         VARCHAR(100) NOT NULL
);
