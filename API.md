# REST API

The backend exposes JSON CRUD endpoints for all Oracle tables. Use a unique record key as `firebaseKey` when creating a record.

| Table | Endpoint |
|---|---|
| Assets | `/api/assets` |
| Documents | `/api/documents` |
| Items | `/api/items` |
| Joined roles | `/api/joined-roles` |
| Payroll | `/api/payroll` |
| Roles | `/api/roles` |
| Stats | `/api/stats` |
| Users | `/api/users` |
| Videos | `/api/videos` |

Each endpoint supports `GET /{endpoint}`, `GET /{endpoint}/{id}`, `POST /{endpoint}`, `PUT /{endpoint}/{id}`, and `DELETE /{endpoint}/{id}`. A missing resource returns `404`; duplicate create requests return `409`. `PUT` replaces the record and uses the ID from the URL.
`POST /api/documents` also accepts `multipart/form-data` with `title`, `description`, optional `category`, and `file` fields. The file is stored in `documents.file_data` as an Oracle BLOB, with its MIME type in `documents.content_type`, and can be retrieved from the returned `fileUrl`. The maximum file size is 25 MB.
`GET /api/documents/{id}/file` returns the stored file as a download.

Users also support `PATCH /api/users/{id}/active-role` with an `activeRole` JSON property. This updates the role without replacing the stored token, which is intentionally omitted from API responses.

Example:

```javascript
import axios from "axios";

const api = axios.create({ baseURL: "http://localhost:8080/api" });

const { data: assets } = await api.get("/assets");
const { data: asset } = await api.get("/assets/A0001");
await api.post("/assets", { firebaseKey: "new-asset", assetId: "A0005" });
await api.put("/assets/new-asset", { assetId: "A0005", status: "Available" });
await api.delete("/assets/new-asset");

const documentForm = new FormData();
documentForm.append("title", "Course notes");
documentForm.append("description", "Course notes PDF");
documentForm.append("category", "front-end");
documentForm.append("file", selectedFile);
await api.post("/documents", documentForm);
```

By default, CORS allows `http://localhost:4200`, `http://localhost:3000`, and the shell and remote frontend origins from `http://localhost:4220` through `http://localhost:4227`. Set `CORS_ALLOWED_ORIGINS` to customize this list. Database connection settings can be overridden with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`.

The shell and all data-backed frontend remotes use Axios with the REST API at `http://localhost:8080/api`. The dashboard uses `/items` and `/stats`; role management uses `/users`, `/roles`, and `/joined-roles`; asset and payroll management use `/assets` and `/payroll`; e-learning uses `/documents` and `/videos`. New non-user records use a generated UUID as `firebaseKey`; user records keep the Identity Toolkit user ID. Start this backend before using these features; the default CORS configuration includes the local shell and remote origins.

Authentication continues to use Firebase Identity Toolkit, now called through Axios. E-learning document files and metadata are stored by this backend; file bytes are stored in Oracle BLOBs. YouTube videos store their URL and metadata only.
For an existing Oracle database, apply `src/main/resources/db/oracle/migrations/V2__add_document_blob_columns.sql` before restarting the backend. Fresh database setup can use the updated `src/main/resources/db/oracle/schema.sql`.

The endpoints currently have no authentication; add authentication and authorization before exposing them outside a trusted development environment. The user token can be written but is omitted from API responses.
