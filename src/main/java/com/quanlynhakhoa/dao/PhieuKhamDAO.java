package com.quanlynhakhoa.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.quanlynhakhoa.config.QuyDinhLichHen;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.ChiTietPhieuKham;
import com.quanlynhakhoa.entity.HoSoBenhAn;
import com.quanlynhakhoa.entity.LichHen;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.entity.enums.TrangThaiPhieuKham;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Tiếp nhận, khám, hoàn tất và tra cứu phiếu khám; nha sĩ chỉ thấy phiếu của
 * mình.
 */
public class PhieuKhamDAO {

    /**
     * Đếm phiếu đang chờ khám trong ngày.
     */
    public int demDangCho(LocalDate ngay) {
        Objects.requireNonNull(ngay);
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            return JdbcHelper.one(c, """
                    SELECT COUNT(*) FROM PhieuKham p
                    WHERE p.ngayLap>=? AND p.ngayLap<? AND p.trangThai IN('CHO_KHAM','DANG_KHAM')
                      AND (?=1 OR EXISTS(SELECT 1 FROM LichHen l WHERE l.maLH=p.maLH AND l.maNV=?))
                    """, r -> r.getInt(1), ngay.atStartOfDay(), ngay.plusDays(1).atStartOfDay(),
                    actor.vaiTro() != VaiTro.NHASI, actor.maNV());
        });
    }

    private static final String SQL_SELECT = """
            SELECT maPK, ngayLap, trangThai, loiDan, maHSBA, maLH, maNV_LapPhieu, maNV_NhaSiPhuTrach, ngayBatDauKham, ngayHoanTat,
                   trieuChung, chanDoan, viTriRang, ngayTaiKham, gioTaiKham, noiDungTaiKham, maNV_XacNhanTienSu, ngayXacNhanTienSu, chiDinhCanLamSang, banNhap
            FROM PhieuKham
            """;

    /**
     * Lấy tất cả phiếu khám được phép xem.
     */
    public List<PhieuKham> layTatCa() {
        return timKiem(LocalDate.of(2000, 1, 1), LocalDate.of(2100, 1, 1));
    }

    /**
     * Tìm phiếu khám theo khoảng ngày.
     */
    public List<PhieuKham> timKiem(LocalDate tu, LocalDate den) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            var rows = JdbcHelper.query(c, SQL_SELECT
                    + " WHERE ngayLap>=? AND ngayLap<? AND (?=1 OR EXISTS("
                    + "SELECT 1 FROM LichHen lh WHERE lh.maLH=PhieuKham.maLH AND lh.maNV=?))"
                    + " ORDER BY ngayLap DESC",
                    r -> mapRow(c, r, true),
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay(),
                    actor.vaiTro() != VaiTro.NHASI, actor.maNV());
            return rows.stream().map(pk -> loc(pk, actor.vaiTro())).toList();
        });
    }

    /**
     * Tìm phiếu khám theo mã, tên hoặc số điện thoại khách.
     */
    public List<PhieuKham> timKiem(String tuKhoa) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            var rows = JdbcHelper.query(c, """
                    SELECT pk.maPK,pk.ngayLap,pk.trangThai,pk.loiDan,pk.maHSBA,pk.maLH,
                           pk.maNV_LapPhieu,pk.maNV_NhaSiPhuTrach,pk.ngayBatDauKham,pk.ngayHoanTat,
                           pk.trieuChung,pk.chanDoan,pk.viTriRang,pk.ngayTaiKham,pk.gioTaiKham,pk.noiDungTaiKham,pk.maNV_XacNhanTienSu,pk.ngayXacNhanTienSu,pk.chiDinhCanLamSang,pk.banNhap
                    FROM PhieuKham pk
                    LEFT JOIN LichHen lh ON lh.maLH=pk.maLH
                    LEFT JOIN HoSoBenhAn hs ON hs.maHSBA=pk.maHSBA
                    LEFT JOIN KhachHang kh ON kh.maKH=hs.maKH
                    WHERE (pk.maPK LIKE ? OR kh.tenKH LIKE ? OR kh.sdt LIKE ?)
                      AND (?=1 OR lh.maNV=?)
                    ORDER BY pk.ngayLap DESC
                    """, r -> mapRow(c, r, true),
                    JdbcHelper.tuKhoa(tuKhoa), JdbcHelper.tuKhoa(tuKhoa),
                    JdbcHelper.tuKhoa(tuKhoa), actor.vaiTro() != VaiTro.NHASI, actor.maNV());
            return rows.stream().map(pk -> loc(pk, actor.vaiTro())).toList();
        });
    }

    /**
     * Lấy phiếu khám của một khách hàng.
     */
    public List<PhieuKham> timTheoKhachHang(String maKH) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            var rows = JdbcHelper.query(c, SQL_SELECT
                    + " WHERE maLH IN (SELECT maLH FROM LichHen WHERE maKH=?"
                    + " AND (?=1 OR maNV=?)) ORDER BY ngayLap DESC",
                    r -> mapRow(c, r, true),
                    maKH, actor.vaiTro() != VaiTro.NHASI, actor.maNV());
            return rows.stream().map(pk -> loc(pk, actor.vaiTro())).toList();
        });
    }

    /**
     * Lấy phiếu khám theo mã.
     */
    public PhieuKham layTheoMa(String ma) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            PhieuKham pk = layTheoMa(c, ma, true);
            kiemTraQuyen(pk, actor);
            return loc(pk, actor.vaiTro());
        });
    }

    /**
     * Lấy phiếu khám theo mã trên kết nối có sẵn.
     */
    PhieuKham layTheoMa(Connection c, String ma, boolean napLichHen) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE maPK=?",
                r -> mapRow(c, r, napLichHen), ma);
    }

    /**
     * Kiểm tra nha sĩ được phân công cho phiếu.
     */
    static void kiemTraQuyen(PhieuKham pk, Actor actor) {
        if (pk != null && actor.vaiTro() == VaiTro.NHASI) {
            yeuCau(pk.getLichHen() != null
                    && pk.getLichHen().getNhaSi().getMaNV().equals(actor.maNV()),
                    "Phiếu khám không được phân công cho bạn.");
        }
    }

    /**
     * Tiếp nhận lịch hẹn trong ngày thành phiếu khám chờ khám.
     */
    public PhieuKham taoTuLichHen(String maLH) {
        return taoTuLichHen(maLH, null);
    }

    /**
     * Tiếp nhận lịch hẹn, nối thêm tiền sử khách vừa khai vào hồ sơ.
     */
    public PhieuKham taoTuLichHen(String maLH, String tienSuBoSung) {
        return JdbcHelper.transaction(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:lich");
            LichHen lh = new LichHenDAO().layTheoMa(c, maLH, false);
            yeuCau(lh != null && lh.getTrangThai() == TrangThaiLichHen.DA_DAT,
                    "Lịch hẹn không ở trạng thái đã đặt.");
            yeuCau(lh.getNgayGioHen().toLocalDate().equals(LocalDate.now()),
                    "Chỉ tiếp nhận lịch của ngày hiện tại.");
            yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM LichLamViec WITH(UPDLOCK,HOLDLOCK) WHERE " + DANG_TRUC,
                    lh.getNhaSi().getMaNV(), lh.getNgayGioHen().toLocalDate(),
                    lh.getNgayGioHen().toLocalTime(), lh.getNgayGioHen().toLocalTime()),
                    "Nha sĩ " + lh.getNhaSi().getHoTenNV() + " đang nghỉ phép hoặc không có ca trực lúc "
                    + lh.getNgayGioHen().toLocalTime().withSecond(0) + ", không thể tiếp nhận."
                    + " Vui lòng dời lịch hoặc đổi nha sĩ.");

            HoSoBenhAn hs = new HoSoBenhAnDAO()
                    .layTheoMaKhachHang(c, lh.getKhachHang().getMaKH());
            yeuCau(hs != null, "Khách hàng chưa có hồ sơ bệnh án.");

            String them = tienSuBoSung == null ? "" : tienSuBoSung.trim();
            if (!them.isEmpty()) {
                JdbcHelper.update(c, "UPDATE HoSoBenhAn SET tienSuBenh=CASE WHEN tienSuBenh IS NULL THEN ?"
                        + " ELSE tienSuBenh+CHAR(10)+? END WHERE maHSBA=?", them, them, hs.getMaHSBA());
            }
            String ma = MaSinh.maMoi(c, MaSinh.Bang.PHIEU_KHAM, LocalDate.now());
            JdbcHelper.update(c, "INSERT INTO PhieuKham(maPK,maHSBA,maLH,maNV_LapPhieu,ngayLap,"
                    + "trangThai,maNV_NhaSiPhuTrach) VALUES(?,?,?,?,?,'CHO_KHAM',?)",
                    ma, hs.getMaHSBA(), maLH, actor.maNV(), gioHienTai(), lh.getNhaSi().getMaNV());
            yeuCau(JdbcHelper.update(c, "UPDATE LichHen SET trangThai='DA_DEN'"
                    + " WHERE maLH=? AND trangThai='DA_DAT'", maLH) == 1,
                    "Lịch hẹn vừa được người khác xử lý.");
            NhatKy.ghi(c, "LAP_PHIEU_KHAM", ma);
            return loc(layTheoMa(c, ma, true), actor.vaiTro());
        });
    }

    /**
     * Nha sĩ đang trực lúc hẹn: có ca đã phân công (không phải ca nghỉ phép) phủ giờ hẹn. Cùng quy tắc với lúc
     * đặt lịch; tham số: mã nha sĩ, ngày, giờ hẹn, giờ hẹn.
     */
    private static final String DANG_TRUC = "maNV=? AND ngayTruc=? AND trangThai='DA_PHAN_CONG'"
            + " AND gioBatDau<=? AND gioKetThuc>?";

    /**
     * Mã các lịch còn chờ tiếp nhận trong ngày mà nha sĩ đang nghỉ phép hoặc không có ca lúc hẹn, để màn tiếp
     * nhận báo trước và khóa nút. Khi lưu, {@link #taoTuLichHen} vẫn kiểm tra lại.
     */
    public Set<String> layMaLichNhaSiNghi(LocalDate ngay) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            return new HashSet<>(JdbcHelper.query(c, """
                    SELECT lh.maLH FROM LichHen lh
                    WHERE lh.trangThai='DA_DAT' AND lh.ngayGioHen>=? AND lh.ngayGioHen<?
                      AND NOT EXISTS(SELECT 1 FROM LichLamViec l WHERE l.maNV=lh.maNV
                          AND l.ngayTruc=CAST(lh.ngayGioHen AS DATE) AND l.trangThai='DA_PHAN_CONG'
                          AND l.gioBatDau<=CAST(lh.ngayGioHen AS TIME(0))
                          AND l.gioKetThuc>CAST(lh.ngayGioHen AS TIME(0)))
                    """, r -> r.getString(1), ngay.atStartOfDay(), ngay.plusDays(1).atStartOfDay()));
        });
    }

    /**
     * Lấy giờ hiện tại bỏ phần lẻ giây.
     */
    private static LocalDateTime gioHienTai() {
        return LocalDateTime.now().withNano(0);
    }

    /**
     * Trả phiếu đang khám về chờ khám khi nha sĩ thoát giữa chừng.
     */
    public void datLaiChoKham(String maPK) {
        JdbcHelper.transaction(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.NHASI);
            MaSinh.khoa(c, "BClinic:kham");
            PhieuKham pk = layTheoMa(c, maPK, true);
            yeuCau(pk != null, "Phiếu khám không tồn tại.");
            kiemTraQuyen(pk, actor);
            if (pk.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM) {
                JdbcHelper.update(c, "UPDATE PhieuKham SET trangThai='CHO_KHAM',ngayBatDauKham=NULL"
                        + " WHERE maPK=? AND trangThai='DANG_KHAM'", maPK);
                NhatKy.ghi(c, "DAT_LAI_CHO_KHAM", maPK);
            }
            return null;
        });
    }

    /**
     * Hủy tiếp nhận nhầm của phiếu chờ khám và trả lịch hẹn về đã đặt.
     */
    public void huyTiepNhan(String maPK) {
        JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:kham");
            String maLH = JdbcHelper.one(c, "SELECT maLH FROM PhieuKham WITH(UPDLOCK) WHERE maPK=? AND trangThai='CHO_KHAM'",
                    r -> r.getString(1), maPK);
            yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM PhieuKham WHERE maPK=? AND trangThai='CHO_KHAM'", maPK),
                    "Chỉ hủy được phiếu đang chờ khám.");
            yeuCau(JdbcHelper.update(c, "DELETE FROM PhieuKham WHERE maPK=? AND trangThai='CHO_KHAM'", maPK) == 1,
                    "Phiếu vừa được bác sĩ xử lý.");
            if (maLH != null) {
                JdbcHelper.update(c, "UPDATE LichHen SET trangThai='DA_DAT' WHERE maLH=? AND trangThai='DA_DEN'", maLH);
            }
            NhatKy.ghi(c, "HUY_TIEP_NHAN", maPK);
            return null;
        });
    }

    /**
     * Lưu bản nháp màn khám; chuỗi rỗng thì xóa bản nháp.
     */
    public void luuBanNhap(String maPK, String noiDung) {
        JdbcHelper.transaction(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.NHASI);
            MaSinh.khoa(c, "BClinic:kham");
            PhieuKham pk = layTheoMa(c, maPK, true);
            yeuCau(pk != null, "Phiếu khám không tồn tại.");
            kiemTraQuyen(pk, actor);
            yeuCau(noiDung == null || noiDung.length() <= 20000, "Bản nháp quá dài.");
            JdbcHelper.update(c, "UPDATE PhieuKham SET banNhap=? WHERE maPK=? AND trangThai<>'HOAN_TAT'",
                    noiDung == null || noiDung.isBlank() ? null : noiDung, maPK);
            return null;
        });
    }

    /**
     * Chuyển phiếu chờ khám sang đang khám, chỉ nha sĩ phụ trách.
     */
    public boolean batDauKham(String maPK) {
        return JdbcHelper.transaction(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.NHASI);
            MaSinh.khoa(c, "BClinic:kham");
            PhieuKham pk = layTheoMa(c, maPK, true);
            yeuCau(pk != null, "Phiếu khám không tồn tại.");
            kiemTraQuyen(pk, actor);
            yeuCau(JdbcHelper.update(c, "UPDATE PhieuKham SET trangThai='DANG_KHAM',ngayBatDauKham=?,maNV_NhaSiPhuTrach=?"
                    + " WHERE maPK=? AND trangThai='CHO_KHAM'", gioHienTai(), actor.maNV(), maPK) == 1,
                    "Chỉ bắt đầu phiếu đang chờ khám.");
            NhatKy.ghi(c, "BAT_DAU_KHAM", maPK);
            return true;
        });
    }

    /**
     * Hoàn tất phiếu khám cùng các dòng điều trị mới chưa lưu.
     */
    public void hoanTatPhieuKham(PhieuKham pk, List<ChiTietPhieuKham> dsThemMoi) {
        hoanTatPhieuKham(pk, dsThemMoi, null);
    }

    /**
     * Thông tin tái khám, tạo cùng giao dịch hoàn tất; có tên đợt thì tạo đợt
     * điều trị.
     */
    public record TaiKham(LocalDateTime hen, String ghiChu, String tenDot, String rangLanSau,
            List<BuoiThem> buoiThem) {

        /**
         * Tạo thông tin tái khám không có buổi thêm.
         */
        public TaiKham(LocalDateTime hen, String ghiChu, String tenDot, String rangLanSau) {
            this(hen, ghiChu, tenDot, rangLanSau, List.of());
        }
    }

    /**
     * Buổi 3, 4... của lộ trình điều trị.
     */
    public record BuoiThem(LocalDateTime hen, String rang, String noiDung) {}

    /**
     * Hoàn tất khám; lỗi ở tái khám hoặc đợt thì cả phiếu không hoàn tất.
     */
    public void hoanTatPhieuKham(PhieuKham pk, List<ChiTietPhieuKham> dsThemMoi, TaiKham taiKham) {
        yeuCau(pk != null && dsThemMoi != null, "Thiếu phiếu khám hoặc danh sách điều trị.");
        yeuCau(dsThemMoi.stream().allMatch(Objects::nonNull), "Danh sách chứa chi tiết rỗng.");
        List<Integer> maCu = dsThemMoi.stream().map(ChiTietPhieuKham::getMaCTPK).toList();
        try {
            JdbcHelper.transaction(c -> {
                Actor actor = PhanQuyen.quyen(c, VaiTro.NHASI);
                MaSinh.khoa(c, "BClinic:kham");
                PhieuKham stored = layTheoMa(c, pk.getMaPK(), true);
                yeuCau(stored != null, "Phiếu khám không tồn tại.");
                kiemTraQuyen(stored, actor);
                yeuCau(stored.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM,
                        "Phiếu phải đang khám và chưa bị khóa.");

                ChiTietPhieuKhamDAO ctDAO = new ChiTietPhieuKhamDAO();
                for (ChiTietPhieuKham ct : dsThemMoi) {
                    yeuCau(ct.getMaCTPK() == 0, "Chỉ truyền chi tiết chưa lưu khi hoàn tất phiếu.");
                    ctDAO.them(c, stored, ct, actor);
                }
                yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM ChiTietPhieuKham WHERE maPK=?",
                        stored.getMaPK()),
                        "Phiếu khám phải có ít nhất một dịch vụ điều trị.");

                PhieuKham.LamSang ls = pk.getLamSang();
                yeuCau(ls != null && ls.trieuChung() != null && ls.chanDoan() != null,
                        "Phải nhập triệu chứng và chẩn đoán trước khi hoàn tất.");
                if (ls.ngayTaiKham() == null) {
                    yeuCau(ls.gioTaiKham() == null && ls.noiDungTaiKham() == null,
                            "Có giờ hoặc nội dung tái khám thì phải chọn ngày tái khám.");
                } else {
                    QuyDinhLichHen quyDinh = QuyDinhLichHen.macDinh();
                    LocalDate homNay = LocalDate.now();
                    yeuCau(!ls.ngayTaiKham().isBefore(homNay.plusDays(quyDinh.taiKhamMinNgay()))
                            && !ls.ngayTaiKham().isAfter(homNay.plusDays(quyDinh.taiKhamMaxNgay())),
                            "Ngày tái khám ngoài khoảng cho phép.");
                }
                yeuCau(JdbcHelper.update(c, "UPDATE PhieuKham SET loiDan=?,trangThai='HOAN_TAT',ngayHoanTat=?,"
                        + "trieuChung=?,chanDoan=?,viTriRang=?,"
                        + "ngayTaiKham=?,gioTaiKham=?,noiDungTaiKham=?,chiDinhCanLamSang=?,banNhap=NULL,"
                        + "maNV_XacNhanTienSu=?,ngayXacNhanTienSu=CASE WHEN ? IS NULL THEN NULL ELSE ? END"
                        + " WHERE maPK=? AND trangThai='DANG_KHAM'",
                        pk.getLoiDan(), gioHienTai(), ls.trieuChung(), ls.chanDoan(),
                        ls.viTriRang(), ls.ngayTaiKham(), ls.gioTaiKham(), ls.noiDungTaiKham(),
                        ls.chiDinhCanLamSang(),
                        ls.maNVXacNhanTienSu() == null ? null : actor.maNV(),
                        ls.maNVXacNhanTienSu() == null ? null : actor.maNV(), gioHienTai(), stored.getMaPK()) == 1,
                        "Phiếu khám đã thay đổi, không thể hoàn tất.");
                new HoaDonDAO().taoTuPhieuKham(c, stored.getMaPK());
                if (stored.getLichHen() != null) {
                    JdbcHelper.update(c, "UPDATE LichHen SET trangThai='HOAN_TAT' WHERE maLH=? AND trangThai='DA_DEN'", stored.getLichHen().getMaLH());
                }
                NhatKy.ghi(c, "HOAN_TAT_KHAM", stored.getMaPK());
                if (taiKham != null && taiKham.hen() != null) {
                    LichHenDAO lichDAO = new LichHenDAO();
                    LichHen buoi2 = lichDAO.taoTaiKham(c, stored.getMaPK(), taiKham.hen(), taiKham.ghiChu());
                    if (taiKham.tenDot() != null) {
                        List<DotDieuTriDAO.BuoiMoi> cacBuoi = new java.util.ArrayList<>();
                        cacBuoi.add(new DotDieuTriDAO.BuoiMoi(taiKham.hen().toLocalDate(), taiKham.hen().toLocalTime(),
                                taiKham.rangLanSau(), taiKham.ghiChu(), buoi2.getMaLH()));
                        for (BuoiThem b : taiKham.buoiThem() == null ? List.<BuoiThem>of() : taiKham.buoiThem()) {
                            LichHen lh = lichDAO.taoLichBuoiSau(c, stored.getMaPK(), b.hen(), b.noiDung());
                            cacBuoi.add(new DotDieuTriDAO.BuoiMoi(b.hen().toLocalDate(), b.hen().toLocalTime(),
                                    b.rang(), b.noiDung(), lh.getMaLH()));
                        }
                        new DotDieuTriDAO().taoTuPhieuKham(c, stored.getMaPK(), taiKham.tenDot(), cacBuoi);
                    }
                }
                return null;
            });
        } catch (RuntimeException e) {
            for (int i = 0; i < dsThemMoi.size(); i++) {
                dsThemMoi.get(i).setMaCTPK(maCu.get(i));
            }
            throw e;
        }
    }

    /**
     * Đọc dữ liệu lâm sàng từ dòng kết quả, null nếu chưa khám xong.
     */
    static PhieuKham.LamSang docLamSang(ResultSet r) throws SQLException {
        java.sql.Date ngayTK = r.getDate("ngayTaiKham");
        java.sql.Time gioTK = r.getTime("gioTaiKham");
        if (r.getString("trieuChung") == null && r.getString("chanDoan") == null) {
            return null; // phiếu chưa khám xong
        }
        return new PhieuKham.LamSang(r.getString("trieuChung"), r.getString("chanDoan"),
                r.getString("viTriRang"),
                ngayTK == null ? null : ngayTK.toLocalDate(), gioTK == null ? null : gioTK.toLocalTime(),
                r.getString("noiDungTaiKham"), r.getString("maNV_XacNhanTienSu"),
                r.getObject("ngayXacNhanTienSu", LocalDateTime.class),
                r.getString("chiDinhCanLamSang"));
    }

    /**
     * Chuyển một dòng kết quả thành phiếu khám.
     */
    private PhieuKham mapRow(Connection c, ResultSet r, boolean napLichHen) throws SQLException {
        LichHen lh = null;
        String maLH = r.getString("maLH");
        if (napLichHen && maLH != null) {
            lh = new LichHenDAO().layTheoMa(c, maLH, false);
        }
        PhieuKham result = new PhieuKham(
                r.getString("maPK"),
                r.getObject("ngayLap", LocalDateTime.class),
                TrangThaiPhieuKham.valueOf(r.getString("trangThai")),
                r.getString("loiDan"),
                new HoSoBenhAnDAO().layTheoMa(c, r.getString("maHSBA")),
                lh,
                new NhanVienDAO().layTheoMa(c, r.getString("maNV_LapPhieu")));
        String ns = r.getString("maNV_NhaSiPhuTrach");
        if (ns != null) {
            result.setNhaSiPhuTrach(new NhanVienDAO().layTheoMa(c, ns));
        }
        result.setNgayBatDauKham(r.getObject("ngayBatDauKham", LocalDateTime.class));
        result.setNgayHoanTat(r.getObject("ngayHoanTat", LocalDateTime.class));
        result.setLamSang(docLamSang(r));
        result.setBanNhap(r.getString("banNhap"));
        return result;
    }

    /**
     * Ẩn thông tin lâm sàng của phiếu theo vai trò.
     */
    static PhieuKham loc(PhieuKham pk, VaiTro vaiTro) {
        if (pk != null && vaiTro == VaiTro.LETAN) {
            pk.setLoiDan(null);
            pk.setBanNhap(null);
            pk.setLamSang(null); // chẩn đoán, triệu chứng và tiền sử là dữ liệu lâm sàng, lễ tân không xem
            if (pk.getHoSoBenhAn() != null) {
                pk.getHoSoBenhAn().setTienSuBenh(null);
            }
            LichHenDAO.loc(pk.getLichHen(), vaiTro);
        }
        return pk;
    }

    /**
     * Kiểm tra khoảng ngày hợp lệ.
     */
    private static void khoangNgay(LocalDate tu, LocalDate den) {
        yeuCau(tu != null && den != null && !den.isBefore(tu), "Khoảng ngày không hợp lệ.");
    }

    /**
     * Báo lỗi nghiệp vụ khi điều kiện sai.
     */
    private static void yeuCau(boolean dieuKien, String message) {
        if (!dieuKien) {
            throw new BusinessException(message);
        }
    }
}
