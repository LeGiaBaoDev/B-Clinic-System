-- Tách ngày và giờ thành cột riêng. Cột tính toán PERSISTED: SQL Server tự tách mỗi khi
-- INSERT/UPDATE cột gốc, nên code ghi dữ liệu không đổi và hai phần không bao giờ lệch nhau.
ALTER TABLE LichHen ADD
    ngayHen AS CAST(ngayGioHen AS DATE) PERSISTED,
    gioHen  AS CAST(ngayGioHen AS TIME(0)) PERSISTED;
ALTER TABLE PhieuKham ADD
    ngayLapNgay AS CAST(ngayLap AS DATE) PERSISTED,
    ngayLapGio  AS CAST(ngayLap AS TIME(0)) PERSISTED;
ALTER TABLE HoaDon ADD
    ngayLapNgay AS CAST(ngayLap AS DATE) PERSISTED,
    ngayLapGio  AS CAST(ngayLap AS TIME(0)) PERSISTED;
