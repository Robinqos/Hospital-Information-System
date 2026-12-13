-- =============================================================================
-- NIS (Nemocničný informačný systém – tím styriapluspes)
-- Skript na vygenerovanie fiktívnych ukážkových dát pre PostgreSQL 18
-- =============================================================================
-- UPOZORNENIE (GDPR): Všetky mená, rodné čísla, adresy a zdravotné záznamy
-- v tomto skripte sú 100 % fiktívne a slúžia výhradne na testovanie a obhajobu.
--
-- POŽIADAVKY PRED SPUSTENÍM:
--   1. Beží databáza PostgreSQL (docker compose up -d).
--   2. Backend bol aspoň raz spustený, aby sa vytvorili tabuľky (01..09)
--      a naimportovali číselníky MKCH-10 (diagnosis) a ŠÚKL/ATC (medication).
--
-- SPUSTENIE (PowerShell / Bash):
--   Get-Content .\scripts\sample-data.sql -Raw -Encoding UTF8 | docker compose exec -T db psql -U student -d db_nis
--   (alebo: psql -h localhost -U student -d db_nis -f scripts/sample-data.sql)
--
-- IDEMPOTENCIA:
--   Skript je možné spustiť opakovane bez vytvárania duplicitných záznamov.
--
-- HESLO PRE VŠETKY DEMO ÚČTY VYTVORENÉ TÝMTO SKRIPTOM:
--   Demo123!  (hashované algoritmom BCrypt, strength 10 cez pgcrypto)
--   Účty: admin.demo, dr.kovacova, dr.benko, dr.vargova, sestra.nova,
--         sestra.kralova, recepcia.demo, lekarnik.demo,
--         pacient.horvath, pacient.mrazova, pacient.toth, pacient.kral
-- =============================================================================

BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;

-- -----------------------------------------------------------------------------
-- 1. Zabezpečenie všetkých 6 systémových rolí
-- -----------------------------------------------------------------------------
INSERT INTO role (name)
VALUES
    ('ADMIN'),
    ('DOCTOR'),
    ('NURSE'),
    ('RECEPTIONIST'),
    ('PATIENT'),
    ('PHARMACIST')
ON CONFLICT (name) DO NOTHING;

-- -----------------------------------------------------------------------------
-- 2. Ambulancie a oddelenia (clinic)
-- -----------------------------------------------------------------------------
DO $$
DECLARE
    c_general_id    BIGINT;
    c_cardio_id     BIGINT;
    c_pulmo_id      BIGINT;
    c_lab_id        BIGINT;
    c_pharmacy_id   BIGINT;

    -- Používatelia (app_user.id)
    u_admin_id      BIGINT;
    u_dr1_id        BIGINT;
    u_dr2_id        BIGINT;
    u_dr3_id        BIGINT;
    u_nurse1_id     BIGINT;
    u_nurse2_id     BIGINT;
    u_recep_id      BIGINT;
    u_pharm_id      BIGINT;
    u_pat1_id       BIGINT;
    u_pat2_id       BIGINT;
    u_pat3_id       BIGINT;
    u_pat4_id       BIGINT;

    -- Zamestnanci (employee.id)
    e_dr1_id        BIGINT;
    e_dr2_id        BIGINT;
    e_dr3_id        BIGINT;
    e_nurse1_id     BIGINT;
    e_nurse2_id     BIGINT;
    e_recep_id      BIGINT;
    e_pharm_id      BIGINT;

    -- Pacienti (patient.id) a ich zdravotné karty (patient_record.id)
    p_id            BIGINT[];
    rec_id          BIGINT[];

    -- Vyšetrenia (examination.id)
    ex_id           BIGINT[];

    -- Typy žiadaniek (examination_type.id)
    et_echo_id      BIGINT;
    et_ekg_id       BIGINT;
    et_spiro_id     BIGINT;
    et_cbc_id       BIGINT;
    et_hba1c_id     BIGINT;
    et_tsh_id       BIGINT;

    -- Pomocné premenné
    v_person_id     BIGINT;
    v_role_id       BIGINT;
    v_patient_id    BIGINT;
    v_record_id     BIGINT;
    v_exam_id       BIGINT;
    v_diag_id       BIGINT;
    v_med_id        BIGINT;
    v_presc_id      BIGINT;
    v_ref_id        BIGINT;
    v_demo_hash     TEXT;
    v_med_count     INTEGER;
    v_diag_count    INTEGER;
    r               RECORD;
    i               INTEGER;
    v_start_ts      TIMESTAMPTZ;
    v_end_ts        TIMESTAMPTZ;
BEGIN
    v_demo_hash := crypt('Demo123!', gen_salt('bf', 10));

    -- === AMBULANCIE ===
    SELECT id INTO c_general_id FROM clinic WHERE name = 'Všeobecná interná ambulancia' LIMIT 1;
    IF c_general_id IS NULL THEN
        INSERT INTO clinic (name, specialty, address)
        VALUES ('Všeobecná interná ambulancia', 'Vnútorné lekárstvo', 'Špitálska 12, 010 01 Žilina')
        RETURNING id INTO c_general_id;
    END IF;

    SELECT id INTO c_cardio_id FROM clinic WHERE name = 'Kardiologická ambulancia' LIMIT 1;
    IF c_cardio_id IS NULL THEN
        INSERT INTO clinic (name, specialty, address)
        VALUES ('Kardiologická ambulancia', 'Kardiológia', 'Nemocničná 2, 010 01 Žilina')
        RETURNING id INTO c_cardio_id;
    END IF;

    SELECT id INTO c_pulmo_id FROM clinic WHERE name = 'Pľúcna a alergiologická ambulancia' LIMIT 1;
    IF c_pulmo_id IS NULL THEN
        INSERT INTO clinic (name, specialty, address)
        VALUES ('Pľúcna a alergiologická ambulancia', 'Pneumológia a ftizeológia', 'Nemocničná 3, 010 01 Žilina')
        RETURNING id INTO c_pulmo_id;
    END IF;

    SELECT id INTO c_lab_id FROM clinic WHERE name = 'Laboratórium klinickej biochémie' LIMIT 1;
    IF c_lab_id IS NULL THEN
        INSERT INTO clinic (name, specialty, address)
        VALUES ('Laboratórium klinickej biochémie', 'Laboratórne vyšetrenia', 'Nemocničná 4, 010 01 Žilina')
        RETURNING id INTO c_lab_id;
    END IF;

    SELECT id INTO c_pharmacy_id FROM clinic WHERE name = 'Nemocničná lekáreň' LIMIT 1;
    IF c_pharmacy_id IS NULL THEN
        INSERT INTO clinic (name, specialty, address)
        VALUES ('Nemocničná lekáreň', 'Klinická farmácia', 'Špitálska 10, 010 01 Žilina')
        RETURNING id INTO c_pharmacy_id;
    END IF;

    -- -------------------------------------------------------------------------
    -- 3. Zamestnanci a používateľské účty personálu
    -- -------------------------------------------------------------------------
    -- 3.1 ADMIN: admin.demo
    SELECT id INTO u_admin_id FROM app_user WHERE username = 'admin.demo';
    IF u_admin_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'ADMIN';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Marek', 'Kováčik', '800211/0901', DATE '1980-02-11', 'marek.kovacik@nis-demo.sk', '+421901100001', 'Vysokoškolákov 4, 010 08 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'admin.demo', v_demo_hash, TRUE)
        RETURNING id INTO u_admin_id;
    END IF;

    -- 3.2 DOCTOR 1: dr.kovacova (Všeobecná interná ambulancia)
    SELECT id, person_id INTO u_dr1_id, v_person_id FROM app_user WHERE username = 'dr.kovacova';
    IF u_dr1_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Zuzana', 'Kováčová', '795618/0902', DATE '1979-06-18', 'zuzana.kovacova@nis-demo.sk', '+421901100002', 'Hliny VII 14, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'dr.kovacova', v_demo_hash, TRUE)
        RETURNING id INTO u_dr1_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position)
    VALUES (v_person_id, c_general_id, 'Internista – primár')
    ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_dr1_id FROM employee WHERE person_id = v_person_id;

    -- 3.3 DOCTOR 2: dr.benko (Kardiologická ambulancia)
    SELECT id, person_id INTO u_dr2_id, v_person_id FROM app_user WHERE username = 'dr.benko';
    IF u_dr2_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Martin', 'Benko', '750924/0903', DATE '1975-09-24', 'martin.benko@nis-demo.sk', '+421901100003', 'Solinky 22, 010 08 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'dr.benko', v_demo_hash, TRUE)
        RETURNING id INTO u_dr2_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position)
    VALUES (v_person_id, c_cardio_id, 'Kardiológ')
    ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_dr2_id FROM employee WHERE person_id = v_person_id;

    -- 3.4 DOCTOR 3: dr.vargova (Pľúcna a alergiologická ambulancia)
    SELECT id, person_id INTO u_dr3_id, v_person_id FROM app_user WHERE username = 'dr.vargova';
    IF u_dr3_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Elena', 'Vargová', '835305/0904', DATE '1983-03-05', 'elena.vargova@nis-demo.sk', '+421901100004', 'Vlčince II 8, 010 08 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'dr.vargova', v_demo_hash, TRUE)
        RETURNING id INTO u_dr3_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position)
    VALUES (v_person_id, c_pulmo_id, 'Pneumológ a alergiológ')
    ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_dr3_id FROM employee WHERE person_id = v_person_id;

    -- 3.5 NURSE 1: sestra.nova (Všeobecná interná ambulancia)
    SELECT id, person_id INTO u_nurse1_id, v_person_id FROM app_user WHERE username = 'sestra.nova';
    IF u_nurse1_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'NURSE';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Lucia', 'Novotná', '885814/0905', DATE '1988-08-14', 'lucia.novotna@nis-demo.sk', '+421901100005', 'Bôrik 17, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'sestra.nova', v_demo_hash, TRUE)
        RETURNING id INTO u_nurse1_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position)
    VALUES (v_person_id, c_general_id, 'Zdravotná sestra')
    ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_nurse1_id FROM employee WHERE person_id = v_person_id;

    -- 3.6 NURSE 2: sestra.kralova (Kardiologická ambulancia)
    SELECT id, person_id INTO u_nurse2_id, v_person_id FROM app_user WHERE username = 'sestra.kralova';
    IF u_nurse2_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'NURSE';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Katarína', 'Králová', '905421/0906', DATE '1990-04-21', 'katarina.kralova@nis-demo.sk', '+421901100006', 'Hájik 31, 010 15 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'sestra.kralova', v_demo_hash, TRUE)
        RETURNING id INTO u_nurse2_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position)
    VALUES (v_person_id, c_cardio_id, 'Kardiologická sestra')
    ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_nurse2_id FROM employee WHERE person_id = v_person_id;

    -- 3.7 RECEPTIONIST: recepcia.demo
    SELECT id, person_id INTO u_recep_id, v_person_id FROM app_user WHERE username = 'recepcia.demo';
    IF u_recep_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'RECEPTIONIST';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Jana', 'Hudáková', '925711/0907', DATE '1992-07-11', 'jana.hudakova@nis-demo.sk', '+421901100007', 'Národná 19, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'recepcia.demo', v_demo_hash, TRUE)
        RETURNING id INTO u_recep_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position)
    VALUES (v_person_id, c_general_id, 'Recepčná')
    ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_recep_id FROM employee WHERE person_id = v_person_id;

    -- 3.8 PHARMACIST: lekarnik.demo
    SELECT id, person_id INTO u_pharm_id, v_person_id FROM app_user WHERE username = 'lekarnik.demo';
    IF u_pharm_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'PHARMACIST';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Tomáš', 'Šimko', '860129/0908', DATE '1986-01-29', 'tomas.simko@nis-demo.sk', '+421901100008', 'Komenského 5, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email
        RETURNING id INTO v_person_id;

        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'lekarnik.demo', v_demo_hash, TRUE)
        RETURNING id INTO u_pharm_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position)
    VALUES (v_person_id, c_pharmacy_id, 'Vedúci lekárnik')
    ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_pharm_id FROM employee WHERE person_id = v_person_id;

    -- -------------------------------------------------------------------------
    -- 4. Fiktívni pacienti (10 pacientov + ich zdravotné karty, 4 s účtom)
    -- -------------------------------------------------------------------------
    p_id   := ARRAY[]::BIGINT[];
    rec_id := ARRAY[]::BIGINT[];

    -- Pomocná tabuľka pre dávkové vloženie 10 fiktívnych pacientov
    CREATE TEMP TABLE tmp_demo_patients (
        idx              INTEGER PRIMARY KEY,
        first_name       VARCHAR(100),
        last_name        VARCHAR(100),
        personal_number  VARCHAR(11),
        birth_date       DATE,
        email            VARCHAR(255),
        phone            VARCHAR(30),
        address          TEXT,
        insurance        VARCHAR(100),
        allergies        TEXT,
        record_number    VARCHAR(50),
        record_note      TEXT,
        primary_doc_id   BIGINT,
        portal_username  VARCHAR(100)
    ) ON COMMIT DROP;

    INSERT INTO tmp_demo_patients VALUES
        (1,  'Jozef',    'Horváth',     '680415/0911', DATE '1968-04-15', 'jozef.horvath@demo-mail.sk',    '+421902200001', 'Kysucká 12, 010 01 Žilina',        'VšZP',   'Penicilín (kožná vyrážka)',             'KAR-DEMO-001', 'Sledovaný pre artériovú hypertenziu a DM 2. typu.',           e_dr1_id, 'pacient.horvath'),
        (2,  'Eva',      'Mrázová',     '745922/0912', DATE '1974-09-22', 'eva.mrazova@demo-mail.sk',      '+421902200002', 'Hlinská 28, 010 01 Žilina',        'Dôvera', 'Peľ tráv, roztoče, mačacia srsť',       'KAR-DEMO-002', 'Alergická bronchiálna astma, pravidelná spirometria.',        e_dr3_id, 'pacient.mrazova'),
        (3,  'Milan',    'Tóth',        '620803/0913', DATE '1962-08-03', 'milan.toth@demo-mail.sk',       '+421902200003', 'Rajecká 7, 010 01 Žilina',         'Union',  'Kyselina acetylsalicylová (bronchospazmus)', 'KAR-DEMO-003', 'Ischemická choroba srdca, kardiologická dispenzarizácia.', e_dr2_id, 'pacient.toth'),
        (4,  'Petra',    'Kráľová',     '915217/0914', DATE '1991-02-17', 'petra.kralova@demo-mail.sk',    '+421902200004', 'Bulvár 44, 010 01 Žilina',         'VšZP',   'Bez známych alergií',                   'KAR-DEMO-004', 'Sledovaná pre migrény a hypotyreózu.',                        e_dr1_id, 'pacient.kral'),
        (5,  'Vladimír', 'Baláž',       '591109/0915', DATE '1959-11-09', 'vladimir.balaz@demo-mail.sk',   '+421902200005', 'Bytčická 16, 010 01 Žilina',       'VšZP',   'Sulfónamidy',                           'KAR-DEMO-005', 'Hypertenzia a refluxová choroba pažeráka.',                   e_dr1_id, NULL),
        (6,  'Monika',   'Szabóová',    '865730/0916', DATE '1986-07-30', 'monika.szaboova@demo-mail.sk',  '+421902200006', 'Mariánske námestie 9, 010 01 Žilina', 'Dôvera', 'Ibuprofén (žihľavka)',               'KAR-DEMO-006', 'Opakované infekcie horných dýchacích ciest.',                 e_dr1_id, NULL),
        (7,  'Rastislav','Lukáč',       '710319/0917', DATE '1971-03-19', 'rastislav.lukac@demo-mail.sk',  '+421902200007', 'Považská 33, 010 01 Žilina',       'Union',  'Bez známych alergií',                   'KAR-DEMO-007', 'Kompenzovaný diabetes mellitus 2. typu.',                     e_dr1_id, NULL),
        (8,  'Zdenka',   'Vargová',     '655612/0918', DATE '1965-06-12', 'zdenka.vargova@demo-mail.sk',   '+421902200008', 'Rosinská 11, 010 08 Žilina',       'VšZP',   'Jódové kontrastné látky',               'KAR-DEMO-008', 'Kardiologická pacientka s hypertenziou.',                     e_dr2_id, NULL),
        (9,  'Jakub',    'Kučera',      '950825/0919', DATE '1995-08-25', 'jakub.kucera@demo-mail.sk',     '+421902200009', 'Tajovského 2, 010 08 Žilina',      'Dôvera', 'Amoxicilín (alergický exantém)',        'KAR-DEMO-009', 'Akútna bronchitída a úzkostné epizódy.',                      e_dr3_id, NULL),
        (10, 'Helena',   'Poláková',    '545128/0920', DATE '1954-01-28', 'helena.polakova@demo-mail.sk',  '+421902200010', 'Veľká okružná 51, 010 01 Žilina',  'VšZP',   'Bez známych alergií',                   'KAR-DEMO-010', 'Stav po prekonanej pneumónii, kontrolná dispenzarizácia.',    e_dr3_id, NULL);

    SELECT id INTO v_role_id FROM role WHERE name = 'PATIENT';

    FOR r IN SELECT * FROM tmp_demo_patients ORDER BY idx LOOP
        SELECT id INTO v_person_id FROM person WHERE personal_number = r.personal_number;
        IF v_person_id IS NULL THEN
            INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
            VALUES (r.first_name, r.last_name, r.personal_number, r.birth_date, r.email, r.phone, r.address)
            RETURNING id INTO v_person_id;
        END IF;

        IF r.portal_username IS NOT NULL THEN
            IF NOT EXISTS (SELECT 1 FROM app_user WHERE username = r.portal_username) THEN
                INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
                VALUES (v_person_id, v_role_id, r.portal_username, v_demo_hash, TRUE)
                ON CONFLICT (person_id) DO NOTHING;
            END IF;
        END IF;

        SELECT id INTO v_patient_id FROM patient WHERE person_id = v_person_id;
        IF v_patient_id IS NULL THEN
            INSERT INTO patient (person_id, insurance_company, primary_doctor_id, allergies)
            VALUES (v_person_id, r.insurance, r.primary_doc_id, r.allergies)
            RETURNING id INTO v_patient_id;
        END IF;

        SELECT id INTO v_record_id FROM patient_record WHERE patient_id = v_patient_id;
        IF v_record_id IS NULL THEN
            INSERT INTO patient_record (patient_id, record_number, created_at, note)
            VALUES (v_patient_id, r.record_number, NOW() - INTERVAL '90 days', r.record_note)
            RETURNING id INTO v_record_id;
        END IF;

        p_id   := array_append(p_id, v_patient_id);
        rec_id := array_append(rec_id, v_record_id);
    END LOOP;

    SELECT id INTO u_pat1_id FROM app_user WHERE username = 'pacient.horvath';
    SELECT id INTO u_pat2_id FROM app_user WHERE username = 'pacient.mrazova';
    SELECT id INTO u_pat3_id FROM app_user WHERE username = 'pacient.toth';
    SELECT id INTO u_pat4_id FROM app_user WHERE username = 'pacient.kral';

    -- -------------------------------------------------------------------------
    -- 5. Klinické vyšetrenia (examination) + MKCH-10 diagnózy
    -- -------------------------------------------------------------------------
    ex_id := ARRAY[]::BIGINT[];

    CREATE TEMP TABLE tmp_demo_exams (
        idx         INTEGER PRIMARY KEY,
        pat_idx     INTEGER,
        doc_id      BIGINT,
        days_ago    INTEGER,
        description TEXT,
        finding     TEXT,
        status      VARCHAR(20),
        mkch_codes  TEXT[]
    ) ON COMMIT DROP;

    INSERT INTO tmp_demo_exams VALUES
        (1,  1, e_dr1_id, 18,
            'Plánovaná kontrola artériovej hypertenzie a glykémie (DEMO-EX-01).',
            'TK 148/92 mmHg, P 76/min, afebrilný, bez opuchov DK. Upravená antihypertenzívna liečba, odporúčaný odber HbA1c.',
            'CLOSED', ARRAY['I10.00', 'E11.90']),
        (2,  1, e_dr1_id, 2,
            'Akútne bolesti hrdla a subfebrility 37,8 °C trvajúce 2 dni (DEMO-EX-02).',
            'Hltan hyperemický bez povlakov, uzliny nehmatné, dýchanie čisté vezikulárne. Pozor: alergia na penicilín – nasadená alternatívna symptomatická liečba.',
            'OPEN', ARRAY['J06.0']),
        (3,  2, e_dr3_id, 14,
            'Kontrolné pneumologické vyšetrenie pri sezónnom zhoršení dýchavice (DEMO-EX-03).',
            'SpO2 97 %, ojedinelé exspiračné piskoty bazálne, bez cyanózy. Indikovaná kontrolná spirometria a úprava inhalačnej liečby.',
            'CLOSED', ARRAY['J45.0']),
        (4,  3, e_dr2_id, 10,
            'Kardiologická kontrola – tlak na hrudníku pri rýchlej chôdzi (DEMO-EX-04).',
            'TK 138/84 mmHg, EKG sínusový rytmus 68/min bez akútnych ischemických zmien. Indikované echokardiografické vyšetrenie.',
            'CLOSED', ARRAY['I25.10', 'I10.00']),
        (5,  4, e_dr1_id, 12,
            'Opakované jednostranné bolesti hlavy s fotofóbiou a únava (DEMO-EX-05).',
            'Neurologický skríning bez ložiskového nálezu, TK 118/74 mmHg. Indikovaný odber TSH/fT4 pre kontrolu substitučnej liečby.',
            'CLOSED', ARRAY['G43.9', 'E03.9']),
        (6,  5, e_dr1_id, 9,
            'Pálenie záhy po jedle, zvýšené ranné hodnoty tlaku (DEMO-EX-06).',
            'Brucho mäkké, priehmatné, mierna citlivosť v epigastriu. TK 152/94 mmHg. Odporúčané režimové opatrenia a PPI terapia.',
            'CLOSED', ARRAY['K21.0', 'I10.00']),
        (7,  6, e_dr1_id, 5,
            'Akútny kašeľ, nádcha a zvýšená teplota 38,1 °C (DEMO-EX-07).',
            'Farynx začervenaný, pľúca posluchovo bez vedľajších fenoménov. Pozor: alergia na ibuprofén – odporúčaný paracetamol.',
            'CLOSED', ARRAY['J06.9']),
        (8,  7, e_dr1_id, 7,
            'Dispenzárna kontrola diabetes mellitus 2. typu (DEMO-EX-08).',
            'Hmotnosť stabilná, glykémia nalačno 6,4 mmol/l, nohy bez trofických zmien. Pokračovať v doterajšej perorálnej liečbe.',
            'CLOSED', ARRAY['E11.90']),
        (9,  8, e_dr2_id, 4,
            'Palpitácie a kolísavý krvný tlak v poslednom týždni (DEMO-EX-09).',
            'TK 156/90 mmHg, akcia srdca pravidelná 82/min, bez šelestov. Indikovaný 24-hodinový EKG Holter.',
            'OPEN', ARRAY['I10.90']),
        (10, 9, e_dr3_id, 6,
            'Pocit zvierania na hrudníku a úzkosť pri pracovnom strese (DEMO-EX-10).',
            'Posluchový nález na pľúcach fyziologický, SpO2 99 %, TK 126/80 mmHg. Odporúčané dychové cvičenia a psychologická konzultácia.',
            'CLOSED', ARRAY['F41.1']),
        (11, 10, e_dr3_id, 15,
            'Kontrola po ambulantnej liečbe zápalu pľúc (DEMO-EX-11).',
            'Subjektívne výrazné zlepšenie, bez teplôt, posluchovo zbytkové oslabené dýchanie vpravo bazálne. Kontrolný krvný obraz a CRP.',
            'CLOSED', ARRAY['J18.9']),
        (12, 3, e_dr2_id, 1,
            'Kontrolné zhodnotenie lipidogramu a statínovej liečby (DEMO-EX-12).',
            'LDL cholesterol 2,3 mmol/l, liečbu toleruje dobre bez myalgií. Ponechať aktuálne dávkovanie statínu a betablokátora.',
            'OPEN', ARRAY['I25.10']);

    SELECT COUNT(*) INTO v_diag_count FROM diagnosis WHERE selectable = TRUE;

    FOR r IN SELECT * FROM tmp_demo_exams ORDER BY idx LOOP
        SELECT id INTO v_exam_id
        FROM examination
        WHERE patient_record_id = rec_id[r.pat_idx]
          AND description = r.description
        LIMIT 1;

        IF v_exam_id IS NULL THEN
            INSERT INTO examination (patient_record_id, doctor_id, examined_at, description, finding, status)
            VALUES (
                rec_id[r.pat_idx],
                r.doc_id,
                NOW() - make_interval(days => r.days_ago),
                r.description,
                r.finding,
                r.status
            )
            RETURNING id INTO v_exam_id;
        END IF;

        IF v_diag_count > 0 THEN
            FOR i IN 1..array_length(r.mkch_codes, 1) LOOP
                SELECT id INTO v_diag_id
                FROM diagnosis
                WHERE code = r.mkch_codes[i] AND selectable = TRUE
                LIMIT 1;

                IF v_diag_id IS NOT NULL THEN
                    INSERT INTO examination_diagnosis (examination_id, diagnosis_id)
                    VALUES (v_exam_id, v_diag_id)
                    ON CONFLICT DO NOTHING;
                END IF;
            END LOOP;
        END IF;

        ex_id := array_append(ex_id, v_exam_id);
    END LOOP;

    -- -------------------------------------------------------------------------
    -- 6. Sklad nemocničnej lekárne (medication.stock_quantity) + Recepty
    -- -------------------------------------------------------------------------
    SELECT COUNT(*) INTO v_med_count FROM medication;

    IF v_med_count > 0 THEN
        -- Doplnenie skladových zásob bežných ŠÚKL liekov (len ak majú sklad < 20 ks)
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 60) WHERE sukl_code = '34889'; -- Amlodipin ratiopharm 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 55) WHERE sukl_code = '91348'; -- PRESTARIUM A 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 50) WHERE sukl_code = '94586'; -- Concor
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 45) WHERE sukl_code = '4263A'; -- Atorvastatin Krka 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 40) WHERE sukl_code = '7900E'; -- Linagliptin/Metformin STADA
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 35) WHERE sukl_code = '91945'; -- Euthyrox 100 ug
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 80) WHERE sukl_code = '91212'; -- Ibalgin 200
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 75) WHERE sukl_code = '24856'; -- Novalgin 500 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 70) WHERE sukl_code = '27613'; -- PARALEN
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 40) WHERE sukl_code = '09961'; -- Ventolin
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 30) WHERE sukl_code = '71966'; -- Zinnat
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 35) WHERE sukl_code = '12494'; -- Augmentin 1 g
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 45) WHERE sukl_code = '6078E'; -- Esomeprazole
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 65) WHERE sukl_code = '62542'; -- NUROFEN 200 mg

        -- Recept 1 (ACTIVE – čaká na výdaj v lekárni, Pacient 1 – Horváth)
        SELECT id INTO v_presc_id FROM prescription WHERE note = 'DEMO-RX-01: Antihypertenzívna liečba – pravidelné užívanie.' LIMIT 1;
        IF v_presc_id IS NULL THEN
            INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
            VALUES (ex_id[1], NOW() - INTERVAL '1 day', CURRENT_DATE + 14, 'DEMO-RX-01: Antihypertenzívna liečba – pravidelné užívanie.', 'ACTIVE', NULL)
            RETURNING id INTO v_presc_id;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '91348' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1 tableta 1x denne ráno', 2, 'Užívať pred raňajkami, pravidelne merať TK.')
                ON CONFLICT DO NOTHING;
            END IF;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '34889' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1/2 tablety 1x denne večer', 1, 'Pri opuchoch členkov hlásiť lekárovi.')
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;

        -- Recept 2 (ACTIVE – pripravený pre výdaj, Pacient 2 – Mrázová)
        SELECT id INTO v_presc_id FROM prescription WHERE note = 'DEMO-RX-02: Záchranná bronchodilatačná liečba.' LIMIT 1;
        IF v_presc_id IS NULL THEN
            INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
            VALUES (ex_id[3], NOW() - INTERVAL '2 days', CURRENT_DATE + 21, 'DEMO-RX-02: Záchranná bronchodilatačná liečba.', 'ACTIVE', NULL)
            RETURNING id INTO v_presc_id;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '09961' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1-2 dávky pri akútnej dýchavici, max 4x denne', 2, 'Po aplikácii vypláchnuť ústa vodou.')
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;

        -- Recept 3 (ACTIVE – pripravený pre výdaj, Pacient 3 – Tóth)
        SELECT id INTO v_presc_id FROM prescription WHERE note = 'DEMO-RX-03: Kardiologická liečba (betablokátor + statín).' LIMIT 1;
        IF v_presc_id IS NULL THEN
            INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
            VALUES (ex_id[4], NOW() - INTERVAL '1 day', CURRENT_DATE + 30, 'DEMO-RX-03: Kardiologická liečba (betablokátor + statín).', 'ACTIVE', NULL)
            RETURNING id INTO v_presc_id;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '94586' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1 tableta 1x denne ráno', 2, 'Nevysadzovať náhle.')
                ON CONFLICT DO NOTHING;
            END IF;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '4263A' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1 tableta 1x denne večer', 2, 'Kontrolné pečeňové testy o 3 mesiace.')
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;

        -- Recept 4 (ACTIVE – Pacient 4 – Kráľová)
        SELECT id INTO v_presc_id FROM prescription WHERE note = 'DEMO-RX-04: Substitučná liečba hypotyreózy a analgetikum.' LIMIT 1;
        IF v_presc_id IS NULL THEN
            INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
            VALUES (ex_id[5], NOW() - INTERVAL '3 days', CURRENT_DATE + 18, 'DEMO-RX-04: Substitučná liečba hypotyreózy a analgetikum.', 'ACTIVE', NULL)
            RETURNING id INTO v_presc_id;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '91945' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1 tableta denne nalačno', 1, 'Užiť min. 30 minút pred raňajkami, zapiť vodou.')
                ON CONFLICT DO NOTHING;
            END IF;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '24856' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1 tableta pri akútnom záchvate migrény', 1, 'Max. 3 tablety za 24 hodín.')
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;

        -- Recept 5 (DISPENSED – už vydaný v lekárni, Pacient 7 – Lukáč)
        SELECT id INTO v_presc_id FROM prescription WHERE note = 'DEMO-RX-05: Perorálne antidiabetikum – vydané.' LIMIT 1;
        IF v_presc_id IS NULL THEN
            INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
            VALUES (ex_id[8], NOW() - INTERVAL '7 days', CURRENT_DATE + 7, 'DEMO-RX-05: Perorálne antidiabetikum – vydané.', 'DISPENSED', NOW() - INTERVAL '6 days')
            RETURNING id INTO v_presc_id;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '7900E' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, '1 tableta 2x denne s jedlom', 2, 'Dodržiavať diabetickú diétu.')
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;

        -- Recept 6 (DISPENSED – už vydaný, Pacient 6 – Szabóová, bez ibuprofénu pre alergiu)
        SELECT id INTO v_presc_id FROM prescription WHERE note = 'DEMO-RX-06: Antipyretická liečba (bez NSAID pre alergiu).' LIMIT 1;
        IF v_presc_id IS NULL THEN
            INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
            VALUES (ex_id[7], NOW() - INTERVAL '5 days', CURRENT_DATE + 2, 'DEMO-RX-06: Antipyretická liečba (bez NSAID pre alergiu).', 'DISPENSED', NOW() - INTERVAL '5 days')
            RETURNING id INTO v_presc_id;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '27613' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, 'Pri teplote nad 38 °C, odstup min. 6 hodín', 1, 'Dostatok tekutín a pokojový režim.')
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;

        -- Recept 7 (ACTIVE, ale po exspirácii – ukážka kontroly platnosti v lekárni)
        SELECT id INTO v_presc_id FROM prescription WHERE note = 'DEMO-RX-07: Ukážka exspirovaného receptu (neplatný na výdaj).' LIMIT 1;
        IF v_presc_id IS NULL THEN
            INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
            VALUES (ex_id[11], NOW() - INTERVAL '15 days', CURRENT_DATE - 3, 'DEMO-RX-07: Ukážka exspirovaného receptu (neplatný na výdaj).', 'ACTIVE', NULL)
            RETURNING id INTO v_presc_id;

            SELECT id INTO v_med_id FROM medication WHERE sukl_code = '71966' LIMIT 1;
            IF v_med_id IS NOT NULL THEN
                INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                VALUES (v_presc_id, v_med_id, 'Dobrať celé balenie po 12 hodinách', 1, 'Exspirovaný recept – vyžaduje nové vystavenie.')
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;
    ELSE
        RAISE NOTICE 'Tabuľka medication je prázdna (ŠÚKL katalóg ešte nebol naimportovaný). Preskakujem ukážkové recepty.';
    END IF;

    -- -------------------------------------------------------------------------
    -- 7. Objednania a diár (appointment) – bez prekrytých časových slotov
    -- -------------------------------------------------------------------------
    CREATE TEMP TABLE tmp_demo_appts (
        pat_idx     INTEGER,
        doc_id      BIGINT,
        clinic_id   BIGINT,
        day_offset  INTEGER,
        start_hour  INTEGER,
        start_min   INTEGER,
        duration_m  INTEGER,
        cancelled   BOOLEAN
    ) ON COMMIT DROP;

    INSERT INTO tmp_demo_appts VALUES
        -- Dnešné termíny
        (1, e_dr1_id, c_general_id, 0,  8, 30, 30, FALSE),
        (4, e_dr1_id, c_general_id, 0,  9, 30, 30, FALSE),
        (6, e_dr1_id, c_general_id, 0, 10, 30, 30, FALSE),
        (3, e_dr2_id, c_cardio_id,  0,  9,  0, 45, FALSE),
        (2, e_dr3_id, c_pulmo_id,   0, 11,  0, 30, FALSE),
        -- Zajtrajšie termíny
        (5, e_dr1_id, c_general_id, 1,  8,  0, 30, FALSE),
        (7, e_dr1_id, c_general_id, 1,  9,  0, 30, FALSE),
        (8, e_dr2_id, c_cardio_id,  1, 10,  0, 45, FALSE),
        -- Nadchádzajúce dni (+2, +3) vrátane 1 zrušeného termínu
        (9, e_dr3_id, c_pulmo_id,   2, 13,  0, 30, FALSE),
        (10, e_dr3_id, c_pulmo_id,  3, 14,  0, 30, FALSE),
        (2, e_dr1_id, c_general_id, 2, 11,  0, 30, TRUE);

    FOR r IN SELECT * FROM tmp_demo_appts LOOP
        v_start_ts := ((CURRENT_DATE + r.day_offset) + make_time(r.start_hour, r.start_min, 0)) AT TIME ZONE 'Europe/Bratislava';
        v_end_ts   := ((CURRENT_DATE + r.day_offset) + make_time(r.start_hour, r.start_min, 0) + make_interval(mins => r.duration_m)) AT TIME ZONE 'Europe/Bratislava';

        IF NOT EXISTS (
            SELECT 1 FROM appointment
            WHERE patient_id = p_id[r.pat_idx]
              AND doctor_id  = r.doc_id
              AND starts_at  = v_start_ts
        ) THEN
            INSERT INTO appointment (patient_id, doctor_id, clinic_id, starts_at, ends_at, cancelled)
            VALUES (
                p_id[r.pat_idx],
                r.doc_id,
                r.clinic_id,
                v_start_ts,
                v_end_ts,
                r.cancelled
            );
        END IF;
    END LOOP;

    -- -------------------------------------------------------------------------
    -- 8. Typy špecializovaných / laboratórnych vyšetrení + Žiadanky (referral)
    -- -------------------------------------------------------------------------
    INSERT INTO examination_type (code, name, category, default_clinic_id)
    VALUES
        ('SPEC-CARD-ECHO',  'Echokardiografické vyšetrenie (ECHO)',               'SPECIALIST', c_cardio_id),
        ('SPEC-CARD-EKG',   '24-hodinový EKG Holter a záťažové EKG',              'SPECIALIST', c_cardio_id),
        ('SPEC-PNEU-SPIRO', 'Spirometrické funkčné vyšetrenie pľúc',              'SPECIALIST', c_pulmo_id),
        ('LAB-BIO-CBC',     'Laboratórny krvný rozbor a biochemický profil',      'LABORATORY', c_lab_id),
        ('LAB-BIO-HBA1C',   'Glykovaný hemoglobín HbA1c a lipidogram',            'LABORATORY', c_lab_id),
        ('LAB-BIO-TSH',     'Hormonálny profil štítnej žľazy (TSH, fT4)',         'LABORATORY', c_lab_id)
    ON CONFLICT (code) DO NOTHING;

    SELECT id INTO et_echo_id  FROM examination_type WHERE code = 'SPEC-CARD-ECHO';
    SELECT id INTO et_ekg_id   FROM examination_type WHERE code = 'SPEC-CARD-EKG';
    SELECT id INTO et_spiro_id FROM examination_type WHERE code = 'SPEC-PNEU-SPIRO';
    SELECT id INTO et_cbc_id   FROM examination_type WHERE code = 'LAB-BIO-CBC';
    SELECT id INTO et_hba1c_id FROM examination_type WHERE code = 'LAB-BIO-HBA1C';
    SELECT id INTO et_tsh_id   FROM examination_type WHERE code = 'LAB-BIO-TSH';

    CREATE TEMP TABLE tmp_demo_referrals (
        exam_idx    INTEGER,
        pat_idx     INTEGER,
        doc_id      BIGINT,
        type_id     BIGINT,
        clinic_id   BIGINT,
        reason      TEXT,
        clin_info   TEXT,
        urgency     VARCHAR(20),
        pref_days   INTEGER,
        status      VARCHAR(20),
        mkch_code   VARCHAR(20)
    ) ON COMMIT DROP;

    INSERT INTO tmp_demo_referrals VALUES
        (1,  1, e_dr1_id, et_hba1c_id, c_lab_id,
            'DEMO-REF-01: Kontrola dlhodobej kompenzácie diabetu (HbA1c) a lipidov.',
            'Pacient na kombinovanej liečbe hypertenzie a DM2, kontrola pred ďalšou návštevou.',
            'PLANNED', 7, 'CREATED', 'E11.90'),
        (3,  2, e_dr3_id, et_spiro_id, c_pulmo_id,
            'DEMO-REF-02: Kontrolná spirometria s bronchodilatačným testom.',
            'Sezónne zhoršenie dýchavice u astmatičky, overenie odpovede na liečbu.',
            'FAST', 5, 'CREATED', 'J45.0'),
        (4,  3, e_dr2_id, et_echo_id,  c_cardio_id,
            'DEMO-REF-03: Transtorakálne echokardiografické vyšetrenie srdca.',
            'Námahová stenokardia u pacienta s ICHS, vylúčenie poruchy kinetiky ĽK.',
            'URGENT', 2, 'CREATED', 'I25.10'),
        (5,  4, e_dr1_id, et_tsh_id,   c_lab_id,
            'DEMO-REF-04: Kontrolný odber TSH a voľného tyroxínu fT4.',
            'Únava pri substitučnej liečbe levotyroxínom, overenie správnej dávky.',
            'PLANNED', 10, 'COMPLETED', 'E03.9'),
        (9,  8, e_dr2_id, et_ekg_id,   c_cardio_id,
            'DEMO-REF-05: 24-hodinové Holterovo monitorovanie EKG.',
            'Opakované epizódy palpitácií a kolísavého TK, vylúčenie paroxyzmálnej arytmie.',
            'FAST', 4, 'CREATED', 'I10.90'),
        (11, 10, e_dr3_id, et_cbc_id,  c_lab_id,
            'DEMO-REF-06: Kontrolný krvný obraz a zápalové parametre CRP.',
            'Stav po prekonanej komunitnej pneumónii, overenie ústupu zápalu.',
            'PLANNED', 6, 'CANCELLED', 'J18.9');

    FOR r IN SELECT * FROM tmp_demo_referrals LOOP
        SELECT id INTO v_ref_id
        FROM referral
        WHERE examination_id = ex_id[r.exam_idx]
          AND reason = r.reason
        LIMIT 1;

        IF v_ref_id IS NULL THEN
            INSERT INTO referral (
                examination_id, patient_id, requesting_doctor_id,
                examination_type_id, target_clinic_id,
                reason, clinical_information, urgency, preferred_date, status, created_at
            )
            VALUES (
                ex_id[r.exam_idx], p_id[r.pat_idx], r.doc_id,
                r.type_id, r.clinic_id,
                r.reason, r.clin_info, r.urgency, CURRENT_DATE + r.pref_days, r.status,
                NOW() - INTERVAL '2 days'
            )
            RETURNING id INTO v_ref_id;
        END IF;

        IF v_diag_count > 0 THEN
            SELECT id INTO v_diag_id FROM diagnosis WHERE code = r.mkch_code AND selectable = TRUE LIMIT 1;
            IF v_diag_id IS NOT NULL THEN
                INSERT INTO referral_diagnosis (referral_id, diagnosis_id)
                VALUES (v_ref_id, v_diag_id)
                ON CONFLICT DO NOTHING;
            END IF;
        END IF;
    END LOOP;

    -- -------------------------------------------------------------------------
    -- 9. Ukážkové auditné záznamy (audit_log)
    -- -------------------------------------------------------------------------
    IF NOT EXISTS (SELECT 1 FROM audit_log WHERE description LIKE 'DEMO-AUDIT:%') THEN
        INSERT INTO audit_log (user_id, target_user_id, action, description, entity_type, entity_id, success, created_at)
        VALUES
            (u_admin_id, u_dr1_id,   'ACCOUNT_CREATE',         'DEMO-AUDIT: Vytvorenie účtu lekára dr.kovacova',                 'app_user',       u_dr1_id,  TRUE,  NOW() - INTERVAL '20 days'),
            (u_admin_id, u_pharm_id, 'ACCOUNT_CREATE',         'DEMO-AUDIT: Vytvorenie účtu lekárnika lekarnik.demo',            'app_user',       u_pharm_id,TRUE,  NOW() - INTERVAL '19 days'),
            (u_dr1_id,   NULL,       'LOGIN_SUCCESS',          'DEMO-AUDIT: Úspešné prihlásenie používateľa dr.kovacova',        'app_user',       u_dr1_id,  TRUE,  NOW() - INTERVAL '18 days'),
            (u_recep_id, NULL,       'PATIENT_CREATE',         'DEMO-AUDIT: Zaevidovanie nového pacienta Jozef Horváth',         'patient',        p_id[1],   TRUE,  NOW() - INTERVAL '18 days'),
            (u_dr1_id,   NULL,       'PATIENT_RECORD_VIEW',    'DEMO-AUDIT: Otvorenie zdravotnej karty KAR-DEMO-001',            'patient_record', rec_id[1], TRUE,  NOW() - INTERVAL '18 days'),
            (u_dr1_id,   NULL,       'EXAMINATION_CREATE',     'DEMO-AUDIT: Zapísanie vyšetrenia hypertenzie a DM 2. typu',      'examination',    ex_id[1],  TRUE,  NOW() - INTERVAL '18 days'),
            (u_dr1_id,   NULL,       'EXAMINATION_UPDATE',     'DEMO-AUDIT: Uzavretie záznamu vyšetrenia (status CLOSED)',       'examination',    ex_id[1],  TRUE,  NOW() - INTERVAL '18 days'),
            (u_dr3_id,   NULL,       'EXAMINATION_CREATE',     'DEMO-AUDIT: Pneumologické vyšetrenie pacientky Eva Mrázová',     'examination',    ex_id[3],  TRUE,  NOW() - INTERVAL '14 days'),
            (u_dr2_id,   NULL,       'PATIENT_RECORD_VIEW',    'DEMO-AUDIT: Otvorenie zdravotnej karty KAR-DEMO-003',            'patient_record', rec_id[3], TRUE,  NOW() - INTERVAL '10 days'),
            (u_dr2_id,   NULL,       'EXAMINATION_CREATE',     'DEMO-AUDIT: Kardiologické vyšetrenie pacienta Milan Tóth',       'examination',    ex_id[4],  TRUE,  NOW() - INTERVAL '10 days'),
            (u_dr2_id,   NULL,       'REFERRAL_CREATE',        'DEMO-AUDIT: Vystavenie urgentnej žiadanky na ECHO vyšetrenie',   'referral',       NULL,      TRUE,  NOW() - INTERVAL '9 days'),
            (u_nurse1_id,NULL,       'EXAMINATION_VIEW',       'DEMO-AUDIT: Zobrazenie zoznamu vyšetrení ambulancie',            'examination',    ex_id[2],  TRUE,  NOW() - INTERVAL '2 days'),
            (NULL,       u_admin_id, 'LOGIN_FAILED',           'DEMO-AUDIT: Neúspešný pokus o prihlásenie (nesprávne heslo)',    'app_user',       u_admin_id,FALSE, NOW() - INTERVAL '2 days'),
            (u_pat1_id,  NULL,       'LOGIN_SUCCESS',          'DEMO-AUDIT: Prihlásenie pacienta pacient.horvath do portálu',    'app_user',       u_pat1_id, TRUE,  NOW() - INTERVAL '1 day'),
            (u_dr1_id,   NULL,       'REFERRAL_STATUS_CHANGE', 'DEMO-AUDIT: Označenie laboratórnej žiadanky ako COMPLETED',      'referral',       NULL,      TRUE,  NOW() - INTERVAL '1 day');
    END IF;

    RAISE NOTICE 'Ukážkové dáta NIS boli úspešne vygenerované (idempotentne).';
END $$;

COMMIT;
