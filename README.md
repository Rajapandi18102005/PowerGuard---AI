# PowerGuard AI – Two-Lab Software Prototype

A software-only prototype for demonstrating two virtual laboratories. It supports automatic simulated readings, manual readings, anomaly detection, next-hour energy estimation and a React dashboard. **It does not connect to real meters or college electrical circuits.** All generated readings are labelled `SIMULATED`.

## 1. Technology stack

- Java 21, Spring Boot 3.5.x, Maven
- MySQL 8.4 and Flyway
- Python, FastAPI, NumPy and Scikit-learn
- React, Vite and Recharts

## 2. Project structure

```text
PowerGuardAI-Prototype/
├── docker-compose.yml
├── backend/
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/powerguard/
│       │   ├── PowerGuardApplication.java
│       │   ├── config/AppConfig.java
│       │   ├── controller/
│       │   │   ├── AnalyticsController.java
│       │   │   ├── DashboardController.java
│       │   │   ├── LabController.java
│       │   │   ├── ReadingController.java
│       │   │   └── SimulatorController.java
│       │   ├── dto/
│       │   ├── entity/Lab.java
│       │   ├── entity/Reading.java
│       │   ├── repository/
│       │   └── service/
│       └── resources/
│           ├── application.yml
│           └── db/migration/V1__create_core_tables.sql
├── ai-service/
│   ├── main.py
│   └── requirements.txt
└── frontend/
    ├── package.json
    ├── index.html
    └── src/
        ├── api.js
        ├── App.jsx
        ├── main.jsx
        └── styles.css
```

## 3. Requirements

Install these before starting:

1. JDK 21 (verify with `java -version`).
2. Maven 3.9+ (verify with `mvn -version`).
3. Docker Desktop, or a local MySQL 8.x server.
4. Python 3.10–3.12 (verify with `python --version`).
5. Node.js 20+ and npm (verify with `node -v` and `npm -v`).

## 4. Start MySQL

Open a terminal in the project root and run:

```bash
docker compose up -d mysql
```

The database is named `powerguard`, username `root`, password `root`, and port `3306` in this local prototype. For a non-Docker MySQL installation, create a database named `powerguard` and set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` before running Spring Boot.

> Change the sample database password before using this outside a local demonstration environment.

## 5. Start the Python AI service

Open Terminal 1:

```bash
cd ai-service
python -m venv .venv
```

Activate the virtual environment:

Windows PowerShell:
```powershell
.venv\Scripts\Activate.ps1
```

macOS/Linux:
```bash
source .venv/bin/activate
```

Install packages and start FastAPI:

```bash
pip install -r requirements.txt
uvicorn main:app --reload --port 8000
```

Check the service at `http://localhost:8000/health`. Interactive API documentation is at `http://localhost:8000/docs`.

## 6. Start the Spring Boot backend

Open Terminal 2:

```bash
cd backend
mvn spring-boot:run
```

If your MySQL password differs from `root`, set it first.

Windows PowerShell:
```powershell
$env:DB_PASSWORD="your_mysql_password"
mvn spring-boot:run
```

macOS/Linux:
```bash
export DB_PASSWORD='your_mysql_password'
mvn spring-boot:run
```

Flyway creates the tables automatically. The application seeds two labs:

| Lab code | Lab name | Meter code | Expected power baseline | Operating hours |
|---|---|---|---:|---|
| `LAB-01` | Computer Laboratory | `MTR-001` | 800 W | 09:00–17:00 |
| `LAB-02` | Networking Laboratory | `MTR-002` | 1,000 W | 09:00–17:00 |

The simulator is enabled on startup. It generates one sample reading per lab every 10 seconds. **For demonstration, each generated reading represents 15 minutes of energy use, while `recorded_at` records when the software generated the sample.** During configured lab hours the simulator produces values around the expected-load baseline; outside those hours it produces a low standby load. This is accelerated simulated data, not a real meter interval.

Backend base URL: `http://localhost:8080`

## 7. Start the React frontend

Open Terminal 3:

```bash
cd frontend
npm install
```

Copy `.env.example` to `.env` (or use the default API address):

Windows PowerShell:
```powershell
Copy-Item .env.example .env
```

macOS/Linux:
```bash
cp .env.example .env
```

Start the frontend:
```bash
npm run dev
```

Open `http://localhost:5173`.

## 8. Demonstration workflow

1. Start MySQL, Python AI, Spring Boot and React in that order.
2. Open the dashboard. The two laboratory cards should begin receiving simulated readings.
3. Select Computer Laboratory or Networking Laboratory to view its readings and chart.
4. Stop the automatic simulator and add a manual reading from the Manual Reading form. The stored source should be `MANUAL`.
5. Start the simulator again.
6. To demonstrate a controlled high-consumption event, enable anomaly mode for Lab 2:

```bash
curl -X POST "http://localhost:8080/api/v1/simulator/anomaly/LAB-02?enabled=true"
```

Wait for the next simulator tick (up to 10 seconds), select Networking Laboratory in the dashboard, and click **Analyze selected lab**. Its generated power is set to 2.4 times the configured baseline while anomaly mode is enabled.

7. To end the scenario:

```bash
curl -X POST "http://localhost:8080/api/v1/simulator/anomaly/LAB-02?enabled=false"
```

8. Click **Predict next hour**. The AI service uses Random Forest regression when there are at least eight readings; before that, it uses a clearly labelled historical-average fallback.

## 9. API reference

Base URL: `http://localhost:8080/api/v1`

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/labs` | List the two virtual labs |
| GET | `/dashboard/summary` | Latest power and status per lab |
| GET | `/readings?labCode=LAB-01` | Latest readings for a lab |
| POST | `/readings/manual` | Save a manual test reading |
| POST | `/simulator/start` | Start automatic simulation |
| POST | `/simulator/stop` | Stop automatic simulation |
| GET | `/simulator/status` | Check simulator status |
| POST | `/simulator/anomaly/LAB-02?enabled=true` | Enable/disable test high-load scenario |
| GET | `/analytics/LAB-01/anomaly` | Run anomaly detection |
| GET | `/analytics/LAB-01/forecast` | Forecast the next hour |

### Manual reading request

`POST /api/v1/readings/manual`

```json
{
  "labCode": "LAB-01",
  "powerW": 920,
  "energyKwh": 0.23
}
```

`energyKwh` is optional. If supplied, it is the energy for the entered interval, not a cumulative meter register.

## 10. Database design

### `labs`

| Column | Meaning |
|---|---|
| `id` | Primary key |
| `lab_code` | Unique lab identifier |
| `lab_name` | Display name |
| `meter_code` | Virtual meter identifier |
| `expected_power_w` | Prototype expected-load baseline |
| `operating_start` | Scheduled start time |
| `operating_end` | Scheduled end time |
| `enabled` | Whether the lab is active |

### `readings`

| Column | Meaning |
|---|---|
| `id` | Primary key |
| `lab_id` | Foreign key to `labs` |
| `source` | `SIMULATED` or `MANUAL` |
| `power_w` | Active power reading in watts |
| `energy_kwh` | Energy for the interval, when supplied |
| `recorded_at` | Reading timestamp |

Relationship: one lab has many readings (`labs.id` → `readings.lab_id`).

## 11. AI method and honest interpretation

### Anomaly detection

- Compare the latest power reading with the lab's configured expected-load baseline and operating hours.
- During scheduled hours, flag readings above `1.5 × expectedPowerW`; outside scheduled hours, use a lower standby threshold of `0.25 × expectedPowerW`.
- If there are at least 12 historical readings, also fit an Isolation Forest model to the recent power values.
- Generate an alert when the schedule-aware baseline rule or the Isolation Forest identifies unusual usage.
- These thresholds are prototype settings. Tune them with actual meter data, lab schedules and verified occupancy before operational use.

### Energy prediction

- Use recent power readings as a time series.
- If there are at least eight readings, train a Random Forest regressor on three-reading rolling windows and forecast four subsequent 15-minute intervals.
- Convert predicted average power into estimated energy for each 15-minute interval and sum the four estimates for the next hour.
- With fewer than eight readings, return a historical-average fallback rather than pretending a trained model is available.

The current sample uses the lab's configured operating start/end times and expected load as a basic schedule-aware baseline. It does not yet use room occupancy sensors, holidays, detailed class timetables or administrator feedback. Those are sensible next enhancements after the end-to-end prototype works.

## 12. Testing checklist

- [ ] `GET /api/v1/labs` returns two labs.
- [ ] Simulator adds `SIMULATED` readings to both labs.
- [ ] Manual reading saves with source `MANUAL`.
- [ ] Reading records are stored against the correct `lab_id`.
- [ ] Stopping the simulator prevents new automatic readings.
- [ ] Enabling Lab 2 anomaly mode produces a high reading.
- [ ] Anomaly endpoint returns an explanation and recommendation.
- [ ] Forecast endpoint returns four intervals and next-hour kWh.
- [ ] React dashboard shows both labs and recent readings.

## 13. Prototype limitations and future hardware integration

This version is software-only. It does not measure actual electrical consumption, identify individual appliances, prove electricity savings or provide validated forecasts for a real campus. In a later hardware phase, the simulator can be replaced by an ESP32/Modbus adapter that sends the same normalized reading format to the backend. Electrical metering and installation must be designed and performed by a qualified electrician.
