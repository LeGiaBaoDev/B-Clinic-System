-- V6: quy định lịch hẹn lưu trong DB để đổi khi đang chạy, không cần build lại.
-- CauHinhDAO đọc bảng này; khóa thiếu hoặc giá trị sai thì dùng QuyDinhLichHen.macDinh().
CREATE TABLE CauHinh (
    khoa        VARCHAR(50)   NOT NULL CONSTRAINT PK_CauHinh PRIMARY KEY,
    giaTri      NVARCHAR(100) NOT NULL,
    moTa        NVARCHAR(255) NULL,
    ngayCapNhat DATETIME2(0)  NOT NULL CONSTRAINT DF_CauHinh_ngayCapNhat DEFAULT SYSDATETIME()
);

INSERT INTO CauHinh (khoa, giaTri, moTa) VALUES
    ('lichhen.khoangCachPhut', N'15',    N'Khoảng cách tối thiểu giữa hai lịch của một nha sĩ (phút, từ 15)'),
    ('lichhen.nguongHuy',      N'3',     N'Số lần hủy để bị giới hạn khung đầu/cuối ngày'),
    ('lichhen.treToiDaPhut',   N'15',    N'Trễ quá số phút này thì lịch thành Không đến'),
    ('lichhen.dauNgay',        N'07:00', N'Bắt đầu khung đầu ngày'),
    ('lichhen.hetKhungDau',    N'09:30', N'Kết thúc khung đầu ngày'),
    ('lichhen.dauKhungCuoi',   N'16:00', N'Bắt đầu khung cuối ngày'),
    ('lichhen.cuoiNgay',       N'17:30', N'Kết thúc khung cuối ngày'),
    ('lichhen.taiKhamMinNgay', N'7',     N'Tái khám sớm nhất sau phiếu khám (ngày)'),
    ('lichhen.taiKhamMaxNgay', N'14',    N'Tái khám muộn nhất sau phiếu khám (ngày)');
