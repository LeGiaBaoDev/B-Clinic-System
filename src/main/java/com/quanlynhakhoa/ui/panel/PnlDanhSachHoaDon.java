package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;

import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.KhachHang;
import com.quanlynhakhoa.exception.BusinessException;
import com.quanlynhakhoa.ui.component.LineIcon;
import com.quanlynhakhoa.ui.component.SurfacePanel;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.GREEN;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.quanlynhakhoa.ui.dialog.DlgChiTietHoaDon;
import com.quanlynhakhoa.ui.dialog.DlgThanhToan;
import com.toedter.calendar.JDateChooser;

/**
 * Khung "danh sách hóa đơn" (thẻ trắng giữa trang "Hóa đơn" trong ảnh thiết
 * kế): hàng tab phân loại, thanh tìm kiếm phía trên bảng, bảng hóa đơn có nhãn
 * trạng thái và link "Xem / Thu tiền", dòng tổng tiền.
 *
 * <p>
 * Đặt khung này vào trang "Hóa đơn" ({@code new PnlDanhSachHoaDon()}), gọi
 * {@link #lamMoiDuLieu()} khi cần tải lại. Khung không viết SQL: dữ liệu lấy
 * qua {@link TraCuuHoaDon} (gọi API đọc của HoaDonDAO). "Xem" mở
 * {@link DlgChiTietHoaDon}; "Thu tiền" mở hộp thanh toán
 * ({@code DlgThanhToan.hien}), thu xong tự tải lại.</p>
 *
 * <p>
 * Chỗ ảnh lệch báo cáo làm theo báo cáo (Dương chọn 05/11): không có tab "Đã
 * hủy" (bảng HoaDon không có trạng thái hủy), lọc theo khoảng ngày thay cho
 * chọn 1 ngày, mã hiển thị HD261016042 / KH01284.</p>
 *
 * <p>
 * Cách lấy dữ liệu: DAO phân trang bằng OFFSET/FETCH
 * ({@link #SO_DONG_MOI_TRANG} hóa đơn mỗi trang); lọc trạng thái, từ khóa,
 * khoảng ngày đều thực hiện ở DB. Tổng số và tổng tiền tính trên mọi trang.</p>
 */
public class PnlDanhSachHoaDon extends JPanel {

    /**
     * Hành động thu tiền một hóa đơn.
     */
    @FunctionalInterface
    interface ThuTien {

        void thu(Component cha, HoaDon hoaDon, Runnable sauKhiThu);
    }

    /**
     * Thứ tự tab như ảnh: Chờ thanh toán (mặc định) → Đã thanh toán → Tất cả.
     */
    static final TraCuuHoaDon.TrangThai[] THU_TU_TAB = {TraCuuHoaDon.TrangThai.CHO_THANH_TOAN,
        TraCuuHoaDon.TrangThai.DA_THANH_TOAN, TraCuuHoaDon.TrangThai.TAT_CA};
    /**
     * Số hóa đơn mỗi trang.
     */
    static final int SO_DONG_MOI_TRANG = 8;
    static final int COT_MA = 0, COT_KHACH = 1, COT_MA_KHACH = 2, COT_NGAY_LAP = 3, COT_GIO_LAP = 4, COT_TONG = 5,
            COT_TRANG_THAI = 6, COT_THAO_TAC = 7;
    static final String LINK_XEM = "linkXem";
    static final String LINK_THU_TIEN = "linkThuTien";
    static final String LINK_IN = "linkIn";

    private static final Logger LOG = Logger.getLogger(PnlDanhSachHoaDon.class.getName());
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter CELL_NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter CELL_GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color DO = new Color(0xC94C48);
    private static final Color NEN_HEADER = new Color(0xF7F9FB);
    private static final Color XANH_NHAT = new Color(0xE3F4EA);
    private static final Color VANG_NEN = new Color(0xFFF4D6);
    private static final Color VANG_CHU = new Color(0x8A6100);

    private final TraCuuHoaDon traCuu;
    private final Consumer<HoaDon> xem;
    private final ThuTien thuTien;
    private final Supplier<LocalDate> homNay;

    // --- Tab, bộ lọc ---
    final JTextField txtTimKiem = new JTextField();
    final JDateChooser dcTuNgay = new JDateChooser();
    final JDateChooser dcDenNgay = new JDateChooser();
    final JComboBox<TraCuuHoaDon.TrangThai> cboTrangThai = new JComboBox<>(THU_TU_TAB);
    final JButton btnTruoc = PnlTongQuanQuanLy.button("‹ Trước", null, false);
    final JButton btnSau = PnlTongQuanQuanLy.button("Sau ›", null, false);
    final JPanel pnlSoTrang = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
    final JButton btnLoc = PnlTongQuanQuanLy.button("Lọc", null, false);
    /**
     * Gõ xong 300 ms mới tìm, tránh gọi DB theo từng phím.
     */
    private final Timer hoanTimKiem = new Timer(300, e -> locLai());

    // --- Bảng + dòng cuối ---
    final DefaultTableModel model = new DefaultTableModel(new String[]{
        "MÃ HÓA ĐƠN", "KHÁCH HÀNG", "MÃ KHÁCH HÀNG", "NGÀY LẬP", "GIỜ LẬP", "TỔNG TIỀN", "TRẠNG THÁI", "THAO TÁC"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    final JTable tblHoaDon = new JTable(model);
    final JLabel lblHienThi = new JLabel(" ");
    final JLabel lblTenTong = new JLabel("Tổng cần thanh toán");
    final JLabel lblTong = new JLabel("0 ₫");

    // --- Dữ liệu ---
    /**
     * Các dòng đang hiện trên bảng (trang hiện tại), cùng thứ tự với các dòng
     * của bảng.
     */
    private List<TraCuuHoaDon.Dong> dangHien = List.of();
    private TraCuuHoaDon.Trang ketQua = new TraCuuHoaDon.Trang(List.of(), 0, 1, 0, BigDecimal.ZERO);
    /**
     * Trang cần tải (đếm từ 0).
     */
    private int trang;
    private SwingWorker<TraCuuHoaDon.Trang, Void> worker;

    /**
     * Dựng danh sách hóa đơn với DAO thật.
     */
    public PnlDanhSachHoaDon() {
        this(new TraCuuHoaDon(), null,
                PnlDanhSachHoaDon::moThanhToan,
                LocalDate::now);
    }

    /**
     * Mở hộp thanh toán cho hóa đơn rồi gọi tải lại.
     */
    private static void moThanhToan(Component cha, HoaDon hd, Runnable sau) {
        cha.setEnabled(false);
        new SwingWorker<HoaDon, Void>() {
            @Override
            protected HoaDon doInBackground() {
                return new com.quanlynhakhoa.dao.HoaDonDAO().layTheoMa(hd.getMaHD());
            }

            @Override
            protected void done() {
                cha.setEnabled(true);
                try {
                    HoaDon chiTiet = get();
                    if (chiTiet == null) {
                        throw new BusinessException("Hóa đơn không còn tồn tại.");
                    }
                    DlgThanhToan.hien(SwingUtilities.getWindowAncestor(cha), chiTiet, sau);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException | BusinessException ex) {
                    LOG.log(Level.WARNING, "Không thể mở thanh toán", ex);
                    JOptionPane.showMessageDialog(cha, "Không thể tải chi tiết hóa đơn. Vui lòng thử lại.");
                }
            }
        }.execute();
    }

    /**
     * @param xem null = mở hộp thoại chi tiết thật; test truyền hàm giả
     * @param thuTien null = không cho thu tiền (chỉ tra cứu)
     */
    PnlDanhSachHoaDon(TraCuuHoaDon traCuu, Consumer<HoaDon> xem, ThuTien thuTien, Supplier<LocalDate> homNay) {
        super(new BorderLayout());
        this.traCuu = Objects.requireNonNull(traCuu);
        this.xem = xem;
        this.thuTien = thuTien; // null = không cho thu tiền (chỉ tra cứu)
        this.homNay = Objects.requireNonNull(homNay);
        setName("danhSachHoaDon");
        setOpaque(false);
        add(taoThe(), BorderLayout.CENTER);
        ganSuKien();
    }

    // ===================== Dựng giao diện =====================
    /**
     * Dựng thẻ chứa các khối của trang.
     */
    private JPanel taoThe() {
        SurfacePanel the = new SurfacePanel(new BorderLayout(0, 14));
        the.setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel tren = new JPanel();
        tren.setOpaque(false);
        tren.setLayout(new BoxLayout(tren, BoxLayout.Y_AXIS));
        tren.add(taoThanhTimKiem());
        the.add(tren, BorderLayout.NORTH);
        the.add(taoBang(), BorderLayout.CENTER);
        the.add(taoDongCuoi(), BorderLayout.SOUTH);
        return the;
    }

    /**
     * Dựng thanh tìm kiếm phía trên bảng.
     */
    private JPanel taoThanhTimKiem() {
        JPanel hang = new JPanel(new BorderLayout(10, 0));
        hang.setOpaque(false);
        hang.setAlignmentX(LEFT_ALIGNMENT);
        txtTimKiem.setName("timHoaDon");
        txtTimKiem.setFont(font(13));
        txtTimKiem.putClientProperty("JTextField.placeholderText", "Mã hóa đơn, tên hoặc số điện thoại khách hàng...");
        txtTimKiem.putClientProperty("JTextField.leadingIcon", new LineIcon(LineIcon.Type.SEARCH, MUTED, 15));
        txtTimKiem.setPreferredSize(new Dimension(240, 38));
        hang.add(txtTimKiem, BorderLayout.CENTER);

        JPanel phai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        phai.setOpaque(false);
        LocalDate hn = homNay.get();
        cauHinhNgay(dcTuNgay, "tuNgay", "Lập từ ngày", TraCuuHoaDon.tuNgayMacDinh(hn));
        cauHinhNgay(dcDenNgay, "denNgay", "Lập đến ngày", hn);
        JLabel gach = new JLabel("–");
        gach.setForeground(MUTED);
        cboTrangThai.setName("locTrangThai");
        cboTrangThai.setFont(font(13));
        cboTrangThai.setPreferredSize(new Dimension(170, 38));
        btnLoc.setName("locHoaDon");
        btnLoc.setPreferredSize(new Dimension(80, 38));
        btnTruoc.setName("trangTruoc");
        btnSau.setName("trangSau");
        pnlSoTrang.setName("soTrang");
        pnlSoTrang.setOpaque(false);
        btnTruoc.setPreferredSize(new Dimension(84, 32));
        btnSau.setPreferredSize(new Dimension(84, 32));
        btnLoc.setToolTipText("Tìm lại theo từ khóa và khoảng ngày (Enter trong ô tìm cũng được).");
        phai.add(dcTuNgay);
        phai.add(gach);
        phai.add(dcDenNgay);
        phai.add(cboTrangThai);
        phai.add(btnLoc);
        hang.add(phai, BorderLayout.EAST);
        return hang;
    }

    /**
     * Thiết lập ô chọn ngày.
     */
    private void cauHinhNgay(JDateChooser dc, String ten, String goiY, LocalDate ngay) {
        dc.setName(ten);
        dc.setLocale(Locale.forLanguageTag("vi-VN"));
        dc.setDateFormatString("dd/MM/yyyy");
        dc.setPreferredSize(new Dimension(135, 38));
        dc.setFont(font(13));
        dc.setToolTipText(goiY);
        dc.setDate(sangDate(ngay));
    }

    /**
     * Dựng bảng hóa đơn.
     */
    private JScrollPane taoBang() {
        tblHoaDon.setName("bangHoaDon");
        tblHoaDon.setFont(font(13));
        tblHoaDon.setRowHeight(50);
        tblHoaDon.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblHoaDon.setSelectionBackground(TEAL_LIGHT);
        tblHoaDon.setSelectionForeground(TEXT);
        tblHoaDon.setGridColor(BORDER);
        tblHoaDon.setShowVerticalLines(false);
        tblHoaDon.setIntercellSpacing(new Dimension(0, 1));
        tblHoaDon.setFillsViewportHeight(true);
        tblHoaDon.getTableHeader().setReorderingAllowed(false);
        tblHoaDon.getTableHeader().setPreferredSize(new Dimension(0, 40));
        tblHoaDon.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, false, false, r, c);
                setFont(bold(11));
                setForeground(MUTED);
                setBackground(NEN_HEADER);
                setOpaque(true);
                setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(0, 12, 0, 12)));
                return this;
            }
        });
        DefaultTableCellRenderer thuong = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                super.getTableCellRendererComponent(t, v, s, false, r, c);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setToolTipText(v == null ? null : v.toString());
                return this;
            }
        };
        tblHoaDon.setDefaultRenderer(Object.class, thuong);
        tblHoaDon.getColumnModel().getColumn(COT_TRANG_THAI).setCellRenderer(new NhanTrangThai());
        tblHoaDon.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new ThaoTac());
        int[] rong = {130, 220, 120, 110, 70, 130, 140, 140};
        for (int i = 0; i < rong.length; i++) {
            tblHoaDon.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
        }
        JScrollPane cuon = new JScrollPane(tblHoaDon);
        cuon.setBorder(BorderFactory.createLineBorder(BORDER));
        cuon.getViewport().setBackground(SURFACE);
        return cuon;
    }

    /**
     * Dựng dòng tổng tiền và phân trang.
     */
    private JPanel taoDongCuoi() {
        JPanel dong = new JPanel(new BorderLayout(12, 0));
        dong.setOpaque(false);
        lblHienThi.setName("hienThiHoaDon");
        lblHienThi.setFont(font(12));
        lblHienThi.setForeground(MUTED);
        dong.add(lblHienThi, BorderLayout.WEST);
        JPanel phanTrang = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 0));
        phanTrang.setOpaque(false);
        phanTrang.add(btnTruoc);
        phanTrang.add(pnlSoTrang);
        phanTrang.add(btnSau);
        dong.add(phanTrang, BorderLayout.CENTER);
        JPanel tong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        tong.setOpaque(false);
        lblTenTong.setName("tenTong");
        lblTenTong.setFont(font(13));
        lblTenTong.setForeground(TEXT);
        lblTong.setName("tongHoaDon");
        lblTong.setFont(bold(20));
        lblTong.setForeground(TEAL);
        tong.add(lblTenTong);
        tong.add(lblTong);
        dong.add(tong, BorderLayout.EAST);
        return dong;
    }

    // ===================== Sự kiện =====================
    /**
     * Gắn sự kiện cho các thành phần.
     */
    private void ganSuKien() {
        hoanTimKiem.setRepeats(false);
        txtTimKiem.addActionListener(e -> locLai()); // Enter: tìm ngay
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                hoanTimKiem.restart();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                hoanTimKiem.restart();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                hoanTimKiem.restart();
            }
        });
        btnLoc.addActionListener(e -> locLai());
        btnTruoc.addActionListener(e -> chuyenTrang(trang - 1));
        btnSau.addActionListener(e -> chuyenTrang(trang + 1));
        // Đổi ngày cũng tìm lại (ô ngày phát sự kiện "date" mỗi khi chọn trên lịch).
        dcTuNgay.addPropertyChangeListener("date", e -> locLai());
        dcDenNgay.addPropertyChangeListener("date", e -> locLai());
        cboTrangThai.addActionListener(e -> locLai());
        tblHoaDon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = tblHoaDon.rowAtPoint(e.getPoint());
                if (!SwingUtilities.isLeftMouseButton(e) || row < 0) {
                    return;
                }
                tblHoaDon.setRowSelectionInterval(row, row);
                String link = linkTaiDiem(e.getPoint());
                if (link != null && e.getClickCount() == 1) {
                    chayThaoTac(link, dangHien.get(row).hoaDon());
                } else if (link == null && e.getClickCount() == 2) {
                    chayThaoTac(LINK_XEM, dangHien.get(row).hoaDon()); // nhấn đúp dòng = Xem
                }
            }
        });
        tblHoaDon.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                tblHoaDon.setCursor(linkTaiDiem(e.getPoint()) != null
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
    }

    @Override
    public void addNotify() {
        super.addNotify();
        SwingUtilities.invokeLater(() -> {
            if (isDisplayable()) {
                lamMoiDuLieu();
            }
        });
    }

    @Override
    public void removeNotify() {
        hoanTimKiem.stop();
        if (worker != null) {
            worker.cancel(true);
            worker = null;
        }
        super.removeNotify();
    }

    // ===================== Tải dữ liệu =====================
    /**
     * Đổi bộ lọc hoặc từ khóa: về trang đầu rồi tải lại.
     */
    private void locLai() {
        trang = 0;
        lamMoiDuLieu();
    }

    /**
     * Chuyển sang trang số đã chọn.
     */
    private void chuyenTrang(int moi) {
        if (moi >= 0 && moi < ketQua.soTrang()) {
            trang = moi;
            lamMoiDuLieu();
        }
    }

    /**
     * Tải lại trang hiện tại theo bộ lọc, chạy nền.
     */
    public void lamMoiDuLieu() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::lamMoiDuLieu);
            return;
        }
        hoanTimKiem.stop();
        if (worker != null) {
            worker.cancel(true); // bỏ kết quả lần tìm trước nếu chưa xong
        }
        String tuKhoa = txtTimKiem.getText();
        LocalDate tu = sangLocalDate(dcTuNgay.getDate());
        LocalDate den = sangLocalDate(dcDenNgay.getDate());
        TraCuuHoaDon.TrangThai tt = cboTrangThai.getSelectedItem() instanceof TraCuuHoaDon.TrangThai x
                ? x : TraCuuHoaDon.TrangThai.TAT_CA;
        int trangCan = trang;
        try {
            TraCuuHoaDon.kiemTraKhoangNgay(tu, den); // báo ngay, không cần gọi DB
        } catch (BusinessException ex) {
            ketQua = new TraCuuHoaDon.Trang(List.of(), 0, 1, 0, BigDecimal.ZERO);
            hienThi();
            baoLoi(ex.getMessage());
            return;
        }
        btnLoc.setEnabled(false);
        lblHienThi.setForeground(MUTED);
        lblHienThi.setText("Đang tải danh sách hóa đơn...");
        worker = new SwingWorker<>() {
            @Override
            protected TraCuuHoaDon.Trang doInBackground() {
                return traCuu.timTrang(tuKhoa, tt, tu, den, trangCan, SO_DONG_MOI_TRANG);
            }

            @Override
            protected void done() {
                if (this != worker || isCancelled()) {
                    return;
                }
                try {
                    ketQua = get();
                    trang = ketQua.trang();
                    hienThi();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    ketQua = new TraCuuHoaDon.Trang(List.of(), 0, 1, 0, BigDecimal.ZERO);
                    hienThi();
                    if (cause instanceof BusinessException) {
                        baoLoi(cause.getMessage());
                    } else {
                        LOG.log(Level.WARNING, "Không thể tra cứu hóa đơn", cause);
                        baoLoi("Không thể tải danh sách hóa đơn. Vui lòng thử lại.");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } finally {
                    worker = null;
                    btnLoc.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    /**
     * Đổ trang hiện tại lên bảng và cập nhật dòng tổng.
     */
    private void hienThi() {
        dangHien = ketQua.dong();
        tblHoaDon.clearSelection();
        model.setRowCount(0);
        for (TraCuuHoaDon.Dong d : dangHien) {
            HoaDon hd = d.hoaDon();
            KhachHang kh = d.khachHang();
            model.addRow(new Object[]{hd.getMaHD(), kh == null ? "—" : kh.getTenKH(), kh == null ? "—" : kh.getMaKH(),
                hd.getNgayLap() == null ? "—" : hd.getNgayLap().format(CELL_NGAY),
                hd.getNgayLap() == null ? "—" : hd.getNgayLap().format(CELL_GIO), tien(d.tongThanhToan()),
                TraCuuHoaDon.tenTrangThai(hd), hd.isTrangThai() ? "Xem · In hóa đơn" : "Xem · Thanh toán"});
        }
        vePhanTrang();
        lblHienThi.setForeground(MUTED);
        lblHienThi.setText(dangHien.isEmpty() ? "Không tìm thấy hóa đơn phù hợp."
                : "Hiển thị " + dangHien.size() + "/" + ketQua.tongSo() + " hóa đơn · Trang "
                + (ketQua.trang() + 1) + "/" + ketQua.soTrang() + " · Đơn vị: VNĐ");
        lblTenTong.setText(switch (cboTrangThai.getSelectedItem() instanceof TraCuuHoaDon.TrangThai x
                ? x : TraCuuHoaDon.TrangThai.TAT_CA) {
            case CHO_THANH_TOAN ->
                "Tổng cần thanh toán";
            case DA_THANH_TOAN ->
                "Tổng đã thu";
            case TAT_CA ->
                "Tổng giá trị hóa đơn";
        });
        lblTong.setText(tien(ketQua.tongTien()));
    }

    /**
     * Dựng các nút số trang.
     */
    private void vePhanTrang() {
        int hienTai = ketQua.trang();
        int tong = ketQua.soTrang();
        btnTruoc.setEnabled(hienTai > 0);
        btnSau.setEnabled(hienTai < tong - 1);
        pnlSoTrang.removeAll();
        int dau = Math.max(0, Math.min(hienTai - 2, tong - 5));
        for (int i = dau; i < Math.min(tong, dau + 5); i++) {
            final int so = i;
            JButton b = PnlTongQuanQuanLy.button(String.valueOf(i + 1), null, i == hienTai);
            b.setName("trang" + (i + 1));
            b.setPreferredSize(new Dimension(36, 32));
            b.addActionListener(e -> chuyenTrang(so));
            pnlSoTrang.add(b);
        }
        pnlSoTrang.revalidate();
        pnlSoTrang.repaint();
    }

    /**
     * Hiện thông báo lỗi.
     */
    private void baoLoi(String thongBao) {
        lblHienThi.setForeground(DO);
        lblHienThi.setText(thongBao);
    }

    // ===================== Thao tác Xem / Thu tiền =====================
    /**
     * Tìm link thao tác dưới con trỏ ở cột thao tác.
     */
    String linkTaiDiem(Point diem) {
        int row = tblHoaDon.rowAtPoint(diem);
        int cot = tblHoaDon.columnAtPoint(diem);
        if (row < 0 || cot < 0 || tblHoaDon.convertColumnIndexToModel(cot) != COT_THAO_TAC) {
            return null;
        }
        Rectangle o = tblHoaDon.getCellRect(row, cot, false);
        Component ve = tblHoaDon.prepareRenderer(tblHoaDon.getCellRenderer(row, cot), row, cot);
        ve.setBounds(0, 0, o.width, o.height);
        ve.doLayout();
        Component con = SwingUtilities.getDeepestComponentAt(ve, diem.x - o.x, diem.y - o.y);
        String ten = con == null || !con.isVisible() ? null : con.getName();
        return LINK_XEM.equals(ten) || LINK_THU_TIEN.equals(ten) || LINK_IN.equals(ten) ? ten : null;
    }

    /**
     * Chạy thao tác Xem hoặc Thu tiền.
     */
    void chayThaoTac(String link, HoaDon hd) {
        if (hd == null) {
            return;
        }
        if (LINK_XEM.equals(link)) {
            moChiTiet(hd);
        } else if (LINK_IN.equals(link) && hd.isTrangThai()) {
            moChiTiet(hd);
        } else if (LINK_THU_TIEN.equals(link) && !hd.isTrangThai() && thuTien != null) {
            thuTien.thu(this, hd, this::lamMoiDuLieu);
        }
    }

    /**
     * Mở hộp thoại chi tiết hóa đơn.
     */
    private void moChiTiet(HoaDon hd) {
        if (xem == null) {
            new DlgChiTietHoaDon(SwingUtilities.getWindowAncestor(this), hd.getMaHD()).setVisible(true);
        } else {
            xem.accept(hd);
        }
    }

    // ===================== Hiển thị =====================
    /**
     * Định dạng số tiền.
     */
    static String tien(BigDecimal soTien) {
        DecimalFormat f = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.of("vi", "VN")));
        return f.format(soTien == null ? BigDecimal.ZERO : soTien) + " ₫";
    }

    /**
     * Đổi ngày sang kiểu Date.
     */
    private static Date sangDate(LocalDate ngay) {
        return ngay == null ? null : Date.from(ngay.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }

    /**
     * Đổi Date sang LocalDate.
     */
    private static LocalDate sangLocalDate(Date ngay) {
        return ngay == null ? null : ngay.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /**
     * Hiển thị nhãn trạng thái hóa đơn trong bảng.
     */
    private static final class NhanTrangThai extends JPanel implements TableCellRenderer {

        private final JLabel nhan = new JLabel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
                g2.dispose();
                super.paintComponent(g);
            }
        };

        NhanTrangThai() {
            super(new FlowLayout(FlowLayout.LEFT, 12, 13));
            nhan.setFont(bold(11));
            nhan.setBorder(new EmptyBorder(3, 8, 3, 8));
            add(nhan);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {
            boolean daTra = TraCuuHoaDon.TrangThai.DA_THANH_TOAN.ten().equals(value);
            nhan.setText(value == null ? "" : value.toString());
            nhan.setBackground(daTra ? XANH_NHAT : VANG_NEN);
            nhan.setForeground(daTra ? GREEN : VANG_CHU);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    /**
     * Hiển thị các link thao tác trong bảng.
     */
    private final class ThaoTac extends JPanel implements TableCellRenderer {

        private final JLabel lblXem = new JLabel("Xem");
        private final JLabel lblIn = new JLabel("In hóa đơn");
        private final JLabel lblThu = new JLabel("Thanh toán");

        ThaoTac() {
            super(new FlowLayout(FlowLayout.LEFT, 10, 15));
            lblXem.setName(LINK_XEM);
            lblIn.setName(LINK_IN);
            lblThu.setName(LINK_THU_TIEN);
            for (JLabel l : new JLabel[]{lblXem, lblIn, lblThu}) {
                l.setFont(bold(12));
                l.setForeground(TEAL);
                add(l);
            }
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {
            HoaDon hd = row < dangHien.size() ? dangHien.get(row).hoaDon() : null;
            lblIn.setVisible(hd != null && hd.isTrangThai());
            lblThu.setVisible(hd != null && !hd.isTrangThai() && thuTien != null);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }
}
