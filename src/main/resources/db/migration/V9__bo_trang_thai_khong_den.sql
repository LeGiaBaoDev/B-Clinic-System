-- V9: bỏ trạng thái KHONG_DEN; lịch quá giờ hẹn 1 giờ mà chưa đến được tự hủy (DA_HUY).
UPDATE LichHen SET trangThai='DA_HUY', lyDoHuy=ISNULL(lyDoHuy, N'Tự động hủy: quá giờ hẹn mà bệnh nhân chưa đến')
WHERE trangThai='KHONG_DEN';
GO
ALTER TABLE LichHen DROP CONSTRAINT CK_LichHen_trangThai;
ALTER TABLE LichHen ADD CONSTRAINT CK_LichHen_trangThai CHECK (trangThai IN ('DA_DAT','DA_DEN','HOAN_TAT','DA_HUY'));
GO
UPDATE CauHinh SET giaTri=N'60', moTa=N'Quá số phút này sau giờ hẹn mà chưa đến thì lịch tự hủy'
WHERE khoa='lichhen.treToiDaPhut' AND giaTri=N'15';
