# 補習班行政管理系統 (Cram School ERP Backend)

本專案目錄結構嚴格遵循以下扁平分層設計：
```text
Src/main/
├── java/com/gtalent/project/
│   ├── config/             # Spring Security, Async 執行緒池, Redis 設定
│   ├── controller/         # Student, Invoice, Payment, Report API 控制器
│   ├── model/              # 實體 Entity、DTOs (Record)、ES Documents
│   ├── repository/         # JPA 與 Elasticsearch 資料存取介面
│   ├── service/            # 促銷階梯計費引擎、月中加選作廢結轉、收款鎖、ES 同步
│   └── ProjectApplication.java  # Spring Boot 啟動入口
└── resources/
    ├── static/             # 靜態資源目錄
    ├── templates/          # 模板檔案目錄
    ├── application.yaml    # 資料庫、Redis 與 Elasticsearch 設定檔
    ├── data.sql            # 24門課、測試家庭、學生與加選結轉帳單
    └── schema.sql          # 補習班行政管理系統資料表結構
```

## 系統核心業務規則
1. **國中小英數自階梯式單價遞減**：
   - 報 1 科：2,000 元/科（總額 2,000）
   - 報 2 科：1,900 元/科（總額 3,800，每科折 100）
   - 報 3 科：1,800 元/科（總額 5,400，每科折 200）
2. **高中部固定計費**：高一至高三英數自每科固定 2,500 元。
3. **英數自總複習專案**：每科固定 600 元，獨立計費。
4. **特殊價項目**：整筆資料手動輸入名稱與金額，不計入國中小階梯科數 N。
5. **月中加選換班**：舊單標記為 `VOID`，已繳款項結轉為新單抵扣項，開立新整合單補退差額。
6. **收據列印**：清楚條列各科實收單價與手動備註。

## 快速啟動
1. 啟動依賴環境（MySQL 8.0, Redis 7.0, Elasticsearch 8.11）：
   ```bash
   docker-compose up -d mysql redis elasticsearch
   ```
   `schema.sql` 與 `data.sql` 只會在 MySQL **第一次建立資料庫**時自動載入（docker initdb）。
   應用程式啟動時**不會**再執行這兩支 SQL（`spring.sql.init.mode: never`），重啟不會清除資料。
   若要重置成測試資料：`docker-compose down -v` 後重新啟動（⚠️ 會刪除所有資料）。

2. 設定登入帳密並啟動後端（正式模式，所有頁面與 API 都需要 HTTP Basic 登入）：
   ```bash
   export APP_SECURITY_ADMIN_PASSWORD='請換成強密碼'   # 必填，未設定時拒絕啟動
   export APP_SECURITY_STAFF_PASSWORD='請換成強密碼'   # 選填，未設定則不建立行政人員帳號
   mvn clean spring-boot:run
   ```
   | 環境變數 | 預設值 | 說明 |
   |---|---|---|
   | `APP_SECURITY_ADMIN_USERNAME` | `boss` | 管理員（ADMIN + STAFF） |
   | `APP_SECURITY_ADMIN_PASSWORD` | （無，必填） | 可填明碼（啟動時以 BCrypt 雜湊）或 `{bcrypt}$2a$...` 雜湊值 |
   | `APP_SECURITY_STAFF_USERNAME` | `staff` | 行政人員（STAFF） |
   | `APP_SECURITY_STAFF_PASSWORD` | （無） | 同上 |

   作廢重開帳單、營收報表僅限 ADMIN；其他功能 ADMIN / STAFF 皆可使用。

   使用 docker-compose 一併啟動 app 時，請在專案根目錄的 `.env` 設定上述變數（勿提交進版控）。
   所有服務的連接埠都只綁定在 `127.0.0.1`。

本機開發可啟用 `local` profile 免登入使用 API：
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```
此 profile 會停用登入並讓匿名使用者擁有 ADMIN 權限；請勿在正式環境啟用。

## 測試
```bash
mvn test -Dtest='!ComposeIntegrationTest'   # 不需外部服務
mvn test                                    # ComposeIntegrationTest 需先 docker-compose 啟動 MySQL/Redis/ES
```
