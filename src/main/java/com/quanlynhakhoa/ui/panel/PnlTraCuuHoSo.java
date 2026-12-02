package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.dao.ChiTietPhieuKhamDAO;
import com.quanlynhakhoa.dao.DotDieuTriDAO;
import com.quanlynhakhoa.dao.HoSoBenhAnDAO;
import com.quanlynhakhoa.dao.KhachHangDAO;
import com.quanlynhakhoa.dao.LichHenDAO;
import com.quanlynhakhoa.dao.PhieuKhamDAO;
import com.quanlynhakhoa.entity.ChiTietPhieuKham;
import com.quanlynhakhoa.entity.DotDieuTri;
import com.quanlynhakhoa.entity.DotDieuTriBuoi;
import com.quanlynhakhoa.entity.HoSoBenhAn;
import com.quanlynhakhoa.entity.KhachHang;
import com.quanlynhakhoa.entity.LichHen;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.entity.enums.TrangThaiPhieuKham;
import com.quanlynhakhoa.exception.BusinessException;
import com.quanlynhakhoa.exception.DataAccessException;
import com.quanlynhakhoa.ui.component.LineIcon;
import com.quanlynhakhoa.ui.component.SurfacePanel;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.quanlynhakhoa.ui.dialog.DlgChiTietBenhAn;
import com.quanlynhakhoa.ui.dialog.DlgInHoSo;

/**
 * Trang tra cứu hồ sơ bệnh án: danh sách bệnh nhân và chi tiết điều trị.
 */
public class PnlTraCuuHoSo extends JPanel {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm");
    private static final Color AMBER = new Color(0x9A5A00);
    private static final Color AMBER_BG = new Color(0xFFF2DB);
    private static final Color GREEN = new Color(0x16875D);
    private static final Color GREEN_BG = new Color(0xE3F4EC);
    private static final String TAB_HOSO = "ho-so";
    private static final String TAB_LICH = "lich-su";
    private static final String TAB_GHICHU = "ghi-chu";
    private static final String TAB_RANG = "so-do-rang";
    private static final String TAB_DOT = "dot-dieu-tri";
    private static final Color RED = new Color(0xB42318);
    private static final Color RED_BG = new Color(0xFDECEA);
    private static final String LOC_TAT_CA = "Tất cả";
    /**
     * Kích thước chung của nút hành động để các nút cùng hàng đều nhau.
     */
    private static final Dimension NUT = new Dimension(120, 36);

    private final transient TaiKhoan taiKhoan;
    private final transient Consumer<String> moPhieuKham;
    private final transient KhachHangDAO khachHangDAO = new KhachHangDAO();
    private final transient HoSoBenhAnDAO hoSoDAO = new HoSoBenhAnDAO();
    private final transient PhieuKhamDAO phieuKhamDAO = new PhieuKhamDAO();
    private final transient LichHenDAO lichHenDAO = new LichHenDAO();
    private final transient ChiTietPhieuKhamDAO chiTietDAO = new ChiTietPhieuKhamDAO();
    private final transient DotDieuTriDAO dotDAO = new DotDieuTriDAO();

    private final transient List<KhachHangDAO.TomTat> dsTomTat = new ArrayList<>();
    private final Map<String, CardBenhNhan> theCard = new LinkedHashMap<>();
    private String maChon;
    private String chonKhiNap;
    private transient ChiTiet chiTietHienTai;

    // trái
    private final JTextField txtTim = new JTextField();
    private static final String[] LOC = {LOC_TAT_CA, "Mới", "Đang điều trị", "Theo dõi"};
    /**
     * Nhãn rõ nghĩa hiển thị trong ô chọn, cùng thứ tự với LOC.
     */
    private static final String[] LOC_NHAN = {"Tất cả bệnh nhân", "Mới (chưa có lịch hẹn nào)",
        "Đang điều trị (còn lịch hẹn sắp tới)", "Theo dõi (đã khám, chưa có lịch hẹn mới)"};
    private final JComboBox<String> cboLoc = new JComboBox<>(LOC_NHAN);
    private String locChon = "Đang điều trị"; // mặc định xem hồ sơ đang điều trị
    private final JPanel pnlDanhSach = new JPanel();
    private final JLabel lblDem = new JLabel("0 hồ sơ bệnh nhân");
    private final JLabel lblKetQua = new JLabel(" ");

    // phải
    private final JLabel lblTen = new JLabel(" ");
    private final PillLabel lblMaBadge = new PillLabel();
    private final JLabel lblNgaySinh = new JLabel(" ");
    private final JLabel lblSdt = new JLabel(" ");
    private final JLabel lblEmail = new JLabel(" ");
    private final JLabel lblDiaChi = new JLabel(" ");
    private final JLabel lblDiUng = new JLabel(" ");
    private final JLabel lblBenhNen = new JLabel(" ");
    private final JLabel lblMaHoSo = new JLabel(" ");
    private final JLabel lblTab1 = new JLabel("Hồ sơ bệnh án");
    private final JLabel lblTab2 = new JLabel("Lịch sử hẹn");
    private final JLabel lblTab3 = new JLabel("Ghi chú");
    private final JLabel lblTab4 = new JLabel("Đợt điều trị");
    private final JLabel lblTab5 = new JLabel("Sơ đồ răng");
    private final JLabel lblNhaSi = new JLabel(" ");
    private final JPanel pnlDot = boxPanel();
    private final JPanel pnlRang = boxPanel();
    private final CardLayout theTab = new CardLayout();
    private final JPanel pnlTab = new JPanel(theTab);
    private final JPanel pnlHoSo = boxPanel();
    private final JPanel pnlLichSu = boxPanel();
    private final JPanel pnlGhiChu = boxPanel();
    private final JButton btnMoPhieu = PnlTongQuanQuanLy.button("Mở phiếu khám", LineIcon.Type.CLIPBOARD, true);
    private final JPanel pnlPhai = new SurfacePanel(new BorderLayout(0, 12));

    /**
     * Dựng trang tra cứu hồ sơ cho tài khoản đang đăng nhập.
     */
    public PnlTraCuuHoSo(TaiKhoan taiKhoan, Consumer<String> moPhieuKham) {
        super(new BorderLayout(0, 14));
        this.taiKhoan = java.util.Objects.requireNonNull(taiKhoan);
        this.moPhieuKham = moPhieuKham;
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 20, 24));
        add(taoHeader(), BorderLayout.NORTH);
        add(taoThanBody(), BorderLayout.CENTER);
        trangThaiRong();
        hienDanhSach(); // chưa có từ khóa: chỉ lọc theo trạng thái mặc định
        taiDanhSach();
    }

    /**
     * Chọn sẵn một bệnh nhân ở lần tải danh sách kế tiếp.
     */
    public void chuanBiChon(String maKH) {
        chonKhiNap = maKH;
        locChon = LOC_TAT_CA;
        cboLoc.setSelectedIndex(0);
        txtTim.setText(maKH); // danh sách chỉ hiện khi có từ khóa
    }

    /**
     * Tải lại danh sách khi chuyển vào trang.
     */
    public void lamMoi() {
        taiDanhSach();
    }

    // ---------------------------------------------------------------- header
    /**
     * Dựng tiêu đề trang.
     */
    private JPanel taoHeader() {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Tra cứu hồ sơ bệnh án điện tử");
        title.setFont(bold(21));
        title.setForeground(TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        JLabel sub = new JLabel("Tìm kiếm bệnh nhân và xem thông tin khám, chẩn đoán, điều trị.");
        sub.setFont(font(12));
        sub.setForeground(MUTED);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(4));
        text.add(sub);
        p.add(text, BorderLayout.WEST);

        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.setOpaque(false);
        JButton btnLamMoi = PnlTongQuanQuanLy.button("Làm mới", null, false);
        btnLamMoi.setPreferredSize(NUT);
        btnLamMoi.setToolTipText("Tải lại danh sách và hồ sơ đang xem");
        btnLamMoi.addActionListener(e -> {
            taiDanhSach();
            if (maChon != null) {
                taiChiTiet(maChon);
            }
        });
        JButton inHoSo = PnlTongQuanQuanLy.button("In hồ sơ", LineIcon.Type.PRINTER, false);
        inHoSo.setPreferredSize(NUT);
        inHoSo.addActionListener(e -> inHoSo());
        nut.add(btnLamMoi);
        nut.add(inHoSo);
        p.add(nut, BorderLayout.EAST);
        return p;
    }

    /**
     * Ghép cột danh sách và cột chi tiết.
     */
    private JPanel taoThanBody() {
        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.add(taoTrai(), BorderLayout.WEST);
        p.add(taoPhai(), BorderLayout.CENTER);
        return p;
    }

    // ---------------------------------------------------------------- trái
    /**
     * Dựng cột tìm kiếm và danh sách bệnh nhân.
     */
    private JPanel taoTrai() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 10));
        card.setPreferredSize(new Dimension(340, 0));
        card.setBorder(new EmptyBorder(14, 14, 14, 14));

        JPanel tren = new JPanel();
        tren.setOpaque(false);
        tren.setLayout(new BoxLayout(tren, BoxLayout.Y_AXIS));
        txtTim.setFont(font(11));
        txtTim.putClientProperty("JTextField.placeholderText", "Tên, số điện thoại, mã bệnh nhân...");
        txtTim.putClientProperty("JTextField.leadingIcon", new LineIcon(LineIcon.Type.SEARCH, MUTED, 15));
        txtTim.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(7, 8, 7, 8)));
        txtTim.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        txtTim.setAlignmentX(LEFT_ALIGNMENT);
        txtTim.addActionListener(e -> taiDanhSach());
        txtTim.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                taiDanhSach();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                taiDanhSach();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                taiDanhSach();
            }
        });
        tren.add(txtTim);
        tren.add(Box.createVerticalStrut(10));
        lblDem.setFont(font(11));
        lblDem.setForeground(MUTED);
        lblDem.setAlignmentX(LEFT_ALIGNMENT);
        cboLoc.setFont(font(11));
        cboLoc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        cboLoc.setAlignmentX(LEFT_ALIGNMENT);
        cboLoc.setSelectedIndex(java.util.Arrays.asList(LOC).indexOf(locChon));
        cboLoc.addActionListener(e -> {
            locChon = LOC[cboLoc.getSelectedIndex()];
            taiDanhSach();
        });
        tren.add(cboLoc);
        tren.add(Box.createVerticalStrut(8));
        tren.add(lblDem);
        card.add(tren, BorderLayout.NORTH);

        pnlDanhSach.setOpaque(false);
        pnlDanhSach.setLayout(new BoxLayout(pnlDanhSach, BoxLayout.Y_AXIS));
        card.add(wrapScroll(pnlDanhSach), BorderLayout.CENTER); // holder BorderLayout: thẻ luôn rộng bằng khung

        lblKetQua.setFont(font(10));
        lblKetQua.setForeground(MUTED);
        card.add(lblKetQua, BorderLayout.SOUTH);
        return card;
    }

    /**
     * Tải danh sách bệnh nhân theo từ khóa và bộ lọc ở luồng nền.
     */
    private void taiDanhSach() {
        final String khoa = txtTim.getText() == null ? "" : txtTim.getText().trim();
        if (khoa.isEmpty() && LOC_TAT_CA.equals(locChon)) { // không từ khóa, không trạng thái: không tải gì
            dsTomTat.clear();
            hienDanhSach();
            return;
        }
        new SwingWorker<List<KhachHangDAO.TomTat>, Void>() {
            @Override
            protected List<KhachHangDAO.TomTat> doInBackground() {
                return khachHangDAO.timKiemTomTat(khoa);
            }

            @Override
            protected void done() {
                try {
                    dsTomTat.clear();
                    dsTomTat.addAll(get());
                    hienDanhSach();
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    baoLoi(e.getCause());
                }
            }
        }.execute();
    }

    /**
     * Đổ danh sách bệnh nhân đã lọc ra các thẻ.
     */
    private void hienDanhSach() {
        pnlDanhSach.removeAll();
        theCard.clear();
        String loc = locChon;
        List<KhachHangDAO.TomTat> hienThi = new ArrayList<>();
        for (KhachHangDAO.TomTat t : dsTomTat) {
            if (LOC_TAT_CA.equals(loc) || loc.equals(t.trangThaiHoSo())) {
                hienThi.add(t);
            }
        }
        hienThi.sort(Comparator.comparing(t -> t.khachHang().getTenKH()));
        for (KhachHangDAO.TomTat t : hienThi) {
            CardBenhNhan card = new CardBenhNhan(t);
            theCard.put(t.khachHang().getMaKH(), card);
            pnlDanhSach.add(card);
            pnlDanhSach.add(Box.createVerticalStrut(8));
        }
        boolean coDieuKien = !txtTim.getText().isBlank() || !LOC_TAT_CA.equals(loc);
        lblDem.setText(coDieuKien ? hienThi.size() + " hồ sơ bệnh nhân" : "Chưa tra cứu");
        lblKetQua.setText(!coDieuKien ? "Nhập từ khóa hoặc chọn trạng thái để xem danh sách."
                : hienThi.isEmpty() ? "Không có kết quả phù hợp."
                : "Hiển thị 1–" + hienThi.size() + " / " + hienThi.size() + " kết quả");
        pnlDanhSach.revalidate();
        pnlDanhSach.repaint();
        if (hienThi.isEmpty()) {
            maChon = null;
            trangThaiRong();
        } else {
            String giuChon;
            if (chonKhiNap != null && theCard.containsKey(chonKhiNap)) {
                giuChon = chonKhiNap;
                chonKhiNap = null;
            } else {
                giuChon = maChon != null && theCard.containsKey(maChon)
                        ? maChon : hienThi.get(0).khachHang().getMaKH();
            }
            chonBenhNhan(giuChon);
        }
    }

    /**
     * Chọn một bệnh nhân và tải chi tiết.
     */
    private void chonBenhNhan(String maKH) {
        maChon = maKH;
        theCard.forEach((ma, card) -> card.setChon(ma.equals(maKH)));
        taiChiTiet(maKH);
    }

    // ---------------------------------------------------------------- phải
    /**
     * Dựng cột chi tiết hồ sơ bên phải.
     */
    private JPanel taoPhai() {
        pnlPhai.setBorder(new EmptyBorder(16, 18, 14, 18));

        JPanel dau = new JPanel(new BorderLayout(10, 0));
        dau.setOpaque(false);
        dau.setAlignmentX(LEFT_ALIGNMENT);
        dau.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        lblTen.setFont(bold(18));
        lblTen.setForeground(TEXT);
        lblMaBadge.setFont(bold(10));
        dau.add(lblTen, BorderLayout.WEST);
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        badge.setOpaque(false);
        badge.add(lblMaBadge);
        dau.add(badge, BorderLayout.EAST);

        JPanel thongTin = new JPanel();
        thongTin.setOpaque(false);
        thongTin.setLayout(new BoxLayout(thongTin, BoxLayout.Y_AXIS));
        thongTin.add(dau);
        thongTin.add(Box.createVerticalStrut(12));
        JPanel g1 = new JPanel(new GridLayout(1, 3, 16, 0));
        g1.setOpaque(false);
        g1.setAlignmentX(LEFT_ALIGNMENT);
        g1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        g1.add(oInfo("Ngày sinh · Giới tính", lblNgaySinh));
        g1.add(oInfo("Số điện thoại", lblSdt));
        g1.add(oInfo("Email", lblEmail));
        thongTin.add(g1);
        thongTin.add(Box.createVerticalStrut(10));
        thongTin.add(oInfo("Địa chỉ liên hệ", lblDiaChi));
        thongTin.add(Box.createVerticalStrut(10));
        JPanel g2 = new JPanel(new GridLayout(1, 3, 16, 0));
        g2.setOpaque(false);
        g2.setAlignmentX(LEFT_ALIGNMENT);
        g2.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        g2.add(oInfo("Dị ứng / Tiền sử / Bệnh nền", lblDiUng));
        g2.add(oInfo("Xác nhận tiền sử gần nhất", lblBenhNen));
        g2.add(oInfo("Nha sĩ phụ trách (lần khám gần nhất)", lblNhaSi));
        thongTin.add(g2);
        thongTin.add(Box.createVerticalStrut(8));
        lblMaHoSo.setFont(font(10));
        lblMaHoSo.setForeground(MUTED);
        lblMaHoSo.setAlignmentX(LEFT_ALIGNMENT);
        thongTin.add(lblMaHoSo);
        pnlPhai.add(thongTin, BorderLayout.NORTH);

        JPanel giua = new JPanel(new BorderLayout(0, 10));
        giua.setOpaque(false);
        giua.add(taoTabBar(), BorderLayout.NORTH);
        pnlTab.setOpaque(false);
        pnlTab.add(wrapScroll(pnlHoSo), TAB_HOSO);
        pnlTab.add(wrapScroll(pnlLichSu), TAB_LICH);
        pnlTab.add(wrapScroll(pnlRang), TAB_RANG);
        pnlTab.add(wrapScroll(pnlDot), TAB_DOT);
        pnlTab.add(wrapScroll(pnlGhiChu), TAB_GHICHU);
        giua.add(pnlTab, BorderLayout.CENTER);
        pnlPhai.add(giua, BorderLayout.CENTER);

        JPanel chan = new JPanel(new BorderLayout(10, 0));
        chan.setOpaque(false);
        chan.setBorder(new EmptyBorder(6, 0, 0, 0));
        JLabel note = new JLabel("Thông tin y tế · Chỉ sử dụng cho mục đích khám chữa bệnh");
        note.setFont(font(10));
        note.setForeground(MUTED);
        chan.add(note, BorderLayout.WEST);
        pnlPhai.add(chan, BorderLayout.SOUTH);
        return pnlPhai;
    }

    /**
     * Dựng thanh tab chi tiết.
     */
    private JPanel taoTabBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 0));
        bar.setOpaque(false);
        bar.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        gan(lblTab1, TAB_HOSO);
        gan(lblTab2, TAB_LICH);
        gan(lblTab3, TAB_GHICHU);
        gan(lblTab4, TAB_DOT);
        gan(lblTab5, TAB_RANG);
        bar.add(lblTab1);
        bar.add(lblTab5);
        bar.add(lblTab4);
        bar.add(lblTab2);
        bar.add(lblTab3);
        return bar;
    }

    /**
     * Gắn sự kiện bấm cho một tab.
     */
    private void gan(JLabel tab, String the) {
        tab.setFont(font(12));
        tab.setForeground(MUTED);
        tab.setBorder(new EmptyBorder(6, 2, 8, 2));
        tab.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        tab.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                chonTab(the);
            }
        });
    }

    /**
     * Chuyển sang tab được chọn.
     */
    private void chonTab(String the) {
        theTab.show(pnlTab, the);
        napMauTab(lblTab1, TAB_HOSO.equals(the));
        napMauTab(lblTab2, TAB_LICH.equals(the));
        napMauTab(lblTab3, TAB_GHICHU.equals(the));
        napMauTab(lblTab4, TAB_DOT.equals(the));
        napMauTab(lblTab5, TAB_RANG.equals(the));
    }

    /**
     * Tô màu tab theo trạng thái đang chọn.
     */
    private static void napMauTab(JLabel tab, boolean active) {
        tab.setFont(active ? bold(12) : font(12));
        tab.setForeground(active ? TEAL : MUTED);
        tab.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, active ? 2 : 0, 0, TEAL),
                new EmptyBorder(6, 2, active ? 6 : 8, 2)));
    }

    // ---------------------------------------------------------------- chi tiết
    /**
     * Tải hồ sơ, phiếu khám và lịch hẹn của bệnh nhân.
     */
    private void taiChiTiet(String maKH) {
        btnMoPhieu.setEnabled(false);
        new SwingWorker<ChiTiet, Void>() {
            @Override
            protected ChiTiet doInBackground() {
                KhachHang kh = khachHangDAO.layTheoMa(maKH);
                HoSoBenhAn hs = hoSoDAO.layTheoKhachHang(maKH);
                List<PhieuKham> phieu = phieuKhamDAO.timTheoKhachHang(maKH);
                List<LichHen> lich = lichHenDAO.timTheoKhachHang(maKH);
                Map<String, List<ChiTietPhieuKham>> ctTheoPhieu = new LinkedHashMap<>();
                for (PhieuKham pk : phieu) {
                    List<ChiTietPhieuKham> ct = chiTietDAO.layTheoPhieuKham(pk.getMaPK());
                    if (!ct.isEmpty()) {
                        ctTheoPhieu.put(pk.getMaPK(), ct);
                    }
                }
                return new ChiTiet(kh, hs, phieu, lich, ctTheoPhieu, dotDAO.timTheoKhachHang(maKH));
            }

            @Override
            protected void done() {
                try {
                    hienChiTiet(get());
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    baoLoi(e.getCause());
                }
            }
        }.execute();
    }

    /**
     * Dữ liệu chi tiết một bệnh nhân sau khi tải.
     */
    private record ChiTiet(KhachHang kh, HoSoBenhAn hs, List<PhieuKham> phieu,
            List<LichHen> lich, Map<String, List<ChiTietPhieuKham>> ctTheoPhieu, List<DotDieuTri> dot) {

    }

    /**
     * Hiện chi tiết bệnh nhân lên các tab.
     */
    private void hienChiTiet(ChiTiet d) {
        chiTietHienTai = d;
        KhachHang kh = d.kh();
        lblTen.setText(kh.getTenKH());
        lblMaBadge.set(kh.getMaKH(), TEAL, TEAL_LIGHT);
        lblNgaySinh.setText((kh.getNgaySinh() == null ? "—" : kh.getNgaySinh().format(NGAY))
                + " · " + (kh.isGioiTinh() ? "Nam" : "Nữ"));
        lblSdt.setText(nullThiGach(kh.getSdt()));
        lblEmail.setText(nullThiGach(kh.getEmail()));
        lblDiaChi.setText(nullThiGach(kh.getDiaChi()));
        String tienSu = d.hs() == null || d.hs().getTienSuBenh() == null
                || d.hs().getTienSuBenh().isBlank() ? null : d.hs().getTienSuBenh().trim();
        lblDiUng.setText(tienSu == null ? "Chưa ghi nhận" : motDong(tienSu));
        lblNhaSi.setText(d.phieu().stream().map(PnlTraCuuHoSo::tenNhaSi).filter(t -> !"—".equals(t))
                .findFirst().orElse("—"));
        lblBenhNen.setText(xacNhanTienSu(d.phieu()));
        lblMaHoSo.setText(d.hs() == null ? "Chưa lập hồ sơ bệnh án điện tử"
                : "Mã hồ sơ: " + d.hs().getMaHSBA());
        btnMoPhieu.setEnabled(coPhieuHomNay(d.phieu()));

        hienHoSo(d);
        hienLichSu(d.lich());
        hienGhiChu(d.phieu());
        hienDot(d.dot());
        hienSoDoRang(d);
        lblTab4.setText("Đợt điều trị (" + d.dot().size() + ")");
        lblTab2.setText("Lịch sử hẹn (" + d.lich().size() + ")");
        chonTab(TAB_HOSO);
        pnlPhai.revalidate();
        pnlPhai.repaint();
    }

    /**
     * Kiểm tra có phiếu khám chờ hoặc đang khám hôm nay không.
     */
    private static boolean coPhieuHomNay(List<PhieuKham> phieu) {
        LocalDate today = LocalDate.now(ZONE);
        for (PhieuKham pk : phieu) {
            if (pk.getNgayLap().toLocalDate().equals(today)
                    && (pk.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM
                    || pk.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Hiện thông tin hồ sơ và tiền sử.
     */
    private void hienHoSo(ChiTiet d) {
        pnlHoSo.removeAll();
        List<PhieuKham> hoanTat = chiPhieuHoanTat(d.phieu());
        if (hoanTat.isEmpty()) {
            pnlHoSo.add(trong("Chưa có phiếu khám nào đã hoàn tất."));
        }
        for (PhieuKham pk : hoanTat) {
            List<ChiTietPhieuKham> ct = d.ctTheoPhieu().get(pk.getMaPK());
            pnlHoSo.add(khoiPhieu(pk, ct));
            pnlHoSo.add(Box.createVerticalStrut(10));
        }
        capNhat(pnlHoSo);
    }

    /**
     * Dựng khối hiển thị một phiếu khám.
     */
    private JPanel khoiPhieu(PhieuKham pk, List<ChiTietPhieuKham> ds) {
        ChiTietPhieuKham ct = ds == null || ds.isEmpty() ? null : ds.get(0);
        JPanel card = new JPanel(new BorderLayout(12, 0));
        card.setOpaque(false);
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(10, 14, 12, 14)));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(dongChu("Phiếu " + pk.getMaPK() + " · " + pk.getNgayLap().format(NGAY_GIO)
                + " · " + tenNhaSi(pk), bold(12), TEXT));
        if (pk.getNgayBatDauKham() != null || pk.getNgayHoanTat() != null) {
            info.add(dongChu("Bắt đầu khám " + (pk.getNgayBatDauKham() == null ? "—" : pk.getNgayBatDauKham().format(NGAY_GIO))
                    + " · Hoàn tất " + (pk.getNgayHoanTat() == null ? "—" : pk.getNgayHoanTat().format(NGAY_GIO)),
                    font(10), MUTED));
        }
        PhieuKham.LamSang ls = pk.getLamSang();
        if (ls != null) {
            nhan(info, "Triệu chứng", ls.trieuChung());
            nhan(info, "Chẩn đoán", ls.chanDoan());
            nhan(info, "Vị trí răng", ls.viTriRang());
            nhan(info, "Chỉ định cận lâm sàng", ls.chiDinhCanLamSang());
        } else if (ct != null) {
            nhan(info, "Chẩn đoán", chanDoanNgan(ct.getChanDoan()));
        }
        if (ds != null) {
            info.add(dongChu("Dịch vụ đã thực hiện", bold(11), TEAL));
            for (ChiTietPhieuKham c : ds) {
                info.add(dongChu("• " + c.tenDayDu() + " — " + tien(c.getDonGia().multiply(
                        java.math.BigDecimal.valueOf(c.getSoLuong()))), font(11), TEXT));
                if (c.getKetQuaDieuTri() != null && !c.getKetQuaDieuTri().isBlank()) {
                    info.add(dongChu("   Kết quả: " + motDong(c.getKetQuaDieuTri()), font(10), MUTED));
                }
            }
        }
        nhan(info, "Lời dặn", motDong(pk.getLoiDan()));
        if (ls != null) {
            nhan(info, "Hẹn tái khám", ls.moTaTaiKham());
            if (ls.ngayXacNhanTienSu() != null) {
                nhan(info, "Xác nhận tiền sử", ls.ngayXacNhanTienSu().format(NGAY_GIO)
                        + (ls.maNVXacNhanTienSu() == null ? "" : " (mã NV " + ls.maNVXacNhanTienSu() + ")"));
            }
        }
        card.add(info, BorderLayout.CENTER);

        JButton chiTiet = PnlTongQuanQuanLy.button("Chi tiết", null, false);
        chiTiet.setPreferredSize(NUT);
        chiTiet.addActionListener(e -> moChiTiet(pk));
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        nut.setOpaque(false);
        nut.add(chiTiet);
        card.add(nut, BorderLayout.EAST);
        return card;
    }

    /**
     * Thêm một dòng nhãn và giá trị vào khối.
     */
    private static void nhan(JPanel p, String nhan, String giaTri) {
        if (giaTri != null && !giaTri.isBlank()) {
            p.add(dongChu(nhan + ": " + giaTri.trim(), font(11), MUTED));
        }
    }

    /**
     * Lấy tên nha sĩ phụ trách phiếu, nếu chưa gán thì lấy theo lịch hẹn.
     */
    static String tenNhaSi(PhieuKham pk) {
        if (pk.getNhaSiPhuTrach() != null) {
            return "BS. " + pk.getNhaSiPhuTrach().getHoTenNV();
        }
        return pk.getLichHen() != null && pk.getLichHen().getNhaSi() != null
                ? "BS. " + pk.getLichHen().getNhaSi().getHoTenNV() : "—";
    }

    /**
     * Hiện các đợt điều trị.
     */
    private void hienDot(List<DotDieuTri> ds) {
        pnlDot.removeAll();
        if (ds.isEmpty()) {
            pnlDot.add(trong("Chưa có đợt điều trị nhiều buổi."));
        }
        for (DotDieuTri dot : ds) {
            JPanel dau = new JPanel(new BorderLayout(10, 0));
            dau.setOpaque(false);
            dau.setAlignmentX(LEFT_ALIGNMENT);
            dau.setBorder(new EmptyBorder(8, 0, 2, 0));
            JLabel ten = new JLabel(dot.getTenDot());
            ten.setFont(bold(12));
            ten.setForeground(TEXT);
            dau.add(ten, BorderLayout.CENTER);
            JPanel ch = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            ch.setOpaque(false);
            ch.add(pillDot(dot.getTrangThai().name()));
            dau.add(ch, BorderLayout.EAST);
            pnlDot.add(dau);
            long daKham = dot.getBuoi().stream().filter(b -> "DA_KHAM".equals(b.getTrangThai().name())).count();
            pnlDot.add(dongChu("Bắt đầu " + dot.getNgayBatDau().format(NGAY)
                    + (dot.getNgayKetThucDuKien() == null ? "" : " · Dự kiến xong " + dot.getNgayKetThucDuKien().format(NGAY))
                    + " · " + daKham + "/"
                    + dot.getBuoi().size() + " buổi đã khám · Chi phí đã phát sinh " + tien(dot.getTongChiPhi()),
                    font(11), MUTED));
            for (DotDieuTriBuoi b : dot.getBuoi()) {
                JPanel r = new JPanel(new BorderLayout(10, 0));
                r.setOpaque(false);
                r.setAlignmentX(LEFT_ALIGNMENT);
                r.setBorder(new EmptyBorder(4, 12, 0, 0));
                StringBuilder sb = new StringBuilder("Buổi " + b.getMaBuoi() + " · " + b.getNgayDuKien().format(NGAY)
                        + (b.getGioDuKien() == null ? "" : " " + b.getGioDuKien().toString().substring(0, 5)));
                if (b.getRangDuKien() != null && !b.getRangDuKien().isBlank()) {
                    sb.append(" · ").append(b.getRangDuKien());
                }
                if (b.getNoiDung() != null && !b.getNoiDung().isBlank()) {
                    sb.append(" · ").append(motDong(b.getNoiDung()));
                }
                if (b.getMaLH() != null) {
                    sb.append(" · lịch hẹn ").append(b.getMaLH());
                }
                JLabel l = new JLabel(sb.toString());
                l.setFont(font(11));
                l.setForeground(TEXT);
                r.add(l, BorderLayout.CENTER);
                JPanel c2 = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
                c2.setOpaque(false);
                c2.add(switch (b.getTrangThai().name()) {
                    case "DA_KHAM" ->
                        pill("Đã khám", GREEN, GREEN_BG);
                    case "DA_HUY" ->
                        pill("Đã hủy", RED, RED_BG);
                    default ->
                        pill("Chưa khám", AMBER, AMBER_BG);
                });
                r.add(c2, BorderLayout.EAST);
                pnlDot.add(r);
            }
            pnlDot.add(Box.createVerticalStrut(8));
        }
        capNhat(pnlDot);
    }

    /**
     * Hiện lịch sử từng răng: đã làm và hẹn làm lần sau.
     */
    private void hienSoDoRang(ChiTiet d) {
        pnlRang.removeAll();
        java.util.TreeMap<Integer, List<String>> theoRang = new java.util.TreeMap<>();
        for (PhieuKham pk : chiPhieuHoanTat(d.phieu())) {
            for (ChiTietPhieuKham c : d.ctTheoPhieu().getOrDefault(pk.getMaPK(), List.of())) {
                String ten = c.getDichVu() == null ? "—" : c.getDichVu().getTenDV();
                String ngay = pk.getNgayLap().format(NGAY);
                for (int r : com.quanlynhakhoa.util.SoRang.tach(c.getRangSo())) {
                    theoRang.computeIfAbsent(r, k -> new ArrayList<>()).add(ngay + " · " + ten
                            + (c.getTinhTrangRang() == null ? "" : " · tình trạng: " + c.getTinhTrangRang()));
                }
                for (int r : com.quanlynhakhoa.util.SoRang.tach(c.getRangConLai())) {
                    theoRang.computeIfAbsent(r, k -> new ArrayList<>()).add(ngay + " · " + ten
                            + " · làm lần sau");
                }
            }
        }
        if (theoRang.isEmpty()) {
            pnlRang.add(trong("Chưa có răng nào được ghi nhận trong các phiếu đã hoàn tất."));
        }
        theoRang.forEach((rang, dong) -> {
            pnlRang.add(dongChu("Răng " + rang, bold(12), TEAL));
            dong.forEach(x -> pnlRang.add(dongChu("   " + x, font(11), TEXT)));
        });
        capNhat(pnlRang);
    }

    /**
     * Lấy ngày xác nhận tiền sử gần nhất.
     */
    private static String xacNhanTienSu(List<PhieuKham> phieu) {
        return chiPhieuHoanTat(phieu).stream()
                .filter(pk -> pk.getLamSang() != null && pk.getLamSang().ngayXacNhanTienSu() != null)
                .map(pk -> pk.getLamSang().ngayXacNhanTienSu()).max(Comparator.naturalOrder())
                .map(t -> t.format(NGAY_GIO)).orElse("Chưa xác nhận lại");
    }

    /**
     * Trả dấu gạch khi giá trị trống.
     */
    private static String gach(String s) {
        return s == null || s.isBlank() ? "—" : s;
    }

    /**
     * Định dạng số tiền.
     */
    private static String tien(java.math.BigDecimal v) {
        java.text.NumberFormat nf = java.text.NumberFormat.getNumberInstance(Locale.of("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(v) + " đ";
    }

    /**
     * Tạo nhãn trạng thái cho đợt điều trị.
     */
    private static PillLabel pillDot(String tt) {
        return switch (tt) {
            case "HOAN_TAT" ->
                pill("Hoàn tất", GREEN, GREEN_BG);
            case "DA_HUY" ->
                pill("Đã hủy", RED, RED_BG);
            default ->
                pill("Đang điều trị", TEAL, TEAL_LIGHT);
        };
    }

    /**
     * Mở hộp thoại chi tiết bệnh án của phiếu.
     */
    private void moChiTiet(PhieuKham pk) {
        if (pk.getTrangThai() != TrangThaiPhieuKham.HOAN_TAT) {
            return;
        }
        new SwingWorker<List<ChiTietPhieuKham>, Void>() {
            @Override
            protected List<ChiTietPhieuKham> doInBackground() {
                return chiTietDAO.layTheoPhieuKham(pk.getMaPK());
            }

            @Override
            protected void done() {
                try {
                    ChiTiet d = chiTietHienTai;
                    DlgChiTietBenhAn.hien(javax.swing.SwingUtilities.getWindowAncestor(PnlTraCuuHoSo.this),
                            d == null ? null : d.kh(), d == null ? null : d.hs(), pk, get(),
                            d == null ? null : d.dot());
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    baoLoi(e.getCause());
                }
            }
        }.execute();
    }

    /**
     * Hiện lịch sử lịch hẹn.
     */
    private void hienLichSu(List<LichHen> ds) {
        pnlLichSu.removeAll();
        if (ds.isEmpty()) {
            pnlLichSu.add(trong("Chưa có lịch hẹn nào."));
        }
        for (LichHen lh : ds) {
            JPanel p = new JPanel(new BorderLayout(10, 0));
            p.setOpaque(false);
            p.setAlignmentX(LEFT_ALIGNMENT);
            p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
            p.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0xEDF1F5)),
                    new EmptyBorder(6, 0, 8, 0)));
            JPanel trai = new JPanel();
            trai.setOpaque(false);
            trai.setLayout(new BoxLayout(trai, BoxLayout.Y_AXIS));
            JLabel l1 = new JLabel(lh.getNgayGioHen().format(NGAY_GIO)
                    + (lh.getDichVu() != null ? " · " + lh.getDichVu().getTenDV() : ""));
            l1.setFont(bold(11));
            l1.setForeground(TEXT);
            JLabel l2 = new JLabel(lh.getNhaSi() != null ? "BS. " + lh.getNhaSi().getHoTenNV() : "—");
            l2.setFont(font(10));
            l2.setForeground(MUTED);
            trai.add(l1);
            trai.add(Box.createVerticalStrut(2));
            trai.add(l2);
            p.add(trai, BorderLayout.WEST);
            JPanel bd = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            bd.setOpaque(false);
            bd.add(pillLich(lh.getTrangThai()));
            p.add(bd, BorderLayout.EAST);
            pnlLichSu.add(p);
        }
        capNhat(pnlLichSu);
    }

    /**
     * Hiện ghi chú của các phiếu khám.
     */
    private void hienGhiChu(List<PhieuKham> phieu) {
        pnlGhiChu.removeAll();
        boolean co = false;
        for (PhieuKham pk : chiPhieuHoanTat(phieu)) {
            if (pk.getLoiDan() != null && !pk.getLoiDan().isBlank()) {
                co = true;
                JLabel l = valueLabel(pk.getNgayLap().format(NGAY) + ": " + motDong(pk.getLoiDan()));
                l.setBorder(new EmptyBorder(0, 0, 8, 0));
                pnlGhiChu.add(l);
            }
        }
        if (!co) {
            pnlGhiChu.add(trong("Chưa có ghi chú/lời dặn."));
        }
        capNhat(pnlGhiChu);
    }

    /**
     * Lọc ra các phiếu đã hoàn tất.
     */
    private static List<PhieuKham> chiPhieuHoanTat(List<PhieuKham> ds) {
        return ds.stream().filter(pk -> pk.getTrangThai() == TrangThaiPhieuKham.HOAN_TAT).toList();
    }

    /**
     * Hiện trạng thái khi chưa chọn bệnh nhân.
     */
    private void trangThaiRong() {
        chiTietHienTai = null;
        lblTen.setText("Chọn một bệnh nhân");
        lblMaBadge.set("", TEXT, BACKGROUND);
        for (JLabel l : new JLabel[]{lblNgaySinh, lblSdt, lblEmail, lblDiaChi, lblDiUng, lblBenhNen, lblNhaSi}) {
            l.setText("—");
        }
        lblMaHoSo.setText(" ");
        lblTab2.setText("Lịch sử hẹn");
        lblTab4.setText("Đợt điều trị");
        btnMoPhieu.setEnabled(false);
        for (JPanel pnl : new JPanel[]{pnlHoSo, pnlLichSu, pnlGhiChu, pnlDot, pnlRang}) {
            pnl.removeAll();
            pnl.add(trong("Chọn bệnh nhân ở danh sách bên trái để xem hồ sơ."));
            capNhat(pnl);
        }
    }

    // ---------------------------------------------------------------- hành động
    /**
     * Mở phiếu khám hôm nay của bệnh nhân đang chọn.
     */
    private void moPhieu() {
        if (maChon == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một bệnh nhân.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (moPhieuKham != null) {
            moPhieuKham.accept(maChon);
        }
    }

    /**
     * Mở hộp thoại in hồ sơ bệnh nhân.
     */
    private void inHoSo() {
        ChiTiet d = chiTietHienTai;
        if (d == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một bệnh nhân.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        DlgInHoSo.hien(javax.swing.SwingUtilities.getWindowAncestor(this),
                d.kh(), d.hs(), chiPhieuHoanTat(d.phieu()), d.ctTheoPhieu());
    }

    /**
     * Ghi log và báo lỗi cho người dùng.
     */
    private void baoLoi(Throwable loi) {
        if (loi instanceof BusinessException) {
            JOptionPane.showMessageDialog(this, loi.getMessage(), "Cảnh báo", JOptionPane.WARNING_MESSAGE);
        } else if (loi instanceof DataAccessException) {
            JOptionPane.showMessageDialog(this, "Không thể tải dữ liệu hồ sơ.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Đã xảy ra lỗi, vui lòng thử lại.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // ---------------------------------------------------------------- helpers
    /**
     * Tạo khung nội dung mỗi tab.
     */
    private static JPanel boxPanel() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(8, 2, 8, 2));
        return p;
    }

    /**
     * Bọc nội dung vào khung cuộn.
     */
    private static JScrollPane wrapScroll(JPanel noiDung) {
        JPanel holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(noiDung, BorderLayout.NORTH);
        JScrollPane scr = new JScrollPane(holder);
        scr.setBorder(null);
        scr.setOpaque(false);
        scr.getViewport().setOpaque(false);
        scr.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scr.getVerticalScrollBar().setUnitIncrement(16);
        return scr;
    }

    /**
     * Tạo ô thông tin gồm nhãn và giá trị.
     */
    private static JPanel oInfo(String nhan, JLabel value) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setAlignmentX(LEFT_ALIGNMENT);
        JLabel l = new JLabel(nhan);
        l.setFont(font(10));
        l.setForeground(MUTED);
        l.setAlignmentX(LEFT_ALIGNMENT);
        value.setFont(font(12));
        value.setForeground(TEXT);
        value.setAlignmentX(LEFT_ALIGNMENT);
        p.add(l);
        p.add(Box.createVerticalStrut(3));
        p.add(value);
        return p;
    }

    /**
     * Tạo nhãn giá trị thông tin.
     */
    private static JLabel valueLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(12));
        l.setForeground(TEXT);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    /**
     * Tạo nhãn một dòng chữ với font và màu.
     */
    private static JLabel dongChu(String text, java.awt.Font f, Color c) {
        JLabel l = new JLabel("<html><div style='width:640px'>" + text.replace("&", "&amp;")
                .replace("<", "&lt;").replace("\n", "<br>") + "</div></html>");
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(3, 0, 0, 0));
        return l;
    }

    /**
     * Tạo hộp thông tin có màu nền.
     */
    private static JPanel hopThongTin(String text, Color bg, Color fg) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(bg);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setBorder(new EmptyBorder(8, 10, 8, 10));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 60));
        JLabel l = new JLabel("<html><div style='width:460px'>" + text + "</div></html>");
        l.setFont(font(10));
        l.setForeground(fg);
        p.add(l, BorderLayout.CENTER);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.setAlignmentX(LEFT_ALIGNMENT);
        wrap.setBorder(new EmptyBorder(6, 0, 0, 0));
        wrap.add(p, BorderLayout.CENTER);
        return wrap;
    }

    /**
     * Tạo nhãn thông báo trống.
     */
    private static JLabel trong(String text) {
        JLabel l = new JLabel(text);
        l.setFont(font(11));
        l.setForeground(MUTED);
        l.setAlignmentX(LEFT_ALIGNMENT);
        l.setBorder(new EmptyBorder(20, 2, 20, 2));
        return l;
    }

    /**
     * Tạo nhãn dạng liên kết.
     */
    private static JLabel linkLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(bold(11));
        l.setForeground(TEAL);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return l;
    }

    /**
     * Vẽ lại khung sau khi đổi nội dung.
     */
    private static void capNhat(JPanel p) {
        p.revalidate();
        p.repaint();
    }

    /**
     * Trả dấu gạch khi chuỗi trống, ngược lại cắt khoảng trắng.
     */
    private static String nullThiGach(String s) {
        return s == null || s.isBlank() ? "—" : s.trim();
    }

    /**
     * Gộp chuỗi nhiều dòng thành một dòng.
     */
    private static String motDong(String s) {
        return s == null ? "" : s.replaceAll("\\s+", " ").trim();
    }

    /**
     * Lấy giá trị của dòng bắt đầu bằng nhãn trong khối chữ.
     */
    private static String dong(String blob, String nhan) {
        if (blob == null) {
            return null;
        }
        for (String d : blob.split("\\r?\\n")) {
            String t = d.trim();
            if (t.startsWith(nhan)) {
                String v = t.substring(nhan.length()).trim();
                return v.isBlank() ? null : v;
            }
        }
        return null;
    }

    /**
     * Lấy triệu chứng rút gọn từ khối chữ.
     */
    private static String trieuChungNgan(String blob) {
        String v = dong(blob, "Triệu chứng:");
        return cut(v != null ? v : motDong(blob));
    }

    /**
     * Gộp mã ICD-10 và chẩn đoán thành một dòng.
     */
    private static String chanDoanNgan(String blob) {
        String ma = dong(blob, "ICD-10:");
        String cd = dong(blob, "Chẩn đoán:");
        String s;
        if (ma != null && cd != null) {
            s = ma + " · " + cd;
        } else if (cd != null) {
            s = cd;
        } else if (ma != null) {
            s = ma;
        } else {
            s = motDong(blob);
        }
        return cut(s);
    }

    /**
     * Cắt chuỗi quá dài.
     */
    private static String cut(String s) {
        if (s == null || s.isBlank()) {
            return "—";
        }
        String t = s.trim();
        return t.length() <= 90 ? t : t.substring(0, 90) + "…";
    }

    /**
     * Tạo nhãn trạng thái phiếu khám.
     */
    private static PillLabel pillTrangThai(TrangThaiPhieuKham tt) {
        return switch (tt) {
            case HOAN_TAT ->
                pill("Hoàn tất", GREEN, GREEN_BG);
            case DANG_KHAM ->
                pill("Đang khám", TEAL, TEAL_LIGHT);
            default ->
                pill("Bản nháp", AMBER, AMBER_BG);
        };
    }

    /**
     * Tạo nhãn trạng thái lịch hẹn.
     */
    private static PillLabel pillLich(TrangThaiLichHen tt) {
        return switch (tt) {
            case HOAN_TAT ->
                pill("Hoàn tất", GREEN, GREEN_BG);
            case DA_DAT ->
                pill("Đã đặt", TEAL, TEAL_LIGHT);
            case DA_DEN ->
                pill("Đã đến", TEAL, TEAL_LIGHT);
            case DA_HUY ->
                pill("Đã hủy", new Color(0xB42318), new Color(0xFDECEA));
        };
    }

    /**
     * Tạo nhãn bo góc có màu.
     */
    private static PillLabel pill(String text, Color fg, Color bg) {
        PillLabel l = new PillLabel();
        l.setFont(bold(10));
        l.set(text, fg, bg);
        return l;
    }

    // ---------------------------------------------------------------- thẻ bệnh nhân (trái)
    /**
     * Thẻ một bệnh nhân trong danh sách.
     */
    private final class CardBenhNhan extends JPanel {

        private boolean chon;

        CardBenhNhan(KhachHangDAO.TomTat t) {
            super(new BorderLayout(12, 0));
            KhachHang kh = t.khachHang();
            setOpaque(false);
            setAlignmentX(LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 106));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(new EmptyBorder(12, 15, 12, 13));

            JLabel avatar = new JLabel(vietTat(kh.getTenKH()), SwingConstants.CENTER) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(TEAL_LIGHT);
                    g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            avatar.setFont(bold(14));
            avatar.setForeground(TEAL);
            avatar.setPreferredSize(new Dimension(42, 42));
            avatar.setMinimumSize(new Dimension(42, 42));
            avatar.setMaximumSize(new Dimension(42, 42));
            JPanel avatarWrap = new JPanel();
            avatarWrap.setOpaque(false);
            avatarWrap.setLayout(new BoxLayout(avatarWrap, BoxLayout.Y_AXIS));
            avatar.setAlignmentY(CENTER_ALIGNMENT);
            avatarWrap.add(Box.createVerticalGlue());
            avatarWrap.add(avatar);
            avatarWrap.add(Box.createVerticalGlue());
            add(avatarWrap, BorderLayout.WEST);

            JPanel info = new JPanel();
            info.setOpaque(false);
            info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
            JLabel ten = new JLabel(kh.getTenKH());
            ten.setFont(bold(13));
            ten.setForeground(TEXT);
            ten.setAlignmentX(LEFT_ALIGNMENT);
            JLabel meta = new JLabel(kh.getMaKH() + "  ·  " + (kh.isGioiTinh() ? "Nam" : "Nữ")
                    + (kh.getNgaySinh() == null ? "" : "  ·  " + kh.getNgaySinh().format(NGAY)));
            meta.setFont(font(10));
            meta.setForeground(MUTED);
            meta.setAlignmentX(LEFT_ALIGNMENT);
            JLabel sdt = new JLabel(nullThiGach(kh.getSdt()));
            sdt.setFont(font(10));
            sdt.setForeground(MUTED);
            sdt.setAlignmentX(LEFT_ALIGNMENT);

            info.add(ten);
            info.add(Box.createVerticalStrut(3));
            info.add(meta);
            info.add(Box.createVerticalStrut(2));
            info.add(sdt);
            if (t.coLichSapToi() && t.lichGanNhat() != null) {
                PillLabel badge = new PillLabel();
                badge.set("Lịch hẹn " + t.lichGanNhat().format(NGAY_GIO), TEAL, TEAL_LIGHT);
                JPanel badgeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                badgeRow.setOpaque(false);
                badgeRow.setAlignmentX(LEFT_ALIGNMENT);
                badgeRow.add(badge);
                info.add(Box.createVerticalStrut(5));
                info.add(badgeRow);
            }
            add(info, BorderLayout.CENTER);

            JLabel chevron = new JLabel(new LineIcon(LineIcon.Type.ARROW, MUTED, 14));
            JPanel chevronWrap = new JPanel();
            chevronWrap.setOpaque(false);
            chevronWrap.setLayout(new BoxLayout(chevronWrap, BoxLayout.Y_AXIS));
            chevron.setAlignmentY(CENTER_ALIGNMENT);
            chevronWrap.add(Box.createVerticalGlue());
            chevronWrap.add(chevron);
            chevronWrap.add(Box.createVerticalGlue());
            add(chevronWrap, BorderLayout.EAST);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    chonBenhNhan(kh.getMaKH());
                }
            });
        }

        /**
         * Đặt trạng thái thẻ đang được chọn.
         */
        void setChon(boolean chon) {
            this.chon = chon;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(chon ? TEAL_LIGHT : Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            if (chon) {
                g2.setColor(TEAL);
                g2.fillRoundRect(0, 0, 4, getHeight() - 1, 10, 10);
                g2.fillRect(2, 0, 2, getHeight() - 1);
            }
            g2.setColor(chon ? TEAL : BORDER);
            g2.setStroke(new java.awt.BasicStroke(chon ? 1.5f : 1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
            g2.dispose();
            super.paintComponent(g);
        }

    }

    /**
     * Lấy chữ viết tắt từ họ tên.
     */
    private static String vietTat(String hoTen) {
        if (hoTen == null || hoTen.isBlank()) {
            return "?";
        }
        String[] phan = hoTen.trim().split("\\s+");
        if (phan.length == 1) {
            return phan[0].substring(0, Math.min(2, phan[0].length())).toUpperCase(Locale.ROOT);
        }
        return ("" + phan[0].charAt(0) + phan[phan.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    // ---------------------------------------------------------------- pill
    /**
     * Nhãn bo góc có màu nền.
     */
    private static final class PillLabel extends JLabel {

        private transient Color bg = new Color(0xF0F2F5);

        PillLabel() {
            super("", SwingConstants.CENTER);
            setOpaque(false);
            setBorder(new EmptyBorder(3, 10, 3, 10));
        }

        /**
         * Đặt chữ và màu cho nhãn.
         */
        void set(String text, Color fg, Color bg) {
            setText(text);
            setForeground(fg);
            this.bg = bg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (getText() != null && !getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
            }
            super.paintComponent(g);
        }
    }
}
