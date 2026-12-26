-- ============================================================
-- Master Data: Default Japanese Standard Work Shift & Holidays
-- ============================================================

INSERT INTO work_shifts (code, name, start_time, end_time, break_start, break_end, grace_minutes, is_default)
VALUES ('STD_JP', 'Standard Japan Shift (09:00 - 18:00)', '09:00:00', '18:00:00', '12:00:00', '13:00:00', 5, TRUE);

INSERT INTO departments (code, name, name_ja) VALUES
('ENG', 'Engineering Department', '開発部'),
('HR', 'Human Resources & GA', '人事総務部'),
('QA', 'Quality Assurance', '品質保証部');

-- Japanese National Holidays (2026 - 2027)
INSERT INTO holidays (holiday_date, name, name_ja, is_national) VALUES
('2026-01-01', 'New Year''s Day', '元日', TRUE),
('2026-05-03', 'Constitution Memorial Day', '憲法記念日', TRUE),
('2026-05-04', 'Greenery Day', 'みどりの日', TRUE),
('2026-05-05', 'Children''s Day', 'こどもの日', TRUE),
('2026-11-03', 'Culture Day', '文化の日', TRUE),
('2026-11-23', 'Labor Thanksgiving Day', '勤労感謝の日', TRUE),
('2027-01-01', 'New Year''s Day', '元日', TRUE),
('2027-01-11', 'Coming of Age Day', '成人の日', TRUE),
('2027-02-11', 'National Foundation Day', '建国記念の日', TRUE),
('2027-02-23', 'Emperor''s Birthday', '天皇誕生日', TRUE),
('2027-03-21', 'Vernal Equinox Day', '春分の日', TRUE),
('2027-04-29', 'Showa Day', '昭和の日', TRUE),
('2027-05-03', 'Constitution Memorial Day', '憲法記念日', TRUE),
('2027-05-04', 'Greenery Day', 'みどりの日', TRUE),
('2027-05-05', 'Children''s Day', 'こどもの日', TRUE);
