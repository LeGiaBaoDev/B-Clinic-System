package com.quanlynhakhoa.util;

/**
 * Định dạng và giới hạn đầu vào dùng chung cho entity/form.
 */
public final class DinhDang {

    /**
     * SĐT Việt Nam: cố định 02x hoặc di động 03/05/07/08/09.
     */
    public static final String SDT = "0[235789]\\d{8}";
    /**
     * Nhân viên dùng di động để nhận OTP.
     */
    public static final String SDT_NHAN_VIEN = "0[35789]\\d{8}";
    /**
     * Email: không có dấu chấm liền nhau, không bắt đầu/kết thúc bằng dấu chấm.
     */
    public static final String EMAIL = "[A-Za-z0-9]+(?:[._%+-][A-Za-z0-9]+)*"
            + "@[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?"
            + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]*[A-Za-z0-9])?)*\\.[A-Za-z]{2,}";
    /**
     * Họ tên: chữ cái Unicode (kể cả dấu tiếng Việt), khoảng trắng, . ' - ;
     * 2–100 ký tự.
     */
    public static final String HO_TEN = "[\\p{L}\\p{M}][\\p{L}\\p{M}\\s.'-]{0,98}[\\p{L}\\p{M}]";

    public static final int HO_TEN_TOI_DA = 100;
    public static final int EMAIL_TOI_DA = 100;
    public static final int DIA_CHI_TOI_DA = 255;
    public static final int GHI_CHU_TOI_DA = 255;
    public static final int NOI_DUNG_TOI_DA = 500;

    private DinhDang() {
    }

    /**
     * Kiểm tra số điện thoại hợp lệ.
     */
    public static boolean laSdt(String sdt) {
        return sdt != null && sdt.trim().matches(SDT);
    }

    /**
     * Kiểm tra số di động hợp lệ của nhân viên.
     */
    public static boolean laSdtNhanVien(String sdt) {
        return sdt != null && sdt.trim().matches(SDT_NHAN_VIEN);
    }

    /**
     * Kiểm tra email hợp lệ.
     */
    public static boolean laEmail(String email) {
        return email != null && email.trim().matches(EMAIL);
    }

    /**
     * Kiểm tra họ tên hợp lệ.
     */
    public static boolean laHoTen(String hoTen) {
        return hoTen != null && hoTen.trim().matches(HO_TEN);
    }

    /**
     * Cắt khoảng trắng và chặn quá độ dài; rỗng trả về null.
     */
    public static String toiDa(String giaTri, int toiDa, String tenTruong) {
        if (giaTri == null || giaTri.isBlank()) {
            return null;
        }
        String s = giaTri.trim();
        if (s.length() > toiDa) {
            throw new IllegalArgumentException(tenTruong + " tối đa " + toiDa + " ký tự.");
        }
        return s;
    }

    /**
     * Tên file xuất theo thời điểm, ví dụ
     * {@code benh-nhan_02-12-2026_12-55.xlsx}.
     */
    public static String tenFileXuat(String goc, String duoi, java.time.LocalDateTime luc) {
        return goc + "_" + luc.format(java.time.format.DateTimeFormatter.ofPattern("dd-MM-yyyy_HH-mm")) + "." + duoi;
    }

    /**
     * Chữ thường, bỏ dấu (kể cả đ/Đ), gộp khoảng trắng: dùng để so khớp khi tìm
     * kiếm.
     */
    public static String khongDau(String giaTri) {
        if (giaTri == null) {
            return "";
        }
        String s = java.text.Normalizer.normalize(giaTri, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "").replace('đ', 'd').replace('Đ', 'D');
        return chuanHoaKhoangTrang(s).toLowerCase(java.util.Locale.ROOT);
    }

    /**
     * Đúng khi {@code van} chứa mọi từ của {@code tuKhoa}, không phân biệt dấu,
     * hoa thường, thứ tự.
     */
    public static boolean khopTuKhoa(String van, String tuKhoa) {
        String text = khongDau(van);
        for (String tu : khongDau(tuKhoa).split(" ")) {
            if (!tu.isEmpty() && !text.contains(tu)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Chuẩn hóa khoảng trắng Unicode (kể cả NBSP) rồi trim.
     */
    public static String chuanHoaKhoangTrang(String giaTri) {
        return giaTri == null ? null : giaTri.replaceAll("(?U)\\s+", " ").trim();
    }
}
