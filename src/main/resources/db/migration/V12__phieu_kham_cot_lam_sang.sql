-- Mỗi ô trên màn khám một cột riêng ở mức phiếu khám (trước đây nối chuỗi vào ChiTietPhieuKham.trieuChung/chanDoan và PhieuKham.loiDan, cắt cụt ở 500 ký tự).
ALTER TABLE PhieuKham ADD
    trieuChung         NVARCHAR(500) NULL,
    thoiGianXuatHien   NVARCHAR(100) NULL,
    mucDoDau           NVARCHAR(50)  NULL,
    dauHieuLamSang     NVARCHAR(500) NULL,
    chanDoan           NVARCHAR(500) NULL,
    viTriRang          NVARCHAR(200) NULL,
    ghiChuKemTheo      NVARCHAR(500) NULL,
    ngayTaiKham        DATE          NULL,
    gioTaiKham         TIME(0)       NULL,
    noiDungTaiKham     NVARCHAR(500) NULL,
    maNV_XacNhanTienSu VARCHAR(15)   NULL CONSTRAINT FK_PK_XacNhanTienSu REFERENCES NhanVien(maNV),
    ngayXacNhanTienSu  DATETIME2(0)  NULL;
GO
-- Chẩn đoán và triệu chứng nay nằm ở phiếu; dòng thủ thuật không còn bắt buộc (lễ tân lập phiếu chưa có chẩn đoán). Dữ liệu cũ giữ nguyên.
ALTER TABLE ChiTietPhieuKham ALTER COLUMN trieuChung NVARCHAR(500) NULL;
ALTER TABLE ChiTietPhieuKham ALTER COLUMN chanDoan   NVARCHAR(500) NULL;
GO
