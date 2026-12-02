-- R__ (migration lặp lại) — Dữ liệu demo nền (nhân viên, ca, nghỉ phép, khách, voucher, dịch vụ).
-- Chỉ được Flyway nạp khi demo.enabled=true (location db/demo, DB trống).
-- Idempotent: IF NOT EXISTS quanh mọi lần chèn. Mật khẩu demo: Demo@123 (PBKDF2).
-- Ma NV theo V5 (QL/NS/LT): QL001/NS001/LT001 đã bị seed V2 chiếm sau V5, dùng từ 002.
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO
-- 1. Nhân viên demo (3 vai trò)
IF NOT EXISTS (SELECT 1 FROM NhanVien WHERE maNV = 'QL002')
    INSERT INTO NhanVien (maNV, hoTenNV, gioiTinh, sdt, email, chuyenMon)
    VALUES ('QL002', N'Trần Quản Lý Demo', 1, N'0900000002', N'demo.quanly@bclinic.vn', N'Quản lý hệ thống');

IF NOT EXISTS (SELECT 1 FROM NhanVien WHERE maNV = 'NS002')
    INSERT INTO NhanVien (maNV, hoTenNV, gioiTinh, sdt, email, chuyenMon)
    VALUES ('NS002', N'Lê Thị Nha Sĩ A', 0, N'0900000003', N'demo.nhasi1@bclinic.vn', N'Nha sĩ răng hàm mặt');

IF NOT EXISTS (SELECT 1 FROM NhanVien WHERE maNV = 'NS003')
    INSERT INTO NhanVien (maNV, hoTenNV, gioiTinh, sdt, email, chuyenMon)
    VALUES ('NS003', N'Phạm Văn Nha Sĩ B', 1, N'0900000004', N'demo.nhasi2@bclinic.vn', N'Nha sĩ phục hình răng');

IF NOT EXISTS (SELECT 1 FROM NhanVien WHERE maNV = 'LT002')
    INSERT INTO NhanVien (maNV, hoTenNV, gioiTinh, sdt, email, chuyenMon)
    VALUES ('LT002', N'Vũ Thị Lễ Tân Demo', 0, N'0900000005', N'demo.letan@bclinic.vn', N'Lễ tân phòng khám');
GO

-- 2. Tài khoản demo (tenTK = maNV theo V5; mật khẩu Demo@123 đã hash PBKDF2)
IF NOT EXISTS (SELECT 1 FROM TaiKhoan WHERE maTK = 'TK004')
    INSERT INTO TaiKhoan (maTK, maNV, tenTK, matKhau, vaiTro, trangThai)
    VALUES ('TK004', 'QL002', 'QL002', 'PBKDF2$210000$xrhEr68JaCmtuiVKrZAKCQ==$ywyfuBgw65LeE7SWTXjLM9dBxI704HKx6tz0XaW/e4Q=', N'QUANLY', 1);

IF NOT EXISTS (SELECT 1 FROM TaiKhoan WHERE maTK = 'TK005')
    INSERT INTO TaiKhoan (maTK, maNV, tenTK, matKhau, vaiTro, trangThai)
    VALUES ('TK005', 'NS002', 'NS002', 'PBKDF2$210000$xrhEr68JaCmtuiVKrZAKCQ==$ywyfuBgw65LeE7SWTXjLM9dBxI704HKx6tz0XaW/e4Q=', N'NHASI', 1);

IF NOT EXISTS (SELECT 1 FROM TaiKhoan WHERE maTK = 'TK006')
    INSERT INTO TaiKhoan (maTK, maNV, tenTK, matKhau, vaiTro, trangThai)
    VALUES ('TK006', 'NS003', 'NS003', 'PBKDF2$210000$xrhEr68JaCmtuiVKrZAKCQ==$ywyfuBgw65LeE7SWTXjLM9dBxI704HKx6tz0XaW/e4Q=', N'NHASI', 1);

IF NOT EXISTS (SELECT 1 FROM TaiKhoan WHERE maTK = 'TK007')
    INSERT INTO TaiKhoan (maTK, maNV, tenTK, matKhau, vaiTro, trangThai)
    VALUES ('TK007', 'LT002', 'LT002', 'PBKDF2$210000$xrhEr68JaCmtuiVKrZAKCQ==$ywyfuBgw65LeE7SWTXjLM9dBxI704HKx6tz0XaW/e4Q=', N'LETAN', 1);
GO

-- 3. Ca làm việc demo: CA_NGAY 08:00–17:30, 7 ngày tới từ hôm nay
IF NOT EXISTS (SELECT 1 FROM LichLamViec WHERE maLLV = 'LLV00001')
BEGIN
    DECLARE @i INT = 0;
    WHILE @i < 7
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM LichLamViec WHERE maNV = 'NS002' AND ngayTruc = DATEADD(DAY, @i, CAST(GETDATE() AS DATE)) AND caTruc = 'CA_NGAY')
            INSERT INTO LichLamViec (maLLV, maNV, ngayTruc, caTruc, gioBatDau, gioKetThuc, trangThai)
            VALUES ('LLV' + RIGHT('0000' + CAST(1001 + @i AS VARCHAR(10)), 5), 'NS002', DATEADD(DAY, @i, CAST(GETDATE() AS DATE)), 'CA_NGAY', '08:00', '17:30', 'DA_PHAN_CONG');
        IF NOT EXISTS (SELECT 1 FROM LichLamViec WHERE maNV = 'NS003' AND ngayTruc = DATEADD(DAY, @i, CAST(GETDATE() AS DATE)) AND caTruc = 'CA_NGAY')
            INSERT INTO LichLamViec (maLLV, maNV, ngayTruc, caTruc, gioBatDau, gioKetThuc, trangThai)
            VALUES ('LLV' + RIGHT('0000' + CAST(2001 + @i AS VARCHAR(10)), 5), 'NS003', DATEADD(DAY, @i, CAST(GETDATE() AS DATE)), 'CA_NGAY', '08:00', '17:30', 'DA_PHAN_CONG');
        IF NOT EXISTS (SELECT 1 FROM LichLamViec WHERE maNV = 'LT002' AND ngayTruc = DATEADD(DAY, @i, CAST(GETDATE() AS DATE)) AND caTruc = 'CA_NGAY')
            INSERT INTO LichLamViec (maLLV, maNV, ngayTruc, caTruc, gioBatDau, gioKetThuc, trangThai)
            VALUES ('LLV' + RIGHT('0000' + CAST(3001 + @i AS VARCHAR(10)), 5), 'LT002', DATEADD(DAY, @i, CAST(GETDATE() AS DATE)), 'CA_NGAY', '08:00', '17:30', 'DA_PHAN_CONG');
        SET @i = @i + 1;
    END
END
GO

-- 4. Đơn nghỉ phép demo: NS003 xin nghỉ ngày mai (ca đã có ở bước 3)
IF NOT EXISTS (SELECT 1 FROM DonNghiPhep WHERE maDon = 'DNP000001')
BEGIN
    DECLARE @caMai VARCHAR(15) = (SELECT TOP 1 maLLV FROM LichLamViec
        WHERE maNV = 'NS003' AND ngayTruc > CAST(GETDATE() AS DATE) ORDER BY ngayTruc);
    IF @caMai IS NOT NULL
    BEGIN
        DECLARE @ngayTruc DATE, @caTruc VARCHAR(10), @gioBD TIME(0), @gioKT TIME(0);
        SELECT @ngayTruc = ngayTruc, @caTruc = caTruc, @gioBD = gioBatDau, @gioKT = gioKetThuc
        FROM LichLamViec WHERE maLLV = @caMai;
        IF NOT EXISTS (SELECT 1 FROM DonNghiPhep WHERE maLLV = @caMai AND trangThai = 'CHO_DUYET')
            INSERT INTO DonNghiPhep (maDon, maLLV, maNV, maTKGui, ngayTruc, caTruc, gioBatDau, gioKetThuc, lyDo)
            VALUES ('DNP000001', @caMai, 'NS003', 'TK006', @ngayTruc, @caTruc, @gioBD, @gioKT, N'Có việc đột xuất gia đình');
    END
END
GO

-- 5. Loại dịch vụ (tên phải khớp CHECK V1) + dịch vụ demo
IF NOT EXISTS (SELECT 1 FROM LoaiDichVu WHERE maLoaiDV = 'LDV01')
    INSERT INTO LoaiDichVu (maLoaiDV, tenLoaiDV, mucThueGTGT, loaiGTGT)
    VALUES ('LDV01', N'Điều trị bệnh lý', 0.00, N'KHONG_CHIU_THUE');

IF NOT EXISTS (SELECT 1 FROM LoaiDichVu WHERE maLoaiDV = 'LDV02')
    INSERT INTO LoaiDichVu (maLoaiDV, tenLoaiDV, mucThueGTGT, loaiGTGT)
    VALUES ('LDV02', N'Vật tư/thiết bị bán kèm', 5.00, N'CHIU_THUE');

IF NOT EXISTS (SELECT 1 FROM LoaiDichVu WHERE maLoaiDV = 'LDV03')
    INSERT INTO LoaiDichVu (maLoaiDV, tenLoaiDV, mucThueGTGT, loaiGTGT)
    VALUES ('LDV03', N'Thẩm mỹ', 10.00, N'CHIU_THUE');

IF NOT EXISTS (SELECT 1 FROM DichVu WHERE maDV = 'DV001')
    INSERT INTO DichVu (maDV, maLoaiDV, tenDV, donGia, thoiLuong, loTrinhDichVu, trangThai)
    VALUES ('DV001', 'LDV01', N'Lấy cao răng', 150000, 30, N'Làm sạch mảng bám, đánh bóng răng', 1);

IF NOT EXISTS (SELECT 1 FROM DichVu WHERE maDV = 'DV002')
    INSERT INTO DichVu (maDV, maLoaiDV, tenDV, donGia, thoiLuong, loTrinhDichVu, trangThai)
    VALUES ('DV002', 'LDV01', N'Trám răng composite', 300000, 45, N'Trám phục hình răng sâu', 1);

IF NOT EXISTS (SELECT 1 FROM DichVu WHERE maDV = 'DV003')
    INSERT INTO DichVu (maDV, maLoaiDV, tenDV, donGia, thoiLuong, loTrinhDichVu, trangThai)
    VALUES ('DV003', 'LDV01', N'Nhổ răng', 250000, 30, N'Nhổ răng đơn giản hoặc phức tạp', 1);

IF NOT EXISTS (SELECT 1 FROM DichVu WHERE maDV = 'DV004')
    INSERT INTO DichVu (maDV, maLoaiDV, tenDV, donGia, thoiLuong, loTrinhDichVu, trangThai)
    VALUES ('DV004', 'LDV02', N'Mắc cài sứ trong', 800000, 60, N'Vật tư mắc cài cho chỉnh nha', 1);

IF NOT EXISTS (SELECT 1 FROM DichVu WHERE maDV = 'DV005')
    INSERT INTO DichVu (maDV, maLoaiDV, tenDV, donGia, thoiLuong, loTrinhDichVu, trangThai)
    VALUES ('DV005', 'LDV03', N'Tẩy trắng răng', 1200000, 60, N'Tẩy trắng răng tại ghế, 1 buổi', 1);
GO

-- 6. Khách hàng demo
IF NOT EXISTS (SELECT 1 FROM KhachHang WHERE maKH = 'KH00001')
    INSERT INTO KhachHang (maKH, tenKH, gioiTinh, ngaySinh, sdt, email, diaChi)
    VALUES ('KH00001', N'Nguyễn Văn An', 1, '1990-05-12', N'0911000001', N'an.nguyen@demo.vn', N'12 Lê Lợi, Q1, TP.HCM');

IF NOT EXISTS (SELECT 1 FROM KhachHang WHERE maKH = 'KH00002')
    INSERT INTO KhachHang (maKH, tenKH, gioiTinh, ngaySinh, sdt, email, diaChi)
    VALUES ('KH00002', N'Trần Thị Bích', 0, '1985-09-20', N'0911000002', N'bich.tran@demo.vn', N'45 Nguyễn Trãi, Q5, TP.HCM');

IF NOT EXISTS (SELECT 1 FROM KhachHang WHERE maKH = 'KH00003')
    INSERT INTO KhachHang (maKH, tenKH, gioiTinh, ngaySinh, sdt, email, diaChi)
    VALUES ('KH00003', N'Lê Hoàng Cường', 1, '1995-02-08', N'0911000003', N'cuong.le@demo.vn', N'78 Trần Phú, Q10, TP.HCM');

IF NOT EXISTS (SELECT 1 FROM KhachHang WHERE maKH = 'KH00004')
    INSERT INTO KhachHang (maKH, tenKH, gioiTinh, ngaySinh, sdt, email, diaChi)
    VALUES ('KH00004', N'Phạm Thu Dung', 0, '2000-11-30', N'0911000004', N'dung.pham@demo.vn', N'9 Điện Biên Phủ, Bình Thạnh');

IF NOT EXISTS (SELECT 1 FROM KhachHang WHERE maKH = 'KH00005')
    INSERT INTO KhachHang (maKH, tenKH, gioiTinh, ngaySinh, sdt, email, diaChi)
    VALUES ('KH00005', N'Vũ Đình Long', 1, '1978-07-04', N'0911000005', N'long.vu@demo.vn', N'23 Xô Viết Nghệ Tĩnh, Q3');
GO

-- 7. Voucher demo (ngày chạy quanh hôm nay: ±30 ngày)
IF NOT EXISTS (SELECT 1 FROM Voucher WHERE maVoucher = 'VC001')
    INSERT INTO Voucher (maVoucher, tenVoucher, loaiGiam, giaGiam, giaTriGiamToiDa, ngayBatDau, ngayKetThuc, trangThai)
    VALUES ('VC001', N'Giảm 10% trám răng', 1, 10, 200000, DATEADD(DAY, -30, CAST(GETDATE() AS DATE)), DATEADD(DAY, 60, CAST(GETDATE() AS DATE)), 1);

IF NOT EXISTS (SELECT 1 FROM Voucher WHERE maVoucher = 'VC002')
    INSERT INTO Voucher (maVoucher, tenVoucher, loaiGiam, giaGiam, giaTriGiamToiDa, ngayBatDau, ngayKetThuc, trangThai)
    VALUES ('VC002', N'Giảm 100k lấy cao răng', 0, 100000, NULL, DATEADD(DAY, -30, CAST(GETDATE() AS DATE)), DATEADD(DAY, 60, CAST(GETDATE() AS DATE)), 1);

IF NOT EXISTS (SELECT 1 FROM Voucher WHERE maVoucher = 'VC003')
    INSERT INTO Voucher (maVoucher, tenVoucher, loaiGiam, giaGiam, giaTriGiamToiDa, ngayBatDau, ngayKetThuc, trangThai)
    VALUES ('VC003', N'Giảm 15% tẩy trắng', 1, 15, 300000, DATEADD(DAY, -7, CAST(GETDATE() AS DATE)), DATEADD(DAY, 90, CAST(GETDATE() AS DATE)), 1);
GO

-- 8. Gắn voucher cho dịch vụ (VoucherDichVu, bảng V4)
IF NOT EXISTS (SELECT 1 FROM VoucherDichVu WHERE maVoucher = 'VC001' AND maDV = 'DV002')
    INSERT INTO VoucherDichVu (maVoucher, maDV) VALUES ('VC001', 'DV002');

IF NOT EXISTS (SELECT 1 FROM VoucherDichVu WHERE maVoucher = 'VC002' AND maDV = 'DV001')
    INSERT INTO VoucherDichVu (maVoucher, maDV) VALUES ('VC002', 'DV001');

IF NOT EXISTS (SELECT 1 FROM VoucherDichVu WHERE maVoucher = 'VC003' AND maDV = 'DV005')
    INSERT INTO VoucherDichVu (maVoucher, maDV) VALUES ('VC003', 'DV005');
GO
