--generated data
INSERT INTO training_type (name) VALUES
    ('Cardio'),
    ('Yoga'),
    ('Strength'),
    ('Pilates'),
    ('Stretching')
ON CONFLICT (name) DO NOTHING;

INSERT INTO users (first_name, last_name, username, password, is_active) VALUES
    ('Emma', 'Wilson', 'Emma.Wilson', 'Demo123456', TRUE),
    ('James', 'Brown', 'James.Brown', 'Demo654321', TRUE),
    ('Ava', 'Thompson', 'Ava.Thompson', 'Demo112233', TRUE),
    ('Olivia', 'Taylor', 'Olivia.Taylor', 'Coach12345', TRUE),
    ('Daniel', 'Martin', 'Daniel.Martin', 'Coach54321', TRUE),
    ('Sophia', 'Clark', 'Sophia.Clark', 'Coach246810', TRUE)
ON CONFLICT (username) DO NOTHING;

INSERT INTO trainee (date_of_birth, address, user_id)
SELECT DATE '1998-05-14', '12 Green Park Avenue, London', u.id
FROM users u
WHERE u.username = 'Emma.Wilson'
  AND NOT EXISTS (SELECT 1 FROM trainee t WHERE t.user_id = u.id);

INSERT INTO trainee (date_of_birth, address, user_id)
SELECT DATE '1992-09-21', '38 Oak Street, Manchester', u.id
FROM users u
WHERE u.username = 'James.Brown'
  AND NOT EXISTS (SELECT 1 FROM trainee t WHERE t.user_id = u.id);

INSERT INTO trainee (date_of_birth, address, user_id)
SELECT DATE '2000-02-11', '5 River Road, Bristol', u.id
FROM users u
WHERE u.username = 'Ava.Thompson'
  AND NOT EXISTS (SELECT 1 FROM trainee t WHERE t.user_id = u.id);

INSERT INTO trainer (specialization_id, user_id)
SELECT tt.id, u.id
FROM training_type tt
CROSS JOIN users u
WHERE tt.name = 'Strength'
  AND u.username = 'Olivia.Taylor'
  AND NOT EXISTS (SELECT 1 FROM trainer t WHERE t.user_id = u.id);

INSERT INTO trainer (specialization_id, user_id)
SELECT tt.id, u.id
FROM training_type tt
CROSS JOIN users u
WHERE tt.name = 'Yoga'
  AND u.username = 'Daniel.Martin'
  AND NOT EXISTS (SELECT 1 FROM trainer t WHERE t.user_id = u.id);

INSERT INTO trainer (specialization_id, user_id)
SELECT tt.id, u.id
FROM training_type tt
CROSS JOIN users u
WHERE tt.name = 'Cardio'
  AND u.username = 'Sophia.Clark'
  AND NOT EXISTS (SELECT 1 FROM trainer t WHERE t.user_id = u.id);

INSERT INTO trainee_trainer (trainee_id, trainer_id)
SELECT trainee.id, trainer.id
FROM trainee
JOIN users trainee_user ON trainee_user.id = trainee.user_id
JOIN trainer ON TRUE
JOIN users trainer_user ON trainer_user.id = trainer.user_id
WHERE (trainee_user.username = 'Emma.Wilson' AND trainer_user.username = 'Olivia.Taylor')
   OR (trainee_user.username = 'Emma.Wilson' AND trainer_user.username = 'Daniel.Martin')
   OR (trainee_user.username = 'James.Brown' AND trainer_user.username = 'Daniel.Martin')
   OR (trainee_user.username = 'Ava.Thompson' AND trainer_user.username = 'Sophia.Clark')
ON CONFLICT (trainee_id, trainer_id) DO NOTHING;

INSERT INTO training (
    trainee_id, trainer_id, training_type_id, training_name, training_date, training_duration
)
SELECT trainee.id, trainer.id, training_type.id, seed.training_name, seed.training_date, seed.training_duration
FROM (VALUES
    ('Emma.Wilson', 'Olivia.Taylor', 'Strength', 'Full Body Strength', DATE '2026-11-24', 60),
    ('Emma.Wilson', 'Daniel.Martin', 'Yoga', 'Morning Flow', DATE '2026-11-25', 45),
    ('James.Brown', 'Daniel.Martin', 'Yoga', 'Evening Vinyasa', DATE '2026-11-26', 45),
    ('James.Brown', 'Olivia.Taylor', 'Strength', 'Strength Fundamentals', DATE '2026-11-27', 60),
    ('Ava.Thompson', 'Sophia.Clark', 'Cardio', 'Cardio Intervals', DATE '2026-11-28', 30),
    ('Ava.Thompson', 'Sophia.Clark', 'Stretching', 'Recovery Stretch', DATE '2026-11-29', 40)
) AS seed(trainee_username, trainer_username, training_type_name, training_name, training_date, training_duration)
JOIN users trainee_user ON trainee_user.username = seed.trainee_username
JOIN trainee ON trainee.user_id = trainee_user.id
JOIN users trainer_user ON trainer_user.username = seed.trainer_username
JOIN trainer ON trainer.user_id = trainer_user.id
JOIN training_type ON training_type.name = seed.training_type_name
WHERE NOT EXISTS (
    SELECT 1
    FROM training existing
    WHERE existing.trainee_id = trainee.id
      AND existing.trainer_id = trainer.id
      AND existing.training_name = seed.training_name
      AND existing.training_date = seed.training_date
);
