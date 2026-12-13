-- =============================================================================
-- NIS (Nemocničný informačný systém – tím styriapluspes)
-- Rozšírený idempotentný skript na vygenerovanie fiktívnych ukážkových dát
-- =============================================================================
-- UPOZORNENIE (GDPR): Všetky údaje sú 100 % fiktívne (testovanie a obhajoba).
--
-- AUTOMATICKÉ SPUSTENIE:
--   Pri štarte Spring Boot backendu s SEED_ENABLED=true spúšťa tento skript
--   automaticky trieda SampleDataInitializer (@Order(10)) po importe MKCH-10
--   a ŠÚKL/ATC katalógov. Skript možno bezpečne spúšťať aj ručne cez psql.
--
-- HESLO PRE VŠETKY DEMO ÚČTY VYTVORENÉ TÝMTO SKRIPTOM: Demo123!
-- (Predvolené účty z DataInitializer si zachovávajú svoje heslá:
--  admin/Admin123!, doctor/Doctor123!, nurse/Nurse123!,
--  receptionist/Receptionist123!, pharmacist/Pharmacist123!, patient/Patient123!)
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;

INSERT INTO role (name)
VALUES
    ('ADMIN'),
    ('DOCTOR'),
    ('NURSE'),
    ('RECEPTIONIST'),
    ('PATIENT'),
    ('PHARMACIST')
ON CONFLICT (name) DO NOTHING;

DO $$
DECLARE
    -- Ambulancie / oddelenia
    c_general_id    BIGINT;
    c_cardio_id     BIGINT;
    c_pulmo_id      BIGINT;
    c_neuro_id      BIGINT;
    c_lab_id        BIGINT;
    c_pharmacy_id   BIGINT;

    -- Predvolené účty z DataInitializer (ak existujú – naplníme ich bohatými dátami!)
    u_def_admin     BIGINT;
    u_def_doctor    BIGINT;
    u_def_nurse     BIGINT;
    u_def_recep     BIGINT;
    u_def_pharm     BIGINT;
    u_def_patient   BIGINT;
    e_def_doctor    BIGINT;
    p_def_patient   BIGINT;
    rec_def_patient BIGINT;

    -- Demo účty personálu
    u_admin_id      BIGINT;
    u_dr1_id        BIGINT;
    u_dr2_id        BIGINT;
    u_dr3_id        BIGINT;
    u_dr4_id        BIGINT;
    u_dr_inact_id   BIGINT;
    u_nurse1_id     BIGINT;
    u_nurse2_id     BIGINT;
    u_recep_id      BIGINT;
    u_pharm_id      BIGINT;
    u_pat1_id       BIGINT;

    -- Zamestnanci (employee.id)
    e_dr1_id        BIGINT;
    e_dr2_id        BIGINT;
    e_dr3_id        BIGINT;
    e_dr4_id        BIGINT;
    e_nurse1_id     BIGINT;
    e_nurse2_id     BIGINT;
    e_recep_id      BIGINT;
    e_pharm_id      BIGINT;

    -- Polia pre 22 demo pacientov + 1 predvoleného pacienta (index 23 = default patient ak existuje)
    p_id            BIGINT[];
    rec_id          BIGINT[];
    ex_id           BIGINT[];

    -- Typy žiadaniek
    et_echo_id      BIGINT;
    et_ekg_id       BIGINT;
    et_spiro_id     BIGINT;
    et_eeg_id       BIGINT;
    et_emg_id       BIGINT;
    et_cbc_id       BIGINT;
    et_hba1c_id     BIGINT;
    et_tsh_id       BIGINT;
    et_crp_id       BIGINT;
    et_urine_id     BIGINT;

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
    v_target_rec    BIGINT;
    v_target_pat    BIGINT;
    v_target_doc    BIGINT;
    v_start_ts      TIMESTAMPTZ;
    v_end_ts        TIMESTAMPTZ;
    r               RECORD;
    i               INTEGER;
BEGIN
    v_demo_hash := crypt('Demo123!', gen_salt('bf', 10));

    -- -------------------------------------------------------------------------
    -- 1. Ambulancie a oddelenia (6 pracovísk)
    -- -------------------------------------------------------------------------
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

    SELECT id INTO c_neuro_id FROM clinic WHERE name = 'Neurologická ambulancia' LIMIT 1;
    IF c_neuro_id IS NULL THEN
        INSERT INTO clinic (name, specialty, address)
        VALUES ('Neurologická ambulancia', 'Neurológia', 'Nemocničná 5, 010 01 Žilina')
        RETURNING id INTO c_neuro_id;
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
    -- 2. Načítanie predvolených účtov z DataInitializer (doctor, patient, ...)
    -- -------------------------------------------------------------------------
    SELECT id INTO u_def_admin FROM app_user WHERE username = 'admin';
    SELECT id INTO u_def_doctor FROM app_user WHERE username = 'doctor';
    SELECT id INTO u_def_nurse FROM app_user WHERE username = 'nurse';
    SELECT id INTO u_def_recep FROM app_user WHERE username = 'receptionist';
    SELECT id INTO u_def_pharm FROM app_user WHERE username = 'pharmacist';
    SELECT id INTO u_def_patient FROM app_user WHERE username = 'patient';

    IF u_def_doctor IS NOT NULL THEN
        SELECT e.id INTO e_def_doctor
        FROM employee e JOIN app_user u ON u.person_id = e.person_id
        WHERE u.id = u_def_doctor;
    END IF;

    IF u_def_patient IS NOT NULL THEN
        SELECT p.id, pr.id INTO p_def_patient, rec_def_patient
        FROM patient p
        JOIN app_user u ON u.person_id = p.person_id
        JOIN patient_record pr ON pr.patient_id = p.id
        WHERE u.id = u_def_patient;
    END IF;

    -- -------------------------------------------------------------------------
    -- 3. Demo účty personálu (vrátane 1 deaktivovaného účtu pre filter Admina)
    -- -------------------------------------------------------------------------
    -- ADMIN
    SELECT id INTO u_admin_id FROM app_user WHERE username = 'admin.demo';
    IF u_admin_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'ADMIN';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Marek', 'Kováčik', '800211/0901', DATE '1980-02-11', 'marek.kovacik@nis-demo.sk', '+421901100001', 'Vysokoškolákov 4, 010 08 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'admin.demo', v_demo_hash, TRUE) RETURNING id INTO u_admin_id;
    END IF;

    -- DOCTOR 1: dr.kovacova (Interná)
    SELECT id, person_id INTO u_dr1_id, v_person_id FROM app_user WHERE username = 'dr.kovacova';
    IF u_dr1_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Zuzana', 'Kováčová', '795618/0902', DATE '1979-06-18', 'zuzana.kovacova@nis-demo.sk', '+421901100002', 'Hliny VII 14, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'dr.kovacova', v_demo_hash, TRUE) RETURNING id INTO u_dr1_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_general_id, 'Internista – primár') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_dr1_id FROM employee WHERE person_id = v_person_id;

    -- DOCTOR 2: dr.benko (Kardiológia)
    SELECT id, person_id INTO u_dr2_id, v_person_id FROM app_user WHERE username = 'dr.benko';
    IF u_dr2_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Martin', 'Benko', '750924/0903', DATE '1975-09-24', 'martin.benko@nis-demo.sk', '+421901100003', 'Solinky 22, 010 08 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'dr.benko', v_demo_hash, TRUE) RETURNING id INTO u_dr2_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_cardio_id, 'Kardiológ') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_dr2_id FROM employee WHERE person_id = v_person_id;

    -- DOCTOR 3: dr.vargova (Pľúcne)
    SELECT id, person_id INTO u_dr3_id, v_person_id FROM app_user WHERE username = 'dr.vargova';
    IF u_dr3_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Elena', 'Vargová', '835305/0904', DATE '1983-03-05', 'elena.vargova@nis-demo.sk', '+421901100004', 'Vlčince II 8, 010 08 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'dr.vargova', v_demo_hash, TRUE) RETURNING id INTO u_dr3_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_pulmo_id, 'Pneumológ a alergiológ') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_dr3_id FROM employee WHERE person_id = v_person_id;

    -- DOCTOR 4: dr.novak (Neurológia)
    SELECT id, person_id INTO u_dr4_id, v_person_id FROM app_user WHERE username = 'dr.novak';
    IF u_dr4_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Pavol', 'Novotný', '771108/0909', DATE '1977-11-08', 'pavol.novotny@nis-demo.sk', '+421901100009', 'Hliny VI 9, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'dr.novak', v_demo_hash, TRUE) RETURNING id INTO u_dr4_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_neuro_id, 'Neurológ') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_dr4_id FROM employee WHERE person_id = v_person_id;

    -- DEAKTIVOVANÝ ÚČET (pre ukážku filtra stavu účtov v administrácii)
    SELECT id INTO u_dr_inact_id FROM app_user WHERE username = 'byvaly.lekar';
    IF u_dr_inact_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'DOCTOR';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Štefan', 'Bartoš', '610402/0910', DATE '1961-04-02', 'stefan.bartos@nis-demo.sk', '+421901100010', 'Predmestská 45, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'byvaly.lekar', v_demo_hash, FALSE) RETURNING id INTO u_dr_inact_id;
    END IF;

    -- NURSE 1, NURSE 2, RECEPTIONIST, PHARMACIST
    SELECT id, person_id INTO u_nurse1_id, v_person_id FROM app_user WHERE username = 'sestra.nova';
    IF u_nurse1_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'NURSE';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Lucia', 'Novotná', '885814/0905', DATE '1988-08-14', 'lucia.novotna@nis-demo.sk', '+421901100005', 'Bôrik 17, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'sestra.nova', v_demo_hash, TRUE) RETURNING id INTO u_nurse1_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_general_id, 'Zdravotná sestra') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_nurse1_id FROM employee WHERE person_id = v_person_id;

    SELECT id, person_id INTO u_nurse2_id, v_person_id FROM app_user WHERE username = 'sestra.kralova';
    IF u_nurse2_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'NURSE';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Katarína', 'Králová', '905421/0906', DATE '1990-04-21', 'katarina.kralova@nis-demo.sk', '+421901100006', 'Hájik 31, 010 15 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'sestra.kralova', v_demo_hash, TRUE) RETURNING id INTO u_nurse2_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_cardio_id, 'Kardiologická sestra') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_nurse2_id FROM employee WHERE person_id = v_person_id;

    SELECT id, person_id INTO u_recep_id, v_person_id FROM app_user WHERE username = 'recepcia.demo';
    IF u_recep_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'RECEPTIONIST';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Jana', 'Hudáková', '925711/0907', DATE '1992-07-11', 'jana.hudakova@nis-demo.sk', '+421901100007', 'Národná 19, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'recepcia.demo', v_demo_hash, TRUE) RETURNING id INTO u_recep_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_general_id, 'Recepčná') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_recep_id FROM employee WHERE person_id = v_person_id;

    SELECT id, person_id INTO u_pharm_id, v_person_id FROM app_user WHERE username = 'lekarnik.demo';
    IF u_pharm_id IS NULL THEN
        SELECT id INTO v_role_id FROM role WHERE name = 'PHARMACIST';
        INSERT INTO person (first_name, last_name, personal_number, birth_date, email, phone, address)
        VALUES ('Tomáš', 'Šimko', '860129/0908', DATE '1986-01-29', 'tomas.simko@nis-demo.sk', '+421901100008', 'Komenského 5, 010 01 Žilina')
        ON CONFLICT (personal_number) DO UPDATE SET email = EXCLUDED.email RETURNING id INTO v_person_id;
        INSERT INTO app_user (person_id, role_id, username, password_hash, enabled)
        VALUES (v_person_id, v_role_id, 'lekarnik.demo', v_demo_hash, TRUE) RETURNING id INTO u_pharm_id;
    END IF;
    INSERT INTO employee (person_id, clinic_id, position) VALUES (v_person_id, c_pharmacy_id, 'Vedúci lekárnik') ON CONFLICT (person_id) DO NOTHING;
    SELECT id INTO e_pharm_id FROM employee WHERE person_id = v_person_id;

    -- Ak neexistuje predvolený doctor (napr. pri manuálnom spustení bez DataInitializer), použijeme dr.kovacova
    IF e_def_doctor IS NULL THEN
        e_def_doctor := e_dr1_id;
        u_def_doctor := u_dr1_id;
    END IF;
    IF u_def_admin IS NULL THEN u_def_admin := u_admin_id; END IF;
    IF u_def_nurse IS NULL THEN u_def_nurse := u_nurse1_id; END IF;
    IF u_def_recep IS NULL THEN u_def_recep := u_recep_id; END IF;
    IF u_def_pharm IS NULL THEN u_def_pharm := u_pharm_id; END IF;

    -- -------------------------------------------------------------------------
    -- 4. 22 fiktívnych pacientov + zdravotné karty (spolu s DataInitializer 25+)
    -- -------------------------------------------------------------------------
    p_id   := ARRAY[]::BIGINT[];
    rec_id := ARRAY[]::BIGINT[];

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
        (1,  'Jozef',     'Horváth',      '680415/0911', DATE '1968-04-15', 'jozef.horvath@demo-mail.sk',     '+421902200001', 'Kysucká 12, 010 01 Žilina',         'VšZP',   'Penicilín (kožná vyrážka)',                  'KAR-DEMO-001', 'Sledovaný pre artériovú hypertenziu a DM 2. typu.',              e_def_doctor, 'pacient.horvath'),
        (2,  'Eva',       'Mrázová',      '745922/0912', DATE '1974-09-22', 'eva.mrazova@demo-mail.sk',       '+421902200002', 'Hlinská 28, 010 01 Žilina',         'Dôvera', 'Peľ tráv, roztoče, mačacia srsť',            'KAR-DEMO-002', 'Alergická bronchiálna astma, pravidelná spirometria.',           e_dr3_id,     'pacient.mrazova'),
        (3,  'Milan',     'Tóth',         '620803/0913', DATE '1962-08-03', 'milan.toth@demo-mail.sk',        '+421902200003', 'Rajecká 7, 010 01 Žilina',          'Union',  'Kyselina acetylsalicylová (bronchospazmus)', 'KAR-DEMO-003', 'Ischemická choroba srdca, kardiologická dispenzarizácia.',       e_dr2_id,     'pacient.toth'),
        (4,  'Petra',     'Kráľová',      '915217/0914', DATE '1991-02-17', 'petra.kralova@demo-mail.sk',     '+421902200004', 'Bulvár 44, 010 01 Žilina',          'VšZP',   'Bez známych alergií',                        'KAR-DEMO-004', 'Sledovaná pre migrény a hypotyreózu.',                           e_def_doctor, 'pacient.kral'),
        (5,  'Vladimír',  'Baláž',        '591109/0915', DATE '1959-11-09', 'vladimir.balaz@demo-mail.sk',    '+421902200005', 'Bytčická 16, 010 01 Žilina',        'VšZP',   'Sulfónamidy',                                'KAR-DEMO-005', 'Hypertenzia a refluxová choroba pažeráka.',                      e_dr1_id,     'pacient.balaz'),
        (6,  'Monika',    'Szabóová',     '865730/0916', DATE '1986-07-30', 'monika.szaboova@demo-mail.sk',   '+421902200006', 'Mariánske námestie 9, 010 01 Žilina','Dôvera','Ibuprofén (žihľavka)',                       'KAR-DEMO-006', 'Opakované infekcie horných dýchacích ciest.',                    e_def_doctor, 'pacient.szabo'),
        (7,  'Rastislav', 'Lukáč',        '710319/0917', DATE '1971-03-19', 'rastislav.lukac@demo-mail.sk',   '+421902200007', 'Považská 33, 010 01 Žilina',        'Union',  'Bez známych alergií',                        'KAR-DEMO-007', 'Kompenzovaný diabetes mellitus 2. typu.',                        e_dr1_id,     NULL),
        (8,  'Zdenka',    'Vargová',      '655612/0918', DATE '1965-06-12', 'zdenka.vargova@demo-mail.sk',    '+421902200008', 'Rosinská 11, 010 08 Žilina',        'VšZP',   'Jódové kontrastné látky',                    'KAR-DEMO-008', 'Kardiologická pacientka s hypertenziou a paroxyzmálnou FP.',     e_dr2_id,     NULL),
        (9,  'Jakub',     'Kučera',       '950825/0919', DATE '1995-08-25', 'jakub.kucera@demo-mail.sk',      '+421902200009', 'Tajovského 2, 010 08 Žilina',       'Dôvera', 'Amoxicilín (alergický exantém)',             'KAR-DEMO-009', 'Úzkostné epizódy a recidivujúca bronchitída.',                   e_dr3_id,     NULL),
        (10, 'Helena',    'Poláková',     '545128/0920', DATE '1954-01-28', 'helena.polakova@demo-mail.sk',   '+421902200010', 'Veľká okružná 51, 010 01 Žilina',   'VšZP',   'Bez známych alergií',                        'KAR-DEMO-010', 'Stav po prekonanej pneumónii, kontrolná dispenzarizácia.',       e_dr3_id,     NULL),
        (11, 'Lukáš',     'Kováč',        '890712/0921', DATE '1989-07-12', 'lukas.kovac@demo-mail.sk',       '+421902200011', 'Hálkova 6, 010 01 Žilina',          'VšZP',   'Latex',                                      'KAR-DEMO-011', 'Chronické bolesti krčnej a driekovej chrbtice.',                 e_dr4_id,     NULL),
        (12, 'Simona',    'Urbanová',     '935504/0922', DATE '1993-05-04', 'simona.urbanova@demo-mail.sk',   '+421902200012', 'Štúrova 18, 010 01 Žilina',         'Dôvera', 'Peľ brezy, lieskové orechy',                 'KAR-DEMO-012', 'Sezónna alergická rinitída a opakované infekcie močových ciest.',e_def_doctor, NULL),
        (13, 'Miroslav',  'Farkaš',       '570219/0923', DATE '1957-02-19', 'miroslav.farkas@demo-mail.sk',   '+421902200013', 'Košická 3, 010 01 Žilina',          'VšZP',   'Bez známych alergií',                        'KAR-DEMO-013', 'Hypercholesterolémia a artériová hypertenzia.',                  e_dr2_id,     NULL),
        (14, 'Daniela',   'Šimková',      '816009/0924', DATE '1981-10-09', 'daniela.simkova@demo-mail.sk',   '+421902200014', 'Matice slovenskej 15, 010 08 Žilina','Union', 'Kodeín (nevoľnosť)',                         'KAR-DEMO-014', 'Migréna s aurou, sledovaná v neurologickej ambulancii.',         e_dr4_id,     NULL),
        (15, 'Ondrej',    'Molnár',       '640928/0925', DATE '1964-09-28', 'ondrej.molnar@demo-mail.sk',     '+421902200015', 'Obvodová 40, 010 08 Žilina',        'VšZP',   'Bez známych alergií',                        'KAR-DEMO-015', 'Gonartróza obojstranná, dlhodobá analgetická liečba.',           e_def_doctor, NULL),
        (16, 'Veronika',  'Hrušková',     '975311/0926', DATE '1997-03-11', 'veronika.hruskova@demo-mail.sk', '+421902200016', 'Jarná 21, 010 01 Žilina',           'Dôvera', 'Niklové zliatiny, cefalosporíny',            'KAR-DEMO-016', 'Atopická dermatitída a akútna tonzilitída.',                     e_dr1_id,     NULL),
        (17, 'Stanislav', 'Gábor',        '510607/0927', DATE '1951-06-07', 'stanislav.gabor@demo-mail.sk',   '+421902200017', 'Pietna 8, 010 01 Žilina',           'VšZP',   'Bez známych alergií',                        'KAR-DEMO-017', 'Diabetes mellitus 2. typu s potrebou úpravy liečby.',            e_def_doctor, NULL),
        (18, 'Iveta',     'Mészárosová',  '725816/0928', DATE '1972-08-16', 'iveta.meszarosova@demo-mail.sk', '+421902200018', 'Na stanicu 12, 010 09 Žilina',      'Union',  'Laktóza',                                    'KAR-DEMO-018', 'Akútna gastritída a chronická hypotyreóza.',                     e_dr1_id,     NULL),
        (19, 'Filip',     'Juhász',       '990123/0929', DATE '1999-01-23', 'filip.juhasz@demo-mail.sk',      '+421902200019', 'Vysokoškolákov 32, 010 08 Žilina',  'Dôvera', 'Roztoče',                                    'KAR-DEMO-019', 'Športovec – preventívne prehliadky a alergická konjunktivitída.',e_def_doctor, NULL),
        (20, 'Alena',     'Kollárová',    '605403/0930', DATE '1960-04-03', 'alena.kollarova@demo-mail.sk',   '+421902200020', 'Oravská 5, 010 01 Žilina',          'VšZP',   'Diklofenak (kožný exantém)',                 'KAR-DEMO-020', 'Kardiologická dispenzarizácia pre arytmiu.',                     e_dr2_id,     NULL),
        (21, 'Michal',    'Oravec',       '840514/0931', DATE '1984-05-14', 'michal.oravec@demo-mail.sk',     '+421902200021', 'Závodská cesta 27, 010 01 Žilina',  'Union',  'Bez známych alergií',                        'KAR-DEMO-021', 'Závraty a bolesti hlavy, v sledovaní neurológa.',                e_dr4_id,     NULL),
        (22, 'Jarmila',   'Šťastná',      '495919/0932', DATE '1949-09-19', 'jarmila.stastna@demo-mail.sk',   '+421902200022', 'Kvačalova 14, 010 04 Žilina',       'VšZP',   'Penicilín, jód',                             'KAR-DEMO-022', 'Polymorbídna pacientka – hypertenzia, osteoporóza, astma.',      e_def_doctor, NULL);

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
            VALUES (v_patient_id, r.record_number, NOW() - make_interval(days => 40 + r.idx * 5), r.record_note)
            RETURNING id INTO v_record_id;
        END IF;

        p_id   := array_append(p_id, v_patient_id);
        rec_id := array_append(rec_id, v_record_id);
    END LOOP;

    -- Index 23 = predvolený pacient z DataInitializer (Peter Novák), ak existuje; inak fallback na pacienta 1
    IF p_def_patient IS NOT NULL THEN
        p_id   := array_append(p_id, p_def_patient);
        rec_id := array_append(rec_id, rec_def_patient);
    ELSE
        p_id   := array_append(p_id, p_id[1]);
        rec_id := array_append(rec_id, rec_id[1]);
    END IF;

    SELECT id INTO u_pat1_id FROM app_user WHERE username = 'pacient.horvath';

    -- -------------------------------------------------------------------------
    -- 5. 32 klinických vyšetrení + väzby na reálne MKCH-10 diagnózy
    --    (vrátane 12 vyšetrení pre predvoleného 'doctor' a 4 pre 'patient')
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
        -- Vyšetrenia priamo pre predvoleného pacienta (idx 23 = Peter Novák) u predvoleného lekára (doctor)
        (1,  23, e_def_doctor, 28,
            'Preventívna interná prehliadka a kontrola krvného tlaku (DEMO-EX-01).',
            'TK 144/88 mmHg, P 74/min, TT 36,6 °C, SpO2 99 %. Dýchanie čisté, akcia srdca pravidelná bez šelestov. Zahájená antihypertenzívna liečba, odporúčaný laboratórny skríning.',
            'CLOSED', ARRAY['I10.00', 'E78.0']),
        (2,  23, e_def_doctor, 14,
            'Akútny zápal horných dýchacích ciest, kašeľ a teplota 38,0 °C (DEMO-EX-02).',
            'TK 132/82 mmHg, P 84/min, TT 37,9 °C. Hltan výrazne prekrvený, bez povlakov. Pozor: alergia na penicilín – nasadená alternatívna liečba bez beta-laktámov.',
            'CLOSED', ARRAY['J06.0', 'R07.0']),
        (3,  23, e_def_doctor, 5,
            'Kontrola po prekonanej infekcii HDC a vyhodnotenie krvného obrazu (DEMO-EX-03).',
            'Subjektívne zlepšenie, afebrilný, CRP v norme (3,2 mg/l), TK 134/84 mmHg. Odporúčané kardiologické vyšetrenie pri občasnej dýchavici pri námahe.',
            'CLOSED', ARRAY['I10.00']),
        (4,  23, e_def_doctor, 1,
            'Prebiehajúce kontrolné vyšetrenie – úprava dávkovania antihypertenzív (DEMO-EX-04).',
            'Domáce merania TK 130–142/85 mmHg, bez opuchov DK, tolerancia liečby výborná. Čaká sa na doplnenie výsledkov lipidogramu pred uzavretím.',
            'OPEN', ARRAY['I10.00', 'E78.0']),

        -- Ďalšie vyšetrenia u predvoleného lekára (doctor) aj špecialistov
        (5,  1, e_def_doctor, 20,
            'Plánovaná kontrola artériovej hypertenzie a glykémie (DEMO-EX-05).',
            'TK 148/92 mmHg, P 76/min, afebrilný, bez opuchov DK. Upravená antihypertenzívna liečba, odporúčaný odber HbA1c.',
            'CLOSED', ARRAY['I10.00', 'E11.90']),
        (6,  1, e_def_doctor, 2,
            'Akútne bolesti hrdla a subfebrility 37,8 °C trvajúce 2 dni (DEMO-EX-06).',
            'Hltan hyperemický bez povlakov, uzliny nehmatné, dýchanie čisté vezikulárne. Alergia na penicilín zohľadnená.',
            'OPEN', ARRAY['J06.0']),
        (7,  2, e_dr3_id, 16,
            'Kontrolné pneumologické vyšetrenie pri sezónnom zhoršení dýchavice (DEMO-EX-07).',
            'SpO2 97 %, ojedinelé exspiračné piskoty bazálne, bez cyanózy. Indikovaná kontrolná spirometria a úprava inhalačnej liečby.',
            'CLOSED', ARRAY['J45.0']),
        (8,  3, e_dr2_id, 13,
            'Kardiologická kontrola – tlak na hrudníku pri rýchlej chôdzi (DEMO-EX-08).',
            'TK 138/84 mmHg, EKG sínusový rytmus 68/min bez akútnych ischemických zmien. Indikované echokardiografické vyšetrenie.',
            'CLOSED', ARRAY['I25.10', 'I10.00']),
        (9,  4, e_def_doctor, 12,
            'Opakované jednostranné bolesti hlavy s fotofóbiou a únava (DEMO-EX-09).',
            'Neurologický skríning bez ložiskového nálezu, TK 118/74 mmHg. Indikovaný odber TSH/fT4 pre kontrolu substitučnej liečby.',
            'CLOSED', ARRAY['G43.9', 'E03.9']),
        (10, 5, e_dr1_id, 11,
            'Pálenie záhy po jedle, zvýšené ranné hodnoty tlaku (DEMO-EX-10).',
            'Brucho mäkké, priehmatné, mierna citlivosť v epigastriu. TK 152/94 mmHg. Odporúčané režimové opatrenia a PPI terapia.',
            'CLOSED', ARRAY['K21.0', 'I10.00']),
        (11, 6, e_def_doctor, 6,
            'Akútny kašeľ, nádcha a zvýšená teplota 38,1 °C (DEMO-EX-11).',
            'Farynx začervenaný, pľúca posluchovo bez vedľajších fenoménov. Alergia na ibuprofén – odporúčaný paracetamol.',
            'CLOSED', ARRAY['J06.9']),
        (12, 7, e_dr1_id, 9,
            'Dispenzárna kontrola diabetes mellitus 2. typu (DEMO-EX-12).',
            'Hmotnosť stabilná, glykémia nalačno 6,4 mmol/l, nohy bez trofických zmien. Pokračovať v doterajšej perorálnej liečbe.',
            'CLOSED', ARRAY['E11.90']),
        (13, 8, e_dr2_id, 4,
            'Palpitácie a kolísavý krvný tlak v poslednom týždni (DEMO-EX-13).',
            'TK 156/90 mmHg, akcia srdca nepravidelná 92/min, bez šelestov. Indikovaný 24-hodinový EKG Holter pre podozrenie na FP.',
            'OPEN', ARRAY['I48.0', 'I10.90']),
        (14, 9, e_dr3_id, 8,
            'Pocit zvierania na hrudníku a úzkosť pri pracovnom strese (DEMO-EX-14).',
            'Posluchový nález na pľúcach fyziologický, SpO2 99 %, TK 126/80 mmHg. Odporúčané dychové cvičenia a terapia SSRI.',
            'CLOSED', ARRAY['F41.1']),
        (15, 10, e_dr3_id, 15,
            'Kontrola po ambulantnej liečbe zápalu pľúc (DEMO-EX-15).',
            'Subjektívne výrazné zlepšenie, bez teplôt, posluchovo zbytkové oslabené dýchanie vpravo bazálne. Kontrolný krvný obraz a CRP.',
            'CLOSED', ARRAY['J18.9']),
        (16, 11, e_dr4_id, 10,
            'Chronické bolesti krčnej chrbtice s vyžarovaním do pravého ramena (DEMO-EX-16).',
            'Obmedzená rotácia C chrbtice, paravertebrálny spazmus, bez motorického deficitu HK. Indikované EMG a rehabilitácia.',
            'CLOSED', ARRAY['M54.00']),
        (17, 12, e_def_doctor, 7,
            'Dysúria a časté močenie bez horúčky trvajúce 2 dni (DEMO-EX-17).',
            'Tapottement negatívny obojstranne, moč chemicky pozitívne leukocyty a nitrity. Nasadená cielená liečba a kultivácia moču.',
            'CLOSED', ARRAY['N39.0']),
        (18, 13, e_dr2_id, 17,
            'Kontrolný lipidogram a hodnotenie kardiovaskulárneho rizika (DEMO-EX-18).',
            'Celkový cholesterol 6,8 mmol/l, LDL 4,2 mmol/l, TK 146/88 mmHg. Navýšená dávka statínu, diétne odporúčania.',
            'CLOSED', ARRAY['E78.0', 'I10.00']),
        (19, 14, e_dr4_id, 6,
            'Zhoršenie frekvencie migrenóznych záchvatov (4x mesačne) (DEMO-EX-19).',
            'Neurologický nález v norme, bez meningeálnych príznakov. Indikovaný triptán pri akútnom záchvate a vedenie denníka bolestí.',
            'CLOSED', ARRAY['G43.9', 'R51']),
        (20, 15, e_def_doctor, 11,
            'Bolesti oboch kolenných kĺbov pri chôdzi po schodoch (DEMO-EX-20).',
            'Krepitácie v oboch kolenách, mierny opuch bez výpotku, rozsah pohybu mierne limitovaný. Odporúčaná chondroprotektívna liečba.',
            'CLOSED', ARRAY['M17.0']),
        (21, 16, e_dr1_id, 4,
            'Horúčka 38,6 °C, výrazná bolesť pri prehĺtaní, čapy na tonzilách (DEMO-EX-21).',
            'Tonzily zväčšené s belavými povlakmi, krčné uzliny zväčšené a bolestivé. Pozor: alergia na cefalosporíny.',
            'CLOSED', ARRAY['J03.0']),
        (22, 17, e_def_doctor, 3,
            'Dekompenzácia glykémií, zvýšený smäd a únava posledné 2 týždne (DEMO-EX-22).',
            'Glykémia náhodná 13,8 mmol/l, TK 150/90 mmHg. Upravená perorálna antidiabetická terapia, indikovaný urgentný odber HbA1c.',
            'OPEN', ARRAY['E11.91', 'I10.00']),
        (23, 18, e_dr1_id, 8,
            'Akútne bolesti žalúdka a nevoľnosť po diétnej chybe (DEMO-EX-23).',
            'Palpačná citlivosť v epigastriu bez peritoneálneho dráždenia, afebrilná. Nasadená šetriaca diéta a inhibítor protónovej pumpy.',
            'CLOSED', ARRAY['K29.0', 'E03.9']),
        (24, 19, e_def_doctor, 5,
            'Svrbenie a začervenanie očí počas peľovej sezóny (DEMO-EX-24).',
            'Spojivo mierne prekrvené obojstranne bez hnisavého sekrétu, bez poruchy zraku. Nasadené perorálne antihistaminikum.',
            'CLOSED', ARRAY['H10.0']),
        (25, 20, e_dr2_id, 2,
            'Kontrola po úprave antiarytmickej liečby – bez recidívy palpitácií (DEMO-EX-25).',
            'EKG sínusový rytmus 66/min, TK 128/78 mmHg. Subjektívne bez ťažkostí, pokračovať v zavedenej terapii.',
            'OPEN', ARRAY['I48.0']),
        (26, 21, e_dr4_id, 3,
            'Opakované polohové závraty a tinitus posledný mesiac (DEMO-EX-26).',
            'Romberg mierne neistý bez lateralizácie, bez nystagmu. Nasadený betahistín, plánované EEG vyšetrenie.',
            'OPEN', ARRAY['R51']),
        (27, 22, e_def_doctor, 1,
            'Kontrola polymorbídnej pacientky – hypertenzia, osteoporóza a astma (DEMO-EX-27).',
            'TK 142/84 mmHg, SpO2 96 %, bez akútneho zhoršenia dýchavice. Pozor na alergiu na penicilín a jód! Doplnený recept na dlhodobú liečbu.',
            'OPEN', ARRAY['I10.00', 'J45.0']),
        (28, 3, e_dr2_id, 1,
            'Kontrolné zhodnotenie lipidogramu a statínovej liečby (DEMO-EX-28).',
            'LDL cholesterol 2,3 mmol/l, liečbu toleruje dobre bez myalgií. Ponechať aktuálne dávkovanie statínu a betablokátora.',
            'OPEN', ARRAY['I25.10', 'E78.0']),
        (29, 2, e_dr3_id, 3,
            'Akútny dráždivý kašeľ s miernym zahlienením po prechladnutí (DEMO-EX-29).',
            'SpO2 98 %, ojedinelé vrzoty, TT 37,3 °C. Odporúčaná mukolytická a bronchodilatačná liečba, kontrola o týždeň.',
            'OPEN', ARRAY['J20.0', 'J45.0']),
        (30, 16, e_dr1_id, 19,
            'Zhoršenie ekzému na predlaktiach v zimnom období (DEMO-EX-30).',
            'Suché erytematózne ložiská v kubitálnych jamkách bez sekundárnej infekcie. Predpísané antihistaminikum a emolienciá.',
            'CLOSED', ARRAY['L20.0']);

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
    -- 6. Sklad lekárne (32 reálnych ŠÚKL liekov) + 18 receptov (ACTIVE/DISPENSED)
    -- -------------------------------------------------------------------------
    SELECT COUNT(*) INTO v_med_count FROM medication;

    IF v_med_count > 0 THEN
        -- Naskladnenie 32 bežných ŠÚKL liekov (mix dostatočných aj nízkych zásob pre realistický sklad)
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 85)  WHERE sukl_code = '91348'; -- PRESTARIUM A 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 70)  WHERE sukl_code = '34889'; -- Amlodipin 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 48)  WHERE sukl_code = '9057B'; -- Amlodipin/Valsartan
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 62)  WHERE sukl_code = '95215'; -- Ramipril 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 54)  WHERE sukl_code = '44174'; -- Losartan 50 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 65)  WHERE sukl_code = '94586'; -- Concor
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 42)  WHERE sukl_code = '8258C'; -- Bisoprolol 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 58)  WHERE sukl_code = '4263A'; -- Atorvastatin 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 46)  WHERE sukl_code = '30577'; -- Rosuvastatin 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 52)  WHERE sukl_code = '7900E'; -- Linagliptin/Metformin
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 44)  WHERE sukl_code = '91945'; -- Euthyrox 100 ug
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 110) WHERE sukl_code = '91212'; -- Ibalgin 200
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 95)  WHERE sukl_code = '62542'; -- NUROFEN 200 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 88)  WHERE sukl_code = '24856'; -- Novalgin 500 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 105) WHERE sukl_code = '27613'; -- PARALEN
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 38)  WHERE sukl_code = '09961'; -- Ventolin
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 28)  WHERE sukl_code = '0520C'; -- Montelukast 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 72)  WHERE sukl_code = '13722'; -- Cetirizin 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 60)  WHERE sukl_code = '31413'; -- Desloratadin 5 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 34)  WHERE sukl_code = '12494'; -- Augmentin 1 g
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 22)  WHERE sukl_code = '72972'; -- Amoksiklav 1,2 g
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 30)  WHERE sukl_code = '71966'; -- Zinnat 125 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 45)  WHERE sukl_code = '6078E'; -- Esomeprazole 40 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 50)  WHERE sukl_code = '3375C'; -- Pantoprazol 40 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 18)  WHERE sukl_code = '96247'; -- Sumatriptan 100 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 26)  WHERE sukl_code = '35944'; -- Betahistin 16 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 14)  WHERE sukl_code = '7612D'; -- Gabapentin 100 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 6)   WHERE sukl_code = '5999B'; -- Pregabalin 100 mg (nízka zásoba)
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 32)  WHERE sukl_code = '95236'; -- Sertralin 100 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 29)  WHERE sukl_code = '0348C'; -- Escitalopram 10 mg
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 4)   WHERE sukl_code = '2392F'; -- Alendronic/Vit D3 (nízka zásoba)
        UPDATE medication SET stock_quantity = GREATEST(stock_quantity, 90)  WHERE sukl_code = '83090'; -- MAGNE-B6

        CREATE TEMP TABLE tmp_demo_rx (
            rx_tag        TEXT PRIMARY KEY,
            exam_idx      INTEGER,
            issued_days   INTEGER,
            valid_offset  INTEGER,
            status        VARCHAR(20),
            disp_days     INTEGER,
            med1_code     VARCHAR(16),
            med1_dosage   TEXT,
            med1_cnt      INTEGER,
            med1_instr    TEXT,
            med2_code     VARCHAR(16),
            med2_dosage   TEXT,
            med2_cnt      INTEGER,
            med2_instr    TEXT
        ) ON COMMIT DROP;

        INSERT INTO tmp_demo_rx VALUES
            -- 4 recepty priamo pre predvoleného pacienta (Peter Novák, exam 1..4)
            ('DEMO-RX-P01: Dlhodobá antihypertenzívna a hypolipidemická liečba.',    1,  28,  -5, 'DISPENSED', 27, '91348', '1 tableta ráno', 2, 'Užívať pred raňajkami.', '4263A', '1 tableta večer', 2, 'Kontrola lipidov o 3 mesiace.'),
            ('DEMO-RX-P02: Symptomatická liečba infekcie HDC (bez penicilínu).',      2,  14,  -2, 'ACTIVE',  NULL, '27613', 'Pri teplote nad 38 °C po 6 hod.', 1, 'Exspirovaný recept (ukážka kontroly).', NULL, NULL, NULL, NULL),
            ('DEMO-RX-P03: Pokračujúca liečba hypertenzie – pripravené na výdaj.',    3,   5,  20, 'ACTIVE',  NULL, '91348', '1 tableta 1x denne ráno', 2, 'Pravidelne kontrolovať TK.', '83090', '1 ampulka 1x denne', 1, 'Podporná liečba horčíkom.'),
            ('DEMO-RX-P04: Úprava dávkovania statínu a amlodipínu.',                  4,   1,  25, 'ACTIVE',  NULL, '34889', '1/2 tablety 1x denne večer', 1, 'Pri opuchoch členkov kontaktovať lekára.', '30577', '1 tableta 1x denne večer', 1, 'Užívať nezávisle od jedla.'),
            -- 14 receptov pre ďalších pacientov (mix ACTIVE, DISPENSED, 1 exspirovaný)
            ('DEMO-RX-01: Antihypertenzívna liečba – pravidelné užívanie.',           5,   2,  18, 'ACTIVE',  NULL, '91348', '1 tableta 1x denne ráno', 2, 'Užívať pred raňajkami.', '34889', '1/2 tablety večer', 1, 'Sledovať TK.'),
            ('DEMO-RX-02: Záchranná bronchodilatačná liečba.',                        7,   3,  21, 'ACTIVE',  NULL, '09961', '1-2 dávky pri akútnej dýchavici', 2, 'Vypláchnuť ústa vodou.', '0520C', '1 tableta večer', 1, 'Dlhodobá profylaxia astmy.'),
            ('DEMO-RX-03: Kardiologická liečba (betablokátor + statín).',             8,   1,  30, 'ACTIVE',  NULL, '94586', '1 tableta 1x denne ráno', 2, 'Nevysadzovať náhle.', '4263A', '1 tableta večer', 2, 'Kontrola AST/ALT.'),
            ('DEMO-RX-04: Substitučná liečba hypotyreózy a analgetikum.',             9,   3,  18, 'ACTIVE',  NULL, '91945', '1 tableta denne nalačno', 1, '30 minút pred raňajkami.', '24856', '1 tableta pri bolesti', 1, 'Max 3 tbl/24 h.'),
            ('DEMO-RX-05: Perorálne antidiabetikum – vydané.',                       12,   9,   7, 'DISPENSED',  8, '7900E', '1 tableta 2x denne s jedlom', 2, 'Diabetická diéta.', NULL, NULL, NULL, NULL),
            ('DEMO-RX-06: Antipyretická liečba (bez NSAID pre alergiu).',            11,   6,   2, 'DISPENSED',  5, '27613', 'Pri teplote nad 38 °C', 1, 'Pokojový režim.', NULL, NULL, NULL, NULL),
            ('DEMO-RX-07: Ukážka exspirovaného receptu (neplatný na výdaj).',        15,  15,  -3, 'ACTIVE',  NULL, '71966', 'Po 12 hodinách', 1, 'Exspirovaný – vyžaduje nové vystavenie.', NULL, NULL, NULL, NULL),
            ('DEMO-RX-08: Liečba refluxu a artériovej hypertenzie.',                 10,   2,  20, 'ACTIVE',  NULL, '3375C', '1 dávka ráno nalačno', 1, 'Pred raňajkami.', '95215', '1 tableta ráno', 2, 'Užívať pravidelne.'),
            ('DEMO-RX-09: Kardiologická kontrola arytmie a TK.',                     13,   1,  28, 'ACTIVE',  NULL, '8258C', '1/2 tablety ráno', 2, 'Sledovať pulz.', '9057B', '1 tableta denne', 1, 'Kombinované antihypertenzívum.'),
            ('DEMO-RX-10: Anxiolytická udržiavacia terapia.',                        14,   8,  14, 'DISPENSED',  7, '0348C', '1 tableta 1x denne ráno', 2, 'Účinok nastupuje po 2–3 týždňoch.', NULL, NULL, NULL, NULL),
            ('DEMO-RX-11: Neuropatická bolesť chrbtice.',                            16,   4,  16, 'ACTIVE',  NULL, '7612D', '1 kapsula 3x denne', 2, 'Postupná titrácia dávky.', '5999B', '1 kapsula večer', 1, 'Pozor pri vedení vozidla.'),
            ('DEMO-RX-12: Akútna liečba záchvatu migrény.',                          19,   2,  25, 'ACTIVE',  NULL, '96247', '1 tableta pri nástupe migrény', 1, 'Max 2 tablety za 24 hodín.', NULL, NULL, NULL, NULL),
            ('DEMO-RX-13: Antihistaminikum pri alergickej konjunktivitíde.',         24,   5,  12, 'DISPENSED',  4, '13722', '1 tableta 1x denne večer', 1, 'Počas peľovej sezóny.', NULL, NULL, NULL, NULL),
            ('DEMO-RX-14: Komplexná terapia polymorbídnej pacientky.',               27,   1,  30, 'ACTIVE',  NULL, '44174', '1 tableta ráno', 2, 'Kontrola TK.', '2392F', '1 tableta 1x týždenne nalačno', 1, 'Zapiť pohárom vody, neležať 30 min.');

        FOR r IN SELECT * FROM tmp_demo_rx LOOP
            SELECT id INTO v_presc_id FROM prescription WHERE note = r.rx_tag LIMIT 1;
            IF v_presc_id IS NULL THEN
                INSERT INTO prescription (examination_id, issued_at, valid_until, note, status, dispensed_at)
                VALUES (
                    ex_id[r.exam_idx],
                    NOW() - make_interval(days => r.issued_days),
                    CURRENT_DATE + r.valid_offset,
                    r.rx_tag,
                    r.status,
                    CASE WHEN r.disp_days IS NOT NULL THEN NOW() - make_interval(days => r.disp_days) ELSE NULL END
                )
                RETURNING id INTO v_presc_id;

                SELECT id INTO v_med_id FROM medication WHERE sukl_code = r.med1_code LIMIT 1;
                IF v_med_id IS NOT NULL THEN
                    INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                    VALUES (v_presc_id, v_med_id, r.med1_dosage, r.med1_cnt, r.med1_instr)
                    ON CONFLICT DO NOTHING;
                END IF;

                IF r.med2_code IS NOT NULL THEN
                    SELECT id INTO v_med_id FROM medication WHERE sukl_code = r.med2_code LIMIT 1;
                    IF v_med_id IS NOT NULL THEN
                        INSERT INTO prescription_medication (prescription_id, medication_id, dosage, package_count, instructions)
                        VALUES (v_presc_id, v_med_id, r.med2_dosage, r.med2_cnt, r.med2_instr)
                        ON CONFLICT DO NOTHING;
                    END IF;
                END IF;
            END IF;
        END LOOP;
    END IF;

    -- -------------------------------------------------------------------------
    -- 7. Objednania a diár (36 neprekrytých termínov naprieč celým týždňom!)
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
        -- Termíny priamo pre predvoleného lekára (doctor = Ján Kováč) – plný denný aj týždenný diár!
        (23, e_def_doctor, c_general_id, -1,  9,  0, 30, FALSE),
        (1,  e_def_doctor, c_general_id, -1, 10,  0, 30, FALSE),
        (23, e_def_doctor, c_general_id,  0,  8,  0, 30, FALSE),
        (4,  e_def_doctor, c_general_id,  0,  9,  0, 30, FALSE),
        (6,  e_def_doctor, c_general_id,  0, 10,  0, 30, FALSE),
        (12, e_def_doctor, c_general_id,  0, 11,  0, 30, FALSE),
        (15, e_def_doctor, c_general_id,  0, 13, 30, 30, FALSE),
        (17, e_def_doctor, c_general_id,  1,  8, 30, 30, FALSE),
        (19, e_def_doctor, c_general_id,  1,  9, 30, 30, FALSE),
        (22, e_def_doctor, c_general_id,  1, 10, 30, 45, FALSE),
        (23, e_def_doctor, c_general_id,  2,  9,  0, 30, FALSE),
        (1,  e_def_doctor, c_general_id,  3, 10,  0, 30, FALSE),
        (4,  e_def_doctor, c_general_id,  4,  8, 30, 30, FALSE),
        (6,  e_def_doctor, c_general_id,  5, 11,  0, 30, TRUE),

        -- Termíny pre dr.kovacova (Interná ambulancia – sestra vidí oboch lekárov ambulancie!)
        (5,  e_dr1_id, c_general_id,  0,  8, 30, 30, FALSE),
        (7,  e_dr1_id, c_general_id,  0,  9, 30, 30, FALSE),
        (16, e_dr1_id, c_general_id,  0, 10, 30, 30, FALSE),
        (18, e_dr1_id, c_general_id,  1,  8,  0, 30, FALSE),
        (5,  e_dr1_id, c_general_id,  1,  9,  0, 30, FALSE),
        (7,  e_dr1_id, c_general_id,  2, 10,  0, 30, FALSE),
        (16, e_dr1_id, c_general_id,  3, 13,  0, 30, FALSE),
        (2,  e_dr1_id, c_general_id,  2, 11,  0, 30, TRUE),

        -- Termíny pre dr.benko (Kardiológia)
        (3,  e_dr2_id, c_cardio_id,   0,  9,  0, 45, FALSE),
        (8,  e_dr2_id, c_cardio_id,   0, 10,  0, 45, FALSE),
        (13, e_dr2_id, c_cardio_id,   1,  9,  0, 45, FALSE),
        (20, e_dr2_id, c_cardio_id,   1, 10,  0, 45, FALSE),
        (23, e_dr2_id, c_cardio_id,   3,  9, 30, 45, FALSE),
        (3,  e_dr2_id, c_cardio_id,   4, 11,  0, 45, FALSE),

        -- Termíny pre dr.vargova (Pľúcne)
        (2,  e_dr3_id, c_pulmo_id,    0, 11,  0, 30, FALSE),
        (9,  e_dr3_id, c_pulmo_id,    1, 13,  0, 30, FALSE),
        (10, e_dr3_id, c_pulmo_id,    2, 13,  0, 30, FALSE),
        (22, e_dr3_id, c_pulmo_id,    3, 14,  0, 30, FALSE),

        -- Termíny pre dr.novak (Neurológia)
        (11, e_dr4_id, c_neuro_id,    0,  9, 30, 30, FALSE),
        (14, e_dr4_id, c_neuro_id,    1, 10, 30, 30, FALSE),
        (21, e_dr4_id, c_neuro_id,    2, 14,  0, 30, FALSE),
        (14, e_dr4_id, c_neuro_id,    4,  9,  0, 30, TRUE);

    FOR r IN SELECT * FROM tmp_demo_appts LOOP
        v_start_ts := ((CURRENT_DATE + r.day_offset) + make_time(r.start_hour, r.start_min, 0)) AT TIME ZONE 'Europe/Bratislava';
        v_end_ts   := ((CURRENT_DATE + r.day_offset) + make_time(r.start_hour, r.start_min, 0) + make_interval(mins => r.duration_m)) AT TIME ZONE 'Europe/Bratislava';

        IF NOT EXISTS (
            SELECT 1 FROM appointment
            WHERE doctor_id = r.doc_id
              AND NOT cancelled
              AND starts_at < v_end_ts
              AND ends_at > v_start_ts
        ) AND NOT EXISTS (
            SELECT 1 FROM appointment
            WHERE patient_id = p_id[r.pat_idx]
              AND doctor_id  = r.doc_id
              AND starts_at  = v_start_ts
        ) THEN
            INSERT INTO appointment (patient_id, doctor_id, clinic_id, starts_at, ends_at, cancelled)
            VALUES (p_id[r.pat_idx], r.doc_id, r.clinic_id, v_start_ts, v_end_ts, r.cancelled);
        END IF;
    END LOOP;

    -- -------------------------------------------------------------------------
    -- 8. 10 typov vyšetrení + 16 žiadaniek (7 priamo pre predvoleného 'doctor')
    -- -------------------------------------------------------------------------
    INSERT INTO examination_type (code, name, category, default_clinic_id)
    VALUES
        ('SPEC-CARD-ECHO',  'Echokardiografické vyšetrenie (ECHO)',               'SPECIALIST', c_cardio_id),
        ('SPEC-CARD-EKG',   '24-hodinový EKG Holter a záťažové EKG',              'SPECIALIST', c_cardio_id),
        ('SPEC-PNEU-SPIRO', 'Spirometrické funkčné vyšetrenie pľúc',              'SPECIALIST', c_pulmo_id),
        ('SPEC-NEUR-EEG',   'Elektroencefalografické vyšetrenie (EEG)',           'SPECIALIST', c_neuro_id),
        ('SPEC-NEUR-EMG',   'Elektromyografia periférnych nervov (EMG)',          'SPECIALIST', c_neuro_id),
        ('LAB-BIO-CBC',     'Laboratórny krvný rozbor a biochemický profil',      'LABORATORY', c_lab_id),
        ('LAB-BIO-HBA1C',   'Glykovaný hemoglobín HbA1c a lipidogram',            'LABORATORY', c_lab_id),
        ('LAB-BIO-TSH',     'Hormonálny profil štítnej žľazy (TSH, fT4)',         'LABORATORY', c_lab_id),
        ('LAB-BIO-CRP',     'Zápalové markery (CRP, sedimentácia, leukocyty)',    'LABORATORY', c_lab_id),
        ('LAB-MICRO-URINE', 'Mikrobiologická kultivácia moču + citlivosť ATB',    'LABORATORY', c_lab_id)
    ON CONFLICT (code) DO NOTHING;

    SELECT id INTO et_echo_id  FROM examination_type WHERE code = 'SPEC-CARD-ECHO';
    SELECT id INTO et_ekg_id   FROM examination_type WHERE code = 'SPEC-CARD-EKG';
    SELECT id INTO et_spiro_id FROM examination_type WHERE code = 'SPEC-PNEU-SPIRO';
    SELECT id INTO et_eeg_id   FROM examination_type WHERE code = 'SPEC-NEUR-EEG';
    SELECT id INTO et_emg_id   FROM examination_type WHERE code = 'SPEC-NEUR-EMG';
    SELECT id INTO et_cbc_id   FROM examination_type WHERE code = 'LAB-BIO-CBC';
    SELECT id INTO et_hba1c_id FROM examination_type WHERE code = 'LAB-BIO-HBA1C';
    SELECT id INTO et_tsh_id   FROM examination_type WHERE code = 'LAB-BIO-TSH';
    SELECT id INTO et_crp_id   FROM examination_type WHERE code = 'LAB-BIO-CRP';
    SELECT id INTO et_urine_id FROM examination_type WHERE code = 'LAB-MICRO-URINE';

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
        -- 7 žiadaniek priamo pod predvoleným lekárom 'doctor' (z toho 3 pre predvoleného 'patient')
        (1,  23, e_def_doctor, et_hba1c_id, c_lab_id,
            'DEMO-REF-P01: Základný lipidogram a biochemický profil pred úpravou liečby.',
            'Novo zachytená artériová hypertenzia a hypercholesterolémia.',
            'PLANNED', 5, 'COMPLETED', 'E78.0'),
        (3,  23, e_def_doctor, et_echo_id,  c_cardio_id,
            'DEMO-REF-P02: Echokardiografické vyšetrenie pri námahovej dýchavici.',
            'Pacient s hypertenziou udáva miernu dýchavicu pri chôdzi do schodov.',
            'FAST', 6, 'CREATED', 'I10.00'),
        (4,  23, e_def_doctor, et_ekg_id,   c_cardio_id,
            'DEMO-REF-P03: Kontrolné záťažové EKG a vyhodnotenie tlaku.',
            'Kontrola účinnosti antihypertenzívnej terapie.',
            'PLANNED', 12, 'CREATED', 'I10.00'),
        (5,  1,  e_def_doctor, et_hba1c_id, c_lab_id,
            'DEMO-REF-01: Kontrola dlhodobej kompenzácie diabetu (HbA1c) a lipidov.',
            'Pacient na kombinovanej liečbe hypertenzie a DM2, kontrola pred ďalšou návštevou.',
            'PLANNED', 7, 'CREATED', 'E11.90'),
        (9,  4,  e_def_doctor, et_tsh_id,   c_lab_id,
            'DEMO-REF-04: Kontrolný odber TSH a voľného tyroxínu fT4.',
            'Únava pri substitučnej liečbe levotyroxínom, overenie správnej dávky.',
            'PLANNED', 10, 'COMPLETED', 'E03.9'),
        (17, 12, e_def_doctor, et_urine_id, c_lab_id,
            'DEMO-REF-07: Kultivácia moču pre opakovanú infekciu močových ciest.',
            'Pozitívne leukocyty a nitrity v chemickom vyšetrení moču.',
            'FAST', 3, 'CREATED', 'N39.0'),
        (22, 17, e_def_doctor, et_hba1c_id, c_lab_id,
            'DEMO-REF-08: Urgentný odber HbA1c a renálne parametre pri dekompenzácii DM2.',
            'Náhodná glykémia 13,8 mmol/l, polydipsia, úprava perorálnej liečby.',
            'URGENT', 2, 'CREATED', 'E11.91'),

        -- 9 žiadaniek pre ďalších lekárov (špecialistov)
        (7,  2,  e_dr3_id, et_spiro_id, c_pulmo_id,
            'DEMO-REF-02: Kontrolná spirometria s bronchodilatačným testom.',
            'Sezónne zhoršenie dýchavice u astmatičky, overenie odpovede na liečbu.',
            'FAST', 5, 'CREATED', 'J45.0'),
        (8,  3,  e_dr2_id, et_echo_id,  c_cardio_id,
            'DEMO-REF-03: Transtorakálne echokardiografické vyšetrenie srdca.',
            'Námahová stenokardia u pacienta s ICHS, vylúčenie poruchy kinetiky ĽK.',
            'URGENT', 2, 'CREATED', 'I25.10'),
        (13, 8,  e_dr2_id, et_ekg_id,   c_cardio_id,
            'DEMO-REF-05: 24-hodinové Holterovo monitorovanie EKG.',
            'Opakované epizódy palpitácií a kolísavého TK, dokumentácia fibrilácie predsiení.',
            'FAST', 4, 'CREATED', 'I48.0'),
        (15, 10, e_dr3_id, et_crp_id,   c_lab_id,
            'DEMO-REF-06: Kontrolný krvný obraz a zápalové parametre CRP.',
            'Stav po prekonanej komunitnej pneumónii, overenie ústupu zápalu.',
            'PLANNED', 6, 'CANCELLED', 'J18.9'),
        (16, 11, e_dr4_id, et_emg_id,   c_neuro_id,
            'DEMO-REF-09: EMG vyšetrenie horných končatín pri cervikobrachiálnom syndróme.',
            'Radikulárne dráždenie C6/C7 vpravo, overenie vodivosti nervov.',
            'PLANNED', 9, 'CREATED', 'M54.00'),
        (26, 21, e_dr4_id, et_eeg_id,   c_neuro_id,
            'DEMO-REF-10: EEG vyšetrenie pri opakovaných závratoch a bolestiach hlavy.',
            'Vylúčenie epileptiformnej aktivity a zhodnotenie vestibulárneho syndrómu.',
            'FAST', 5, 'CREATED', 'R51'),
        (21, 16, e_dr1_id, et_crp_id,   c_lab_id,
            'DEMO-REF-11: Kontrolné CRP a krvný obraz pri streptokokovej tonzilitíde.',
            'Kontrola ústupu zápalu po 5 dňoch antibiotickej liečby.',
            'PLANNED', 4, 'COMPLETED', 'J03.0'),
        (27, 22, e_def_doctor, et_spiro_id, c_pulmo_id,
            'DEMO-REF-12: Kontrolné spirometrické vyšetrenie u polymorbídnej pacientky.',
            'Dlhodobá bronchiálna astma, hodnotenie pľúcnych funkcií.',
            'PLANNED', 14, 'CANCELLED', 'J45.0');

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
    -- 9. 40 ukážkových auditných záznamov naprieč všetkými typmi AuditAction
    -- -------------------------------------------------------------------------
    IF NOT EXISTS (SELECT 1 FROM audit_log WHERE description LIKE 'DEMO-AUDIT-FULL:%') THEN
        INSERT INTO audit_log (user_id, target_user_id, action, description, entity_type, entity_id, success, created_at)
        VALUES
            (u_def_admin,  u_dr1_id,      'ACCOUNT_CREATE',         'DEMO-AUDIT-FULL: Vytvorenie účtu lekára dr.kovacova',                 'app_user',       u_dr1_id,      TRUE,  NOW() - INTERVAL '25 days'),
            (u_def_admin,  u_dr2_id,      'ACCOUNT_CREATE',         'DEMO-AUDIT-FULL: Vytvorenie účtu kardiológa dr.benko',                'app_user',       u_dr2_id,      TRUE,  NOW() - INTERVAL '24 days'),
            (u_def_admin,  u_dr3_id,      'ACCOUNT_CREATE',         'DEMO-AUDIT-FULL: Vytvorenie účtu pneumologičky dr.vargova',           'app_user',       u_dr3_id,      TRUE,  NOW() - INTERVAL '24 days'),
            (u_def_admin,  u_dr4_id,      'ACCOUNT_CREATE',         'DEMO-AUDIT-FULL: Vytvorenie účtu neurológa dr.novak',                 'app_user',       u_dr4_id,      TRUE,  NOW() - INTERVAL '23 days'),
            (u_def_admin,  u_pharm_id,    'ACCOUNT_CREATE',         'DEMO-AUDIT-FULL: Vytvorenie účtu lekárnika lekarnik.demo',            'app_user',       u_pharm_id,    TRUE,  NOW() - INTERVAL '22 days'),
            (u_def_admin,  u_dr_inact_id, 'ACCOUNT_DEACTIVATE',     'DEMO-AUDIT-FULL: Deaktivácia účtu byvaly.lekar (ukončenie PP)',       'app_user',       u_dr_inact_id, TRUE,  NOW() - INTERVAL '20 days'),
            (u_def_admin,  u_nurse2_id,   'ACCOUNT_UPDATE',         'DEMO-AUDIT-FULL: Aktualizácia kontaktných údajov sestra.kralova',     'app_user',       u_nurse2_id,   TRUE,  NOW() - INTERVAL '19 days'),
            (u_def_admin,  u_recep_id,    'PASSWORD_RESET',         'DEMO-AUDIT-FULL: Administrátorský reset hesla účtu recepcia.demo',    'app_user',       u_recep_id,    TRUE,  NOW() - INTERVAL '18 days'),
            (u_pat1_id,    NULL,          'REGISTER',               'DEMO-AUDIT-FULL: Registrácia pacientskeho účtu pacient.horvath',      'app_user',       u_pat1_id,     TRUE,  NOW() - INTERVAL '17 days'),
            (u_def_doctor, NULL,          'LOGIN_SUCCESS',          'DEMO-AUDIT-FULL: Prihlásenie lekára doctor (Ján Kováč)',              'app_user',       u_def_doctor,  TRUE,  NOW() - INTERVAL '16 days'),
            (u_def_recep,  NULL,          'PATIENT_CREATE',         'DEMO-AUDIT-FULL: Zaevidovanie pacienta Jozef Horváth (KAR-DEMO-001)', 'patient',        p_id[1],       TRUE,  NOW() - INTERVAL '16 days'),
            (u_def_recep,  NULL,          'PATIENT_CREATE',         'DEMO-AUDIT-FULL: Zaevidovanie pacientky Eva Mrázová (KAR-DEMO-002)',  'patient',        p_id[2],       TRUE,  NOW() - INTERVAL '15 days'),
            (u_def_recep,  NULL,          'PATIENT_CREATE',         'DEMO-AUDIT-FULL: Zaevidovanie pacienta Milan Tóth (KAR-DEMO-003)',    'patient',        p_id[3],       TRUE,  NOW() - INTERVAL '14 days'),
            (u_def_nurse,  NULL,          'PATIENT_UPDATE',         'DEMO-AUDIT-FULL: Doplnenie alergií v karte pacienta KAR-DEMO-001',    'patient',        p_id[1],       TRUE,  NOW() - INTERVAL '14 days'),
            (u_def_doctor, NULL,          'PATIENT_RECORD_VIEW',    'DEMO-AUDIT-FULL: Otvorenie zdravotnej karty pacienta Peter Novák',    'patient_record', rec_id[23],    TRUE,  NOW() - INTERVAL '14 days'),
            (u_def_doctor, NULL,          'EXAMINATION_CREATE',     'DEMO-AUDIT-FULL: Vytvorenie vyšetrenia (I10.00, E78.0)',            'examination',    ex_id[1],      TRUE,  NOW() - INTERVAL '14 days'),
            (u_def_doctor, NULL,          'EXAMINATION_UPDATE',     'DEMO-AUDIT-FULL: Uzavretie vyšetrenia (status CLOSED)',               'examination',    ex_id[1],      TRUE,  NOW() - INTERVAL '13 days'),
            (u_def_doctor, NULL,          'EXAMINATION_CREATE',     'DEMO-AUDIT-FULL: Vytvorenie vyšetrenia infekcie HDC (J06.0)',         'examination',    ex_id[2],      TRUE,  NOW() - INTERVAL '12 days'),
            (u_dr3_id,     NULL,          'PATIENT_RECORD_VIEW',    'DEMO-AUDIT-FULL: Otvorenie zdravotnej karty KAR-DEMO-002',            'patient_record', rec_id[2],     TRUE,  NOW() - INTERVAL '11 days'),
            (u_dr3_id,     NULL,          'EXAMINATION_CREATE',     'DEMO-AUDIT-FULL: Pneumologické vyšetrenie bronchiálnej astmy',        'examination',    ex_id[7],      TRUE,  NOW() - INTERVAL '11 days'),
            (u_dr2_id,     NULL,          'PATIENT_RECORD_VIEW',    'DEMO-AUDIT-FULL: Otvorenie zdravotnej karty KAR-DEMO-003',            'patient_record', rec_id[3],     TRUE,  NOW() - INTERVAL '10 days'),
            (u_dr2_id,     NULL,          'EXAMINATION_CREATE',     'DEMO-AUDIT-FULL: Kardiologické vyšetrenie ICHS (I25.10)',             'examination',    ex_id[8],      TRUE,  NOW() - INTERVAL '10 days'),
            (u_dr2_id,     NULL,          'REFERRAL_CREATE',        'DEMO-AUDIT-FULL: Vystavenie urgentnej žiadanky na ECHO vyšetrenie',   'referral',       NULL,          TRUE,  NOW() - INTERVAL '9 days'),
            (u_def_nurse,  NULL,          'EXAMINATION_VIEW',       'DEMO-AUDIT-FULL: Náhľad zoznamu vyšetrení internej ambulancie',       'examination',    ex_id[4],      TRUE,  NOW() - INTERVAL '8 days'),
            (NULL,         u_def_admin,   'LOGIN_FAILED',           'DEMO-AUDIT-FULL: Neúspešné prihlásenie – nesprávne heslo (admin)',    'app_user',       u_def_admin,   FALSE, NOW() - INTERVAL '7 days'),
            (NULL,         u_dr_inact_id, 'LOGIN_FAILED',           'DEMO-AUDIT-FULL: Pokus o prihlásenie deaktivovaného účtu',            'app_user',       u_dr_inact_id, FALSE, NOW() - INTERVAL '6 days'),
            (u_def_doctor, NULL,          'REFERRAL_CREATE',        'DEMO-AUDIT-FULL: Vystavenie žiadanky na ECHO pre Peter Novák',        'referral',       NULL,          TRUE,  NOW() - INTERVAL '5 days'),
            (u_def_doctor, NULL,          'REFERRAL_STATUS_CHANGE', 'DEMO-AUDIT-FULL: Označenie laboratórnej žiadanky ako COMPLETED',      'referral',       NULL,          TRUE,  NOW() - INTERVAL '5 days'),
            (u_dr4_id,     NULL,          'LOGIN_SUCCESS',          'DEMO-AUDIT-FULL: Prihlásenie neurológa dr.novak',                     'app_user',       u_dr4_id,      TRUE,  NOW() - INTERVAL '4 days'),
            (u_dr4_id,     NULL,          'EXAMINATION_CREATE',     'DEMO-AUDIT-FULL: Neurologické vyšetrenie migrény (G43.9)',            'examination',    ex_id[19],     TRUE,  NOW() - INTERVAL '4 days'),
            (u_def_pharm,  NULL,          'LOGIN_SUCCESS',          'DEMO-AUDIT-FULL: Prihlásenie lekárnika pharmacist',                   'app_user',       u_def_pharm,   TRUE,  NOW() - INTERVAL '3 days'),
            (u_def_doctor, NULL,          'EXAMINATION_CREATE',     'DEMO-AUDIT-FULL: Kontrola dekompenzovaného diabetu (E11.91)',         'examination',    ex_id[22],     TRUE,  NOW() - INTERVAL '3 days'),
            (u_def_doctor, NULL,          'REFERRAL_CREATE',        'DEMO-AUDIT-FULL: Urgentná laboratórna žiadanka HbA1c',                'referral',       NULL,          TRUE,  NOW() - INTERVAL '3 days'),
            (u_def_patient,NULL,          'LOGIN_SUCCESS',          'DEMO-AUDIT-FULL: Prihlásenie pacienta patient do portálu',            'app_user',       u_def_patient, TRUE,  NOW() - INTERVAL '2 days'),
            (u_def_patient,NULL,          'REFERRAL_VIEW',          'DEMO-AUDIT-FULL: Zobrazenie vlastných žiadaniek v portáli pacienta',  'referral',       NULL,          TRUE,  NOW() - INTERVAL '2 days'),
            (u_def_doctor, NULL,          'PATIENT_RECORD_VIEW',    'DEMO-AUDIT-FULL: Kontrola alergií v karte KAR-DEMO-022',              'patient_record', rec_id[22],    TRUE,  NOW() - INTERVAL '1 day'),
            (u_def_doctor, NULL,          'EXAMINATION_CREATE',     'DEMO-AUDIT-FULL: Otvorené vyšetrenie polymorbídnej pacientky',        'examination',    ex_id[27],     TRUE,  NOW() - INTERVAL '1 day'),
            (NULL,         u_def_doctor,  'LOGIN_FAILED',           'DEMO-AUDIT-FULL: Neúspešný pokus o prihlásenie účtu doctor',          'app_user',       u_def_doctor,  FALSE, NOW() - INTERVAL '12 hours'),
            (u_def_doctor, NULL,          'LOGOUT',                 'DEMO-AUDIT-FULL: Odhlásenie lekára doctor po skončení zmeny',         'app_user',       u_def_doctor,  TRUE,  NOW() - INTERVAL '6 hours'),
            (u_def_admin,  NULL,          'LOGIN_SUCCESS',          'DEMO-AUDIT-FULL: Prihlásenie administrátora na kontrolu auditu',      'app_user',       u_def_admin,   TRUE,  NOW() - INTERVAL '1 hour');
    END IF;
END $$;
