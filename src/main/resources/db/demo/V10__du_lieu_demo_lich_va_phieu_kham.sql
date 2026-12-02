-- V10 — Dữ liệu demo lịch hẹn, phiếu khám, hồ sơ bệnh án.
-- Phụ thuộc V9 (nhân viên, ca, khách, dịch vụ đã có).
-- Idempotent: IF NOT EXISTS quanh mọi lần chèn.
-- Lưu ý: SQL Server không cho phép + giữa 2 giá trị DATETIME2,
-- nên ngày+giờ được ghép bằng chuỗi ISO 'YYYY-MM-DDTHH:MM:SS'.
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO

-- 1. Hồ sơ bệnh án cho 5 khách hàng V9
IF NOT EXISTS (SELECT 1 FROM HoSoBenhAn WHERE maHSBA = 'HS00001')
    INSERT INTO HoSoBenhAn (maHSBA, maKH, tienSuBenh)
    VALUES ('HS00001', 'KH00001', N'Không có tiền sử bệnh lý đặc biệt.');

IF NOT EXISTS (SELECT 1 FROM HoSoBenhAn WHERE maHSBA = 'HS00002')
    INSERT INTO HoSoBenhAn (maHSBA, maKH, tienSuBenh)
    VALUES ('HS00002', 'KH00002', N'Tiền sử dị ứng thuốc kháng sinh nhóm penicillin.');

IF NOT EXISTS (SELECT 1 FROM HoSoBenhAn WHERE maHSBA = 'HS00003')
    INSERT INTO HoSoBenhAn (maHSBA, maKH, tienSuBenh)
    VALUES ('HS00003', 'KH00003', N'Đau răng định kỳ, răng sâu tái phát.');

IF NOT EXISTS (SELECT 1 FROM HoSoBenhAn WHERE maHSBA = 'HS00004')
    INSERT INTO HoSoBenhAn (maHSBA, maKH, tienSuBenh)
    VALUES ('HS00004', 'KH00004', N'Vô sinh, răng khôn mọc lệch.');

IF NOT EXISTS (SELECT 1 FROM HoSoBenhAn WHERE maHSBA = 'HS00005')
    INSERT INTO HoSoBenhAn (maHSBA, maKH, tienSuBenh)
    VALUES ('HS00005', 'KH00005', N'Cao huyết áp, tiểu đường type 2, cần lưu ý khi điều trị.');
GO

-- 2. Lịch hẹn demo: 5 trạng thái × nhiều khách, giờ hẹn tăng dần trong ngày
-- Ngày gốc + hàm ghép ngày giờ kiểu ISO
DECLARE @homNay DATE = CAST(GETDATE() AS DATE);
DECLARE @mai DATE = DATEADD(DAY, 1, @homNay);
DECLARE @ngayKia DATE = DATEADD(DAY, 2, @homNay);
DECLARE @cach15Ngay DATE = DATEADD(DAY, -15, @homNay); -- quá khứ cho HOAN_TAT
DECLARE @cach20Ngay DATE = DATEADD(DAY, -20, @homNay); -- quá khứ cho DA_HUY

-- LH00001–00003: DA_DAT (đã đặt, chưa đến) — hôm nay và mai
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000001')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000001', 'KH00001', 'NS002', 'DV001', NULL,
            CAST(CAST(@mai AS varchar(10)) + 'T09:00:00' AS DATETIME2(0)), 'DA_DAT', N'Khách đặt qua điện thoại', NULL);

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000002')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000002', 'KH00002', 'NS003', 'DV002', NULL,
            CAST(CAST(@mai AS varchar(10)) + 'T10:30:00' AS DATETIME2(0)), 'DA_DAT', N'Tái khám sau 1 tuần', NULL);

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000003')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000003', 'KH00003', 'NS002', 'DV003', NULL,
            CAST(CAST(@ngayKia AS varchar(10)) + 'T14:00:00' AS DATETIME2(0)), 'DA_DAT', NULL, NULL);

-- LH00004–00006: DA_DEN (đã đến, chờ khám) — hôm nay
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000004')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000004', 'KH00004', 'NS002', 'DV001', NULL,
            CAST(CAST(@homNay AS varchar(10)) + 'T08:30:00' AS DATETIME2(0)), 'DA_DEN', N'Khách đã check-in', NULL);

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000005')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000005', 'KH00005', 'NS003', 'DV005', NULL,
            CAST(CAST(@homNay AS varchar(10)) + 'T11:00:00' AS DATETIME2(0)), 'DA_DEN', N'Khách đã đến, chờ nha sĩ', NULL);

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000006')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000006', 'KH00001', 'NS002', 'DV002', NULL,
            CAST(CAST(@homNay AS varchar(10)) + 'T15:00:00' AS DATETIME2(0)), 'DA_DEN', NULL, NULL);

-- LH00007–00009: HOAN_TAT (đã hoàn tất) — 15 ngày trước
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000007')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000007', 'KH00002', 'NS002', 'DV001', NULL,
            CAST(CAST(@cach15Ngay AS varchar(10)) + 'T09:00:00' AS DATETIME2(0)), 'HOAN_TAT', N'Lấy cao răng thành công', NULL);

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000008')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000008', 'KH00003', 'NS003', 'DV002', NULL,
            CAST(CAST(@cach15Ngay AS varchar(10)) + 'T10:30:00' AS DATETIME2(0)), 'HOAN_TAT', N'Trám răng hoàn tất', NULL);

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000009')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000009', 'KH00004', 'NS002', 'DV003', NULL,
            CAST(CAST(@cach15Ngay AS varchar(10)) + 'T14:00:00' AS DATETIME2(0)), 'HOAN_TAT', N'Nhổ răng khôn, không có biến chứng', NULL);

-- LH00010–00015: DA_HUY (khách hủy nhiều lần) — test logic đếm hủy 30 ngày
-- KH00005 hủy 4 lần trong 30 ngày (vượt ngưỡng 3 lần theo task 7)
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000010')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000010', 'KH00005', 'NS002', 'DV001', NULL,
            CAST(CAST(@cach20Ngay AS varchar(10)) + 'T09:00:00' AS DATETIME2(0)), 'DA_HUY', NULL, N'Khách đột xuất bận công việc');

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000011')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000011', 'KH00005', 'NS003', 'DV002', NULL,
            CAST(CAST(DATEADD(DAY, -18, @homNay) AS varchar(10)) + 'T10:00:00' AS DATETIME2(0)), 'DA_HUY', NULL, N'Chuyển công tác đột xuất');

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000012')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000012', 'KH00005', 'NS002', 'DV003', NULL,
            CAST(CAST(DATEADD(DAY, -12, @homNay) AS varchar(10)) + 'T14:30:00' AS DATETIME2(0)), 'DA_HUY', NULL, N'Gia đình có việc gấp');

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000013')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000013', 'KH00005', 'NS003', 'DV005', NULL,
            CAST(CAST(DATEADD(DAY, -5, @homNay) AS varchar(10)) + 'T11:00:00' AS DATETIME2(0)), 'DA_HUY', NULL, N'Không sắp xếp được thời gian');

-- KH00001 hủy 2 lần (dưới ngưỡng)
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000014')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000014', 'KH00001', 'NS002', 'DV003', NULL,
            CAST(CAST(DATEADD(DAY, -25, @homNay) AS varchar(10)) + 'T09:30:00' AS DATETIME2(0)), 'DA_HUY', NULL, N'Khách đổi lịch sang ngày khác');

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000015')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000015', 'KH00001', 'NS003', 'DV004', NULL,
            CAST(CAST(DATEADD(DAY, -10, @homNay) AS varchar(10)) + 'T15:00:00' AS DATETIME2(0)), 'DA_HUY', NULL, N'Chờ có kinh phí');

-- LH00016–00017: KHONG_DEN (không đến theo lịch)
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000016')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000016', 'KH00003', 'NS002', 'DV001', NULL,
            CAST(CAST(DATEADD(DAY, -8, @homNay) AS varchar(10)) + 'T08:00:00' AS DATETIME2(0)), 'KHONG_DEN', N'Khách không đến, không báo trước', NULL);

IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000017')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000017', 'KH00004', 'NS003', 'DV002', NULL,
            CAST(CAST(DATEADD(DAY, -6, @homNay) AS varchar(10)) + 'T10:00:00' AS DATETIME2(0)), 'KHONG_DEN', N'No show', NULL);
GO

-- 3. Phiếu khám demo: 3 phiếu (2 HOAN_TAT, 1 CHO_KHAM)
-- Lưu ý: trigger trg_KhoaChiTietPhieuKham chặn thêm chi tiết vào phiếu HOAN_TAT,
-- nên PK00001/00002 được tạo ở trạng thái DANG_KHAM, thêm chi tiết, sau đó
-- UPDATE lên HOAN_TAT (trigger chỉ chặn sửa KHI ĐÃ HOAN_TAT).
IF NOT EXISTS (SELECT 1 FROM PhieuKham WHERE maPK = 'PK000000001')
    INSERT INTO PhieuKham (maPK, maHSBA, maLH, maNV_LapPhieu, ngayLap, trangThai, loiDan)
    VALUES ('PK000000001', 'HS00002', 'LH000000007', 'LT002', DATEADD(DAY, -15, CAST(GETDATE() AS DATETIME2(0))), 'DANG_KHAM', N'Vệ sinh răng miệng thường xuyên, tái khám sau 6 tháng.');

-- PK00002: liên kết LH008 (HOAN_TAT), có chi tiết phiếu khám
IF NOT EXISTS (SELECT 1 FROM PhieuKham WHERE maPK = 'PK000000002')
    INSERT INTO PhieuKham (maPK, maHSBA, maLH, maNV_LapPhieu, ngayLap, trangThai, loiDan)
    VALUES ('PK000000002', 'HS00003', 'LH000000008', 'LT002', DATEADD(DAY, -15, CAST(GETDATE() AS DATETIME2(0))), 'DANG_KHAM', N'Tránh thức ăn cứng 24h, tái khám sau 1 tuần nếu đau.');

-- PK00003: không liên kết lịch hẹn (walk-in), CHO_KHAM
IF NOT EXISTS (SELECT 1 FROM PhieuKham WHERE maPK = 'PK000000003')
    INSERT INTO PhieuKham (maPK, maHSBA, maLH, maNV_LapPhieu, ngayLap, trangThai, loiDan)
    VALUES ('PK000000003', 'HS00001', NULL, 'LT002', CAST(GETDATE() AS DATETIME2(0)), 'CHO_KHAM', NULL);
GO

-- 4. Chi tiết phiếu khám (loaiGTGT theo LoaiDichVu, mucThueGTGT khớp V1)
-- PK001 — Lấy cao răng (KHONG_CHIU_THUE, thuế 0%)
IF NOT EXISTS (SELECT 1 FROM ChiTietPhieuKham WHERE maPK = 'PK000000001' AND maDV = 'DV001')
    INSERT INTO ChiTietPhieuKham (maPK, maDV, maNV_NhaSi, trieuChung, chanDoan, ketQuaDieuTri, donViTinh, soLuong, donGia, mucThueGTGT, loaiGTGT)
    VALUES ('PK000000001', 'DV001', 'NS002', N'Mảng bám răng nhiều, hơi thở có mùi', N'Viêm nướu nhẹ do vệ sinh kém', N'Làm sạch mảng bám thành công, nướu không còn sưng', N'Lần', 1, 150000, 0.00, N'KHONG_CHIU_THUE');

-- PK002 — Trám răng composite (KHONG_CHIU_THUE, thuế 0%)
IF NOT EXISTS (SELECT 1 FROM ChiTietPhieuKham WHERE maPK = 'PK000000002' AND maDV = 'DV002')
    INSERT INTO ChiTietPhieuKham (maPK, maDV, maNV_NhaSi, trieuChung, chanDoan, ketQuaDieuTri, donViTinh, soLuong, donGia, mucThueGTGT, loaiGTGT)
    VALUES ('PK000000002', 'DV002', 'NS003', N'Đau răng khi ăn đồ ngọt, lạnh', N'Sâu răng độ 2, răng số 36', N'Trám composite thành công, không còn đau', N'Răng', 1, 300000, 0.00, N'KHONG_CHIU_THUE');

-- PK003 — Walk-in, chưa có chi tiết (CHO_KHAM, nha sĩ chưa thăm khám)
GO

-- 4b. Chuyển 2 phiếu khám đã đủ chi tiết lên HOAN_TAT
-- (guard trangThai = 'DANG_KHAM' để chạy lại không đụng trigger)
UPDATE PhieuKham
SET trangThai = 'HOAN_TAT'
WHERE maPK IN ('PK000000001', 'PK000000002')
  AND trangThai = 'DANG_KHAM';
GO

-- 5. Lịch hẹn tái khám (maPKNguon liên kết phiếu khám)
-- (biến @homNay phải khai báo lại vì GO phía trên đã kết thúc batch)
DECLARE @homNay DATE = CAST(GETDATE() AS DATE);
-- LH00018: tái khám sau PK001 (6 tháng sau ngày khám = 165 ngày kể từ hôm nay)
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000018')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000018', 'KH00002', 'NS002', 'DV001', 'PK000000001',
            CAST(CAST(DATEADD(DAY, 165, @homNay) AS varchar(10)) + 'T09:00:00' AS DATETIME2(0)), 'DA_DAT', N'Tái khám sau 6 tháng', NULL);

-- LH00019: tái khám sau PK002 (1 tuần sau ngày khám = 8 ngày trước hôm nay, đã hoàn tất)
IF NOT EXISTS (SELECT 1 FROM LichHen WHERE maLH = 'LH000000019')
    INSERT INTO LichHen (maLH, maKH, maNV, maDV, maPKNguon, ngayGioHen, trangThai, ghiChu, lyDoHuy)
    VALUES ('LH000000019', 'KH00003', 'NS003', 'DV002', 'PK000000002',
            CAST(CAST(DATEADD(DAY, -8, @homNay) AS varchar(10)) + 'T10:30:00' AS DATETIME2(0)), 'HOAN_TAT', N'Tái khám 1 tuần đã đến', NULL);
GO
