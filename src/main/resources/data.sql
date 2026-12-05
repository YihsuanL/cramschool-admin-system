-- ========================================================
-- 補習班預設課程與測試資料 (Cram School ERP Seed Data)
-- 涵蓋範圍：
-- 1. 小五～高三（共 7 個年級）：英文、數學、自然
-- 2. 會考/學測英數自總複習：英文總複習、數學總複習、自然總複習
-- 3. 測試家庭、學生、選課、加選作廢與結轉帳單
-- ========================================================

SET NAMES utf8mb4;

USE cramschool_db;

-- --------------------------------------------------------
-- 1. 建立班級課程 (Courses)
-- 定價規則：
-- - 小五~國三 (JUNIOR) 英數自：標準價 2000
-- - 高一~高三 (SENIOR) 英數自：標準價 2500
-- - 英數自總複習 (REVIEW)：標準價 600
-- --------------------------------------------------------

-- (1) 小五 (Grade 5)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('G5-ENG', '小五英文實力班', 'ENGLISH', 'JUNIOR', 2000.00, 'Emily老師', '每週一 18:30-20:30'),
('G5-MATH', '小五數學資優班', 'MATH', 'JUNIOR', 2000.00, '張老師', '每週三 18:30-20:30'),
('G5-SCI', '小五自然探索班', 'SCIENCE', 'JUNIOR', 2000.00, '林老師', '每週五 18:30-20:30');

-- (2) 小六 (Grade 6)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('G6-ENG', '小六英文精修班', 'ENGLISH', 'JUNIOR', 2000.00, 'Emily老師', '每週二 18:30-20:30'),
('G6-MATH', '小六數學資優班', 'MATH', 'JUNIOR', 2000.00, '張老師', '每週四 18:30-20:30'),
('G6-SCI', '小六自然實驗班', 'SCIENCE', 'JUNIOR', 2000.00, '林老師', '每週六 09:30-11:30');

-- (3) 國一 (Grade 7)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('J1-ENG', '國一英文先修班', 'ENGLISH', 'JUNIOR', 2000.00, 'David老師', '每週一 18:30-21:00'),
('J1-MATH', '國一數學核心班', 'MATH', 'JUNIOR', 2000.00, '陳主任', '每週三 18:30-21:00'),
('J1-SCI', '國一自然探索班', 'SCIENCE', 'JUNIOR', 2000.00, '黃老師', '每週五 18:30-21:00');

-- (4) 國二 (Grade 8)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('J2-ENG', '國二英文實力班', 'ENGLISH', 'JUNIOR', 2000.00, 'David老師', '每週二 18:30-21:00'),
('J2-MATH', '國二數學進階班', 'MATH', 'JUNIOR', 2000.00, '陳主任', '每週四 18:30-21:00'),
('J2-SCI', '國二理化菁英班', 'SCIENCE', 'JUNIOR', 2000.00, '黃老師', '每週六 13:30-16:00');

-- (5) 國三 (Grade 9 - 會考衝刺)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('J3-ENG', '國三英文會考班', 'ENGLISH', 'JUNIOR', 2000.00, 'David老師', '每週一 18:30-21:30'),
('J3-MATH', '國三數學會考班', 'MATH', 'JUNIOR', 2000.00, '陳主任', '每週三 18:30-21:30'),
('J3-SCI', '國三理化地科會考班', 'SCIENCE', 'JUNIOR', 2000.00, '黃老師', '每週五 18:30-21:30');

-- (6) 高一 (Grade 10)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('H1-ENG', '高一英文領航班', 'ENGLISH', 'SENIOR', 2500.00, 'Sarah老師', '每週二 18:30-21:30'),
('H1-MATH', '高一數學拓樸班', 'MATH', 'SENIOR', 2500.00, '何老師', '每週四 18:30-21:30'),
('H1-SCI', '高一物理化學整合班', 'SCIENCE', 'SENIOR', 2500.00, '郭老師', '每週六 09:00-12:00');

-- (7) 高二 (Grade 11)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('H2-ENG', '高二英文頂標班', 'ENGLISH', 'SENIOR', 2500.00, 'Sarah老師', '每週三 18:30-21:30'),
('H2-MATH', '高二數學進階班', 'MATH', 'SENIOR', 2500.00, '何老師', '每週五 18:30-21:30'),
('H2-SCI', '高二分科物化班', 'SCIENCE', 'SENIOR', 2500.00, '郭老師', '每週六 13:30-16:30');

-- (8) 高三 (Grade 12 - 學測分科)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, teacher_name, weekly_schedule) VALUES
('H3-ENG', '高三英文學測衝刺班', 'ENGLISH', 'SENIOR', 2500.00, 'Sarah老師', '每週一 18:30-21:30'),
('H3-MATH', '高三數學學測衝刺班', 'MATH', 'SENIOR', 2500.00, '何老師', '每週四 18:30-21:30'),
('H3-SCI', '高三自然學測衝刺班', 'SCIENCE', 'SENIOR', 2500.00, '郭老師', '每週日 09:00-12:00');

-- (9) 總複習課程 (英、數、自 獨立總複習 - 每科 600)
INSERT INTO courses (course_code, name, category, target_stage, standard_price, book_price, teacher_name, weekly_schedule) VALUES
('REV-ENG', '英文總複習專案班', 'REVIEW', 'JUNIOR', 600.00, 1000.00, 'David老師', '每週日 13:30-15:30'),
('REV-MATH', '數學總複習專案班', 'REVIEW', 'JUNIOR', 600.00, 1000.00, '陳主任', '每週日 15:40-17:40'),
('REV-SCI', '自然總複習專案班', 'REVIEW', 'JUNIOR', 600.00, 1000.00, '黃老師', '每週日 18:30-20:30');

UPDATE courses SET book_price = 1000.00 WHERE target_stage = 'SENIOR';

-- --------------------------------------------------------
-- 2. 測試家庭與學生 (Families & Students)
-- --------------------------------------------------------
INSERT INTO family_groups (id, parent_name, parent_phone, address) VALUES
(1, '陳爸爸', '0912345678', '台北市大安區和平東路二段'),
(2, '李媽媽', '0988776655', '台北市中正區羅斯福路三段');

INSERT INTO students (id, family_group_id, name, school_name, grade_level, parent_name, parent_phone, status, note) VALUES
-- 陳家兩手足
(1, 1, '陳大明', '光華國中', '國二', '陳爸爸', '0912345678', 'ACTIVE', '數學基礎佳，需加強理化計算'),
(2, 1, '陳小美', '光華國小', '小五', '陳爸爸', '0912345678', 'ACTIVE', '英文聽力佳，下課需家長接送'),
-- 李家學生 (高中)
(3, 2, '李子豪', '建國中學', '高一', '李媽媽', '0988776655', 'ACTIVE', '目標醫科，週六晚上常留班自習');

-- --------------------------------------------------------
-- 3. 測試學生選課 (Enrollments)
-- --------------------------------------------------------
-- 陳大明 (國二): 報名英文、數學
INSERT INTO enrollments (student_id, course_id, joined_date, is_active) VALUES
(1, 10, '2026-09-01', TRUE), -- J2-ENG
(1, 11, '2026-09-01', TRUE); -- J2-MATH

-- 陳小美 (小五): 報名英文
INSERT INTO enrollments (student_id, course_id, joined_date, is_active) VALUES
(2, 1, '2026-09-01', TRUE);  -- G5-ENG

-- 李子豪 (高一): 報名高一英文、高一數學
INSERT INTO enrollments (student_id, course_id, joined_date, is_active) VALUES
(3, 16, '2026-09-01', TRUE), -- H1-ENG
(3, 17, '2026-09-01', TRUE); -- H1-MATH

-- --------------------------------------------------------
-- 4. 示範情境：國二陳大明「月中加選自然與總複習，舊單作廢結轉」帳單數據
-- --------------------------------------------------------

-- [第一階段] 11月初原本帳單：只報 英文、數學 (2科階梯價 各1900 = 3800，已全額繳清)
INSERT INTO invoices (
    id, invoice_no, student_id, student_name, grade_level, term_name,
    standard_total, step_discount_total, manual_total, payable_amount,
    transferred_amount, paid_amount, status, due_date, void_reason,
    replaced_by_invoice_id, created_by
) VALUES (
    1, 'INV-202611-0010', 1, '陳大明', '國二', '2026年11月份學費',
    4000.00, 200.00, 0.00, 3800.00,
    0.00, 3800.00, 'VOID', '2026-11-10', '月中加報理化班與數學總複習，原單作廢重開',
    2, 'admin_joyce'
);

INSERT INTO invoice_items (invoice_id, course_id, item_category, title, unit_price, discount_amount, actual_amount, is_custom_price) VALUES
(1, 10, 'JUNIOR_STANDARD', '國二英文實力班 (2科合報階梯價)', 2000.00, 100.00, 1900.00, FALSE),
(1, 11, 'JUNIOR_STANDARD', '國二數學進階班 (2科合報階梯價)', 2000.00, 100.00, 1900.00, FALSE);

-- 第一階段收款紀錄
INSERT INTO payments (receipt_no, invoice_id, student_id, amount, pay_method, transfer_last_five, received_by, note) VALUES
('REC-20261102-0001', 1, 1, 3800.00, 'BANK_TRANSFER', '88712', 'admin_joyce', '陳爸爸網銀匯款全額');

-- [第二階段] 11月中加選後的新帳單：
-- 包含：英文、數學、自然 (3科階梯價 各1800 = 5400) + 數學總複習 (600) + 特殊價講義 (200)
-- 應繳總計: 5400 + 600 + 200 = 6200
-- 舊單結轉: -3800
-- 實際需補繳: 2400 (已繳清)
INSERT INTO invoices (
    id, invoice_no, student_id, student_name, grade_level, term_name,
    standard_total, step_discount_total, manual_total, payable_amount,
    transferred_amount, paid_amount, status, due_date, replaced_from_invoice_id, created_by
) VALUES (
    2, 'INV-202611-0025', 1, '陳大明', '國二', '2026年11月份學費(更正版)',
    6600.00, 600.00, 200.00, 6200.00,
    3800.00, 2400.00, 'PAID', '2026-11-20', 1, 'admin_joyce'
);

INSERT INTO invoice_items (invoice_id, course_id, item_category, title, unit_price, discount_amount, actual_amount, is_custom_price, custom_note) VALUES
(2, 10, 'JUNIOR_STANDARD', '國二英文實力班 (3科合報階梯價)', 2000.00, 200.00, 1800.00, FALSE, NULL),
(2, 11, 'JUNIOR_STANDARD', '國二數學進階班 (3科合報階梯價)', 2000.00, 200.00, 1800.00, FALSE, NULL),
(2, 12, 'JUNIOR_STANDARD', '國二理化菁英班 (3科合報階梯價)', 2000.00, 200.00, 1800.00, FALSE, NULL),
(2, 26, 'REVIEW_FIXED', '數學總複習專案班', 600.00, 0.00, 600.00, FALSE, '會考複習獨立計費'),
(2, NULL, 'MANUAL_CUSTOM', '理化實驗講義費 (特殊價)', 200.00, 0.00, 200.00, TRUE, '插班半期講義手動優惠價');

-- 第二階段補繳收款紀錄
INSERT INTO payments (receipt_no, invoice_id, student_id, amount, pay_method, transfer_last_five, received_by, note) VALUES
('REC-20261115-0018', 2, 1, 2400.00, 'CASH', NULL, 'admin_joyce', '陳爸爸到櫃檯補繳差額現金');

-- 第二階段有效選課：陳大明加選國二自然與數學總複習
INSERT INTO enrollments (student_id, course_id, joined_date, is_active) VALUES
(1, 12, '2026-11-15', TRUE), -- J2-SCI
(1, 26, '2026-11-15', TRUE); -- REV-MATH
