-- Theo phiếu kế hoạch điều trị thực tế: mỗi thủ thuật gắn răng số (hệ FDI) và tình trạng răng, số lượng = số răng;
-- phiếu khám ghi diễn tiến triệu chứng và chỉ định cận lâm sàng (X-quang...). Răng số lưu dạng "16,17,26"; hóa đơn chụp răng vào tên dòng nên không thêm cột ở ChiTietHoaDon.
ALTER TABLE PhieuKham ADD
    dienTien           NVARCHAR(30)  NULL CONSTRAINT CK_PK_DienTien CHECK (dienTien IS NULL OR dienTien IN (N'Đỡ hơn', N'Nặng hơn', N'Không đổi')),
    chiDinhCanLamSang  NVARCHAR(400) NULL;
GO
ALTER TABLE ChiTietPhieuKham ADD
    rangSo             NVARCHAR(100) NULL,
    tinhTrangRang      NVARCHAR(200) NULL;
GO
