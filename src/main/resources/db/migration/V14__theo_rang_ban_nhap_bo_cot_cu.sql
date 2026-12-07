-- 1) Dịch vụ làm theo từng răng (trám, nhổ, tủy...) thì màn khám mới hiện nút chọn răng; trước đây nhận diện bằng từ khóa trong tên.
ALTER TABLE DichVu ADD theoRang BIT NOT NULL CONSTRAINT DF_DichVu_theoRang DEFAULT 0;
GO
UPDATE DichVu SET theoRang = 1
WHERE tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%tram%' OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'nho %'
   OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%tuy%'  OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%boc %'
   OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%mao %' OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%cay ghep%'
   OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%implant%' OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%nieng%'
   OR tenDV COLLATE Latin1_General_100_CI_AI LIKE N'%dan su%';
GO
-- 2) Bản nháp màn khám: lưu khi nha sĩ thoát giữa chừng để mở lại không mất phần đã nhập (định dạng java.util.Properties).
ALTER TABLE PhieuKham ADD banNhap NVARCHAR(MAX) NULL;
GO
-- 3) Bỏ 5 ô không còn trên màn khám. Dữ liệu cũ được gộp vào triệu chứng / chẩn đoán trước khi xóa cột để Bệnh án cũ không mất thông tin.
ALTER TABLE PhieuKham ALTER COLUMN trieuChung NVARCHAR(1000) NULL;
ALTER TABLE PhieuKham ALTER COLUMN chanDoan   NVARCHAR(1000) NULL;
GO
-- Trigger khóa phiếu đã hoàn tất chặn mọi UPDATE; tắt tạm đúng trong câu gộp dữ liệu cũ này rồi bật lại.
DISABLE TRIGGER trg_KhoaDuLieuPhieuKhamHoanTat ON PhieuKham;
GO
UPDATE PhieuKham SET
    trieuChung = LEFT(CONCAT(trieuChung,
        CASE WHEN NULLIF(LTRIM(RTRIM(thoiGianXuatHien)),N'') IS NULL THEN N'' ELSE N' · ' + thoiGianXuatHien END,
        CASE WHEN NULLIF(LTRIM(RTRIM(mucDoDau)),N'') IS NULL THEN N'' ELSE N' · đau ' + LOWER(mucDoDau) END,
        CASE WHEN NULLIF(LTRIM(RTRIM(dienTien)),N'') IS NULL THEN N'' ELSE N' · diễn tiến ' + LOWER(dienTien) END,
        CASE WHEN NULLIF(LTRIM(RTRIM(dauHieuLamSang)),N'') IS NULL THEN N'' ELSE N' · ' + dauHieuLamSang END), 1000),
    chanDoan = LEFT(CONCAT(chanDoan,
        CASE WHEN NULLIF(LTRIM(RTRIM(ghiChuKemTheo)),N'') IS NULL THEN N'' ELSE N' · ' + ghiChuKemTheo END), 1000)
WHERE trieuChung IS NOT NULL OR chanDoan IS NOT NULL;
GO
ENABLE TRIGGER trg_KhoaDuLieuPhieuKhamHoanTat ON PhieuKham;
GO
ALTER TABLE PhieuKham DROP CONSTRAINT CK_PK_DienTien;
GO
ALTER TABLE PhieuKham DROP COLUMN thoiGianXuatHien, mucDoDau, dauHieuLamSang, ghiChuKemTheo, dienTien;
GO
