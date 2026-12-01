package com.quanlynhakhoa.dao;

import com.quanlynhakhoa.config.QuyDinhLichHen;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Đọc và sửa cấu hình trong bảng {@code CauHinh} (V6). Mỗi lần đọc lấy giá trị mới nhất từ DB nên đổi
 * cấu hình có hiệu lực ngay, không cần build lại. Khóa thiếu hoặc giá trị sai thì dùng giá trị mặc định.
 */
public class CauHinhDAO {

    public static final String KHOANG_CACH_PHUT = "lichhen.khoangCachPhut";
    public static final String NGUONG_HUY = "lichhen.nguongHuy";
    public static final String TRE_TOI_DA_PHUT = "lichhen.treToiDaPhut";
    public static final String DAU_NGAY = "lichhen.dauNgay";
    public static final String HET_KHUNG_DAU = "lichhen.hetKhungDau";
    public static final String DAU_KHUNG_CUOI = "lichhen.dauKhungCuoi";
    public static final String CUOI_NGAY = "lichhen.cuoiNgay";
    public static final String TAI_KHAM_MIN_NGAY = "lichhen.taiKhamMinNgay";
    public static final String TAI_KHAM_MAX_NGAY = "lichhen.taiKhamMaxNgay";

    /** Quy định lịch hẹn hiện hành; không cần đăng nhập vì mọi màn lịch đều dùng. */
    public QuyDinhLichHen docQuyDinhLichHen() {
        return quyDinhTu(JdbcHelper.doc(CauHinhDAO::docBang));
    }

    /**
     * Quản lý đổi một giá trị. Giá trị được kiểm tra cùng các giá trị còn lại (vd khung đầu ngày phải
     * trước khung cuối ngày); sai thì báo lỗi và không lưu.
     */
    public void capNhat(String khoa, String giaTri) {
        yeuCau(khoa != null && giaTri != null && !giaTri.isBlank(), "Vui lòng nhập giá trị cấu hình.");
        String moi = giaTri.trim();
        JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.QUANLY);
            Map<String, String> bang = docBang(c);
            yeuCau(bang.containsKey(khoa), "Không có cấu hình " + khoa + ".");
            bang.put(khoa, moi);
            try {
                taoQuyDinh(bang, false);
            } catch (RuntimeException e) {
                throw new BusinessException("Giá trị cấu hình không hợp lệ: " + khoa + " = " + moi + ".");
            }
            JdbcHelper.update(c, "UPDATE CauHinh SET giaTri=?,ngayCapNhat=SYSDATETIME() WHERE khoa=?", moi, khoa);
            NhatKy.ghi(c, "CAP_NHAT_CAU_HINH", khoa + " = " + moi);
            return null;
        });
    }

    /**
     * Dựng quy định từ các cặp khóa – giá trị. Khóa thiếu hoặc sai định dạng dùng giá trị mặc định của
     * khóa đó; nếu các giá trị ghép lại vẫn không hợp lệ thì dùng toàn bộ mặc định.
     */
    static QuyDinhLichHen quyDinhTu(Map<String, String> bang) {
        try {
            return taoQuyDinh(bang, true);
        } catch (IllegalArgumentException e) {
            return QuyDinhLichHen.macDinh();
        }
    }

    private static QuyDinhLichHen taoQuyDinh(Map<String, String> bang, boolean macDinhKhiSai) {
        QuyDinhLichHen md = QuyDinhLichHen.macDinh();
        return new QuyDinhLichHen(
                so(bang, KHOANG_CACH_PHUT, md.khoangCachPhut(), macDinhKhiSai),
                so(bang, NGUONG_HUY, md.nguongHuy(), macDinhKhiSai),
                so(bang, TRE_TOI_DA_PHUT, md.treToiDaPhut(), macDinhKhiSai),
                gio(bang, DAU_NGAY, md.dauNgay(), macDinhKhiSai),
                gio(bang, HET_KHUNG_DAU, md.hetKhungDau(), macDinhKhiSai),
                gio(bang, DAU_KHUNG_CUOI, md.dauKhungCuoi(), macDinhKhiSai),
                gio(bang, CUOI_NGAY, md.cuoiNgay(), macDinhKhiSai),
                so(bang, TAI_KHAM_MIN_NGAY, md.taiKhamMinNgay(), macDinhKhiSai),
                so(bang, TAI_KHAM_MAX_NGAY, md.taiKhamMaxNgay(), macDinhKhiSai));
    }

    private static int so(Map<String, String> bang, String khoa, int macDinh, boolean macDinhKhiSai) {
        try {
            return Integer.parseInt(bang.get(khoa).trim());
        } catch (RuntimeException e) { // thiếu khóa (null) hoặc không phải số
            if (macDinhKhiSai) {
                return macDinh;
            }
            throw new IllegalArgumentException(khoa, e);
        }
    }

    private static LocalTime gio(Map<String, String> bang, String khoa, LocalTime macDinh, boolean macDinhKhiSai) {
        try {
            return LocalTime.parse(bang.get(khoa).trim()); // dạng HH:mm
        } catch (RuntimeException e) {
            if (macDinhKhiSai) {
                return macDinh;
            }
            throw new IllegalArgumentException(khoa, e);
        }
    }

    private static Map<String, String> docBang(Connection c) throws SQLException {
        Map<String, String> bang = new HashMap<>();
        JdbcHelper.query(c, "SELECT khoa,giaTri FROM CauHinh",
                r -> bang.put(r.getString(1), r.getString(2)));
        return bang;
    }

    private static void yeuCau(boolean dieuKien, String thongBao) {
        if (!dieuKien) {
            throw new BusinessException(thongBao);
        }
    }
}
