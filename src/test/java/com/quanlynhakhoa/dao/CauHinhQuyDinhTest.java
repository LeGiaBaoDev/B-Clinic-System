package com.quanlynhakhoa.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.quanlynhakhoa.config.QuyDinhLichHen;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Dựng quy định lịch hẹn từ bảng cấu hình, không cần database. */
class CauHinhQuyDinhTest {

    private static Map<String, String> bangDayDu() {
        Map<String, String> m = new HashMap<>();
        m.put(CauHinhDAO.KHOANG_CACH_PHUT, "20");
        m.put(CauHinhDAO.NGUONG_HUY, "4");
        m.put(CauHinhDAO.TRE_TOI_DA_PHUT, "10");
        m.put(CauHinhDAO.DAU_NGAY, "08:00");
        m.put(CauHinhDAO.HET_KHUNG_DAU, "10:00");
        m.put(CauHinhDAO.DAU_KHUNG_CUOI, "15:30");
        m.put(CauHinhDAO.CUOI_NGAY, "17:30");
        m.put(CauHinhDAO.TAI_KHAM_MIN_NGAY, "5");
        m.put(CauHinhDAO.TAI_KHAM_MAX_NGAY, "21");
        return m;
    }

    @Test
    void dayDuVaHopLe_dungGiaTriTrongBang() {
        assertEquals(new QuyDinhLichHen(20, 4, 10, LocalTime.of(8, 0), LocalTime.of(10, 0),
                LocalTime.of(15, 30), LocalTime.of(17, 30), 5, 21),
                CauHinhDAO.quyDinhTu(bangDayDu()));
    }

    @Test
    void bangRong_dungToanBoMacDinh() {
        assertEquals(QuyDinhLichHen.macDinh(), CauHinhDAO.quyDinhTu(Map.of()));
    }

    @Test
    void thieuHoacSaiDinhDang_chiKhoaDoDungMacDinh() {
        Map<String, String> m = bangDayDu();
        m.remove(CauHinhDAO.NGUONG_HUY);
        m.put(CauHinhDAO.TRE_TOI_DA_PHUT, "mười");
        m.put(CauHinhDAO.DAU_NGAY, "8h");

        QuyDinhLichHen q = CauHinhDAO.quyDinhTu(m);

        assertEquals(QuyDinhLichHen.macDinh().nguongHuy(), q.nguongHuy());
        assertEquals(QuyDinhLichHen.macDinh().treToiDaPhut(), q.treToiDaPhut());
        assertEquals(QuyDinhLichHen.macDinh().dauNgay(), q.dauNgay());
        assertEquals(20, q.khoangCachPhut(), "Khóa đúng vẫn giữ giá trị trong bảng");
    }

    @Test
    void ghepLaiKhongHopLe_dungToanBoMacDinh() {
        Map<String, String> khungNguoc = bangDayDu();
        khungNguoc.put(CauHinhDAO.HET_KHUNG_DAU, "16:00"); // khung đầu kết thúc sau khi khung cuối bắt đầu
        assertEquals(QuyDinhLichHen.macDinh(), CauHinhDAO.quyDinhTu(khungNguoc));

        Map<String, String> duoi15Phut = bangDayDu();
        duoi15Phut.put(CauHinhDAO.KHOANG_CACH_PHUT, "10"); // trigger DB yêu cầu ít nhất 15 phút
        assertEquals(QuyDinhLichHen.macDinh(), CauHinhDAO.quyDinhTu(duoi15Phut));
    }
}
