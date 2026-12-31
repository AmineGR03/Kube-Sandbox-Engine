CREATE TABLE time_slots (
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    doctor     VARCHAR(100) NOT NULL,
    specialty  VARCHAR(100) NOT NULL,
    starts_at  TIMESTAMP    NOT NULL,
    UNIQUE (doctor, starts_at)
);

-- UNIQUE on slot_id is what prevents double booking, even with several app replicas.
CREATE TABLE appointments (
    reference    UUID PRIMARY KEY,
    slot_id      BIGINT       NOT NULL UNIQUE REFERENCES time_slots (id),
    patient_name VARCHAR(100) NOT NULL,
    reason       VARCHAR(255),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
