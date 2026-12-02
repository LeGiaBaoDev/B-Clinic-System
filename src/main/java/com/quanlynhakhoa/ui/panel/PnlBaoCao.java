package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Supplier;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToggleButton;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.ui.component.LineIcon;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.toedter.calendar.JDateChooser;

/**
 * Trang "Báo cáo hoạt động" (mục Báo cáo của Quản lý).
 *
 * <p>
 * Hàng trên là 5 nút Ngày / Tuần / Tháng / Năm / Khoảng, chọn ngày giống trang
 * thống kê lịch hẹn của Nha sĩ:</p>
 * <ul>
 * <li>Ngày / Tuần / Tháng: chỉ chọn MỘT ngày; Tuần = tuần chứa ngày đó (thứ Hai
 * → CN), Tháng = tháng chứa ngày đó.</li>
 * <li>Năm: không có ô lịch, xem năm nay.</li>
 * <li>Khoảng: chọn Từ ngày – Đến ngày.</li>
 * </ul>
 * <p>
 * Không chọn được ngày sau hôm nay (lịch khóa, gõ tay thì báo lỗi). Tuần /
 * tháng / năm đang dở chỉ tính tới hôm nay và so với đúng các ngày tương ứng
 * của tuần / tháng / năm trước.</p>
 * <p>
 * Mỗi lựa chọn so với ngày trước / tuần trước / tháng trước / năm trước /
 * khoảng cùng số ngày ngay trước đó. Bên dưới là lưới thẻ:</p>
 * <pre>
 *  [Doanh thu đã thu]      [Lịch hẹn hoàn tất]     [Đã hủy]
 *  [Biểu đồ doanh thu ..............]  [Kết quả lịch hẹn  ]
 *  [Dịch vụ được sử dụng nhiều ...........................]
 * </pre> Thẻ doanh thu: {@link PnlDoanhThuKy}; thẻ dịch vụ:
 * {@link PnlThongKeDichVu}; 3 thẻ lịch hẹn: {@link PnlThongKeLichHenKy}.
 */
public class PnlBaoCao extends JPanel {

    /**
     * Các lựa chọn xem: ngày, tuần, tháng, năm, khoảng.
     */
    enum Ky {
        NGAY("ngày"), TUAN("tuần"), THANG("tháng"), NAM("năm"), KHOANG("khoảng");

        final String ten;

        /**
         * Tạo lựa chọn với tên hiển thị.
         */
        Ky(String ten) {
            this.ten = ten;
        }

        /**
         * Lấy chữ so sánh kỳ trước, ví dụ "tuần trước".
         */
        String truoc() {
            return ten + " trước";
        }

        /**
         * Lấy chữ chỉ kỳ đang xem, ví dụ "trong tuần".
         */
        String trong() {
            return this == KHOANG ? "trong khoảng ngày" : "trong " + ten;
        }

        /**
         * Lấy tiêu đề biểu đồ doanh thu theo kỳ.
         */
        String tieuDeBieuDo() {
            return this == KHOANG ? "Doanh thu theo khoảng ngày" : "Doanh thu theo " + ten;
        }
    }

    /**
     * Khoảng ngày từ ngày đầu đến ngày cuối, tính cả hai đầu.
     */
    record KhoangNgay(LocalDate tu, LocalDate den) {

        /**
         * Tính số ngày của khoảng.
         */
        long soNgay() {
            return ChronoUnit.DAYS.between(tu, den) + 1;
        }
    }

    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter THANG = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter GIO_NGAY = DateTimeFormatter.ofPattern("HH:mm, dd/MM/yyyy");

    private final PnlThongKeDichVu theDichVu;
    private final PnlDoanhThuKy doanhThu;
    private final PnlThongKeLichHenKy lichHen;
    private final Supplier<LocalDateTime> bayGio;

    final JLabel lblPhuDe = new JLabel();
    final JToggleButton btnNgay = new JToggleButton("Ngày");
    final JToggleButton btnTuan = new JToggleButton("Tuần");
    final JToggleButton btnThang = new JToggleButton("Tháng");
    final JToggleButton btnNam = new JToggleButton("Năm");
    final JToggleButton btnKhoang = new JToggleButton("Khoảng");
    private final ButtonGroup nhomKy = new ButtonGroup();
    /**
     * Ô chọn một ngày (Ngày / Tuần / Tháng).
     */
    final JDateChooser dcNgay = new JDateChooser();
    /**
     * Hai ô Từ – Đến (Khoảng).
     */
    final JDateChooser dcTu = new JDateChooser();
    final JDateChooser dcDen = new JDateChooser();
    final JPanel pnlMotNgay = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    final JPanel pnlKhoang = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    /**
     * Lưới chứa các thẻ báo cáo.
     */
    final JPanel pnlNoiDung = new JPanel(new GridBagLayout());

    // Các ô chứa thẻ lịch hẹn.
    final JPanel oLichHoanTat = new JPanel(new BorderLayout());
    final JPanel oHuyKhongDen = new JPanel(new BorderLayout());
    final JPanel oKetQuaLichHen = new JPanel(new BorderLayout());

    private Ky ky = Ky.TUAN;
    /**
     * true khi code đang tự đặt ngày, để sự kiện đổi ngày không tải lại nhiều
     * lần.
     */
    private boolean dangDatNgay;

    /**
     * Tạo trang báo cáo dùng các thẻ thật.
     */
    public PnlBaoCao() {
        this(new PnlThongKeDichVu(), new PnlDoanhThuKy(), new PnlThongKeLichHenKy(), LocalDateTime::now);
    }

    /**
     * Tạo trang báo cáo với các thẻ và đồng hồ tùy ý, dùng cho test.
     */
    PnlBaoCao(PnlThongKeDichVu theDichVu, PnlDoanhThuKy doanhThu, Supplier<LocalDateTime> bayGio) {
        this(theDichVu, doanhThu, new PnlThongKeLichHenKy(PnlThongKeLichHenKy.NGUON_RONG), bayGio);
    }

    PnlBaoCao(PnlThongKeDichVu theDichVu, PnlDoanhThuKy doanhThu, PnlThongKeLichHenKy lichHen,
            Supplier<LocalDateTime> bayGio) {
        super(new BorderLayout(0, 16));
        this.theDichVu = Objects.requireNonNull(theDichVu);
        this.doanhThu = Objects.requireNonNull(doanhThu);
        this.lichHen = Objects.requireNonNull(lichHen);
        this.bayGio = Objects.requireNonNull(bayGio);
        setName("Báo cáo");
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 24, 24));
        JPanel tren = new JPanel(new BorderLayout(0, 16));
        tren.setOpaque(false);
        tren.add(taoTieuDe(), BorderLayout.NORTH);
        tren.add(taoHangChonKy(), BorderLayout.CENTER);
        add(tren, BorderLayout.NORTH);
        add(taoNoiDung(), BorderLayout.CENTER);
        datNgayVaKy(homNay(), Ky.TUAN); // mặc định xem tuần này
    }

    // ===================== Dựng giao diện =====================
    /**
     * Dựng tiêu đề trang và dòng mô tả.
     */
    private JPanel taoTieuDe() {
        JPanel dong = new JPanel(new BorderLayout(12, 0));
        dong.setOpaque(false);
        dong.add(taoChuTieuDe(), BorderLayout.CENTER);
        return dong;
    }

    /**
     * Dựng khối chữ tiêu đề và mô tả.
     */
    private JPanel taoChuTieuDe() {
        JPanel chu = new JPanel();
        chu.setOpaque(false);
        chu.setLayout(new BoxLayout(chu, BoxLayout.Y_AXIS));
        JLabel tieuDe = new JLabel("Báo cáo hoạt động");
        tieuDe.setFont(bold(24));
        tieuDe.setForeground(TEXT);
        lblPhuDe.setName("phuDeBaoCao");
        lblPhuDe.setFont(font(13));
        lblPhuDe.setForeground(MUTED);
        chu.add(tieuDe);
        chu.add(Box.createVerticalStrut(4));
        chu.add(lblPhuDe);
        return chu;
    }

    /**
     * Dựng hàng nút chọn kỳ và ô chọn ngày.
     */
    private JPanel taoHangChonKy() {
        JPanel hang = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        hang.setOpaque(false);
        JToggleButton[] nut = {btnNgay, btnTuan, btnThang, btnNam, btnKhoang};
        Ky[] kyCuaNut = {Ky.NGAY, Ky.TUAN, Ky.THANG, Ky.NAM, Ky.KHOANG};
        String[] ten = {"kyNgay", "kyTuan", "kyThang", "kyNam", "kyKhoang"};
        for (int i = 0; i < nut.length; i++) {
            Ky k = kyCuaNut[i];
            JToggleButton b = nut[i];
            b.setName(ten[i]);
            b.setFont(bold(13));
            b.setFocusPainted(false);
            b.setPreferredSize(new Dimension(b == btnKhoang ? 100 : 80, 38)); // "Khoảng" dài hơn nên cần rộng hơn
            // FlatLaf tự tô nút đang chọn bằng màu riêng, nên phải đặt lại về teal của nhóm.
            b.putClientProperty("FlatLaf.style", "selectedBackground: #008991; selectedForeground: #FFFFFF");
            b.addActionListener(e -> chonKy(k));
            nhomKy.add(b);
            hang.add(b);
        }
        hang.add(Box.createHorizontalStrut(4));

        pnlMotNgay.setOpaque(false);
        pnlMotNgay.add(new JLabel(new LineIcon(LineIcon.Type.CALENDAR, TEXT, 16)));
        cauHinhNgay(dcNgay, "ngayBaoCao", "Chọn ngày");
        pnlMotNgay.add(dcNgay);
        hang.add(pnlMotNgay);

        pnlKhoang.setOpaque(false);
        pnlKhoang.add(new JLabel(new LineIcon(LineIcon.Type.CALENDAR, TEXT, 16)));
        cauHinhNgay(dcTu, "tuNgayBaoCao", "Từ ngày");
        pnlKhoang.add(dcTu);
        JLabel den = new JLabel("đến");
        den.setFont(font(13));
        den.setForeground(MUTED);
        pnlKhoang.add(den);
        cauHinhNgay(dcDen, "denNgayBaoCao", "Đến ngày");
        pnlKhoang.add(dcDen);
        hang.add(pnlKhoang);
        return hang;
    }

    /**
     * Cấu hình ô chọn ngày.
     */
    private void cauHinhNgay(JDateChooser dc, String ten, String goiY) {
        dc.setName(ten);
        dc.setLocale(Locale.forLanguageTag("vi-VN"));
        dc.setDateFormatString("dd/MM/yyyy");
        dc.setPreferredSize(new Dimension(135, 38));
        dc.setFont(font(13));
        dc.setToolTipText(goiY);
        dc.addPropertyChangeListener("date", e -> {
            if (!dangDatNgay) {
                taiDuLieu(); // người dùng tự chọn ngày trên lịch
            }
        });
    }

    /**
     * Dựng lưới các thẻ báo cáo.
     */
    private JScrollPane taoNoiDung() {
        pnlNoiDung.setName("noiDungBaoCao");
        pnlNoiDung.setOpaque(false);
        datO(oLichHoanTat, lichHen.theHoanTat);
        datO(oHuyKhongDen, lichHen.theHuyKhongDen);
        datO(oKetQuaLichHen, lichHen.theKetQua);

        JPanel hangChiSo = new JPanel(new GridLayout(1, 3, 16, 0));
        hangChiSo.setOpaque(false);
        hangChiSo.add(doanhThu.theChiSo);
        hangChiSo.add(oLichHoanTat);
        hangChiSo.add(oHuyKhongDen);

        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.anchor = GridBagConstraints.NORTH;
        g.gridx = 0;
        g.gridy = 0;
        g.gridwidth = 2;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 16, 0);
        pnlNoiDung.add(hangChiSo, g);

        g.gridwidth = 1;
        themCot(doanhThu.theBieuDo, 0, 1, 2, g);
        themCot(oKetQuaLichHen, 1, 1, 1, g);

        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 2;
        g.weightx = 1;
        g.insets = new Insets(0, 0, 16, 0);
        pnlNoiDung.add(boc(theDichVu), g);

        g.gridy = 3;
        g.weighty = 1; // đẩy các thẻ lên trên khi trang còn trống phía dưới
        g.insets = new Insets(0, 0, 0, 0);
        pnlNoiDung.add(Box.createGlue(), g);
        JScrollPane cuon = new JScrollPane(pnlNoiDung);
        cuon.setBorder(null);
        cuon.setOpaque(false);
        cuon.getViewport().setOpaque(false);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        return cuon;
    }

    /**
     * Đặt thẻ vào ô, thay thẻ cũ.
     */
    static void datO(JPanel o, JComponent the) {
        o.setOpaque(false);
        o.removeAll();
        o.add(the, BorderLayout.CENTER);
        o.revalidate();
        o.repaint();
    }

    /**
     * Thêm thẻ vào cột trái hoặc phải theo tỷ lệ 2:1.
     */
    private void themCot(JComponent the, int x, int y, int tyLe, GridBagConstraints g) {
        g.gridx = x;
        g.gridy = y;
        g.weightx = tyLe;
        g.weighty = 0;
        g.insets = new Insets(0, x == 0 ? 0 : 8, 16, x == 0 ? 8 : 0); // khe giữa 2 cột 16px
        pnlNoiDung.add(boc(the), g);
    }

    /**
     * Bọc thẻ để lưới chia bề ngang theo trọng số.
     */
    private static JPanel boc(JComponent the) {
        JPanel khung = new JPanel(new BorderLayout()) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(0, super.getPreferredSize().height);
            }

            @Override
            public Dimension getMinimumSize() {
                return getPreferredSize();
            }
        };
        khung.setOpaque(false);
        khung.add(the, BorderLayout.CENTER);
        return khung;
    }

    // ===================== Chọn ngày / tuần / tháng / năm / khoảng =====================
    /**
     * Đặt ngày và kỳ rồi tải một lần.
     */
    private void datNgayVaKy(LocalDate ngay, Ky kyMoi) {
        dangDatNgay = true;
        try {
            dcNgay.setDate(sangDate(ngay));
            ky = kyMoi;
            veNutKy();
        } finally {
            dangDatNgay = false;
        }
        taiDuLieu();
    }

    /**
     * Chọn kỳ xem khi bấm nút.
     */
    void chonKy(Ky kyMoi) {
        KhoangNgay hienTai = khoangHienTai();
        dangDatNgay = true;
        try {
            if (kyMoi == Ky.KHOANG && ky != Ky.KHOANG && hienTai != null) {
                dcTu.setDate(sangDate(hienTai.tu()));
                dcDen.setDate(sangDate(hienTai.den()));
            } else if (ky == Ky.KHOANG && kyMoi != Ky.KHOANG && dcTu.getDate() != null) {
                dcNgay.setDate(dcTu.getDate());
            }
            ky = kyMoi;
            veNutKy();
        } finally {
            dangDatNgay = false;
        }
        taiDuLieu();
    }

    /**
     * Vẽ lại kiểu các nút chọn kỳ.
     */
    private void veNutKy() {
        JToggleButton[] nut = {btnNgay, btnTuan, btnThang, btnNam, btnKhoang};
        for (int i = 0; i < nut.length; i++) {
            nut[i].setSelected(ky == Ky.values()[i]);
            nut[i].setBackground(nut[i].isSelected() ? TEAL : SURFACE);
            nut[i].setForeground(nut[i].isSelected() ? Color.WHITE : TEXT);
        }
        pnlMotNgay.setVisible(ky == Ky.NGAY || ky == Ky.TUAN || ky == Ky.THANG);
        pnlKhoang.setVisible(ky == Ky.KHOANG);
        revalidate();
        repaint();
    }

    /**
     * Lấy khoảng ngày đang xem, null nếu chưa chọn đủ.
     */
    private KhoangNgay khoangHienTai() {
        if (ky == Ky.KHOANG) {
            LocalDate tu = sangLocalDate(dcTu.getDate());
            LocalDate den = sangLocalDate(dcDen.getDate());
            return tu == null || den == null ? null : new KhoangNgay(tu, den);
        }
        LocalDate ngay = ky == Ky.NAM ? homNay() : sangLocalDate(dcNgay.getDate());
        return ngay == null ? null : toiHomNay(khoangCua(ky, ngay), homNay());
    }

    /**
     * Cắt phần sau hôm nay của kỳ đang dở.
     */
    static KhoangNgay toiHomNay(KhoangNgay k, LocalDate homNay) {
        return k.den().isAfter(homNay) && !k.tu().isAfter(homNay) ? new KhoangNgay(k.tu(), homNay) : k;
    }

    /**
     * Kiểm tra ngày đã chọn có nằm sau hôm nay.
     */
    private boolean coNgayTuongLai() {
        LocalDate homNay = homNay();
        JDateChooser[] o = ky == Ky.KHOANG ? new JDateChooser[]{dcTu, dcDen}
                : ky == Ky.NAM ? new JDateChooser[0] : new JDateChooser[]{dcNgay};
        for (JDateChooser dc : o) {
            LocalDate d = sangLocalDate(dc.getDate());
            if (d != null && d.isAfter(homNay)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Khóa lịch không cho chọn ngày sau hôm nay.
     */
    private void khoaNgayTuongLai() {
        Date toiDa = sangDate(homNay());
        for (JDateChooser dc : new JDateChooser[]{dcNgay, dcTu, dcDen}) {
            dc.setMaxSelectableDate(toiDa);
        }
    }

    /**
     * Tính khoảng ngày của kỳ chứa ngày chỉ định.
     */
    static KhoangNgay khoangCua(Ky ky, LocalDate ngay) {
        return switch (ky) {
            case NGAY, KHOANG ->
                new KhoangNgay(ngay, ngay);
            case TUAN ->
                new KhoangNgay(ngay.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                ngay.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)));
            case THANG ->
                new KhoangNgay(ngay.withDayOfMonth(1), ngay.with(TemporalAdjusters.lastDayOfMonth()));
            case NAM ->
                new KhoangNgay(ngay.withDayOfYear(1), ngay.with(TemporalAdjusters.lastDayOfYear()));
        };
    }

    /**
     * Tính khoảng ngày kỳ trước để so sánh.
     */
    static KhoangNgay kyTruoc(Ky ky, KhoangNgay k) {
        return switch (ky) {
            case NGAY ->
                new KhoangNgay(k.tu().minusDays(1), k.den().minusDays(1));
            case TUAN ->
                new KhoangNgay(k.tu().minusWeeks(1), k.den().minusWeeks(1));
            case THANG -> {
                LocalDate tu = k.tu().minusMonths(1);
                boolean cuoiThang = k.den().equals(k.den().with(TemporalAdjusters.lastDayOfMonth()));
                yield new KhoangNgay(tu, cuoiThang ? tu.with(TemporalAdjusters.lastDayOfMonth())
                : k.den().minusMonths(1));
            }
            case NAM ->
                new KhoangNgay(k.tu().minusYears(1), k.den().minusYears(1));
            case KHOANG ->
                new KhoangNgay(k.tu().minusDays(k.soNgay()), k.tu().minusDays(1));
        };
    }

    /**
     * Tạo dòng mô tả báo cáo đang xem.
     */
    static String moTa(Ky ky, KhoangNgay k) {
        String dangXem = switch (ky) {
            case NGAY ->
                "Báo cáo ngày " + k.tu().format(NGAY);
            case TUAN ->
                "Báo cáo tuần " + PnlDoanhThuKy.nhanKhoang(k);
            case THANG ->
                "Báo cáo tháng " + k.tu().format(THANG);
            case NAM ->
                "Báo cáo năm " + k.tu().getYear();
            case KHOANG ->
                "Báo cáo từ " + k.tu().format(NGAY) + " đến " + k.den().format(NGAY);
        };
        return dangXem + ", so với " + ky.truoc();
    }

    // ===================== Tải dữ liệu =====================
    /**
     * Tải lại báo cáo theo lựa chọn đang xem.
     */
    public void lamMoi() {
        taiDuLieu();
    }

    /**
     * Tính khoảng đang xem, cập nhật mô tả rồi giao các thẻ tải.
     */
    private void taiDuLieu() {
        khoaNgayTuongLai();
        KhoangNgay nay = khoangHienTai();
        String capNhat = "Dữ liệu đến " + bayGio.get().format(GIO_NGAY);
        String loi = null;
        if (nay == null) {
            loi = ky == Ky.KHOANG ? "Vui lòng chọn đủ ngày bắt đầu và ngày kết thúc." : "Vui lòng chọn ngày xem.";
        } else if (coNgayTuongLai()) {
            loi = "Không được chọn ngày trong tương lai.";
        } else if (nay.tu().isAfter(nay.den())) {
            loi = "Khoảng thời gian không hợp lệ: ngày bắt đầu phải trước hoặc bằng ngày kết thúc.";
        }
        if (loi != null) {
            lblPhuDe.setText(capNhat);
            doanhThu.baoLoi(loi);
            lichHen.baoLoi(loi);
            theDichVu.baoLoi(loi);
            return;
        }
        KhoangNgay truoc = kyTruoc(ky, nay);
        lblPhuDe.setText(moTa(ky, nay) + " · " + capNhat);
        doanhThu.taiDuLieu(nay, truoc, ky);
        lichHen.taiDuLieu(nay, truoc, ky);
        theDichVu.taiDuLieu(nay.tu(), nay.den());
    }

    /**
     * Lấy ngày hôm nay.
     */
    private LocalDate homNay() {
        return bayGio.get().toLocalDate();
    }

    /**
     * Đổi LocalDate sang Date.
     */
    private static Date sangDate(LocalDate ngay) {
        return Date.from(ngay.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /**
     * Đổi Date sang LocalDate.
     */
    private static LocalDate sangLocalDate(Date ngay) {
        return ngay == null ? null : ngay.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }
}
