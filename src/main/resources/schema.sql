-- ========================================================
-- 補習班行政管理系統資料庫綱要 (Cram School ERP Database Schema)
-- 適用規模：50～200人 國中小/高中文理升學補習班
-- 核心特性：
-- 1. 小五~國三英數自階梯式單價遞減 (1科2000, 2科各1900, 3科各1800)
-- 2. 高中每科固定2500，總複習固定600
-- 3. 特殊價全手動輸入，不計入階梯科目數 N
-- 4. 月中加選作廢舊帳單、舊款自動結轉抵扣
-- 5. 支援收據各科目單價、折扣與特殊價備註完整列印
-- ========================================================

SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS cramschool_db 
    CHARACTER SET utf8mb4 
    COLLATE utf8mb4_unicode_ci;

USE cramschool_db;

-- --------------------------------------------------------
-- 1. 家庭群組表 (用於串聯手足關係)
-- --------------------------------------------------------
DROP TABLE IF EXISTS payments;
DROP TABLE IF EXISTS invoice_items;
DROP TABLE IF EXISTS invoices;
DROP TABLE IF EXISTS enrollments;
DROP TABLE IF EXISTS courses;
DROP TABLE IF EXISTS students;
DROP TABLE IF EXISTS family_groups;

CREATE TABLE family_groups (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '家庭群組ID',
    parent_name VARCHAR(50) NOT NULL COMMENT '主要聯絡家長姓名',
    parent_phone VARCHAR(20) NOT NULL COMMENT '主要聯絡電話 (也是搜尋依據)',
    address VARCHAR(255) DEFAULT NULL COMMENT '通訊住址',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立時間'
) ENGINE=InnoDB COMMENT='家庭手足群組資料表';

-- --------------------------------------------------------
-- 2. 學生學籍表 (Student Profile)
-- --------------------------------------------------------
CREATE TABLE students (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '學生流水號/學號ID',
    family_group_id BIGINT DEFAULT NULL COMMENT '所屬家庭群組ID',
    name VARCHAR(50) NOT NULL COMMENT '學生姓名',
    school_name VARCHAR(50) DEFAULT NULL COMMENT '就讀學校 (如: 光華國中、成功高中)',
    grade_level VARCHAR(20) NOT NULL COMMENT '就讀年級 (小五, 小六, 國一, 國二, 國三, 高一, 高二, 高三)',
    parent_name VARCHAR(50) NOT NULL COMMENT '家長姓名',
    parent_phone VARCHAR(20) NOT NULL COMMENT '家長手機號碼 (櫃檯搜尋與對帳核心)',
    emergency_phone VARCHAR(20) DEFAULT NULL COMMENT '緊急聯絡電話',
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT '學籍狀態: ACTIVE(在讀), SUSPENDED(休學), LEFT(離班)',
    note TEXT DEFAULT NULL COMMENT '學生學習/生活備註 (過敏、接送須知等)',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建檔時間',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    CONSTRAINT fk_students_family FOREIGN KEY (family_group_id) REFERENCES family_groups(id) ON DELETE SET NULL,
    INDEX idx_parent_phone (parent_phone),
    INDEX idx_name (name),
    INDEX idx_grade_level (grade_level),
    INDEX idx_status (status)
) ENGINE=InnoDB COMMENT='學生學籍基本資料表';

-- --------------------------------------------------------
-- 3. 班級課程表 (Courses)
-- --------------------------------------------------------
CREATE TABLE courses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '課程班級ID',
    course_code VARCHAR(30) NOT NULL UNIQUE COMMENT '課程代碼 (如: J2-MATH-A, H1-ENG)',
    name VARCHAR(100) NOT NULL COMMENT '課程名稱 (如: 國二數學A班、高一英文特訓班)',
    category VARCHAR(20) NOT NULL COMMENT '科目類別: ENGLISH(英文), MATH(數學), SCIENCE(自然), REVIEW(總複習)',
    target_stage VARCHAR(20) NOT NULL COMMENT '適用學段: JUNIOR(國中小: 小五~國三), SENIOR(高中: 高一~高三)',
    standard_price DECIMAL(10, 2) NOT NULL COMMENT '表定標準價格 (國中小英數自為2000, 高中為2500, 總複習為600)',
    book_price DECIMAL(10, 2) NOT NULL DEFAULT 800.00 COMMENT '書費 (一般科目800，總複習1000)',
    teacher_name VARCHAR(50) DEFAULT NULL COMMENT '授課老師姓名',
    classroom VARCHAR(50) DEFAULT NULL COMMENT '授課教室',
    weekly_schedule VARCHAR(100) DEFAULT NULL COMMENT '上課時間描述 (如: 每週二 18:30-21:30)',
    is_active BOOLEAN NOT NULL DEFAULT TRUE COMMENT '是否仍在開班中',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立時間'
) ENGINE=InnoDB COMMENT='班級課程設定表';

-- --------------------------------------------------------
-- 4. 學生選課關聯表 (Enrollments)
-- --------------------------------------------------------
CREATE TABLE enrollments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '選課關聯ID',
    student_id BIGINT NOT NULL COMMENT '學生ID',
    course_id BIGINT NOT NULL COMMENT '課程班級ID',
    joined_date DATE NOT NULL COMMENT '入班上課日期',
    is_active BOOLEAN NOT NULL DEFAULT TRUE COMMENT '是否目前修習中 (退選時改為false)',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立時間',
    CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE CASCADE,
    CONSTRAINT fk_enrollments_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE RESTRICT,
    UNIQUE KEY uk_student_active_course (student_id, course_id)
) ENGINE=InnoDB COMMENT='學生目前選課修習表';

-- --------------------------------------------------------
-- 5. 帳單主表 (Invoices) - 支援月中加選作廢重開與舊款結轉
-- --------------------------------------------------------
CREATE TABLE invoices (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '帳單流水號PK',
    invoice_no VARCHAR(32) NOT NULL UNIQUE COMMENT '對外唯一帳單單號 (如: INV-202611-0088)',
    student_id BIGINT NOT NULL COMMENT '學生ID',
    student_name VARCHAR(50) NOT NULL COMMENT '開單時學生姓名 (歷史快照)',
    grade_level VARCHAR(20) NOT NULL COMMENT '開單時年級 (小五~高三，計價依據快照)',
    term_name VARCHAR(50) NOT NULL COMMENT '收費期別 (如: 2026年11月份學費、2026秋季期繳)',
    
    -- 金額結構
    standard_total DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '標準科目原價總和 (未折讓前的標準定價加總)',
    step_discount_total DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '國中小英數自階梯多科折讓總額 (每科折100/200)',
    book_total DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '書費小計',
    manual_total DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '手動特殊價項目金額小計',
    
    payable_amount DECIMAL(10, 2) NOT NULL COMMENT '本帳單應繳總額 (= standard_total - step_discount_total + book_total + manual_total)',
    transferred_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '由前一張被作廢舊帳單結轉抵扣之金額 (Prepaid Credit)',
    paid_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '實際在此張新單收訖之累計金額',
    
    -- 狀態與生命週期
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT '狀態: PENDING(未繳), PARTIAL(部分繳納), PAID(全額繳清), VOID(已作廢)',
    due_date DATE DEFAULT NULL COMMENT '繳費截止日期',
    
    -- 作廢重開與審計軌跡
    void_reason VARCHAR(255) DEFAULT NULL COMMENT '作廢原因 (如: 月中加報數學科，作廢重開)',
    replaced_by_invoice_id BIGINT DEFAULT NULL COMMENT '被哪一張新帳單所取代 (加選作廢時指向新單ID)',
    replaced_from_invoice_id BIGINT DEFAULT NULL COMMENT '繼承自哪一張作廢舊單 (新單指向被作廢之舊單ID)',
    created_by VARCHAR(50) NOT NULL COMMENT '開單行政人員帳號',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '帳單開立時間',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    
    CONSTRAINT fk_invoices_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE RESTRICT,
    INDEX idx_invoice_no (invoice_no),
    INDEX idx_status (status),
    INDEX idx_term (term_name),
    INDEX idx_due_date (due_date)
) ENGINE=InnoDB COMMENT='學費請款帳單主表';

-- --------------------------------------------------------
-- 6. 帳單細項表 (Invoice Items) - 支援收據列印各科實收與特殊價備註
-- --------------------------------------------------------
CREATE TABLE invoice_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '細項流水號',
    invoice_id BIGINT NOT NULL COMMENT '關聯之帳單ID',
    course_id BIGINT DEFAULT NULL COMMENT '關聯課程ID (手動特殊項目可為NULL)',
    
    item_category VARCHAR(30) NOT NULL COMMENT '細項類別: JUNIOR_STANDARD(國中小階梯), SENIOR_FIXED(高中固定2500), REVIEW_FIXED(總複習600), MANUAL_CUSTOM(手動特殊價)',
    title VARCHAR(100) NOT NULL COMMENT '收據上印出的科目名稱 (如: 國二英文、高一數學、插班講義費)',
    
    unit_price DECIMAL(10, 2) NOT NULL COMMENT '基準原價單價 (2000, 2500, 600, 或手動基準價)',
    discount_amount DECIMAL(10, 2) NOT NULL DEFAULT 0.00 COMMENT '單科階梯折扣金額 (如: 0, 100, 200)',
    actual_amount DECIMAL(10, 2) NOT NULL COMMENT '本項最終實收金額 (= unit_price - discount_amount 或 手動指定價)',
    
    is_custom_price BOOLEAN NOT NULL DEFAULT FALSE COMMENT '是否為特殊價/自訂價 (若是則不計入國中小階梯N)',
    custom_note VARCHAR(255) DEFAULT NULL COMMENT '特殊價備註 (列印於收據科目名稱下方，如: 親友優惠、插班兩週)',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '建立時間',
    
    CONSTRAINT fk_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE,
    INDEX idx_item_category (item_category)
) ENGINE=InnoDB COMMENT='帳單細項明細表 (供收據單科列印)';

-- --------------------------------------------------------
-- 7. 實際收款流水紀錄表 (Payments) - 對帳消帳與收據開立
-- --------------------------------------------------------
CREATE TABLE payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '收款紀錄流水號PK',
    receipt_no VARCHAR(32) NOT NULL UNIQUE COMMENT '正式電子收據編號 (如: REC-20261105-0012)',
    invoice_id BIGINT NOT NULL COMMENT '關聯核銷之帳單ID',
    student_id BIGINT NOT NULL COMMENT '付款學生ID',
    
    amount DECIMAL(10, 2) NOT NULL COMMENT '本次實收入帳金額',
    pay_method VARCHAR(20) NOT NULL COMMENT '付款方式: CASH(現金), BANK_TRANSFER(銀行匯款), CREDIT_CARD(信用卡), LINE_PAY(行動支付)',
    transfer_last_five VARCHAR(10) DEFAULT NULL COMMENT '銀行匯款帳號末五碼 (櫃檯對帳核心)',
    
    received_by VARCHAR(50) NOT NULL COMMENT '經手收費之櫃檯行政帳號',
    note VARCHAR(255) DEFAULT NULL COMMENT '收款經手備註 (如: 媽媽親送現金、先付訂金2000)',
    received_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '入帳時間',
    
    CONSTRAINT fk_payments_invoice FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE RESTRICT,
    CONSTRAINT fk_payments_student FOREIGN KEY (student_id) REFERENCES students(id) ON DELETE RESTRICT,
    INDEX idx_receipt_no (receipt_no),
    INDEX idx_transfer_last_five (transfer_last_five),
    INDEX idx_received_at (received_at)
) ENGINE=InnoDB COMMENT='收款流水紀錄表';
