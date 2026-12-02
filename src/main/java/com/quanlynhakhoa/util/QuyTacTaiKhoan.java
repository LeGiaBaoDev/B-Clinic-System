package com.quanlynhakhoa.util;

import java.util.Collection;
import java.util.Locale;

import com.quanlynhakhoa.entity.enums.VaiTro;

/**
 * Quy tắc mã nhân viên, tên đăng nhập và mật khẩu mặc định.
 */
public final class QuyTacTaiKhoan {

    public static final String MAT_KHAU_MAC_DINH = "Clinic@123";

    private QuyTacTaiKhoan() {
    }

    /**
     * Lấy tiền tố mã nhân viên theo vai trò.
     */
    public static String tienTo(VaiTro vaiTro) {
        if (vaiTro == null) {
            throw new IllegalArgumentException("Vui lòng chọn vai trò.");
        }
        return switch (vaiTro) {
            case QUANLY ->
                "QL";
            case NHASI ->
                "NS";
            case LETAN ->
                "LT";
        };
    }

    /**
     * Kiểm tra mã nhân viên đúng vai trò rồi dùng làm tên đăng nhập.
     */
    public static String tenDangNhap(String maNV, VaiTro vaiTro) {
        String prefix = tienTo(vaiTro);
        if (maNV == null || !maNV.matches(prefix + "\\d{3}") || maNV.endsWith("000")) {
            throw new IllegalArgumentException("Tên đăng nhập phải là mã nhân viên đúng vai trò.");
        }
        return maNV;
    }

    /**
     * Gợi ý tên đăng nhập kế tiếp để hiển thị; mã chính thức do DB cấp.
     */
    public static String goiYTenDangNhap(VaiTro vaiTro, Collection<String> daDung) {
        String prefix = tienTo(vaiTro);
        int max = 0;
        for (String s : daDung) {
            if (s != null && s.toUpperCase(Locale.ROOT).matches(prefix + "\\d{3}")) {
                max = Math.max(max, Integer.parseInt(s.substring(2)));
            }
        }
        if (max >= 999) {
            throw new IllegalStateException("Đã hết mã nhân viên cho vai trò.");
        }
        return prefix + String.format(Locale.ROOT, "%03d", max + 1);
    }

    /**
     * Gợi ý tên đăng nhập kế tiếp; họ tên chỉ được kiểm tra không rỗng.
     */
    public static String tenDangNhap(String hoTen, VaiTro vaiTro, Collection<String> daDung) {
        if (hoTen == null || hoTen.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập họ tên.");
        }
        return goiYTenDangNhap(vaiTro, daDung);
    }
}
