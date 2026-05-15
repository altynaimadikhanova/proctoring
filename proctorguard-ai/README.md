# ProctorGuard AI

ProctorGuard AI is an educational MVP online exam proctoring platform.  
Main backend is Java (Spring Boot 3, Java 17), with React frontend and an optional Python FastAPI mock AI service.

## 1) Project Description

The platform supports:
- Authentication with JWT
- Roles: `STUDENT`, `TEACHER`, `ADMIN`
- Exam creation and question upload (manual + Excel)
- Student exam sessions with answer submission
- Browser proctoring violation tracking
- Cheating score and risk-level calculation
- PDF report generation with iText 7
- Teacher monitoring dashboard
- Admin audit visibility
- Optional mock AI frame analysis service

## 2) Technologies Used

### Backend
- Java 17
- Spring Boot 3
- Spring Security + JWT
- Spring Data JPA / Hibernate
- PostgreSQL
- iText 7
- Apache POI
- Maven

### Frontend
- React.js + Vite
- HTML/CSS/JavaScript
- MediaDevices API
- Fullscreen API
- `visibilitychange` API

### Optional AI Service
- Python 3.11
- FastAPI
- OpenCV (dependency-ready, mock logic currently)

### DevOps
- Docker
- Docker Compose

## 3) Project Structure

```text
proctorguard-ai/
  backend/
    src/main/java/com/proctorguard/ai/
      config/
      controller/
      dto/
      entity/
      enums/
      repository/
      security/
      service/
      util/
    src/main/resources/application.properties
    src/test/java/com/proctorguard/ai/service/
    pom.xml
  frontend/
    src/
      api/
      components/
      context/
      pages/
      styles/
    package.json
  ai-service/
    main.py
    requirements.txt
  docker-compose.yml
  README.md
```

## 4) Run With Docker Compose

From `proctorguard-ai/`:

```bash
docker compose up --build
```

Services:
- Frontend: [http://localhost:3000](http://localhost:3000)
- Backend: [http://localhost:8080](http://localhost:8080)
- AI service: [http://localhost:8000](http://localhost:8000)
- PostgreSQL: `localhost:5432`

## 5) Run Backend Separately

From `proctorguard-ai/backend`:

```bash
mvn spring-boot:run
```

Environment defaults are in `application.properties`.  
For local DB, create PostgreSQL database `proctorguard` with `postgres/postgres`.

## 6) Run Frontend Separately

From `proctorguard-ai/frontend`:

```bash
npm install
npm run dev
```

Default API base URL is `http://localhost:8080`.

Frontend proctoring test suite:

```bash
npm test
```

This validates tab switch, fullscreen exit, blocked shortcuts, right click reporting, AI-triggered violation mapping, and lock after 3 high-severity events.

## 7) Run AI Service Separately

From `proctorguard-ai/ai-service`:

```bash
pip install -r requirements.txt
uvicorn main:app --host 0.0.0.0 --port 8000
```

## 8) Default Test Users

- `admin@example.com / password123`
- `teacher@example.com / password123`
- `student@example.com / password123`
- `student2@example.com / password123`

Seed data also includes:
- 1 active exam
- 5 questions

## 9) API Endpoint Examples

### Auth
- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/users/me`

Note: public registration always creates a `STUDENT` account.  
`TEACHER` and `ADMIN` users are managed via seed/admin workflows.

Example login:

```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "student@example.com",
  "password": "password123"
}
```

### Exams
- `POST /api/exams`
- `GET /api/exams`
- `GET /api/exams/{id}`
- `POST /api/exams/{id}/questions`
- `POST /api/exams/{id}/upload-excel`

Excel columns:
1. questionText
2. optionA
3. optionB
4. optionC
5. optionD
6. correctAnswer (`A/B/C/D`)

### Sessions
- `POST /api/sessions/start`
- `POST /api/sessions/{id}/submit-answer`
- `POST /api/sessions/{id}/finish`

### Violations
- `POST /api/violations`
- `GET /api/violations/session/{sessionId}`

Violation types:
- `TAB_SWITCH`, `FULLSCREEN_EXIT`, `COPY_PASTE`, `RIGHT_CLICK`, `DEVTOOLS_ATTEMPT`
- `PHONE_DETECTED`, `BOOK_DETECTED`, `MULTIPLE_PERSONS`
- `FACE_NOT_VISIBLE`, `LOOKING_AWAY`, `SOUND_DETECTED`

Severity:
- `LOW`, `MEDIUM`, `HIGH`

### Dashboards / Reports / Admin
- `GET /api/teacher/dashboard`
- `GET /api/reports/{sessionId}/pdf`
- `GET /api/admin/audit-logs`
- `GET /api/admin/users`
- `GET /api/admin/violations`

## 10) Architecture Explanation

### Backend architecture (clean layering)
- `controller`: REST endpoints
- `service`: business logic
- `repository`: persistence
- `entity`: JPA domain models
- `dto`: API request/response contracts
- `security`: JWT and role-based auth
- `config`: security/data seed configuration
- `util`: Excel parsing

### Cheating Score Logic
- LOW = +5
- MEDIUM = +10
- HIGH = +20
- Capped at 100

Risk levels:
- `0–30` => `NORMAL`
- `31–60` => `SUSPICIOUS`
- `61–100` => `HIGH RISK`

### PDF Reporting
At session finish, backend generates a PDF report containing:
- Student, exam title/date
- Start/finish timestamps
- Cheating score and risk level
- Violation list with timestamps
- Final recommendation

### AI Integration
Current AI service uses mock detections to simulate YOLOv8-like responses.  
A clear extension point exists in `ai-service/main.py` (`/analyze-frame`) where real model inference can replace mock output later.

## Notes

- This repository is an educational MVP for a Java lesson.
- Main backend is Java Spring Boot.
- Frontend proctoring includes tab/fullscreen/shortcut/right-click monitoring and sends violations to backend.
