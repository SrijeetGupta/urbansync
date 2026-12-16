# UrbanSync Spring Boot Backend

Spring Boot 3.3.6 backend for **UrbanSync** featuring JWT authentication, MySQL fresh schema (`urbansync_db`), local image storage with unique identification (`IMG-...`), and Pothole-department-only AI routing to the FastAPI YOLO service.

## Configuration (`.env`)

Configured via `urbansync-backend/.env` (auto-imported by Spring Boot):
- `DB_HOST=localhost`, `DB_PORT=3306`, `DB_NAME=urbansync_db`, `DB_USERNAME=root`, `DB_PASSWORD=916291`, `MYSQL_ROOT_PASSWORD=916291`
- `JWT_SECRET`, `JWT_EXPIRATION_MS=86400000`
- `UPLOAD_DIR=./uploads`, `MAX_IMAGE_SIZE_BYTES=10485760`
- `AI_SERVICE_URL=http://localhost:8000`
- `SERVER_PORT=8080`

## Running the Backend

```powershell
cd urbansync-backend
.\run.bat
```

## Seeded Accounts (BCrypt hashed in MySQL)

| Role | Email | Password |
| :--- | :--- | :--- |
| Citizen (`user`) | `citizen@urbansync.com` | `user1234` |
| Citizen (`user`) | `priya@urbansync.com` | `user1234` |
| Department (`department`) | `roads.dept@urbansync.com` | `dept1234` |
| Admin (`admin`) | `admin@urbansync.com` | `admin1234` |

## API Endpoints

### Auth & User
- `POST /api/auth/register` — Register citizen (`role=user`), returns JWT + user profile
- `POST /api/auth/login` — Authenticate user, returns JWT + user profile
- `GET /api/auth/me` — Current authenticated user profile
- `GET /api/users/me`, `PUT /api/users/me` — Read / update authenticated user profile

### Local Image Storage (Unique IDs `IMG-<UUID>`)
- `POST /api/images/upload` — Multipart upload (`file` or `image`, optional `purpose`) -> saves locally, stores metadata in MySQL `stored_images`, returns `imageId` and `/api/images/{imageId}`
- `GET /api/images/{imageId}` — Streams image bytes from local disk
- `GET /api/images/{imageId}/metadata` — Stored image metadata

### AI Pothole Routing (Only for Pothole Department `DEPT-101`)
- `POST /api/ai/analyze` — Accepts multipart (`file`/`image` + `departmentId`/`departmentName`) or JSON (`imageId` + `departmentId`). Always saves/uses local storage first.
  - **Pothole department (`aiEnabled=true`)**: sends image to FastAPI `/predict` and stores `{score, level, count}` in `ai_analysis_logs` (and `grievances` if linked).
  - **Other departments (`aiEnabled=false`)**: skips AI module completely and replies directly with `aiInvoked: false` and an informative message.
- `POST /api/grievances/{id}/analyze` — Re-run or trigger AI evaluation for a grievance
- `GET /api/ai/logs/{grievanceId}` — Stored AI logs for a grievance

### Grievances, Departments, Contractors & Public
- `GET /api/grievances/feed` — Public civic activity feed
- `GET /api/grievances/track/{id}` — Public 4-phase grievance tracker
- `GET /api/grievances/my` — Logged-in citizen's grievances (`ROLE_USER`)
- `POST /api/grievances` — Lodge grievance (`ROLE_USER`, `multipart/form-data` or JSON); stores image locally and runs AI only if routed to Pothole department
- `GET /api/grievances` — Workbench/supervision list (`ROLE_DEPARTMENT` or `ROLE_ADMIN`)
- `POST /api/grievances/{id}/accept`, `/reject`, `/in-progress`, `/resolve` — 4-phase workflow (`ROLE_DEPARTMENT`)
- `GET /api/departments`, `POST /api/departments`, `DELETE /api/departments/{id}` — Departments (`POST`/`DELETE` require `ROLE_ADMIN`)
- `GET /api/contractors`, `POST /api/contractors` — Contractors (`ROLE_DEPARTMENT`)
- `GET /api/admin/stats`, `GET /api/admin/grievances` — Admin supervision (`ROLE_ADMIN`)
- `GET /api/health`, `GET /api/public/officers`, `GET /api/public/faqs` — Health & public portal info
