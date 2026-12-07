-- V7: giảm giá tính trước thuế.
-- Công thức mới: tienGTGT=ROUND((tienHang-tienGiam)*thueSuatGTGT/100,0);
--                thanhTien=tienHang-tienGiam+tienGTGT; 0<=tienGiam<=tienHang.
-- Hóa đơn cũ là bản chụp, không tính lại: dòng đã có giữ phienBanCongThuc=1.
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
GO
ALTER TABLE ChiTietHoaDon ADD phienBanCongThuc TINYINT NOT NULL
    CONSTRAINT DF_CTHD_phienBanCongThuc DEFAULT 2;
GO
DISABLE TRIGGER trg_CTHD_DongBoTong ON ChiTietHoaDon;
UPDATE ChiTietHoaDon SET phienBanCongThuc=1;
ENABLE TRIGGER trg_CTHD_DongBoTong ON ChiTietHoaDon;
GO
ALTER TABLE ChiTietHoaDon DROP CONSTRAINT CK_CTHD_Thue, CK_CTHD_Tien;
GO
ALTER TABLE ChiTietHoaDon ADD CONSTRAINT CK_CTHD_PhienBan CHECK(phienBanCongThuc IN(1,2));
GO
ALTER TABLE ChiTietHoaDon ADD CONSTRAINT CK_CTHD_Thue CHECK(
    (loaiGTGT=N'KHONG_CHIU_THUE' AND thueSuatGTGT IS NULL AND tienGTGT=0)
    OR (loaiGTGT=N'CHIU_THUE' AND thueSuatGTGT IS NOT NULL AND thueSuatGTGT BETWEEN 0 AND 100
        AND ((phienBanCongThuc=1 AND tienGTGT=ROUND(tienHang*thueSuatGTGT/100,0))
            OR (phienBanCongThuc=2 AND tienGTGT=ROUND((tienHang-tienGiam)*thueSuatGTGT/100,0)))));
GO
ALTER TABLE ChiTietHoaDon ADD CONSTRAINT CK_CTHD_Tien CHECK(
    tienHang=soLuong*donGia AND tienGiam>=0 AND
    ((phienBanCongThuc=1 AND tienGiam<=tienHang+tienGTGT
        AND thanhTien=tienHang+tienGTGT-tienGiam)
        OR (phienBanCongThuc=2 AND tienGiam<=tienHang
            AND thanhTien=tienHang-tienGiam+tienGTGT)));
GO
