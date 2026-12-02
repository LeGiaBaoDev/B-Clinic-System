-- Trigger V5 chỉ nâng bộ đếm BoDemMaNhanVien (đã bỏ ở V19) nên mọi INSERT NhanVien đều lỗi nếu giữ.
DROP TRIGGER IF EXISTS trg_NV_KhongTaiSuDungMa;
