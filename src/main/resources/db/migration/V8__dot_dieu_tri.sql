-- V8: đợt điều trị nhiều buổi (CR-15). Không sửa V1–V7.
SET ANSI_NULLS ON;
SET QUOTED_IDENTIFIER ON;
SET ANSI_PADDING ON;
SET ANSI_WARNINGS ON;
SET ARITHABORT ON;
SET CONCAT_NULL_YIELDS_NULL ON;
SET NUMERIC_ROUNDABORT OFF;
GO
CREATE TABLE DotDieuTri (
    maDot              VARCHAR(15)   NOT NULL CONSTRAINT PK_DotDieuTri PRIMARY KEY
        CONSTRAINT CK_DotDieuTri_maDot CHECK (maDot LIKE 'DDT[0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9][0-9]'),
    maKH               VARCHAR(15)   NOT NULL,
    maNV               VARCHAR(15)   NOT NULL,
    tenDot             NVARCHAR(150) NOT NULL,
    ngayBatDau         DATE          NOT NULL,
    ngayKetThucDuKien  DATE          NULL,
    tongChiPhi         DECIMAL(18,2) NOT NULL CONSTRAINT DF_DotDieuTri_tongChiPhi DEFAULT 0,
    trangThai          VARCHAR(20)   NOT NULL CONSTRAINT DF_DotDieuTri_trangThai DEFAULT 'DANG_DIEU_TRI',
    ngayTao            DATETIME2(0)  NOT NULL CONSTRAINT DF_DotDieuTri_ngayTao DEFAULT SYSDATETIME(),
    CONSTRAINT FK_DotDieuTri_KhachHang FOREIGN KEY(maKH) REFERENCES KhachHang(maKH),
    CONSTRAINT FK_DotDieuTri_NhanVien  FOREIGN KEY(maNV) REFERENCES NhanVien(maNV),
    CONSTRAINT CK_DotDieuTri_TrangThai CHECK (trangThai IN ('DANG_DIEU_TRI','HOAN_TAT','DA_HUY')),
    CONSTRAINT CK_DotDieuTri_Ngay CHECK (ngayKetThucDuKien IS NULL OR ngayKetThucDuKien >= ngayBatDau),
    CONSTRAINT CK_DotDieuTri_ChiPhi CHECK (tongChiPhi >= 0)
);
GO
CREATE INDEX IX_DotDieuTri_KhachHang ON DotDieuTri(maKH, ngayBatDau DESC);
CREATE INDEX IX_DotDieuTri_NhaSi ON DotDieuTri(maNV, ngayBatDau DESC);
GO
CREATE TABLE DotDieuTri_Buoi (
    maDot       VARCHAR(15)   NOT NULL,
    maBuoi      INT           NOT NULL,
    maPK        VARCHAR(15)   NULL,
    ngayDuKien  DATE          NOT NULL,
    trangThai   VARCHAR(20)   NOT NULL CONSTRAINT DF_DDTB_trangThai DEFAULT 'CHUA_KHAM',
    chiPhi      DECIMAL(18,2) NOT NULL CONSTRAINT DF_DDTB_chiPhi DEFAULT 0,
    CONSTRAINT PK_DotDieuTri_Buoi PRIMARY KEY(maDot, maBuoi),
    CONSTRAINT FK_DDTB_DotDieuTri FOREIGN KEY(maDot) REFERENCES DotDieuTri(maDot) ON DELETE CASCADE,
    CONSTRAINT FK_DDTB_PhieuKham FOREIGN KEY(maPK) REFERENCES PhieuKham(maPK),
    CONSTRAINT CK_DDTB_TrangThai CHECK (trangThai IN ('CHUA_KHAM','DA_KHAM','DA_HUY')),
    CONSTRAINT CK_DDTB_ChiPhi CHECK (chiPhi >= 0),
    CONSTRAINT CK_DDTB_MaBuoi CHECK (maBuoi > 0)
);
GO
CREATE INDEX IX_DDTB_Ngay ON DotDieuTri_Buoi(maDot, ngayDuKien, maBuoi);
CREATE UNIQUE INDEX UX_DDTB_PhieuKham ON DotDieuTri_Buoi(maPK) WHERE maPK IS NOT NULL;
GO
