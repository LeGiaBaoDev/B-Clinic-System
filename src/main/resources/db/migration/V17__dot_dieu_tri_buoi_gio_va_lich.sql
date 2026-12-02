-- V17: mỗi buổi của đợt điều trị ghi giờ hẹn và lịch hẹn đã đặt cho buổi đó. Không sửa V1–V16.
ALTER TABLE DotDieuTri_Buoi ADD gioDuKien TIME(0) NULL;
ALTER TABLE DotDieuTri_Buoi ADD maLH VARCHAR(15) NULL;
GO
ALTER TABLE DotDieuTri_Buoi ADD CONSTRAINT FK_DDTB_LichHen FOREIGN KEY(maLH) REFERENCES LichHen(maLH);
GO
