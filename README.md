# NIS – Nemocničný informačný systém (tím `styriapluspes`)

Semestrálna práca z predmetu **Medicínska informatika** (FRI UNIZA).  
Webový nemocničný informačný systém s trojvrstvovou klient-server architektúrou:

- **Frontend:** Angular 21 (TypeScript) – port `4200`
- **Backend:** Spring Boot 4 (Java 21, Spring Security, JPA/Hibernate, stateless JWT) – port `8081`
- **Databáza:** PostgreSQL 18 (Docker Compose) – port `5432`

## Implementované moduly

1. **Autentifikácia, registrácia a RBAC (6 rolí):** `ADMIN`, `DOCTOR`, `NURSE`, `RECEPTIONIST`, `PHARMACIST`, `PATIENT` (BCrypt + JWT HS256).
2. **Administrácia a auditný log:** správa používateľských účtov, zmena rolí, deaktivácia účtov a nemenný (append-only) auditný log 20 typov udalostí.
3. **Kartotéka pacientov a zdravotná karta:** vyhľadávanie bez ručného ID, automatické číslovanie kariet (`KAR-XXXXXX`), trvalo viditeľné alergie.
4. **Vyšetrenia a číselník MKCH-10:** lokálne naimportovaný hierarchický číselník MKCH-10 (20 019 uzlov), stav `OPEN` / nemenný `CLOSED`.
5. **Predpis liekov zo ŠÚKL/ATC a nemocničná lekáreň:** 6 768 ATC skupín + 55 065 liekov ŠÚKL, výdaj receptov s transakčným odpisom zo skladu.
6. **Objednávanie a diár:** časový rozvrh s pesimistickou ochranou proti kolíziám (`FOR UPDATE`) podľa roly a ambulancie.
7. **Žiadanky na špecializované a laboratórne vyšetrenia:** kategórie `SPECIALIST` / `LABORATORY`, urgentnosti, väzba na MKCH-10 a sledovanie stavov.
8. **Portál pacienta:** prehľad vlastných termínov, receptov a žiadaniek.

---

## Požiadavky na spustenie

- **Docker Desktop** (Docker Compose)
- **Java 21+** (pre backend cez Maven Wrapper `./mvnw`)
- **Node.js 20+** a **npm** (pre Angular frontend)

---

## Konfigurácia premenných prostredia

Citlivé údaje sa neukladajú do repozitára. Pred spustením nastavte premenné prostredia (napr. v lokálnom súbore `.env`, ktorý je v `.gitignore`):

```env
DB_URL=jdbc:postgresql://localhost:5432/db_nis
DB_USERNAME=student
DB_PASSWORD=changeme_local_password
JWT_SECRET=<base64_encoded_256bit_secret>
SEED_ENABLED=true
```

> **Poznámka:** Vygenerovanie 256-bitového Base64 kľúča pre `JWT_SECRET` (PowerShell):
> `[Convert]::ToBase64String((1..32 | ForEach-Object { Get-Random -Maximum 256 }))`

---

## Postup spustenia projektu

### 1. Spustenie databázy PostgreSQL (Docker)

```bash
docker compose up -d
```

### 2. Spustenie backendu (Spring Boot, port `8081`)

Pri prvom štarte backend automaticky vytvorí všetkých 19 tabuliek (`01-db-person.sql` až `09-db-audit.sql`), vloží 6 rolí (`data.sql`) a naimportuje číselníky MKCH-10 (`mkch10.tsv`) a ŠÚKL/ATC (`atc.csv`, `zoznam_liekov.csv`).

```bash
cd backend
./mvnw spring-boot:run
```

Na Windows PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Overenie behu backendu: `http://localhost:8081/api/health`

### 3. Spustenie frontendu (Angular, port `4200`)

```bash
cd frontend
npm install
npm start
```

Aplikácia je dostupná na: **`http://localhost:4200`**

---

## Naplnenie databázy ukážkovými dátami (fiktívne dáta)

Po prvom štarte backendu (keď existuje schéma aj číselníky MKCH-10 a ŠÚKL) môžete spustiť idempotentný SQL skript [`scripts/sample-data.sql`](scripts/sample-data.sql), ktorý vygeneruje kompletný fiktívny dataset (ambulancie, zamestnancov, 10 pacientov, vyšetrenia s MKCH-10, naskladnené lieky ŠÚKL, recepty, termíny v diári, žiadanky a auditný log):

**Windows PowerShell:**
```powershell
Get-Content .\scripts\sample-data.sql -Raw -Encoding UTF8 | docker compose exec -T db psql -U student -d db_nis
```

**Linux / macOS (Bash):**
```bash
docker compose exec -T db psql -U student -d db_nis < scripts/sample-data.sql
```

### Testovacie účty (100 % fiktívne)

| Prihlasovacie meno | Heslo | Rola | Zdroj |
|---|---|---|---|
| `admin` / `admin.demo` | `Admin123!` / `Demo123!` | `ADMIN` | `SEED_ENABLED=true` / `sample-data.sql` |
| `doctor` / `dr.kovacova` | `Doctor123!` / `Demo123!` | `DOCTOR` | `SEED_ENABLED=true` / `sample-data.sql` |
| `dr.benko`, `dr.vargova` | `Demo123!` | `DOCTOR` | `sample-data.sql` (kardiológia, pľúcne) |
| `nurse` / `sestra.nova` | `Nurse123!` / `Demo123!` | `NURSE` | `SEED_ENABLED=true` / `sample-data.sql` |
| `receptionist` / `recepcia.demo` | `Receptionist123!` / `Demo123!` | `RECEPTIONIST` | `SEED_ENABLED=true` / `sample-data.sql` |
| `pharmacist` / `lekarnik.demo` | `Pharmacist123!` / `Demo123!` | `PHARMACIST` | `SEED_ENABLED=true` / `sample-data.sql` |
| `patient` / `pacient.horvath` | `Patient123!` / `Demo123!` | `PATIENT` | `SEED_ENABLED=true` / `sample-data.sql` |

---

## Dokumentácia a dátový model

- Dátový model (DBML): [`docs/db-schema.dbml`](docs/db-schema.dbml)
- ER diagram (19 tabuliek): [`docs/er-diagram.png`](docs/er-diagram.png)
- Wireframe hlavnej klinickej obrazovky: [`docs/wireframe-karta-pacienta.png`](docs/wireframe-karta-pacienta.png)

## Členovia tímu (`styriapluspes`)

- Juraj Gajdičiar
- Šimon Lusňák
- Radoslav Hrobár
- Martin Riapoš
- Róbert Cedzo
