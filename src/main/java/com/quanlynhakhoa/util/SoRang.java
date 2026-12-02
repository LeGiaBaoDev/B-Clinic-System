package com.quanlynhakhoa.util;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

import com.quanlynhakhoa.exception.BusinessException;

/**
 * Răng số theo hệ FDI: răng vĩnh viễn 11–18, 21–28, 31–38, 41–48 và răng sữa
 * 51–55, 61–65, 71–75, 81–85. Lưu dạng chuỗi "16,17,26" (đã sắp xếp, không
 * trùng).
 */
public final class SoRang {

    private SoRang() {
    }

    /**
     * Kiểm tra số răng hợp lệ theo hệ FDI.
     */
    public static boolean hopLe(int so) {
        int phanTu = so / 10;
        int vitri = so % 10;
        if (phanTu >= 1 && phanTu <= 4) {
            return vitri >= 1 && vitri <= 8;
        }
        return phanTu >= 5 && phanTu <= 8 && vitri >= 1 && vitri <= 5;
    }

    /**
     * Chuẩn hóa chuỗi nhập ("R16, 17 ,26"); rỗng thì trả null, sai số răng thì
     * báo lỗi.
     */
    public static String chuanHoa(String nhap) {
        return ghep(tach(nhap));
    }

    /**
     * Tách chuỗi nhập thành danh sách số răng đã sắp xếp, không trùng.
     */
    public static List<Integer> tach(String nhap) {
        if (nhap == null || nhap.isBlank()) {
            return List.of();
        }
        TreeSet<Integer> kq = new TreeSet<>();
        for (String phan : nhap.split("[,;\\s]+")) {
            String s = phan.replaceFirst("^[Rr]", "");
            if (s.isEmpty()) {
                continue;
            }
            int so;
            try {
                so = Integer.parseInt(s);
            } catch (NumberFormatException e) {
                throw new BusinessException("Răng số không hợp lệ: " + phan);
            }
            if (!hopLe(so)) {
                throw new BusinessException("Răng số không hợp lệ (hệ FDI): " + so);
            }
            kq.add(so);
        }
        return new ArrayList<>(kq);
    }

    /**
     * Ghép danh sách số răng thành chuỗi; rỗng trả null.
     */
    public static String ghep(List<Integer> ds) {
        if (ds == null || ds.isEmpty()) {
            return null;
        }
        return String.join(",", new TreeSet<>(ds).stream().map(String::valueOf).toList());
    }

    /**
     * Đếm số răng trong chuỗi.
     */
    public static int dem(String rangSo) {
        return tach(rangSo).size();
    }

    /**
     * Đổi chuỗi răng sang dạng hiển thị "R16, 17, 26".
     */
    public static String hienThi(String rangSo) {
        List<Integer> ds = tach(rangSo);
        if (ds.isEmpty()) {
            return "";
        }
        return "R" + String.join(", ", ds.stream().map(String::valueOf).toList());
    }
}
