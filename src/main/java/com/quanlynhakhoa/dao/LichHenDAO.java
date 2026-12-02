package com.quanlynhakhoa.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import com.quanlynhakhoa.config.QuyDinhLichHen;
import com.quanlynhakhoa.dao.support.JdbcHelper;
import com.quanlynhakhoa.dao.support.MaSinh;
import com.quanlynhakhoa.dao.support.NhatKy;
import com.quanlynhakhoa.dao.support.PhanQuyen;
import com.quanlynhakhoa.dao.support.PhanQuyen.Actor;
import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.LichHen;
import com.quanlynhakhoa.entity.NhanVien;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.entity.enums.TrangThaiPhieuKham;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;

/**
 * Đặt, sửa, hủy lịch hẹn và gợi ý khung giờ trống theo quy định lịch hẹn.
 */
public class LichHenDAO {

    /**
     * Dữ liệu tóm tắt một lịch hẹn.
     */
    public record TomTat(String maLH, LocalDateTime ngayGioHen, TrangThaiLichHen trangThai,
            String tenKH, String tenNV, String tenDV) {

    }

    /**
     * Lấy lịch hẹn dạng nhẹ cho tổng quan và thông báo.
     */
    public List<TomTat> layTomTat(LocalDate tu, LocalDate den) {
        khoangNgay(tu, den);
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            return JdbcHelper.query(c, """
                    SELECT lh.maLH,lh.ngayGioHen,lh.trangThai,kh.tenKH,n.hoTenNV,d.tenDV
                    FROM LichHen lh
                    JOIN KhachHang kh ON kh.maKH=lh.maKH
                    JOIN NhanVien n ON n.maNV=lh.maNV
                    JOIN DichVu d ON d.maDV=lh.maDV
                    WHERE lh.ngayGioHen>=? AND lh.ngayGioHen<? AND (?=1 OR lh.maNV=?)
                    ORDER BY lh.ngayGioHen
                    """, r -> new TomTat(r.getString(1), r.getObject(2, LocalDateTime.class),
                    TrangThaiLichHen.valueOf(r.getString(3)), r.getString(4), r.getString(5), r.getString(6)),
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay(), actor.vaiTro() != VaiTro.NHASI, actor.maNV());
        });
    }

    private static final String SQL_SELECT = """
            SELECT maLH, ngayGioHen, trangThai, ghiChu, lyDoHuy,
                   maKH, maNV, maDV, maPKNguon
            FROM LichHen
            """;

    /**
     * Số ngày tính lùi để đếm số lần khách hủy lịch.
     */
    public static final int SO_NGAY_DEM_HUY = 30;

    private final QuyDinhLichHen quyDinh;

    /**
     * Tạo DAO với quy định lịch hẹn mặc định.
     */
    public LichHenDAO() {
        this(QuyDinhLichHen.macDinh());
    }

    /**
     * Tạo DAO với quy định lịch hẹn chỉ định.
     */
    public LichHenDAO(QuyDinhLichHen quyDinh) {
        this.quyDinh = java.util.Objects.requireNonNull(quyDinh);
    }

    /**
     * Lấy quy định lịch hẹn đang áp dụng.
     */
    public QuyDinhLichHen quyDinh() {
        return quyDinh;
    }

    /**
     * Lấy tất cả lịch hẹn được phép xem.
     */
    public List<LichHen> layTatCa() {
        return timKiem(LocalDate.of(2000, 1, 1), LocalDate.of(2100, 1, 1), null);
    }

    /**
     * Tìm lịch hẹn theo khoảng ngày và trạng thái.
     */
    public List<LichHen> timKiem(LocalDate tu, LocalDate den, TrangThaiLichHen trangThai) {
        return timKiem("", tu, den, trangThai);
    }

    /**
     * Tìm lịch hẹn theo từ khóa, khoảng ngày và trạng thái.
     */
    public List<LichHen> timKiem(String tuKhoa, LocalDate tu, LocalDate den, TrangThaiLichHen trangThai) {
        khoangNgay(tu, den);
        String mau = JdbcHelper.tuKhoa(tuKhoa);
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            var rows = JdbcHelper.query(c, """
                    SELECT lh.maLH, lh.ngayGioHen, lh.trangThai, lh.ghiChu, lh.lyDoHuy,
                           lh.maKH, lh.maNV, lh.maDV, lh.maPKNguon
                    FROM LichHen lh JOIN KhachHang kh ON kh.maKH = lh.maKH
                    WHERE lh.ngayGioHen>=? AND lh.ngayGioHen<? AND (? IS NULL OR lh.trangThai=?)
                      AND (lh.maLH LIKE ? OR lh.maKH LIKE ? OR kh.tenKH LIKE ? OR kh.sdt LIKE ?)
                      AND (?=1 OR lh.maNV=?)
                    ORDER BY lh.ngayGioHen
                    """,
                    r -> mapRow(c, r, true),
                    tu.atStartOfDay(), den.plusDays(1).atStartOfDay(), trangThai, trangThai,
                    mau, mau, mau, mau, actor.vaiTro() != VaiTro.NHASI, actor.maNV());
            return rows.stream().map(lh -> loc(lh, actor.vaiTro())).toList();
        });
    }

    /**
     * Lấy lịch hẹn của một khách hàng.
     */
    public List<LichHen> timTheoKhachHang(String maKH) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            var rows = JdbcHelper.query(c, SQL_SELECT
                    + " WHERE maKH=? AND (?=1 OR maNV=?) ORDER BY ngayGioHen DESC",
                    r -> mapRow(c, r, true),
                    maKH, actor.vaiTro() != VaiTro.NHASI, actor.maNV());
            return rows.stream().map(lh -> loc(lh, actor.vaiTro())).toList();
        });
    }

    /**
     * Lấy lịch hẹn theo mã.
     */
    public LichHen layTheoMa(String ma) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c);
            LichHen lh = layTheoMa(c, ma, true);
            yeuCau(lh == null || actor.vaiTro() != VaiTro.NHASI
                    || lh.getNhaSi().getMaNV().equals(actor.maNV()),
                    "Lịch chưa được phân công cho bạn.");
            return loc(lh, actor.vaiTro());
        });
    }

    /**
     * Lấy lịch hẹn theo mã trên kết nối có sẵn.
     */
    LichHen layTheoMa(Connection c, String ma, boolean napNguon) throws SQLException {
        return JdbcHelper.one(c, SQL_SELECT + " WHERE maLH=?", r -> mapRow(c, r, napNguon), ma);
    }

    /**
     * Thêm lịch hẹn mới.
     */
    public boolean them(LichHen lh) {
        return luu(lh, true);
    }

    /**
     * Cập nhật lịch hẹn, kiểm tra lại giờ và trùng lịch.
     */
    public boolean capNhat(LichHen lh) {
        return luu(lh, false);
    }

    /**
     * Cập nhật ghi chú của lịch hẹn mà không đổi giờ.
     */
    public boolean capNhatThongTin(LichHen lh) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:lich");
            LichHen old = lh.getMaLH() == null ? null : layTheoMa(c, lh.getMaLH(), false);
            yeuCau(old != null && old.getTrangThai() == TrangThaiLichHen.DA_DAT,
                    "Chỉ được cập nhật lịch hẹn đang ở trạng thái đã đặt.");
            yeuCau(lh.getKhachHang() != null
                    && old.getKhachHang().getMaKH().equals(lh.getKhachHang().getMaKH()),
                    "Không được đổi bệnh nhân của lịch hẹn.");
            yeuCau(lh.getNhaSi() != null && lh.getNgayGioHen() != null
                    && old.getNgayGioHen().equals(lh.getNgayGioHen())
                    && old.getNhaSi().getMaNV().equals(lh.getNhaSi().getMaNV()),
                    "Cập nhật thông tin không được đổi ngày giờ hoặc nha sĩ; hãy dùng chức năng dời lịch.");
            kiemTra(c, lh, lh.getMaLH(), false);
            int rows = JdbcHelper.update(c, "UPDATE LichHen SET maDV=?,ghiChu=?"
                    + " WHERE maLH=? AND trangThai='DA_DAT'",
                    lh.getDichVu().getMaDV(), lh.getGhiChu(), lh.getMaLH());
            if (rows == 1) {
                NhatKy.ghi(c, "CAP_NHAT_LICH_HEN", lh.getMaLH());
            }
            return rows == 1;
        });
    }

    /**
     * Đánh dấu lịch hẹn khách đã đến.
     */
    boolean danhDauDaDen(Connection c, String maLH) throws SQLException {
        return JdbcHelper.update(c, "UPDATE LichHen SET trangThai='DA_DEN'"
                + " WHERE maLH=? AND trangThai='DA_DAT'", maLH) == 1;
    }

    /**
     * Đánh dấu lịch hẹn đã hoàn tất.
     */
    boolean danhDauHoanTat(Connection c, String maLH) throws SQLException {
        return JdbcHelper.update(c, "UPDATE LichHen SET trangThai='HOAN_TAT'"
                + " WHERE maLH=? AND trangThai='DA_DEN'", maLH) == 1;
    }

    /**
     * Lưu lịch hẹn trong giao dịch có kiểm quyền.
     */
    private boolean luu(LichHen lh, boolean themMoi) {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:lich");
            return luuTrongGiaoDich(c, lh, themMoi);
        });
    }

    /**
     * Ghi lịch hẹn khi đã có giao dịch, quyền và khóa mã.
     */
    private boolean luuTrongGiaoDich(Connection c, LichHen lh, boolean themMoi) throws SQLException {
        {
            if (!themMoi) {
                LichHen old = layTheoMa(c, lh.getMaLH(), false);
                yeuCau(old != null && old.getTrangThai() == TrangThaiLichHen.DA_DAT,
                        "Chỉ được dời lịch đang ở trạng thái đã đặt.");
                yeuCau(lh.getKhachHang() != null
                        && old.getKhachHang().getMaKH().equals(lh.getKhachHang().getMaKH()),
                        "Không được đổi bệnh nhân của lịch hẹn.");
            }
            yeuCau(lh.getTrangThai() == TrangThaiLichHen.DA_DAT,
                    "Đặt/dời lịch phải ở trạng thái đã đặt.");
            kiemTra(c, lh, themMoi ? "" : lh.getMaLH(), true);

            String ma = themMoi
                    ? MaSinh.maMoi(c, MaSinh.Bang.LICH_HEN, lh.getNgayGioHen().toLocalDate())
                    : lh.getMaLH();
            Object[] args = {
                lh.getKhachHang().getMaKH(), lh.getNhaSi().getMaNV(), lh.getDichVu().getMaDV(),
                lh.getPhieuKhamNguon() == null ? null : lh.getPhieuKhamNguon().getMaPK(),
                lh.getNgayGioHen(), lh.getGhiChu(), ma
            };
            int rows = JdbcHelper.update(c, themMoi
                    ? "INSERT INTO LichHen(maKH,maNV,maDV,maPKNguon,ngayGioHen,ghiChu,maLH)"
                    + " VALUES(?,?,?,?,?,?,?)"
                    : "UPDATE LichHen SET maKH=?,maNV=?,maDV=?,maPKNguon=?,ngayGioHen=?,"
                    + "ghiChu=? WHERE maLH=? AND trangThai='DA_DAT'",
                    args);
            if (rows == 1) {
                lh.setMaLH(ma);
                NhatKy.ghi(c, themMoi ? "DAT_LICH" : "DOI_LICH", ma);
            }
            return rows == 1;
        }
    }

    /**
     * Khoảng ngày cho phép đặt tái khám, gồm hai đầu.
     */
    public record KhoangNgay(LocalDate tu, LocalDate den) {

        /**
         * Kiểm tra ngày nằm trong khoảng.
         */

        public boolean chua(LocalDate ngay) {
            return ngay != null && !ngay.isBefore(tu) && !ngay.isAfter(den);
        }
    }

    /**
     * Đặt lịch tái khám từ phiếu đã hoàn tất, cùng nha sĩ và dịch vụ của phiếu.
     */
    public LichHen taoTaiKham(String maPK, LocalDateTime ngayGio, String ghiChu) {
        yeuCau(ngayGio != null, "Thiếu ngày giờ tái khám.");
        return JdbcHelper.transaction(c -> taoTaiKham(c, maPK, ngayGio, ghiChu));
    }

    /**
     * Đặt lịch tái khám trong giao dịch của người gọi.
     */
    LichHen taoTaiKham(Connection c, String maPK, LocalDateTime ngayGio, String ghiChu) throws SQLException {
        var actor = PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY, VaiTro.NHASI);
        MaSinh.khoa(c, "BClinic:lich");
        PhieuKham nguon = phieuNguon(c, maPK);
        yeuCau(actor.vaiTro() != VaiTro.NHASI || actor.maNV().equals(nguon.getLichHen().getNhaSi().getMaNV()),
                "Chỉ nha sĩ đã khám mới đặt được lịch tái khám của phiếu này.");
        LichHen lh = new LichHen(null, ngayGio, TrangThaiLichHen.DA_DAT, ghiChu, null,
                nguon.getHoSoBenhAn().getKhachHang(), nguon.getLichHen().getNhaSi(),
                nguon.getLichHen().getDichVu(), nguon);
        yeuCau(luuTrongGiaoDich(c, lh, true), "Không đặt được lịch tái khám.");
        return lh;
    }

    /**
     * Đặt lịch buổi 3, 4... của lộ trình trong giao dịch hoàn tất khám.
     */
    LichHen taoLichBuoiSau(Connection c, String maPK, LocalDateTime ngayGio, String ghiChu) throws SQLException {
        var actor = PhanQuyen.quyen(c, VaiTro.NHASI);
        MaSinh.khoa(c, "BClinic:lich");
        PhieuKham nguon = phieuNguon(c, maPK);
        yeuCau(actor.maNV().equals(nguon.getLichHen().getNhaSi().getMaNV()),
                "Chỉ nha sĩ đã khám mới đặt được lịch cho phiếu này.");
        yeuCau(khoangTaiKham(nguon).chua(ngayGio.toLocalDate()), "Ngày tái khám ngoài khoảng cho phép.");
        LichHen lh = new LichHen(null, ngayGio, TrangThaiLichHen.DA_DAT, ghiChu, null,
                nguon.getHoSoBenhAn().getKhachHang(), nguon.getLichHen().getNhaSi(),
                nguon.getLichHen().getDichVu(), null);
        yeuCau(luuTrongGiaoDich(c, lh, true), "Không đặt được lịch cho buổi tiếp theo.");
        return lh;
    }

    /**
     * Lấy khoảng ngày tái khám hợp lệ của phiếu đã hoàn tất.
     */
    public KhoangNgay khoangNgayTaiKham(String maPK) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            return khoangTaiKham(phieuNguon(c, maPK));
        });
    }

    /**
     * Gợi ý khung giờ trống của nha sĩ đã khám cho ngày tái khám.
     */
    public List<LocalDateTime> goiYKhungTrongTaiKham(String maPK, LocalDate ngay) {
        yeuCau(ngay != null, "Thiếu ngày cần tìm.");
        LichHen goc = JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            PhieuKham nguon = phieuNguon(c, maPK);
            yeuCau(khoangTaiKham(nguon).chua(ngay), "Ngày tái khám ngoài khoảng cho phép.");
            return nguon.getLichHen();
        });
        return goiYKhungTrong(goc.getKhachHang().getMaKH(), goc.getNhaSi().getMaNV(),
                goc.getDichVu().getMaDV(), ngay);
    }

    /**
     * Lấy phiếu khám nguồn để đặt tái khám.
     */
    private PhieuKham phieuNguon(Connection c, String maPK) throws SQLException {
        PhieuKham nguon = maPK == null ? null : new PhieuKhamDAO().layTheoMa(c, maPK, true);
        yeuCau(nguon != null && nguon.getTrangThai() == TrangThaiPhieuKham.HOAN_TAT
                && nguon.getLichHen() != null, "Phiếu nguồn tái khám chưa hoàn tất.");
        return nguon;
    }

    /**
     * Tính khoảng ngày tái khám từ phiếu nguồn.
     */
    private KhoangNgay khoangTaiKham(PhieuKham nguon) {
        LocalDate ngayLap = nguon.getNgayLap().toLocalDate();
        return new KhoangNgay(ngayLap.plusDays(quyDinh.taiKhamMinNgay()),
                ngayLap.plusDays(quyDinh.taiKhamMaxNgay()));
    }

    /**
     * Kiểm tra lịch hợp lệ: giờ, khung giờ, trùng lịch, giới hạn hủy.
     */
    private void kiemTra(Connection c, LichHen lh, String boQua, boolean apDungGioiHanHuy)
            throws SQLException {
        yeuCau(lh.getKhachHang() != null && lh.getNhaSi() != null
                && lh.getDichVu() != null && lh.getNgayGioHen() != null,
                "Thiếu khách hàng, nha sĩ, dịch vụ hoặc thời gian hẹn.");
        yeuCau(lh.getNgayGioHen().isAfter(LocalDateTime.now()), "Ngày giờ hẹn phải ở tương lai.");

        DichVu dv = new DichVuDAO().layTheoMa(c, lh.getDichVu().getMaDV());
        yeuCau(dv != null && dv.isTrangThai(), "Dịch vụ không hoạt động.");
        yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM KhachHang WHERE maKH=?",
                lh.getKhachHang().getMaKH()), "Khách hàng không tồn tại.");
        yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM TaiKhoan WHERE maNV=?"
                + " AND vaiTro='NHASI' AND trangThai=1", lh.getNhaSi().getMaNV()),
                "Nhân viên không phải nha sĩ đang hoạt động.");

        LocalDateTime start = lh.getNgayGioHen();
        LocalDateTime end = start.plusMinutes(dv.getThoiLuong());
        yeuCau(start.toLocalDate().equals(end.toLocalDate()), "Lịch hẹn không được qua ngày.");
        yeuCau(JdbcHelper.exists(c, "SELECT 1 FROM LichLamViec WITH(UPDLOCK,HOLDLOCK)"
                + " WHERE maNV=? AND ngayTruc=? AND trangThai='DA_PHAN_CONG'"
                + " AND gioBatDau<=? AND gioKetThuc>=?",
                lh.getNhaSi().getMaNV(), start.toLocalDate(),
                start.toLocalTime(), end.toLocalTime()),
                "Nha sĩ không có ca làm việc phù hợp hoặc đang nghỉ phép.");
        yeuCau(!trungLich(c, lh.getKhachHang().getMaKH(), lh.getNhaSi().getMaNV(), start, end, boQua),
                "Trùng lịch khách hàng/nha sĩ hoặc thiếu khoảng cách chuẩn bị.");

        if (apDungGioiHanHuy) {
            int huy = demHuy(c, lh.getKhachHang().getMaKH(), start.toLocalDate());
            yeuCau(huy < quyDinh.nguongHuy()
                    || quyDinh.thuocKhungGioiHan(start.toLocalTime(), end.toLocalTime()),
                    "Khách hủy nhiều lần trong " + SO_NGAY_DEM_HUY + " ngày; chỉ đặt khung đầu/cuối ngày.");
        }

        if (lh.getPhieuKhamNguon() != null) {
            PhieuKham src = new PhieuKhamDAO().layTheoMa(c, lh.getPhieuKhamNguon().getMaPK(), true);
            yeuCau(src != null && src.getTrangThai() == TrangThaiPhieuKham.HOAN_TAT
                    && src.getLichHen() != null,
                    "Phiếu nguồn tái khám chưa hoàn tất.");
            yeuCau(src.getHoSoBenhAn().getKhachHang().getMaKH().equals(lh.getKhachHang().getMaKH())
                    && src.getLichHen().getNhaSi().getMaNV().equals(lh.getNhaSi().getMaNV())
                    && src.getLichHen().getDichVu().getMaDV().equals(dv.getMaDV()),
                    "Tái khám phải giữ khách hàng, nha sĩ và dịch vụ nguồn.");
            yeuCau(!JdbcHelper.exists(c, "SELECT 1 FROM LichHen WHERE maPKNguon=? AND maLH<>?"
                    + " AND trangThai IN('DA_DAT','DA_DEN','HOAN_TAT')", src.getMaPK(), boQua),
                    "Phiếu khám này đã có lịch tái khám.");
            yeuCau(khoangTaiKham(src).chua(start.toLocalDate()),
                    "Ngày tái khám ngoài khoảng cho phép.");
        }
    }

    /**
     * Kiểm tra khách hoặc nha sĩ đã có lịch trùng giờ.
     */
    boolean trungLich(Connection c, String maKH, String maNV,
            LocalDateTime start, LocalDateTime end, String boQua) throws SQLException {
        return JdbcHelper.exists(c, "SELECT 1 FROM LichHen lh WITH(UPDLOCK,HOLDLOCK)"
                + " JOIN DichVu dv ON dv.maDV=lh.maDV"
                + " WHERE lh.maLH<>? AND lh.trangThai<>'DA_HUY'"
                + " AND ((lh.maKH=? AND lh.ngayGioHen<?"
                + " AND DATEADD(MINUTE,dv.thoiLuong,lh.ngayGioHen)>?)"
                + " OR (lh.maNV=? AND lh.ngayGioHen<?"
                + " AND DATEADD(MINUTE,dv.thoiLuong+?,lh.ngayGioHen)>?))",
                boQua, maKH, end, start, maNV,
                end.plusMinutes(quyDinh.khoangCachPhut()), quyDinh.khoangCachPhut(), start);
    }

    /**
     * Đếm số lịch đã hủy của khách trong những ngày gần ngày hẹn.
     */
    private int demHuy(Connection c, String maKH, LocalDate ngay) throws SQLException {
        return JdbcHelper.one(c, "SELECT COUNT(*) FROM LichHen WHERE maKH=?"
                + " AND trangThai='DA_HUY' AND ngayGioHen>=? AND ngayGioHen<?",
                r -> r.getInt(1), maKH, ngay.minusDays(SO_NGAY_DEM_HUY - 1L).atStartOfDay(),
                ngay.plusDays(1).atStartOfDay());
    }

    /**
     * Đếm số lần khách hủy trong những ngày gần ngày hẹn.
     */
    public int demSoLanHuyGanDay(String maKH, LocalDate ngay) {
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            return demHuy(c, maKH, ngay);
        });
    }

    /**
     * Đếm số lần khách hủy gần đây, dành cho nha sĩ xem bệnh nhân của mình.
     */
    public int demSoLanHuyTrongThangChoNhaSi(String maKH, LocalDate ngay) {
        return JdbcHelper.doc(c -> {
            Actor actor = PhanQuyen.quyen(c, VaiTro.NHASI, VaiTro.QUANLY);
            yeuCau(actor.vaiTro() == VaiTro.QUANLY || JdbcHelper.exists(c,
                    "SELECT 1 FROM LichHen WHERE maKH=? AND maNV=?", maKH, actor.maNV()),
                    "Bạn không được xem lịch sử hủy của bệnh nhân này.");
            return demHuy(c, maKH, ngay);
        });
    }

    /**
     * Hủy lịch hẹn kèm lý do.
     */
    public boolean huy(String ma, String lyDo) {
        yeuCau(lyDo != null && !lyDo.isBlank(), "Vui lòng nhập lý do hủy.");
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:lich");
            yeuCau(JdbcHelper.update(c, "UPDATE LichHen SET trangThai='DA_HUY',lyDoHuy=?"
                    + " WHERE maLH=? AND trangThai='DA_DAT'", lyDo.trim(), ma) == 1,
                    "Chỉ được hủy lịch đang đặt.");
            NhatKy.ghi(c, "HUY_LICH", ma);
            return true;
        });
    }

    /**
     * Tự hủy các lịch còn đã đặt quá số phút cho phép sau giờ hẹn.
     */
    public int huyLichQuaGio() {
        return JdbcHelper.transaction(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            MaSinh.khoa(c, "BClinic:lich");
            return JdbcHelper.update(c, "UPDATE LichHen SET trangThai='DA_HUY',"
                    + "lyDoHuy=N'Tự động hủy: quá giờ hẹn mà bệnh nhân chưa đến'"
                    + " WHERE trangThai='DA_DAT' AND ngayGioHen<?",
                    LocalDateTime.now().minusMinutes(quyDinh.treToiDaPhut()));
        });
    }

    /**
     * Gợi ý khung giờ trống theo ca trực và thời lượng dịch vụ.
     */
    public List<LocalDateTime> goiYKhungTrong(String maKH, String maNV, String maDV, LocalDate ngay) {
        return goiYKhungTrong(maKH, maNV, maDV, ngay, null);
    }

    /**
     * Gợi ý khung giờ trống, bỏ qua lịch đang dời.
     */
    public List<LocalDateTime> goiYKhungTrong(String maKH, String maNV, String maDV, LocalDate ngay,
            String maLHBoQua) {
        yeuCau(ngay != null, "Thiếu ngày cần tìm.");
        String boQua = maLHBoQua == null ? "" : maLHBoQua;
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY, VaiTro.NHASI);
            DichVu dv = new DichVuDAO().layTheoMa(c, maDV);
            yeuCau(dv != null && dv.isTrangThai(), "Dịch vụ không hoạt động.");
            boolean limited = demHuy(c, maKH, ngay) >= quyDinh.nguongHuy();
            return khungTrong(c, maKH, maNV, dv, ngay, boQua, limited);
        });
    }

    /**
     * Một nha sĩ còn trống ở một khung giờ, kèm số lịch trong ngày.
     */
    public record NhaSiRanh(NhanVien nhaSi, int soLichTrongNgay) {

    }

    /**
     * Một khung giờ trống và các nha sĩ rảnh khung đó.
     */
    public record KhungGoiY(LocalDateTime gio, List<NhaSiRanh> nhaSi) {

    }

    /**
     * Gợi ý khung giờ trống của mọi nha sĩ có ca trong ngày, người ít lịch đứng
     * đầu.
     */
    public List<KhungGoiY> goiYKhungTheoNhaSi(String maKH, String maDV, LocalDate ngay, String maLHBoQua) {
        yeuCau(maKH != null && ngay != null, "Thiếu khách hàng hoặc ngày cần tìm.");
        String boQua = maLHBoQua == null ? "" : maLHBoQua;
        return JdbcHelper.doc(c -> {
            PhanQuyen.quyen(c, VaiTro.LETAN, VaiTro.QUANLY);
            DichVu dv = new DichVuDAO().layTheoMa(c, maDV);
            yeuCau(dv != null && dv.isTrangThai(), "Dịch vụ không hoạt động.");
            record SoLich(String maNV, int soLich) {

            }
            List<SoLich> nhaSiLamViec = JdbcHelper.query(c, """
                    SELECT nv.maNV,
                           (SELECT COUNT(*) FROM LichHen lh WHERE lh.maNV=nv.maNV
                              AND lh.ngayGioHen>=? AND lh.ngayGioHen<?
                              AND lh.trangThai<>'DA_HUY' AND lh.maLH<>?) AS soLich
                    FROM NhanVien nv
                    JOIN TaiKhoan tk ON tk.maNV=nv.maNV AND tk.vaiTro='NHASI' AND tk.trangThai=1
                    WHERE EXISTS(SELECT 1 FROM LichLamViec l WHERE l.maNV=nv.maNV
                                   AND l.ngayTruc=? AND l.trangThai='DA_PHAN_CONG')
                    ORDER BY soLich, nv.maNV
                    """, r -> new SoLich(r.getString(1), r.getInt(2)),
                    ngay.atStartOfDay(), ngay.plusDays(1).atStartOfDay(), boQua, ngay);

            boolean limited = demHuy(c, maKH, ngay) >= quyDinh.nguongHuy();
            java.util.TreeMap<LocalDateTime, List<NhaSiRanh>> theoGio = new java.util.TreeMap<>();
            NhanVienDAO nhanVienDAO = new NhanVienDAO();
            for (SoLich ns : nhaSiLamViec) { // đã xếp ít lịch trước nên danh sách mỗi khung cũng theo thứ tự đó
                NhaSiRanh ranh = new NhaSiRanh(nhanVienDAO.layTheoMa(c, ns.maNV()), ns.soLich());
                for (LocalDateTime gio : khungTrong(c, maKH, ns.maNV(), dv, ngay, boQua, limited)) {
                    theoGio.computeIfAbsent(gio, k -> new ArrayList<>()).add(ranh);
                }
            }
            List<KhungGoiY> kq = new ArrayList<>();
            theoGio.forEach((gio, ds) -> kq.add(new KhungGoiY(gio, List.copyOf(ds))));
            return kq;
        });
    }

    /**
     * Tìm các giờ bắt đầu trống của một nha sĩ trong ngày.
     */
    private List<LocalDateTime> khungTrong(Connection c, String maKH, String maNV, DichVu dv,
            LocalDate ngay, String boQua, boolean limited) throws SQLException {
        List<LocalTime[]> shifts = JdbcHelper.query(c,
                "SELECT gioBatDau,gioKetThuc FROM LichLamViec WHERE maNV=? AND ngayTruc=?"
                + " AND trangThai='DA_PHAN_CONG' ORDER BY gioBatDau",
                r -> new LocalTime[]{r.getObject(1, LocalTime.class),
                    r.getObject(2, LocalTime.class)}, maNV, ngay);
        record Khoang(String kh, String ns, LocalDateTime batDau, LocalDateTime ketThuc) {

        }
        List<Khoang> busy = JdbcHelper.query(c,
                "SELECT lh.maKH,lh.maNV,lh.ngayGioHen,DATEADD(MINUTE,dv.thoiLuong,lh.ngayGioHen)"
                + " FROM LichHen lh JOIN DichVu dv ON dv.maDV=lh.maDV"
                + " WHERE (lh.maKH=? OR lh.maNV=?) AND lh.ngayGioHen>=?"
                + " AND lh.ngayGioHen<? AND lh.trangThai<>'DA_HUY'"
                + " AND lh.maLH<>?",
                r -> new Khoang(r.getString(1), r.getString(2),
                        r.getObject(3, LocalDateTime.class), r.getObject(4, LocalDateTime.class)),
                maKH, maNV, ngay.atStartOfDay(), ngay.plusDays(1).atStartOfDay(), boQua);

        LocalDateTime bayGio = LocalDateTime.now();
        List<LocalDateTime> result = new ArrayList<>();
        for (LocalTime[] shift : shifts) {
            for (LocalDateTime start = ngay.atTime(shift[0]);
                    !start.plusMinutes(dv.getThoiLuong()).isAfter(ngay.atTime(shift[1]));
                    start = start.plusMinutes(quyDinh.khoangCachPhut())) {
                LocalDateTime end = start.plusMinutes(dv.getThoiLuong());
                if (!start.isAfter(bayGio)
                        || (limited && !quyDinh.thuocKhungGioiHan(start.toLocalTime(), end.toLocalTime()))) {
                    continue;
                }
                boolean conflict = false;
                for (Khoang b : busy) {
                    if ((maKH.equals(b.kh()) && start.isBefore(b.ketThuc()) && end.isAfter(b.batDau()))
                            || (maNV.equals(b.ns())
                            && start.isBefore(b.ketThuc().plusMinutes(quyDinh.khoangCachPhut()))
                            && end.plusMinutes(quyDinh.khoangCachPhut()).isAfter(b.batDau()))) {
                        conflict = true;
                        break;
                    }
                }
                if (!conflict) {
                    result.add(start);
                }
            }
        }
        return result;
    }

    /**
     * Chuyển một dòng kết quả thành lịch hẹn.
     */
    private LichHen mapRow(Connection c, ResultSet r, boolean napNguon) throws SQLException {
        PhieuKham nguon = null;
        String maPKNguon = r.getString("maPKNguon");
        if (napNguon && maPKNguon != null) {
            nguon = new PhieuKhamDAO().layTheoMa(c, maPKNguon, false);
        }
        return new LichHen(
                r.getString("maLH"),
                r.getObject("ngayGioHen", LocalDateTime.class),
                TrangThaiLichHen.valueOf(r.getString("trangThai")),
                r.getString("ghiChu"),
                r.getString("lyDoHuy"),
                new KhachHangDAO().layTheoMa(c, r.getString("maKH")),
                new NhanVienDAO().layTheoMa(c, r.getString("maNV")),
                new DichVuDAO().layTheoMa(c, r.getString("maDV")),
                nguon);
    }

    /**
     * Ẩn thông tin lâm sàng của lịch hẹn theo vai trò.
     */
    static LichHen loc(LichHen lh, VaiTro vaiTro) {
        if (lh != null && vaiTro == VaiTro.LETAN && lh.getPhieuKhamNguon() != null) {
            PhieuKham nguon = lh.getPhieuKhamNguon();
            nguon.setLoiDan(null);
            nguon.setLamSang(null);
            if (nguon.getHoSoBenhAn() != null) {
                nguon.getHoSoBenhAn().setTienSuBenh(null);
            }
        }
        return lh;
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
