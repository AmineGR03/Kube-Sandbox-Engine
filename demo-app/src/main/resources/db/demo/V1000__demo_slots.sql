-- Dates are relative to creation time, so a new sandbox always has upcoming slots.
INSERT INTO time_slots (doctor, specialty, starts_at)
SELECT d.doctor, d.specialty, current_date + make_interval(days => day, hours => hour)
FROM (VALUES ('Dr. Salma Bennani', 'General practice'),
             ('Dr. Omar Tazi', 'Cardiology'),
             ('Dr. Lina Alaoui', 'Pediatrics')) AS d (doctor, specialty)
CROSS JOIN generate_series(1, 2) AS day
CROSS JOIN unnest(ARRAY [9, 11, 14]) AS hour;
