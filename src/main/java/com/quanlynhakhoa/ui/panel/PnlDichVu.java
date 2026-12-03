package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.KeyEvent;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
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

import com.quanlynhakhoa.dao.DichVuDAO;
import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.LoaiDichVu;
import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.entity.enums.MucThue;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import com.quanlynhakhoa.ui.component.LineIcon;
import com.quanlynhakhoa.ui.component.SurfacePanel;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.GREEN;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.quanlynhakhoa.ui.dialog.DlgDichVu;
import com.quanlynhakhoa.util.SessionManager;

/**
 * Trang danh sách dịch vụ: lọc, phân trang và thêm, sửa, ngừng cung cấp.
 */
public class PnlDichVu extends JPanel {

    /**
     * Nguồn tìm dịch vụ theo từ khóa, trạng thái và mức thuế.
     */
    @FunctionalInterface
    interface TimDichVu {

        List<DichVu> tim(String tuKhoa, Boolean trangThai, MucThue mucThue);
    }

    /**
     * Ba tab trạng thái; giá trị lọc null là tất cả.
     */
    enum Tab {
        TAT_CA("Tất cả", null), DANG_CUNG_CAP("Đang cung cấp", Boolean.TRUE), NGUNG_CUNG_CAP("Ngừng cung cấp", Boolean.FALSE);

        final String ten;
        final Boolean trangThai;

        /**
         * Tạo tab với tên và trạng thái lọc.
         */
        Tab(String ten, Boolean trangThai) {
            this.ten = ten;
            this.trangThai = trangThai;
        }

        /**
         * Kiểm tra dịch vụ có thuộc tab này.
         */
        boolean khop(DichVu dv) {
            return trangThai == null || trangThai == dv.isTrangThai();
        }
    }

    static final int SO_DONG_MOI_TRANG = 10; // tài liệu không quy định; nhóm chọn 10 (04/11)
    private static final Logger LOG = Logger.getLogger(PnlDichVu.class.getName());
    private static final Color DO = new Color(0xC94C48);
    private static final Color NEN_HEADER = new Color(0xF7F9FB);
    private static final Color XANH_NHAT = new Color(0xE3F4EA);
    private static final Color XAM_NHAT = new Color(0xEEF1F4);
    /*
     * "Danh mục" trên giao diện chính là 3 phân loại dịch vụ của báo cáo (Bảng 4.5); mỗi danh mục
     * gắn cố định một mức thuế, nên lọc theo danh mục = lọc theo mức thuế GTGT của loại.
     */
    private static final String[] TEN_DANH_MUC = {"Tất cả danh mục", LoaiDichVu.DIEU_TRI,
        LoaiDichVu.VAT_TU, LoaiDichVu.THAM_MY};
    private static final MucThue[] GIA_TRI_DANH_MUC = {null, MucThue.THUE_0, MucThue.THUE_5, MucThue.THUE_10};
    /**
     * Cùng thứ tự với enum Tab, để chỉ số của combobox = ordinal của tab.
     */
    private static final String[] TEN_TRANG_THAI = {"Tất cả trạng thái", "Đang cung cấp", "Ngừng cung cấp"};
    // Thứ tự cột của bảng (dùng chung cho model, renderer, độ rộng).
    static final int COT_MA = 0, COT_TEN = 1, COT_DANH_MUC = 2, COT_THOI_LUONG = 3, COT_DON_GIA = 4,
            COT_THUE = 5, COT_HINH_THUC = 6, COT_TRANG_THAI = 7, COT_THAO_TAC = 8;

    private final TimDichVu timDichVu;

    // --- Thanh tiêu đề ---
    /**
     * Chỗ đặt nút hành động ở góc phải tiêu đề.
     */
    final JPanel pnlHanhDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));

    private final JButton btnThem = PnlTongQuanQuanLy.button("Thêm dịch vụ", LineIcon.Type.PLUS, true);

    // --- Tab, bộ lọc ---
    private final JButton[] btnTab = new JButton[Tab.values().length];
    private final JTextField txtTimKiem = new JTextField();
    private final JComboBox<String> cboDanhMuc = new JComboBox<>(TEN_DANH_MUC);
    /**
     * Lọc trạng thái dạng dropdown; luôn đồng bộ với 3 tab phía trên (chọn bên
     * nào bên kia đổi theo).
     */
    private final JComboBox<String> cboTrangThai = new JComboBox<>(TEN_TRANG_THAI);
    /**
     * true khi đang đồng bộ tab <-> dropdown trạng thái bằng code, để hai bên
     * không gọi lẫn nhau mãi.
     */
    private boolean dangDongBoTrangThai;
    private final JButton btnXoaLoc = PnlTongQuanQuanLy.button("Xóa lọc", null, false);
    /**
     * Gõ xong 300 ms mới tìm, tránh gọi DB theo từng phím.
     */
    private final Timer hoanTimKiem = new Timer(300, e -> lamMoiDuLieu());
    private final JLabel lblKetQua = new JLabel("Chưa tải danh mục dịch vụ.");
    private final JLabel lblGhiChuGia = new JLabel("Đơn giá chưa bao gồm thuế GTGT");

    // --- Bảng + phân trang ---
    private final DefaultTableModel modelDichVu = new DefaultTableModel(new String[]{
        "MÃ", "TÊN DỊCH VỤ", "DANH MỤC", "THỜI LƯỢNG", "ĐƠN GIÁ", "THUẾ GTGT", "HÌNH THỨC", "TRẠNG THÁI", "THAO TÁC"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblDichVu = new JTable(modelDichVu);
    private final JLabel lblPhanTrang = new JLabel(" ");
    private final JPanel pnlSoTrang = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));

    // --- Khung chi tiết (chỉ hiện khi chọn một dòng) ---
    private final SurfacePanel pnlChiTiet = new SurfacePanel(new BorderLayout(12, 0));
    private final JLabel lblChiTiet = new JLabel();

    // --- Trạng thái dữ liệu ---
    /**
     * Kết quả DAO trả về cho từ khóa + phân loại hiện tại (mọi trạng thái).
     */
    private List<DichVu> tatCa = List.of();
    /**
     * Các dịch vụ đang hiển thị trên trang hiện tại, cùng thứ tự với các dòng
     * của bảng.
     */
    private List<DichVu> trangHienTai = List.of();
    private Tab tabDangChon = Tab.DANG_CUNG_CAP;
    private int trang = 0;                      // trang hiện tại, đếm từ 0
    private SwingWorker<List<DichVu>, Void> worker;
    /**
     * Đặt true khi panel tự đổi bộ lọc bằng code, để không kích hoạt tải lại
     * nhiều lần.
     */
    private boolean dangDatLaiBoLoc;

    private static final String THE_DANH_SACH = "danhSach";
    private static final String THE_CAP_NHAT = "capNhat";
    private final CardLayout the = new CardLayout();
    private final JPanel pnlDanhSach = new JPanel(new BorderLayout(0, 16));
    /**
     * Trang chỉnh sửa đang mở (null nếu đang ở danh sách).
     */
    private PnlCapNhatDichVu trangCapNhat;
    /**
     * Nguồn lưu / gợi ý cho trang chỉnh sửa; tách ra để test không cần DB.
     */
    private final PnlCapNhatDichVu.LuuDichVu capNhatDichVu;

    /**
     * Hành động đổi trạng thái cung cấp của một dịch vụ.
     */
    @FunctionalInterface
    interface DoiTrangThai {

        boolean thucHien(String maDV);
    }

    private final DoiTrangThai ngungCungCap;
    private final DoiTrangThai moLaiCungCap;

    /**
     * Tạo trang dịch vụ dùng dữ liệu thật.
     */
    public PnlDichVu() {
        this(new DichVuDAO()::timKiem, new DichVuDAO()::capNhat,
                new DichVuDAO()::ngungCungCap, new DichVuDAO()::moLaiCungCap);
    }

    /**
     * Tạo trang với nguồn tìm tùy ý, dùng cho test.
     */
    PnlDichVu(TimDichVu timDichVu) {
        this(timDichVu, dv -> {
            throw new IllegalStateException("Test không cấu hình lưu");
        }, ma -> {
            throw new IllegalStateException("Test không cấu hình ngừng");
        }, ma -> {
            throw new IllegalStateException("Test không cấu hình mở lại");
        });
    }

    PnlDichVu(TimDichVu timDichVu, PnlCapNhatDichVu.LuuDichVu capNhatDichVu,
            DoiTrangThai ngungCungCap, DoiTrangThai moLaiCungCap) {
        this.timDichVu = Objects.requireNonNull(timDichVu);
        this.capNhatDichVu = Objects.requireNonNull(capNhatDichVu);
        this.ngungCungCap = Objects.requireNonNull(ngungCungCap);
        this.moLaiCungCap = Objects.requireNonNull(moLaiCungCap);
        setLayout(the);
        setName("Dịch vụ");
        setBackground(BACKGROUND);
        pnlDanhSach.setName("theDanhSachDichVu");
        pnlDanhSach.setBackground(BACKGROUND);
        pnlDanhSach.setBorder(new EmptyBorder(24, 24, 24, 24));
        pnlDanhSach.add(taoTieuDe(), BorderLayout.NORTH);
        pnlDanhSach.add(taoTheDanhSach(), BorderLayout.CENTER);
        pnlDanhSach.add(taoChiTiet(), BorderLayout.SOUTH);
        add(pnlDanhSach, THE_DANH_SACH);
        ganSuKien();
    }

    // ===================== Dựng giao diện =====================
    /**
     * Dựng tiêu đề trang và nút thêm dịch vụ.
     */
    private JPanel taoTieuDe() {
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        JPanel chu = new JPanel();
        chu.setOpaque(false);
        chu.setLayout(new BoxLayout(chu, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Danh sách dịch vụ");
        title.setFont(bold(24));
        title.setForeground(TEXT);
        JLabel sub = new JLabel("Quản lý danh mục điều trị, thời lượng và bảng giá dịch vụ.");
        sub.setFont(font(13));
        sub.setForeground(MUTED);
        chu.add(title);
        chu.add(Box.createVerticalStrut(4));
        chu.add(sub);
        header.add(chu, BorderLayout.CENTER);
        pnlHanhDong.setOpaque(false);
        btnThem.setName("themDichVu");
        btnThem.setPreferredSize(new Dimension(150, 40));
        btnThem.setVisible(laQuanLy());
        pnlHanhDong.add(btnThem);
        // Bọc thêm 1 lớp để nút nằm giữa theo chiều dọc so với 2 dòng tiêu đề.
        JPanel phai = new JPanel(new GridBagLayout());
        phai.setOpaque(false);
        phai.add(pnlHanhDong);
        header.add(phai, BorderLayout.EAST);
        return header;
    }

    /**
     * Dựng thẻ chứa tab, bộ lọc, tóm tắt, bảng và phân trang.
     */
    private JPanel taoTheDanhSach() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 20, 16, 20));

        JPanel tren = new JPanel();
        tren.setOpaque(false);
        tren.setLayout(new BoxLayout(tren, BoxLayout.Y_AXIS));
        tren.add(taoThanhTab());
        tren.add(Box.createVerticalStrut(14));
        tren.add(taoThanhLoc());
        tren.add(Box.createVerticalStrut(12));
        tren.add(taoDongTomTat());
        card.add(tren, BorderLayout.NORTH);
        card.add(taoBang(), BorderLayout.CENTER);
        card.add(taoThanhPhanTrang(), BorderLayout.SOUTH);
        return card;
    }

    /**
     * Dựng thanh tab trạng thái.
     */
    private JPanel taoThanhTab() {
        // Hàng tab có đường kẻ mảnh phía dưới; tab đang chọn có gạch chân màu teal.
        JPanel tabs = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tabs.setOpaque(false);
        tabs.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER));
        tabs.setAlignmentX(LEFT_ALIGNMENT);
        String[] ten = {"tabTatCa", "tabDangCungCap", "tabNgungCungCap"};
        for (Tab tab : Tab.values()) {
            JButton btn = new JButton(tab.ten);
            btn.setName(ten[tab.ordinal()]);
            btn.setContentAreaFilled(false);
            btn.setFocusPainted(false);
            btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            btn.addActionListener(e -> chonTab(tab));
            btnTab[tab.ordinal()] = btn;
            if (tab.ordinal() > 0) {
                tabs.add(Box.createHorizontalStrut(24)); // khoảng cách giữa các tab
            }
            tabs.add(btn);
        }
        veTab();
        return tabs;
    }

    /**
     * Dựng thanh tìm kiếm và bộ lọc.
     */
    private JPanel taoThanhLoc() {
        JPanel loc = new JPanel(new BorderLayout(10, 0));
        loc.setOpaque(false);
        loc.setAlignmentX(LEFT_ALIGNMENT);
        txtTimKiem.setName("timDichVu");
        txtTimKiem.setFont(font(13));
        txtTimKiem.putClientProperty("JTextField.placeholderText", "Tìm theo mã hoặc tên dịch vụ...");
        txtTimKiem.putClientProperty("JTextField.leadingIcon", new LineIcon(LineIcon.Type.SEARCH, MUTED, 15));
        txtTimKiem.setPreferredSize(new Dimension(240, 38));
        loc.add(txtTimKiem, BorderLayout.CENTER);

        // Thứ tự theo thiết kế: ô tìm kiếm -> Tất cả danh mục -> Tất cả trạng thái -> Xóa lọc.
        JPanel phai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        phai.setOpaque(false);
        cboDanhMuc.setName("locDanhMuc");
        cboDanhMuc.setFont(font(13));
        cboDanhMuc.setPreferredSize(new Dimension(210, 38));
        cboDanhMuc.setToolTipText("Lọc theo danh mục; mỗi danh mục gắn một mức thuế GTGT (KCT / 5% / 10%).");
        cboTrangThai.setName("locTrangThai");
        cboTrangThai.setFont(font(13));
        cboTrangThai.setPreferredSize(new Dimension(180, 38));
        cboTrangThai.setSelectedIndex(tabDangChon.ordinal()); // mặc định "Đang cung cấp" như tab
        btnXoaLoc.setName("xoaLocDichVu");
        btnXoaLoc.setToolTipText("Xóa từ khóa, đưa bộ lọc về mặc định và tải lại (F5 chỉ tải lại).");
        btnXoaLoc.setPreferredSize(new Dimension(90, 38));
        phai.add(cboDanhMuc);
        phai.add(cboTrangThai);
        phai.add(btnXoaLoc);
        loc.add(phai, BorderLayout.EAST);
        return loc;
    }

    /**
     * Dựng dòng tóm tắt số dịch vụ.
     */
    private JPanel taoDongTomTat() {
        JPanel dong = new JPanel(new BorderLayout());
        dong.setOpaque(false);
        dong.setAlignmentX(LEFT_ALIGNMENT);
        lblKetQua.setName("ketQuaDichVu");
        lblKetQua.setFont(font(12));
        lblKetQua.setForeground(MUTED);
        lblGhiChuGia.setFont(font(12));
        lblGhiChuGia.setForeground(MUTED);
        dong.add(lblKetQua, BorderLayout.WEST);
        dong.add(lblGhiChuGia, BorderLayout.EAST);
        return dong;
    }

    /**
     * Dựng bảng danh sách dịch vụ.
     */
    private JScrollPane taoBang() {
        tblDichVu.setName("danhSachDichVu");
        tblDichVu.setFont(font(13));
        tblDichVu.setRowHeight(45);
        tblDichVu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblDichVu.setSelectionBackground(TEAL_LIGHT);
        tblDichVu.setSelectionForeground(TEXT);
        tblDichVu.setGridColor(BORDER);
        tblDichVu.setShowVerticalLines(false);
        tblDichVu.setIntercellSpacing(new Dimension(0, 1));
        tblDichVu.setFillsViewportHeight(true);
        tblDichVu.getTableHeader().setReorderingAllowed(false);
        tblDichVu.getTableHeader().setPreferredSize(new Dimension(0, 40));
        tblDichVu.getTableHeader().setDefaultRenderer(new HeaderRenderer());

        // Ô thường: chữ có lề trái; đơn giá định dạng tiền, thời lượng thêm "phút".
        DefaultTableCellRenderer thuong = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                    boolean focus, int row, int column) {
                Object hienThi = switch (table.convertColumnIndexToModel(column)) {
                    case COT_DON_GIA ->
                        value instanceof BigDecimal gia ? dinhDangTien(gia) : value;
                    case COT_THOI_LUONG ->
                        value == null ? null : value + " phút";
                    default ->
                        value;
                };
                super.getTableCellRendererComponent(table, hienThi, selected, false, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 12));
                setToolTipText(hienThi == null ? null : hienThi.toString());
                return this;
            }
        };
        tblDichVu.setDefaultRenderer(Object.class, thuong);
        tblDichVu.getColumnModel().getColumn(COT_TRANG_THAI).setCellRenderer(new BadgeRenderer());
        tblDichVu.getColumnModel().getColumn(COT_THAO_TAC).setCellRenderer(new ThaoTacRenderer());
        int[] widths = {80, 220, 170, 95, 115, 85, 140, 130, 200};
        for (int i = 0; i < widths.length; i++) {
            tblDichVu.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        JScrollPane scroll = new JScrollPane(tblDichVu);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.getViewport().setBackground(SURFACE);
        return scroll;
    }

    /**
     * Dựng thanh phân trang.
     */
    private JPanel taoThanhPhanTrang() {
        JPanel dong = new JPanel(new BorderLayout());
        dong.setOpaque(false);
        dong.setBorder(new EmptyBorder(4, 0, 0, 0));
        lblPhanTrang.setName("phanTrangDichVu");
        lblPhanTrang.setFont(font(12));
        lblPhanTrang.setForeground(MUTED);
        dong.add(lblPhanTrang, BorderLayout.WEST);
        pnlSoTrang.setName("soTrangDichVu");
        pnlSoTrang.setOpaque(false);
        dong.add(pnlSoTrang, BorderLayout.EAST);
        return dong;
    }

    /**
     * Dựng khung chi tiết, ẩn khi chưa chọn dòng.
     */
    private JPanel taoChiTiet() {
        pnlChiTiet.setName("khungChiTietDichVu");
        pnlChiTiet.setBorder(new EmptyBorder(16, 20, 16, 20));
        lblChiTiet.setName("chiTietDichVu");
        lblChiTiet.setFont(font(13));
        lblChiTiet.setForeground(TEXT);
        pnlChiTiet.add(lblChiTiet, BorderLayout.CENTER);
        pnlChiTiet.setVisible(false);
        return pnlChiTiet;
    }

    /**
     * Gắn các sự kiện cho ô tìm, bộ lọc và bảng.
     */
    private void ganSuKien() {
        txtTimKiem.addActionListener(e -> lamMoiDuLieu()); // Enter: tìm ngay
        hoanTimKiem.setRepeats(false);
        txtTimKiem.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                hoanTimKiemNeuDuoc();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                hoanTimKiemNeuDuoc();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                hoanTimKiemNeuDuoc();
            }
        });
        // Đổi danh mục phải hỏi lại DB (lọc ở câu SQL); đổi trạng thái chỉ cần lọc lại trên máy.
        cboDanhMuc.addActionListener(e -> {
            if (!dangDatLaiBoLoc) {
                lamMoiDuLieu();
            }
        });
        cboTrangThai.addActionListener(e -> {
            if (!dangDongBoTrangThai && cboTrangThai.getSelectedIndex() >= 0) {
                chonTab(Tab.values()[cboTrangThai.getSelectedIndex()]);
            }
        });
        btnXoaLoc.addActionListener(e -> datLaiBoLoc());
        btnThem.addActionListener(e -> moThemDichVu());
        tblDichVu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                hienChiTiet();
            }
        });

        tblDichVu.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
                int row = tblDichVu.rowAtPoint(e.getPoint());
                if (!SwingUtilities.isLeftMouseButton(e) || row < 0) {
                    return;
                }
                tblDichVu.setRowSelectionInterval(row, row);
                String link = linkTaiDiem(e.getPoint());
                if (link != null) {
                    if (e.getClickCount() == 1) {
                        chayThaoTac(link, dichVuDangChon());
                    }
                } else if (e.getClickCount() == 2 && !laCotThaoTac(e.getPoint())) {
                    moCapNhatDichVu(dichVuDangChon());
                }
            }
        });
        // Rê chuột lên link thì đổi con trỏ thành bàn tay cho dễ nhận biết.
        tblDichVu.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(java.awt.event.MouseEvent e) {
                tblDichVu.setCursor(linkTaiDiem(e.getPoint()) != null
                        ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            }
        });
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "lamMoi");
        getActionMap().put("lamMoi", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                lamMoiDuLieu();
            }
        });
    }

    /**
     * Hẹn giờ tìm lại sau khi người dùng ngừng gõ.
     */
    private void hoanTimKiemNeuDuoc() {
        if (!dangDatLaiBoLoc) {
            hoanTimKiem.restart();
        }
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
     * Tải lại danh sách dịch vụ theo bộ lọc hiện tại.
     */
    /** Chưa nhập từ khóa: bảng trống, chỉ hiện hướng dẫn tra cứu. */
    static final String CHUA_TRA_CUU = "Nhập mã hoặc tên dịch vụ để tra cứu.";
    private boolean chuaTraCuu = true;

    public void lamMoiDuLieu() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::lamMoiDuLieu);
            return;
        }
        hoanTimKiem.stop();
        if (worker != null) {
            worker.cancel(true); // bỏ kết quả của lần tìm trước nếu chưa xong
        }
        String tuKhoa = txtTimKiem.getText().trim();
        if (tuKhoa.isEmpty()) { // chỉ hiện danh sách khi đã nhập từ khóa tra cứu, không tải cả danh mục
            worker = null;
            chuaTraCuu = true;
            tatCa = List.of();
            trang = 0;
            hienThiTrang();
            datDangTai(false);
            return;
        }
        chuaTraCuu = false;
        MucThue mucThue = GIA_TRI_DANH_MUC[Math.max(0, cboDanhMuc.getSelectedIndex())];
        datDangTai(true);
        lblKetQua.setForeground(MUTED);
        lblKetQua.setText("Đang tải danh mục dịch vụ...");
        worker = new SwingWorker<>() {
            @Override
            protected List<DichVu> doInBackground() {
                // trangThai = null: lấy mọi trạng thái để đếm số trên cả 3 tab.
                return List.copyOf(timDichVu.tim(tuKhoa, null, mucThue));
            }

            @Override
            protected void done() {
                if (this != worker || isCancelled()) {
                    return;
                }
                try {
                    tatCa = get();
                    trang = 0;
                    hienThiTrang();
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    tatCa = List.of();
                    hienThiTrang();
                    lblKetQua.setForeground(DO);
                    lblKetQua.setText(cause instanceof BusinessException ? cause.getMessage()
                            : "Không thể tải danh mục dịch vụ. Vui lòng thử lại.");
                    LOG.log(Level.WARNING, "Không thể tra cứu dịch vụ", cause);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    lblKetQua.setText("Đã dừng tải danh mục dịch vụ.");
                } finally {
                    worker = null;
                    datDangTai(false);
                }
            }
        };
        worker.execute();
    }

    /**
     * Chia danh sách theo tab, cắt đúng trang rồi đưa lên bảng.
     */
    private void hienThiTrang() {
        List<DichVu> theoTab = locTheoTab(tabDangChon);
        int soTrang = Math.max(1, (theoTab.size() + SO_DONG_MOI_TRANG - 1) / SO_DONG_MOI_TRANG);
        trang = Math.min(trang, soTrang - 1);
        int tu = trang * SO_DONG_MOI_TRANG;
        int den = Math.min(theoTab.size(), tu + SO_DONG_MOI_TRANG);

        tblDichVu.clearSelection();
        modelDichVu.setRowCount(0);
        trangHienTai = theoTab.subList(tu, den);
        for (DichVu dv : trangHienTai) {
            modelDichVu.addRow(new Object[]{dv.getMaDV(), dv.getTenDV(), dv.getLoaiDichVu().getTenLoaiDV(),
                dv.getThoiLuong(), dv.getDonGia(), tenMucThue(dv.getLoaiDichVu().getMucThueGTGT()), hinhThuc(dv),
                dv.isTrangThai() ? "Đang cung cấp" : "Ngừng cung cấp",
                dv.isTrangThai() ? "Sửa · Ngừng cung cấp" : "Mở lại cung cấp"}); // chữ để đọc/test; ô vẽ bằng link
        }
        veTab();

        lblKetQua.setForeground(MUTED);
        lblKetQua.setText(theoTab.isEmpty() ? (chuaTraCuu ? CHUA_TRA_CUU : "Không tìm thấy dịch vụ phù hợp.")
                : theoTab.size() + " dịch vụ · Bảng giá tháng "
                + LocalDate.now().format(DateTimeFormatter.ofPattern("MM/yyyy")));
        lblPhanTrang.setText(theoTab.isEmpty() ? " "
                : "Hiển thị " + (tu + 1) + "–" + den + " trong tổng số " + theoTab.size() + " dịch vụ");
        veSoTrang(soTrang);
    }

    /**
     * Lọc danh sách dịch vụ theo tab.
     */
    private List<DichVu> locTheoTab(Tab tab) {
        List<DichVu> ketQua = new ArrayList<>();
        for (DichVu dv : tatCa) {
            if (tab.khop(dv)) {
                ketQua.add(dv);
            }
        }
        return ketQua;
    }

    // ===================== Tab, phân trang, bộ lọc =====================
    /**
     * Chọn tab: về trang 1 và lọc lại, không gọi DB.
     */
    private void chonTab(Tab tab) {
        datTab(tab);
        trang = 0;
        hienThiTrang();
    }

    /**
     * Đổi tab đang chọn và đồng bộ ô trạng thái.
     */
    private void datTab(Tab tab) {
        tabDangChon = tab;
        dangDongBoTrangThai = true;
        try {
            cboTrangThai.setSelectedIndex(tab.ordinal());
        } finally {
            dangDongBoTrangThai = false;
        }
    }

    /**
     * Cập nhật chữ, số đếm và kiểu của ba tab.
     */
    private void veTab() {
        for (Tab tab : Tab.values()) {
            JButton btn = btnTab[tab.ordinal()];
            if (btn == null) {
                return; // đang dựng giao diện, tab chưa tạo xong
            }
            boolean chon = tab == tabDangChon;
            btn.setText(tab.ten + " (" + locTheoTab(tab).size() + ")");
            btn.setFont(chon ? bold(13) : font(13));
            btn.setForeground(chon ? TEAL : MUTED);
            // Tab chọn: gạch chân 2px teal; tab khác: chừa chỗ để chữ không bị nhảy.
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 2, 0, chon ? TEAL : new Color(0, 0, 0, 0)),
                    new EmptyBorder(8, 2, 8, 2)));
        }
    }

    /**
     * Vẽ lại nhóm nút trang và chữ số dòng mỗi trang.
     */
    private void veSoTrang(int soTrang) {
        pnlSoTrang.removeAll();
        JLabel soDong = new JLabel(SO_DONG_MOI_TRANG + " dòng / trang");
        soDong.setFont(font(12));
        soDong.setForeground(MUTED);
        pnlSoTrang.add(soDong);
        pnlSoTrang.add(nutTrang("‹", "trangTruoc", trang > 0, () -> denTrang(trang - 1), false));
        for (int i = 0; i < soTrang; i++) {
            int so = i;
            pnlSoTrang.add(nutTrang(String.valueOf(i + 1), "trang" + (i + 1), true, () -> denTrang(so), i == trang));
        }
        pnlSoTrang.add(nutTrang("›", "trangSau", trang < soTrang - 1, () -> denTrang(trang + 1), false));
        pnlSoTrang.revalidate();
        pnlSoTrang.repaint();
    }

    /**
     * Tạo một nút số trang.
     */
    private JButton nutTrang(String chu, String ten, boolean bat, Runnable hanhDong, boolean dangChon) {
        JButton btn = PnlTongQuanQuanLy.button(chu, null, dangChon);
        btn.setName(ten);
        btn.setEnabled(bat);
        btn.setPreferredSize(new Dimension(34, 34));
        btn.setMargin(new Insets(0, 0, 0, 0));
        btn.addActionListener(e -> hanhDong.run());
        return btn;
    }

    /**
     * Chuyển đến trang chỉ định.
     */
    private void denTrang(int trangMoi) {
        trang = trangMoi;
        hienThiTrang();
    }

    /**
     * Xóa bộ lọc và tải lại danh sách.
     */
    private void datLaiBoLoc() {
        dangDatLaiBoLoc = true;
        try {
            txtTimKiem.setText("");
            cboDanhMuc.setSelectedIndex(0);
            datTab(Tab.DANG_CUNG_CAP);
        } finally {
            dangDatLaiBoLoc = false;
        }
        lamMoiDuLieu();
    }

    /**
     * Bật hoặc tắt nút và cột thao tác khi đang tải.
     */
    private void datDangTai(boolean dangTai) {
        btnXoaLoc.setEnabled(!dangTai);
        // Ẩn/hiện theo vai trò mỗi lần tải, phòng trường hợp đổi tài khoản mà panel vẫn giữ.
        btnThem.setVisible(laQuanLy());
        tblDichVu.setToolTipText(laQuanLy() ? "Nhấn đúp hoặc bấm \"Sửa\" để chỉnh sửa dịch vụ đang cung cấp." : null);
        hienCotThaoTac(laQuanLy());
    }

    /**
     * Hiện hoặc ẩn cột thao tác.
     */
    private void hienCotThaoTac(boolean hien) {
        javax.swing.table.TableColumn cot = tblDichVu.getColumnModel().getColumn(COT_THAO_TAC);
        if (hien) {
            cot.setMaxWidth(Integer.MAX_VALUE); // nới giới hạn trên trước rồi mới đặt giới hạn dưới
            cot.setMinWidth(230);
            cot.setPreferredWidth(240);
        } else {
            cot.setMinWidth(0);
            cot.setMaxWidth(0);
            cot.setPreferredWidth(0);
        }
    }

    /**
     * Kiểm tra người dùng hiện tại là quản lý.
     */
    private static boolean laQuanLy() {
        TaiKhoan actor = SessionManager.getInstance().getCurrentUser();
        return actor != null && actor.getVaiTro() == VaiTro.QUANLY;
    }

    /**
     * Mở trang thêm dịch vụ mới.
     */
    private void moThemDichVu() {
        if (!laQuanLy()) {
            lblKetQua.setText("Chỉ Quản lý được thêm dịch vụ.");
            return;
        }
        new DlgDichVu(SwingUtilities.getWindowAncestor(this), this::daThemDichVu).setVisible(true);
    }

    /**
     * Xử lý sau khi thêm dịch vụ thành công.
     */
    void daThemDichVu(DichVu dv) {
        hienDichVuVuaLuu(dv);
        thongBao("Thêm dịch vụ thành công: " + dv.getMaDV() + " – " + dv.getTenDV());
    }

    /**
     * Về tab đang cung cấp và tìm dịch vụ vừa lưu.
     */
    private void hienDichVuVuaLuu(DichVu dv) {
        dangDatLaiBoLoc = true; // chặn tải thừa do đổi ô tìm kiếm + combobox
        try {
            txtTimKiem.setText(dv.getMaDV());
            cboDanhMuc.setSelectedIndex(0);
            datTab(Tab.DANG_CUNG_CAP);
        } finally {
            dangDatLaiBoLoc = false;
        }
        lamMoiDuLieu();
    }

    /**
     * Mở trang chỉnh sửa dịch vụ.
     */
    void moCapNhatDichVu(DichVu dv) {
        if (dv == null || !laQuanLy()) {
            return;
        }
        if (!dv.isTrangThai()) {
            lblKetQua.setForeground(DO);
            lblKetQua.setText("Dịch vụ " + dv.getMaDV() + " đã ngừng cung cấp, không chỉnh sửa được."
                    + " Mở lại cung cấp trước nếu cần sửa.");
            return;
        }
        trangCapNhat = new PnlCapNhatDichVu(dv, capNhatDichVu, this::daCapNhatDichVu, this::dongTrangCapNhat);
        add(trangCapNhat, THE_CAP_NHAT);
        the.show(this, THE_CAP_NHAT);
    }

    /**
     * Đóng trang chỉnh sửa, về danh sách và giữ nguyên bộ lọc.
     */
    void dongTrangCapNhat() {
        if (trangCapNhat != null) {
            remove(trangCapNhat);
            trangCapNhat = null;
        }
        the.show(this, THE_DANH_SACH);
        revalidate();
        repaint();
    }

    /**
     * Xử lý sau khi cập nhật dịch vụ thành công.
     */
    void daCapNhatDichVu(DichVu dv) {
        dongTrangCapNhat();
        hienDichVuVuaLuu(dv);
        thongBao("Cập nhật dịch vụ thành công: " + dv.getMaDV() + " – " + dv.getTenDV());
    }

    /**
     * Lấy trang chỉnh sửa đang mở, null nếu đang ở danh sách.
     */
    PnlCapNhatDichVu trangCapNhat() {
        return trangCapNhat;
    }

    static final String LINK_SUA = "linkSua";
    static final String LINK_NGUNG = "linkNgung";
    static final String LINK_MO_LAI = "linkMoLai";

    /**
     * Kiểm tra điểm bấm có nằm ở cột thao tác.
     */
    private boolean laCotThaoTac(Point diem) {
        int cot = tblDichVu.columnAtPoint(diem);
        return cot >= 0 && tblDichVu.convertColumnIndexToModel(cot) == COT_THAO_TAC;
    }

    /**
     * Tìm liên kết thao tác nằm dưới con trỏ, null nếu không có.
     */
    String linkTaiDiem(Point diem) {
        int row = tblDichVu.rowAtPoint(diem);
        int cot = tblDichVu.columnAtPoint(diem);
        if (row < 0 || cot < 0 || tblDichVu.convertColumnIndexToModel(cot) != COT_THAO_TAC || !laQuanLy()) {
            return null;
        }
        Rectangle o = tblDichVu.getCellRect(row, cot, false);
        Component ve = tblDichVu.prepareRenderer(tblDichVu.getCellRenderer(row, cot), row, cot);
        ve.setBounds(0, 0, o.width, o.height);
        ve.doLayout();
        Component con = SwingUtilities.getDeepestComponentAt(ve, diem.x - o.x, diem.y - o.y);
        String ten = con == null ? null : con.getName();
        return LINK_SUA.equals(ten) || LINK_NGUNG.equals(ten) || LINK_MO_LAI.equals(ten) ? ten : null;
    }

    /**
     * Chạy thao tác của liên kết vừa bấm trên dịch vụ.
     */
    void chayThaoTac(String link, DichVu dv) {
        if (dv == null || !laQuanLy()) {
            return;
        }
        switch (link) {
            case LINK_SUA ->
                moCapNhatDichVu(dv);
            case LINK_NGUNG -> {
                if (xacNhan("Ngừng cung cấp dịch vụ",
                        "Ngừng cung cấp " + dv.getMaDV() + " – " + dv.getTenDV() + "?\n\n"
                        + "Dịch vụ sẽ không còn hiển thị khi Nha sĩ chỉ định điều trị cho lượt khám mới.\n"
                        + "Các phiếu khám/hóa đơn cũ không bị ảnh hưởng.", "Ngừng cung cấp")) {
                    doiTrangThai(dv, ngungCungCap, "Đã ngừng cung cấp dịch vụ " + dv.getMaDV() + " – " + dv.getTenDV() + ".");
                }
            }
            case LINK_MO_LAI -> {
                if (xacNhan("Mở lại cung cấp dịch vụ",
                        "Mở lại cung cấp " + dv.getMaDV() + " – " + dv.getTenDV() + "?\n\n"
                        + "Dịch vụ sẽ hiển thị lại khi đặt lịch hẹn và khi Nha sĩ chỉ định điều trị.",
                        "Mở lại cung cấp")) {
                    doiTrangThai(dv, moLaiCungCap, "Đã mở lại cung cấp dịch vụ " + dv.getMaDV() + " – " + dv.getTenDV() + ".");
                }
            }
            default -> {
                // link lạ: không làm gì
            }
        }
    }

    /**
     * Đổi trạng thái cung cấp của dịch vụ sau khi xác nhận.
     */
    private void doiTrangThai(DichVu dv, DoiTrangThai hanhDong, String thongBaoThanhCong) {
        datDangTai(true);
        lblKetQua.setForeground(MUTED);
        lblKetQua.setText("Đang cập nhật trạng thái dịch vụ " + dv.getMaDV() + "...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return hanhDong.thucHien(dv.getMaDV());
            }

            @Override
            protected void done() {
                datDangTai(false);
                try {
                    if (Boolean.TRUE.equals(get())) {
                        lamMoiDuLieu();
                        thongBao(thongBaoThanhCong);
                    } else {
                        // false: không dòng nào đổi (vd người khác vừa đổi trạng thái) -> tải lại cho đúng.
                        lamMoiDuLieu();
                        baoLoi("Trạng thái dịch vụ " + dv.getMaDV() + " đã thay đổi. Danh sách được tải lại.");
                    }
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    lamMoiDuLieu();
                    if (cause instanceof BusinessException) {
                        baoLoi(cause.getMessage());
                    } else {
                        LOG.log(Level.WARNING, "Không thể đổi trạng thái dịch vụ", cause);
                        baoLoi("Không thể cập nhật trạng thái dịch vụ. Vui lòng thử lại.");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Hiện hộp xác nhận hai nút; tách ra để test thay được.
     */
    boolean xacNhan(String tieuDe, String noiDung, String nutDongY) {
        Object[] nut = {nutDongY, "Hủy"};
        return JOptionPane.showOptionDialog(this, noiDung, tieuDe, JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE, null, nut, nut[1]) == 0; // mặc định chọn "Hủy" cho an toàn
    }

    /**
     * Hiện thông báo thành công; tách ra để test thay được.
     */
    void thongBao(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Thành công", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Hiện thông báo lỗi; tách ra để test thay được.
     */
    void baoLoi(String noiDung) {
        JOptionPane.showMessageDialog(this, noiDung, "Không thực hiện được", JOptionPane.WARNING_MESSAGE);
    }

    // ===================== Chi tiết dòng chọn =====================
    /**
     * Lấy dịch vụ đang chọn trên bảng, null nếu chưa chọn.
     */
    DichVu dichVuDangChon() {
        int row = tblDichVu.getSelectedRow();
        return row < 0 ? null : trangHienTai.get(tblDichVu.convertRowIndexToModel(row));
    }

    /**
     * Hiện chi tiết dịch vụ đang chọn, ẩn khung khi bỏ chọn.
     */
    private void hienChiTiet() {
        DichVu dv = dichVuDangChon();
        pnlChiTiet.setVisible(dv != null);
        if (dv != null) {
            lblChiTiet.setText("<html><b>" + html(dv.getTenDV()) + " · " + html(dv.getMaDV()) + "</b> · " + html(hinhThuc(dv)) + "<br>"
                    + (dv.isNhieuBuoi() ? "Điều trị nhiều buổi: lộ trình được lập khi khám."
                    : "Thực hiện trong một buổi.") + "</html>");
        }
        revalidate();
        repaint();
    }

    /**
     * Lấy hình thức dịch vụ: theo răng và/hoặc nhiều buổi.
     */
    static String hinhThuc(DichVu dv) {
        String rang = dv.isTheoRang() ? "Theo răng" : "";
        return rang.isEmpty() ? (dv.isNhieuBuoi() ? "Nhiều buổi" : "1 buổi")
                : dv.isNhieuBuoi() ? rang + " · Nhiều buổi" : rang;
    }

    // ===================== Hiển thị dữ liệu =====================
    /**
     * Lấy tên hiển thị của mức thuế; 0% hiện là KCT.
     */
    static String tenMucThue(MucThue mucThue) {
        return switch (mucThue) {
            case THUE_0 ->
                "KCT";
            case THUE_5 ->
                "5%";
            case THUE_10 ->
                "10%";
        };
    }

    /**
     * Định dạng số tiền kèm ký hiệu ₫.
     */
    static String dinhDangTien(BigDecimal soTien) {
        DecimalFormat format = new DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(Locale.of("vi", "VN")));
        return format.format(soTien) + " ₫";
    }

    /**
     * Thoát ký tự đặc biệt của HTML.
     */
    private static String html(String text) {
        return text == null ? "—" : text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Vẽ tiêu đề cột: chữ in hoa nhỏ, màu xám.
     */
    private static final class HeaderRenderer extends DefaultTableCellRenderer {

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(bold(11));
            setForeground(MUTED);
            setBackground(NEN_HEADER);
            setOpaque(true);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(0, 12, 0, 12)));
            return this;
        }
    }

    /**
     * Vẽ ô thao tác với các liên kết sửa, ngừng, mở lại.
     */
    private final class ThaoTacRenderer extends JPanel implements TableCellRenderer {

        private final JLabel lblSua = new JLabel("Sửa");
        private final JLabel lblDoi = new JLabel();

        /**
         * Tạo ô thao tác.
         */
        ThaoTacRenderer() {
            super(new FlowLayout(FlowLayout.LEFT, 8, 7));
            lblSua.setName(LINK_SUA);
            lblSua.setFont(bold(12));
            lblDoi.setFont(bold(12));
            lblDoi.setForeground(TEAL);
            for (JLabel nut : new JLabel[]{lblSua, lblDoi}) {
                nut.setOpaque(true);
                nut.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            }
            add(lblSua);
            add(lblDoi);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {
            DichVu dv = row < trangHienTai.size() ? trangHienTai.get(table.convertRowIndexToModel(row)) : null;
            boolean dang = dv != null && dv.isTrangThai();
            lblSua.setForeground(dang ? TEAL : MUTED);
            lblSua.setBackground(dang ? TEAL_LIGHT : XAM_NHAT);
            lblSua.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(dang ? TEAL : BORDER), new EmptyBorder(6, 10, 6, 10)));
            lblDoi.setText(dang ? "Ngừng cung cấp" : "Mở lại cung cấp");
            Color mauThaoTac = dang ? new Color(0xB42318) : TEAL;
            lblDoi.setForeground(mauThaoTac);
            lblDoi.setBackground(dang ? new Color(0xFEE4E2) : TEAL_LIGHT);
            lblDoi.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(mauThaoTac), new EmptyBorder(6, 10, 6, 10)));
            lblDoi.setName(dang ? LINK_NGUNG : LINK_MO_LAI);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }

    /**
     * Vẽ ô trạng thái dạng nhãn bo tròn.
     */
    private static final class BadgeRenderer extends JPanel implements TableCellRenderer {

        private final JLabel badge = new JLabel() {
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

        /**
         * Tạo ô trạng thái.
         */
        BadgeRenderer() {
            super(new FlowLayout(FlowLayout.LEFT, 12, 11));
            badge.setFont(bold(11));
            badge.setBorder(new EmptyBorder(3, 8, 3, 8));
            add(badge);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                boolean focus, int row, int column) {
            boolean dang = "Đang cung cấp".equals(value);
            badge.setText(value == null ? "" : value.toString());
            badge.setBackground(dang ? XANH_NHAT : XAM_NHAT);
            badge.setForeground(dang ? GREEN : MUTED);
            setBackground(selected ? table.getSelectionBackground() : table.getBackground());
            return this;
        }
    }
}
