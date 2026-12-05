# 補習班行政管理系統

以 Spring Boot 3.2.4、Java 17 建置的補習班行政與財務管理後端，提供學生、家庭、課程、選課、帳單、收款與營收報表功能。

## 技術與目錄

- Spring Web、Validation、Data JPA、Security
- MySQL 8.0：主要交易資料
- Redis 7.0：收款重複提交鎖
- Elasticsearch 8.11.3：學生與收款資料搜尋同步
- Maven Wrapper：`./mvnw` 或 Windows 的 `mvnw.cmd`

主要目錄：

```text
src/main/java/com/gtalent/project/
├── config/              # Security、非同步執行緒池、Redis
├── controller/          # REST API
├── model/               # Entity、DTO、Elasticsearch Document
├── repository/          # JPA 與 Elasticsearch Repository
└── service/             # 計費、帳單、收款、報表與同步服務

src/main/resources/
├── application.yaml       # 預設本機設定
├── application-local.yaml # local profile 設定
├── schema.sql             # MySQL schema
└── data.sql               # 測試課程、家庭、學生與帳單資料
```

## 核心業務規則

1. 小五至國三的英數自課程採階梯計費：1 科每科 2,000 元、2 科每科 1,900 元、3 科每科 1,800 元。
2. 高一至高三課程每科固定 2,500 元。
3. 英數自總複習課程每科固定 600 元，獨立於階梯科數計算。
4. 書費可隨本次開單課程選擇；有較高年級手足的弟妹免收書費。
5. 特殊價可手動輸入名稱、金額與備註，不計入階梯科數。
6. 同一學生建立新帳單前，既有非 `VOID` 帳單必須先作廢。
7. 月中加選或換班會鎖定並作廢舊帳單，將已繳與既有結轉金額抵扣到新帳單。
8. 收款使用 Redis 鎖及資料庫列鎖，避免重複提交與並行更新覆蓋。

## 快速啟動

### Docker Compose

1. 複製 `.env.example` 為 `.env`，並替換所有 `change-me-*` 值。`.env` 不可提交至版控。
2. 啟動完整服務：

   ```bash
   docker compose up -d
   ```

   | 服務 | 容器連接埠 | 本機連接埠 |
   |---|---:|---:|
   | app | 8080 | 8081 |
   | MySQL | 3306 | 3307 |
   | Redis | 6379 | 6379 |
   | Elasticsearch | 9200 | 9200 |

   所有連接埠只綁定至 `127.0.0.1`。API 預設位於 `http://localhost:8081`。

3. 只有 MySQL volume 第一次建立時，`schema.sql` 與 `data.sql` 才會由 MySQL initdb 載入；應用程式的 `spring.sql.init.mode` 為 `never`。
4. 若要清除資料並重新載入測試資料：

   ```bash
   docker compose down -v
   docker compose up -d
   ```

   `down -v` 會刪除 MySQL、Redis 與 Elasticsearch volumes 中的資料。

### 本機執行 Spring Boot

先以 Docker Compose 啟動相依服務，但只啟動資料庫、Redis 與 Elasticsearch：

```bash
docker compose up -d mysql redis elasticsearch
```

再使用 Maven Wrapper 啟動應用程式：

```bash
./mvnw spring-boot:run
```

Windows PowerShell：

```powershell
.\mvnw.cmd spring-boot:run
```

本機預設連線為 MySQL `localhost:3307`、Redis `localhost:6379`、Elasticsearch `localhost:9200`。

## 環境變數與登入

正式模式不是 `local` profile 時，ADMIN 帳號必須同時提供帳號與密碼，否則應用程式不會啟動。密碼可填明碼，程式啟動時會以 BCrypt 雜湊；也可直接提供 `$2a$`、`$2b$`、`$2y$` 或 `{bcrypt}` 格式的 BCrypt 值。

`.env.example` 包含完整範例：

| 變數 | 必填 | 預設/用途 |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | 否 | Compose 範例為 `prod`；只要不是 `local` 即使用正式安全設定 |
| `MYSQL_ROOT_PASSWORD` | 是 | MySQL root 密碼 |
| `MYSQL_DATABASE` | 是 | 建議為 `cramschool_db` |
| `MYSQL_USER` / `MYSQL_PASSWORD` | 是 | 應用程式連線 MySQL 的帳密 |
| `APP_SECURITY_ADMIN_USERNAME` | 是 | 管理員帳號；本機設定預設為 `boss` |
| `APP_SECURITY_ADMIN_PASSWORD` | 是 | 管理員密碼 |
| `APP_SECURITY_STAFF_USERNAME/PASSWORD` | 否 | 行政人員，角色 `STAFF` |
| `APP_SECURITY_TEACHER_USERNAME/PASSWORD` | 否 | 教師，角色 `TEACHER` |
| `APP_SECURITY_STUDENT_USERNAME/PASSWORD` | 否 | 學生，角色 `STUDENT` |

角色權限：

- `ADMIN`：可執行所有操作，包含作廢重開帳單與營收報表。
- `STAFF`：可執行一般管理與交易操作，但不能執行 ADMIN 限定功能。
- `TEACHER`、`STUDENT`：僅可讀取 `GET /api/**`，且必須有各自的帳密設定。
- `local` profile：停用 HTTP Basic，匿名使用者視為 ADMIN；只限本機開發，禁止正式環境使用。

本機免登入啟動：

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

## API 概覽

API 同時支援部分資源的 `/api/v1/...` 與簡短路徑；建議使用 `/api/v1` 版本路徑。

| 資源 | 主要路徑 | 功能 |
|---|---|---|
| 學生 | `/api/v1/students` | 建立、更新、列表、明細、搜尋 |
| 家庭 | `/api/v1/family-groups` | 家庭群組列表 |
| 課程 | `/api/v1/courses` | 課程列表 |
| 選課 | `/api/v1/enrollments` | 選課列表 |
| 帳單 | `/api/v1/invoices` | 計費試算、建立、列表、明細、作廢重開 |
| 帳單項目 | `/api/v1/invoice-items` | 帳單項目列表 |
| 收款 | `/api/v1/payments` | 收款、列表、收據、轉帳末五碼搜尋 |
| 報表 | `/api/v1/reports/dashboard-summary` | 儀表板營收摘要 |

GET API 需要登入；POST、PUT、PATCH、DELETE 預設只允許 `ADMIN` 或 `STAFF`。完整欄位格式請以各 Controller 的 DTO 與測試案例為準。

## 測試

一般測試使用 H2 測試資料庫，不需要啟動 MySQL。`compose-test` profile 也會停用 Elasticsearch repositories。

```bash
./mvnw test -Dtest='!ComposeIntegrationTest'
```

Windows PowerShell：

```powershell
.\mvnw.cmd test -Dtest="!ComposeIntegrationTest"
```

執行完整測試時，`ComposeIntegrationTest` 使用 H2 測試資料庫與 `compose-test` profile：

```bash
./mvnw test
```

## 注意事項

- `schema.sql` 含有 `DROP TABLE`，不要把 `spring.sql.init.mode` 改為 `always`。
- `.env`、實際密碼與正式資料庫資料不可提交至 Git。
- Docker Compose 的 app 服務使用容器內的服務名稱連線；本機執行則使用 `localhost` 連線設定。
