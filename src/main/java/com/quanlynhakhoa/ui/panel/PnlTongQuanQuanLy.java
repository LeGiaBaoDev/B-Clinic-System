package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.geom.RoundRectangle2D;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToggleButton;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;

import com.quanlynhakhoa.dao.TongQuanQuanLyDAO;
import com.quanlynhakhoa.dao.TongQuanQuanLyDAO.DoanhThuNgay;
import com.quanlynhakhoa.dao.TongQuanQuanLyDAO.LichHenTrongNgay;
import com.quanlynhakhoa.dao.TongQuanQuanLyDAO.NhaSiHienTai;
import com.quanlynhakhoa.dao.TongQuanQuanLyDAO.TongQuanQuanLy;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.exception.BusinessException;
import com.quanlynhakhoa.ui.component.FitLabel;
import com.quanlynhakhoa.ui.component.LineIcon;
import com.quanlynhakhoa.ui.component.SurfacePanel;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.GREEN;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_DARK;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import static com.quanlynhakhoa.ui.panel.PnlQuanLy.label;

/**
 * Trang tổng quan của quản lý: số liệu, lịch hẹn, doanh thu và nha sĩ.
 */
public class PnlTongQuanQuanLy extends JPanel {

    private static final Logger LOG = Logger.getLogger(PnlTongQuanQuanLy.class.getName());
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private final Consumer<String> dieuHuong;
    private final String tenQuanLy;
    private final Function<LocalDate, TongQuanQuanLy> taiDuLieu;
    private LocalDate ngayDangTai;
    private final JButton btnTaiLai = button("Làm mới", null, false);
    private final javax.swing.Timer tuLamMoi = new javax.swing.Timer(60_000, e -> lamMoiDuLieu());
    private SwingWorker<TongQuanQuanLy, Void> worker;
    private Consumer<TrangThaiTai> langNghe = state -> {
    };
    private TongQuanQuanLy duLieu;
    private final JLabel[] lblSoLieu = new JLabel[4], lblGhiChu = new JLabel[4];
    private final JLabel lblLoiChao = label("", bold(24), TEXT), lblNgay = label("", font(12), MUTED);
    private final JLabel lblCaLichHen = label("Đang tải lịch hẹn...", font(12), MUTED);
    private final JLabel lblLichTiep = label("Đang tải dữ liệu...", font(11), MUTED);
    private final JLabel lblTongBayNgay = new FitLabel("—", bold(27), 20);
    private final JLabel lblKyBieuDo = label("Doanh thu đã thu · 7 ngày gần nhất", bold(15), TEXT);
    private final JLabel lblTangTruong = label(" — ", bold(10), MUTED);
    private final JLabel lblTieuDeNhaSi = label("Trạng thái nha sĩ", bold(15), TEXT);
    private final JLabel lblGhiChuNhaSi = label("Đang tải dữ liệu...", font(11), TEAL);
    private final JPanel pnlNhaSi = new JPanel();
    private final BieuDoDoanhThu bieuDo = new BieuDoDoanhThu();
    private List<LichHenTrongNgay> lichHen = List.of();
    private String maLichTiep;
    private DefaultTableModel modelLichHen;
    private JTable tblLichHen;
    private TableRowSorter<DefaultTableModel> sorter;
    private Boolean compactMode;
    private String tuKhoa = "";
    private String locTrangThai = "Hoàn tất"; // null = tất cả

    /**
     * Dựng tổng quan với nguồn dữ liệu mặc định.
     */
    public PnlTongQuanQuanLy(String tenQuanLy, Consumer<String> dieuHuong) {
        this(tenQuanLy, dieuHuong, ngay -> new TongQuanQuanLyDAO().layTongQuanQuanLy(ngay));
    }

    /**
     * Dựng tổng quan với nguồn dữ liệu cho trước.
     */
    public PnlTongQuanQuanLy(String tenQuanLy, Consumer<String> dieuHuong, Supplier<TongQuanQuanLy> taiDuLieu) {
        this(tenQuanLy, dieuHuong, ngay -> taiDuLieu.get());
    }

    /**
     * Dựng tổng quan, tải số liệu theo ngày bằng hàm cho trước.
     */
    public PnlTongQuanQuanLy(String tenQuanLy, Consumer<String> dieuHuong,
            Function<LocalDate, TongQuanQuanLy> taiDuLieu) {
        super(new GridBagLayout());
        this.dieuHuong = dieuHuong;
        this.tenQuanLy = tenQuanLy;
        this.taiDuLieu = java.util.Objects.requireNonNull(taiDuLieu);
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 30, 24));
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = 0;
        g.weightx = 1;
        g.fill = GridBagConstraints.BOTH;
        JPanel greeting = taoLoiChao(tenQuanLy), metrics = taoTheSoLieu();
        g.gridy = 0;
        g.weighty = 0;
        g.insets = new Insets(0, 0, 20, 0);
        add(greeting, g);
        g.gridy = 1;
        add(metrics, g);
        g.gridy = 2;
        g.weighty = 1;
        g.insets = new Insets(0, 0, 0, 0);
        add(taoNoiDung(), g);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                boolean compact = getHeight() < 700;
                if (compactMode != null && compactMode == compact) {
                    return;
                }
                compactMode = compact;
                setBorder(new EmptyBorder(compact ? 18 : 24, 24, compact ? 20 : 30, 24));
                greeting.setPreferredSize(new Dimension(0, compact ? 60 : 64));
                greeting.setMinimumSize(new Dimension(0, compact ? 60 : 64));
                metrics.setPreferredSize(new Dimension(0, compact ? 104 : 124));
                metrics.setMinimumSize(new Dimension(0, compact ? 104 : 124));
                GridBagLayout layout = (GridBagLayout) getLayout();
                for (JPanel panel : new JPanel[]{greeting, metrics}) {
                    GridBagConstraints constraints = layout.getConstraints(panel);
                    constraints.insets = new Insets(0, 0, compact ? 14 : 20, 0);
                    layout.setConstraints(panel, constraints);
                }
                revalidate();
            }
        });
        capNhatLoiChao(LocalDateTime.now(ZONE));
    }

    /**
     * Dựng lời chào và ngày giờ hiện tại.
     */
    private JPanel taoLoiChao(String tenQuanLy) {
        JPanel panel = new JPanel(new BorderLayout(16, 0));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(0, 64));
        JPanel text = new JPanel(new BorderLayout(0, 4));
        text.setOpaque(false);
        text.add(lblLoiChao, BorderLayout.NORTH);
        JPanel dates = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dates.setOpaque(false);
        dates.add(lblNgay);
        btnTaiLai.setName("lamMoiTongQuan");
        btnTaiLai.setToolTipText("Làm mới dữ liệu hôm nay (F5)");
        btnTaiLai.addActionListener(e -> lamMoiDuLieu());
        dates.add(btnTaiLai);
        text.add(dates, BorderLayout.SOUTH);
        lblNgay.setToolTipText("Các chỉ số hôm nay; trạng thái hóa đơn tại lúc tải.");
        panel.add(text, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 9, 5));
        actions.setOpaque(false);
        JButton ca = button("Phân ca làm việc", null, false);
        ca.addActionListener(e -> dieuHuong.accept("Lịch làm việc"));
        JButton baoCao = button("Xem báo cáo", LineIcon.Type.CHART, true);
        baoCao.addActionListener(e -> dieuHuong.accept("Báo cáo"));
        actions.add(ca);
        actions.add(baoCao);
        panel.add(actions, BorderLayout.EAST);
        return panel;
    }

    /**
     * Dựng hàng thẻ số liệu.
     */
    private JPanel taoTheSoLieu() {
        JPanel metrics = new JPanel(new GridLayout(1, 4, 16, 0));
        metrics.setOpaque(false);
        metrics.setPreferredSize(new Dimension(0, 124));
        metrics.add(the(0, "Lịch hẹn hôm nay", LineIcon.Type.CALENDAR));
        metrics.add(the(1, "Doanh thu", LineIcon.Type.CHART));
        metrics.add(the(2, "Hóa đơn đã thanh toán", LineIcon.Type.CHECK));
        metrics.add(the(3, "Hóa đơn chưa thanh toán", LineIcon.Type.INVOICE));
        return metrics;
    }

    /**
     * Tạo một thẻ số liệu.
     */
    private JPanel the(int index, String title, LineIcon.Type icon) {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 6));
        card.setBorder(new EmptyBorder(16, 16, 15, 16));
        JPanel header = new JPanel(new BorderLayout(8, 0));
        header.setOpaque(false);
        header.add(label(title, font(12), MUTED), BorderLayout.CENTER);
        header.add(new JLabel(new LineIcon(icon, TEAL, 17)), BorderLayout.EAST);
        card.add(header, BorderLayout.NORTH);
        FitLabel number = new FitLabel("—", bold(29), 18);
        number.setForeground(TEXT);
        card.add(number, BorderLayout.CENTER);
        FitLabel subtitle = new FitLabel("Đang tải dữ liệu...", font(11), 9);
        subtitle.setForeground(MUTED);
        lblSoLieu[index] = number;
        lblGhiChu[index] = subtitle;
        subtitle.setPreferredSize(new Dimension(0, 17));
        card.add(subtitle, BorderLayout.SOUTH);
        card.setMinimumSize(new Dimension(0, 98));
        return card;
    }

    /**
     * Ghép lịch hẹn, thao tác nhanh, biểu đồ và nha sĩ.
     */
    private JPanel taoNoiDung() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setOpaque(false);
        JPanel left = new JPanel(new BorderLayout(0, 20));
        left.setOpaque(false);
        left.add(taoLichHen(), BorderLayout.CENTER);
        left.add(taoThaoTacNhanh(), BorderLayout.SOUTH);
        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        GridBagConstraints r = new GridBagConstraints();
        r.gridx = 0;
        r.weightx = 1;
        r.weighty = 0.54;
        r.fill = GridBagConstraints.BOTH;
        r.gridy = 0;
        r.insets = new Insets(0, 0, 20, 0);
        right.add(taoBieuDo(), r);
        r.gridy = 1;
        r.weighty = 0.46;
        r.insets = new Insets(0, 0, 0, 0);
        right.add(taoTrangThaiNhaSi(), r);
        GridBagConstraints g = new GridBagConstraints();
        g.gridy = 0;
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0;
        g.weightx = 0.625;
        g.insets = new Insets(0, 0, 0, 20);
        panel.add(left, g);
        g.gridx = 1;
        g.weightx = 0.375;
        g.insets = new Insets(0, 0, 0, 0);
        panel.add(right, g);
        left.setMinimumSize(new Dimension(0, 0));
        right.setMinimumSize(new Dimension(0, 0));
        return panel;
    }

    /**
     * Dựng thẻ lịch hẹn trong ngày.
     */
    private JPanel taoLichHen() {
        SurfacePanel card = new SurfacePanel(new BorderLayout());
        card.setBorder(new EmptyBorder(19, 20, 16, 20));
        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));
        JLabel title = label("Lịch hẹn trong ngày", bold(16), TEXT);
        title.setAlignmentX(LEFT_ALIGNMENT);
        heading.add(title);
        heading.add(Box.createVerticalStrut(15));
        JPanel sub = new JPanel(new BorderLayout());
        sub.setOpaque(false);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        sub.add(lblCaLichHen, BorderLayout.WEST);
        JButton link = textLink("Xem lịch làm việc →");
        link.addActionListener(e -> dieuHuong.accept("Lịch làm việc"));
        sub.add(link, BorderLayout.EAST);
        heading.add(sub);
        heading.add(Box.createVerticalStrut(10));
        JPanel loc = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        loc.setOpaque(false);
        loc.setAlignmentX(LEFT_ALIGNMENT);
        ButtonGroup nhom = new ButtonGroup();
        for (String ten : new String[]{"Tất cả", "Đã đặt", "Đã đến", "Hoàn tất", "Đã hủy"}) {
            JToggleButton chip = new JToggleButton(ten, ten.equals(locTrangThai));
            chip.setFont(bold(11));
            chip.setFocusPainted(false);
            chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            chip.putClientProperty("JButton.arc", 999);
            chip.putClientProperty("JComponent.minimumWidth", 76);
            chip.putClientProperty("JComponent.minimumHeight", 28);
            chip.addActionListener(e -> {
                locTrangThai = ten.equals("Tất cả") ? null : ten;
                apDungBoLoc();
            });
            nhom.add(chip);
            loc.add(chip);
        }
        heading.add(loc);
        heading.add(Box.createVerticalStrut(12));
        card.add(heading, BorderLayout.NORTH);

        DefaultTableModel model = new DefaultTableModel(new Object[0][4], new String[]{"GIỜ HẸN", "BỆNH NHÂN", "BÁC SĨ", "TRẠNG THÁI"}) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        modelLichHen = model;
        tblLichHen = new JTable(model) {
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);
                if (getRowCount() == 0) {
                    String text = duLieu == null ? "Chưa có dữ liệu lịch hẹn" : "Không có lịch hẹn phù hợp";
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setFont(font(12));
                    g.setColor(MUTED);
                    g.drawString(text, Math.max(10, (getWidth() - g.getFontMetrics().stringWidth(text)) / 2), Math.min(getHeight() - 8, 45));
                    g.dispose();
                }
            }
        };
        tblLichHen.setName("tblLichHen");
        tblLichHen.setFont(font(12));
        tblLichHen.setForeground(TEXT);
        tblLichHen.setBackground(SURFACE);
        tblLichHen.setRowHeight(46);
        tblLichHen.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblLichHen.setSelectionBackground(TEAL_LIGHT);
        tblLichHen.setSelectionForeground(TEXT);
        tblLichHen.setShowVerticalLines(false);
        tblLichHen.setShowHorizontalLines(true);
        tblLichHen.setGridColor(BORDER);
        tblLichHen.setIntercellSpacing(new Dimension(0, 1));
        tblLichHen.setFillsViewportHeight(true);
        tblLichHen.setFocusable(true);
        tblLichHen.setBorder(null);
        tblLichHen.getTableHeader().setReorderingAllowed(false);
        tblLichHen.getTableHeader().setPreferredSize(new Dimension(0, 39));
        tblLichHen.getTableHeader().setBackground(new Color(0xF2F4F7));
        tblLichHen.getTableHeader().setForeground(MUTED);
        tblLichHen.getTableHeader().setFont(bold(10));
        tblLichHen.getTableHeader().setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
                JLabel result = (JLabel) super.getTableCellRendererComponent(table, value, false, false, row, column);
                result.setFont(bold(10));
                result.setForeground(MUTED);
                result.setBackground(new Color(0xF2F4F7));
                result.setBorder(new EmptyBorder(0, 11, 0, 6));
                return result;
            }
        });
        DefaultTableCellRenderer textRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
                JLabel result = (JLabel) super.getTableCellRendererComponent(table, value, selected, false, row, column);
                result.setBorder(new EmptyBorder(0, 11, 0, 6));
                result.setFont(font(12));
                result.setBackground(selected || laLichTiep(table, row) ? TEAL_LIGHT : SURFACE);
                result.setForeground(TEXT);
                return result;
            }
        };
        tblLichHen.setDefaultRenderer(Object.class, textRenderer);
        tblLichHen.getColumnModel().getColumn(3).setCellRenderer(new BadgeRenderer());
        int[] widths = {79, 215, 175, 105};
        for (int i = 0; i < widths.length; i++) {
            tblLichHen.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        tblLichHen.getColumnModel().getColumn(0).setMinWidth(61);
        tblLichHen.getColumnModel().getColumn(3).setMinWidth(85);
        sorter = new TableRowSorter<>(model);
        tblLichHen.setRowSorter(sorter);
        apDungBoLoc();
        JScrollPane scroll = new JScrollPane(tblLichHen);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        scroll.setColumnHeaderView(tblLichHen.getTableHeader());
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getViewport().setBackground(SURFACE);
        scroll.getViewport().addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                int height = Math.max(23, Math.min(47, scroll.getViewport().getHeight() / 5));
                if (tblLichHen.getRowHeight() != height) {
                    tblLichHen.setRowHeight(height);
                }
            }
        });
        card.add(scroll, BorderLayout.CENTER);
        lblLichTiep.setBorder(new EmptyBorder(16, 0, 2, 0));
        card.add(lblLichTiep, BorderLayout.SOUTH);
        card.setMinimumSize(new Dimension(0, 0));
        return card;
    }

    /**
     * Dựng các nút thao tác nhanh.
     */
    private JPanel taoThaoTacNhanh() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        panel.setOpaque(false);
        panel.setPreferredSize(new Dimension(0, 36));
        panel.add(label("Thao tác nhanh", bold(12), TEXT));
        JButton nv = button("Thêm nhân viên", LineIcon.Type.PEOPLE, false);
        nv.addActionListener(e -> dieuHuong.accept("Nhân viên"));
        panel.add(nv);
        JButton dv = button("Thêm dịch vụ", LineIcon.Type.PLUS, false);
        dv.addActionListener(e -> dieuHuong.accept("Dịch vụ"));
        panel.add(dv);
        JButton vc = button("Tạo voucher", LineIcon.Type.VOUCHER, false);
        vc.addActionListener(e -> dieuHuong.accept("Voucher"));
        panel.add(vc);
        return panel;
    }

    /**
     * Dựng thẻ biểu đồ doanh thu.
     */
    private JPanel taoBieuDo() {
        SurfacePanel card = new SurfacePanel(new BorderLayout());
        card.setBorder(new EmptyBorder(16, 16, 10, 16));
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = lblKyBieuDo;
        title.setAlignmentX(LEFT_ALIGNMENT);
        top.add(title);
        top.add(Box.createVerticalStrut(12));
        JPanel value = new JPanel(new BorderLayout());
        value.setOpaque(false);
        value.setAlignmentX(LEFT_ALIGNMENT);
        lblTongBayNgay.setForeground(TEXT);
        value.add(lblTongBayNgay, BorderLayout.CENTER);
        lblTangTruong.setOpaque(true);
        lblTangTruong.setBackground(new Color(0xF1F3F6));
        lblTangTruong.setBorder(new EmptyBorder(3, 5, 3, 5));
        JPanel badge = new JPanel(new GridBagLayout());
        badge.setOpaque(false);
        badge.add(lblTangTruong);
        value.add(badge, BorderLayout.EAST);
        top.add(value);
        top.add(Box.createVerticalStrut(9));
        JLabel unit = label("So với 7 ngày trước · Đơn vị: triệu đồng", font(11), MUTED);
        unit.setAlignmentX(LEFT_ALIGNMENT);
        top.add(unit);
        top.add(Box.createVerticalStrut(7));
        card.add(top, BorderLayout.NORTH);
        card.add(bieuDo, BorderLayout.CENTER);
        card.setMinimumSize(new Dimension(0, 0));
        return card;
    }

    /**
     * Dựng thẻ trạng thái làm việc của nha sĩ.
     */
    private JPanel taoTrangThaiNhaSi() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 16, 12, 16));
        card.add(lblTieuDeNhaSi, BorderLayout.NORTH);
        pnlNhaSi.setOpaque(false);
        pnlNhaSi.setLayout(new BoxLayout(pnlNhaSi, BoxLayout.Y_AXIS));
        pnlNhaSi.add(label("Đang tải danh sách nha sĩ...", font(11), MUTED));
        JScrollPane scroll = new JScrollPane(pnlNhaSi);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(scroll, BorderLayout.CENTER);
        card.add(lblGhiChuNhaSi, BorderLayout.SOUTH);
        card.setMinimumSize(new Dimension(0, 0));
        return card;
    }

    /**
     * Tạo một dòng thông tin nha sĩ.
     */
    private JPanel nhaSi(String name, String desc, String status, int color) {
        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setOpaque(false);
        JPanel top = new JPanel(new BorderLayout(4, 0));
        top.setOpaque(false);
        top.add(label(name, bold(12), TEXT), BorderLayout.WEST);
        Color foreground = color == 1 ? new Color(0xB67B13) : color == 0 ? GREEN : MUTED;
        JLabel badge = label(" " + status + " ", bold(10), foreground);
        badge.setOpaque(true);
        badge.setBackground(color == 1 ? new Color(0xFFF4DD) : color == 0 ? new Color(0xE4F5ED) : new Color(0xF1F3F6));
        badge.setBorder(new EmptyBorder(3, 3, 3, 3));
        top.add(badge, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);
        panel.add(label(desc, font(11), MUTED), BorderLayout.SOUTH);
        return panel;
    }

    /**
     * Trạng thái một lần tải: đang tải, dữ liệu hoặc lỗi.
     */
    public record TrangThaiTai(boolean dangTai, TongQuanQuanLy duLieu, String loi) {

    }

    /**
     * Đăng ký nhận trạng thái mỗi lần tải dữ liệu.
     */
    public void langNgheTaiDuLieu(Consumer<TrangThaiTai> callback) {
        langNghe = java.util.Objects.requireNonNull(callback);
    }

    @Override
    public void addNotify() {
        super.addNotify();
        tuLamMoi.start();
        SwingUtilities.invokeLater(this::lamMoiDuLieu);
    }

    @Override
    public void removeNotify() {
        tuLamMoi.stop();
        if (worker != null) {
            worker.cancel(true);
            worker = null;
        }
        btnTaiLai.setEnabled(true);
        super.removeNotify();
    }

    /**
     * Tải lại số liệu tổng quan ở luồng nền.
     */
    public void lamMoiDuLieu() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::lamMoiDuLieu);
            return;
        }
        LocalDate ngayXem = LocalDate.now(ZONE);
        if (worker != null) {
            if (ngayXem.equals(ngayDangTai)) {
                return;
            }
            worker.cancel(true);
        }
        if (duLieu != null && !duLieu.ngayXem().equals(ngayXem)) {
            duLieu = null;
            lichHen = List.of();
            maLichTiep = null;
            modelLichHen.setRowCount(0);
            for (int i = 0; i < lblSoLieu.length; i++) {
                lblSoLieu[i].setText("—");
                lblGhiChu[i].setText("Đang làm mới dữ liệu hôm nay...");
            }
            lblTongBayNgay.setText("—");
            lblTangTruong.setText(" — ");
            bieuDo.setPoints(List.of());
            pnlNhaSi.removeAll();
            lblTieuDeNhaSi.setText("Đang tải lịch nha sĩ...");
            lblGhiChuNhaSi.setText("Đang làm mới dữ liệu hôm nay...");
            pnlNhaSi.revalidate();
            pnlNhaSi.repaint();
        }
        LocalDate requested = ngayXem;
        ngayDangTai = requested;
        btnTaiLai.setEnabled(false);
        lblCaLichHen.setText("Đang tải " + requested.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")) + "...");
        lblLichTiep.setText("Đang tải dữ liệu...");
        langNghe.accept(new TrangThaiTai(true, duLieu, null));
        worker = new SwingWorker<>() {
            @Override
            protected TongQuanQuanLy doInBackground() {
                return taiDuLieu.apply(requested);
            }

            @Override
            protected void done() {
                if (this != worker || isCancelled()) {
                    return;
                }
                if (!requested.equals(LocalDate.now(ZONE))) {
                    worker = null;
                    lamMoiDuLieu();
                    return;
                }
                try {
                    TongQuanQuanLy data = java.util.Objects.requireNonNull(get(), "DAO trả dữ liệu rỗng.");
                    if (!requested.equals(data.ngayXem())) {
                        throw new IllegalStateException("Ngày dữ liệu không khớp ngày yêu cầu.");
                    }
                    hienThiDuLieu(data);
                    langNghe.accept(new TrangThaiTai(false, data, null));
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (Exception e) {
                    Throwable cause = e.getCause() == null ? e : e.getCause();
                    LOG.log(Level.WARNING, "Không tải được tổng quan quản lý", cause);
                    String message = cause instanceof BusinessException ? cause.getMessage() : "Không tải được dữ liệu. Nhấn F5 để thử lại.";
                    if (duLieu == null) {
                        for (JLabel note : lblGhiChu) {
                            note.setText("Chưa tải được dữ liệu");
                        }
                        lblCaLichHen.setText("Chưa tải được lịch hẹn");
                        lblLichTiep.setText("Nhấn F5 để thử lại.");
                        pnlNhaSi.removeAll();
                        pnlNhaSi.add(label("Chưa tải được danh sách nha sĩ.", font(11), MUTED));
                        pnlNhaSi.revalidate();
                        pnlNhaSi.repaint();
                    }
                    langNghe.accept(new TrangThaiTai(false, duLieu, message));
                } finally {
                    if (this == worker) {
                        worker = null;
                        btnTaiLai.setEnabled(true);
                    }
                }
            }
        };
        worker.execute();
    }

    /**
     * Đổ số liệu tổng quan lên màn hình.
     */
    public void hienThiDuLieu(TongQuanQuanLy data) {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Cập nhật UI phải trên EDT.");
        }
        duLieu = java.util.Objects.requireNonNull(data);
        capNhatLoiChao(data.capNhatLuc());
        lblSoLieu[0].setText(Long.toString(data.tongLichHen()));
        lblGhiChu[0].setText(data.daDat() + " đã đặt · " + data.daDen() + " đã đến · " + data.daHuy() + " đã hủy");
        lblGhiChu[0].setToolTipText("Hoàn tất: " + data.hoanTat());
        lblSoLieu[1].setText(tien(data.daThu()));
        lblGhiChu[1].setText("Hóa đơn đã thanh toán");
        lblSoLieu[2].setText(Long.toString(data.hoaDonDaTra()));
        lblGhiChu[2].setText("Đã thanh toán: " + tien(data.daThu()));
        lblGhiChu[2].setToolTipText("Hóa đơn lập hôm nay; trạng thái thanh toán hiện tại.");
        lblSoLieu[3].setText(Long.toString(data.hoaDonChuaTra()));
        lblGhiChu[3].setText("Còn phải thu: " + tien(data.conPhaiThu()));
        lblSoLieu[3].setToolTipText("Hóa đơn lập hôm nay, chưa trả tại " + data.capNhatLuc().format(DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")));
        lblTongBayNgay.setText(tien(data.thuBayNgay()));
        lblTangTruong.setVisible(true);
        var change = data.tangTruong();
        boolean down = change.isPresent() && change.get().signum() < 0;
        boolean unchanged = change.isEmpty() || change.get().signum() == 0;
        lblTangTruong.setText(change.isEmpty() ? " Chưa có kỳ trước " : " " + (unchanged ? "→ " : down ? "↓ " : "↑ ") + number(change.get().abs(), "0.#") + "% ");
        lblTangTruong.setForeground(unchanged ? MUTED : down ? new Color(0xC94C48) : GREEN);
        lblTangTruong.setBackground(unchanged ? new Color(0xF1F3F6) : down ? new Color(0xFDEDEC) : new Color(0xE5F5ED));
        bieuDo.setPoints(data.bieuDo());
        lblKyBieuDo.setToolTipText("Thực thu từ " + data.ngayXem().minusDays(6).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"))
                + " đến " + data.ngayXem().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        lichHen = data.lichHen();
        LichHenTrongNgay next = lichTiepTheo();
        maLichTiep = next == null ? null : next.maLH();
        modelLichHen.setRowCount(0);
        for (LichHenTrongNgay lh : lichHen) {
            modelLichHen.addRow(new Object[]{lh.ngayGio().format(GIO), lh.benhNhan(), "BS. " + lh.nhaSi(), tenTrangThai(lh.trangThai())});
        }
        boolean homNay = data.ngayXem().equals(data.capNhatLuc().toLocalDate());
        String dateText = data.ngayXem().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        lblCaLichHen.setText(dateText + " · " + data.tongLichHen() + " lịch hẹn");
        lblLichTiep.setText(next == null ? (lichHen.isEmpty() ? "Hôm nay chưa có lịch hẹn." : "Không còn lịch hẹn đang chờ hoặc sắp tới trong ngày.")
                : (next.trangThai() == TrangThaiLichHen.DA_DEN ? "Đang chờ: " : "Tiếp theo: ") + next.benhNhan() + " · " + next.ngayGio().format(GIO));
        lblLichTiep.setToolTipText(lblLichTiep.getText());
        if (!homNay) {
            lblLichTiep.setText("Lịch hẹn ngày " + dateText + " · không hiển thị lượt chờ hiện tại.");
        }
        lblTieuDeNhaSi.setText(homNay ? "Trạng thái nha sĩ · " + data.capNhatLuc().format(GIO)
                : "Lịch nha sĩ · " + dateText);
        pnlNhaSi.removeAll();
        for (NhaSiHienTai ns : data.nhaSi()) {
            boolean busy = ns.benhNhanDangKham() != null;
            String status = busy ? "Đang khám" : ns.nghiPhep() ? "Nghỉ phép" : ns.trongCa() ? "Đang rảnh" : "Ngoài ca";
            String desc = busy ? ns.benhNhanDangKham() + " · bắt đầu " + ns.batDauKham().format(GIO)
                    : ns.lichTiep() != null ? "Tiếp: " + ns.benhNhanTiep() + " · " + ns.lichTiep().format(GIO)
                    : ns.trongCa() ? "Chưa có lịch tiếp theo trong ngày." : "Không có ca làm việc hiện tại.";
            if (!homNay) {
                status = ns.trongCa() && ns.nghiPhep() ? "Có ca / nghỉ" : ns.trongCa() ? "Có phân ca" : ns.nghiPhep() ? "Nghỉ phép" : "Chưa phân ca";
                desc = "Theo lịch phân công; không có dữ liệu bận/rảnh lịch sử.";
            }
            JPanel row = nhaSi("BS. " + ns.hoTen(), desc, status, busy ? 1 : ns.trongCa() && !ns.nghiPhep() ? 0 : 2);
            row.setAlignmentX(LEFT_ALIGNMENT);
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 72));
            row.setPreferredSize(new Dimension(0, 66));
            row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(6, 0, 8, 0)));
            row.setToolTipText(desc);
            pnlNhaSi.add(row);
        }
        if (data.nhaSi().isEmpty()) {
            pnlNhaSi.add(label("Chưa có nha sĩ hoạt động.", font(12), MUTED));
        }
        pnlNhaSi.add(Box.createVerticalGlue());
        long busy = data.nhaSi().stream().filter(ns -> ns.benhNhanDangKham() != null).count();
        lblGhiChuNhaSi.setText(homNay ? data.nhaSi().size() + " nha sĩ hoạt động · " + busy + " đang khám"
                : "Theo lịch phân công · danh sách nha sĩ đang hoạt động");
        pnlNhaSi.revalidate();
        pnlNhaSi.repaint();
        revalidate();
        repaint();
    }

    /**
     * Tìm lịch hẹn sắp tới gần nhất.
     */
    private LichHenTrongNgay lichTiepTheo() {
        if (duLieu == null || !duLieu.ngayXem().equals(duLieu.capNhatLuc().toLocalDate())) {
            return null;
        }
        return lichHen.stream().filter(lh -> (lh.trangThai() == TrangThaiLichHen.DA_DAT && !lh.ngayGio().isBefore(duLieu.capNhatLuc()))
                || (lh.trangThai() == TrangThaiLichHen.DA_DEN && (lh.trangThaiPhieu() == null || "CHO_KHAM".equals(lh.trangThaiPhieu()))))
                .findFirst().orElse(null);
    }

    /**
     * Tạo thông báo về lịch hẹn sắp tới.
     */
    public String thongBaoLichTiep() {
        if (duLieu == null) {
            return "Chưa tải được dữ liệu lịch hẹn.";
        }
        LichHenTrongNgay next = lichTiepTheo();
        return next == null ? "Không có lịch hẹn đang chờ hoặc sắp tới trong ngày."
                : (next.trangThai() == TrangThaiLichHen.DA_DEN ? "Đang chờ: " : "Lịch tiếp theo: ") + next.benhNhan() + " · " + next.ngayGio().format(GIO);
    }

    /**
     * Kiểm tra còn lịch hẹn đang chờ không.
     */
    public boolean coLichDangCho() {
        return lichTiepTheo() != null;
    }

    /**
     * Lấy các lịch đang chờ hoặc sắp tới cho thông báo.
     */
    public List<LichHenTrongNgay> thongBaoLich() {
        if (duLieu == null) {
            return List.of();
        }
        return lichHen.stream()
                .filter(lh -> lh.trangThai() == TrangThaiLichHen.DA_DAT
                        || lh.trangThai() == TrangThaiLichHen.DA_DEN)
                .toList();
    }

    /**
     * Kiểm tra dòng bảng có phải lịch sắp tới không.
     */
    private boolean laLichTiep(JTable table, int row) {
        int index = table.convertRowIndexToModel(row);
        return index >= 0 && index < lichHen.size() && java.util.Objects.equals(maLichTiep, lichHen.get(index).maLH());
    }

    /**
     * Cập nhật lời chào theo giờ.
     */
    private void capNhatLoiChao(LocalDateTime now) {
        String greeting = now.getHour() < 12 ? "Chào buổi sáng" : now.getHour() < 18 ? "Chào buổi chiều" : "Chào buổi tối";
        lblLoiChao.setText(greeting + ", " + tenQuanLy);
        String date = now.format(DateTimeFormatter.ofPattern("EEEE, dd 'tháng' MM 'năm' yyyy", Locale.forLanguageTag("vi-VN")));
        lblNgay.setText("Hôm nay · " + now.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
    }

    /**
     * Đổi trạng thái lịch hẹn sang chữ hiển thị.
     */
    private static String tenTrangThai(TrangThaiLichHen state) {
        return switch (state) {
            case DA_DAT ->
                "Đã đặt";
            case DA_DEN ->
                "Đã đến";
            case HOAN_TAT ->
                "Hoàn tất";
            case DA_HUY ->
                "Đã hủy";
        };
    }

    /**
     * Định dạng số theo mẫu.
     */
    private static String number(BigDecimal value, String pattern) {
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.forLanguageTag("vi-VN"))).format(value);
    }

    /**
     * Định dạng số tiền.
     */
    private static String tien(BigDecimal value) {
        return number(value, "#,##0") + " ₫";
    }

    /**
     * Đặt từ khóa tìm lịch hẹn và lọc lại.
     */
    public void timKiem(String keyword) {
        tuKhoa = keyword == null ? "" : keyword.trim();
        apDungBoLoc();
    }

    /**
     * Lọc bảng lịch hẹn theo từ khóa và trạng thái.
     */
    private void apDungBoLoc() {
        if (sorter == null) {
            return;
        }
        List<RowFilter<Object, Object>> ds = new java.util.ArrayList<>();
        if (!tuKhoa.isEmpty()) {
            ds.add(RowFilter.regexFilter("(?iu)" + Pattern.quote(tuKhoa)));
        }
        if (locTrangThai != null) {
            ds.add(RowFilter.regexFilter("^" + Pattern.quote(locTrangThai) + "$", 3));
        }
        sorter.setRowFilter(ds.isEmpty() ? null : RowFilter.andFilter(ds));
    }

    /**
     * Tạo nút dùng chung cho các trang.
     */
    public static JButton button(String text, LineIcon.Type icon, boolean primary) {
        Color fg = primary ? Color.WHITE : TEXT;
        JButton button = new JButton(text, icon == null ? null : new LineIcon(icon, fg, 16));
        button.setFont(bold(12));
        button.setForeground(fg);
        button.setBackground(primary ? TEAL_DARK : SURFACE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setIconTextGap(7);
        button.setMargin(new Insets(9, 13, 9, 13));
        button.putClientProperty("JButton.arc", 5);
        button.putClientProperty("JComponent.minimumHeight", 35);
        button.putClientProperty("JButton.minimumWidth", 0);
        if (!primary) {
            button.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER), new EmptyBorder(8, 12, 8, 12)));
        }
        return button;
    }

    /**
     * Tạo nút dạng liên kết chữ.
     */
    private static JButton textLink(String text) {
        JButton button = new JButton(text);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setContentAreaFilled(false);
        button.setForeground(TEAL);
        button.setFont(font(11));
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * Hiển thị nhãn trạng thái trong ô bảng.
     */
    private final class BadgeRenderer extends JLabel implements TableCellRenderer {

        private Color rowBackground;

        BadgeRenderer() {
            setHorizontalAlignment(CENTER);
            setFont(bold(10));
        }

        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focus, int row, int column) {
            setText(value.toString());
            rowBackground = selected || laLichTiep(table, row) ? TEAL_LIGHT : SURFACE;
            return this;
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(rowBackground);
            g.fillRect(0, 0, getWidth(), getHeight());
            Color bg, fg;
            if ("Đã đến".equals(getText())) {
                bg = TEAL_LIGHT;
                fg = TEAL_DARK;
            } else if ("Đã đặt".equals(getText())) {
                bg = new Color(0xE6F5EC);
                fg = GREEN;
            } else if ("Đã hủy".equals(getText())) {
                bg = new Color(0xFDEDEC);
                fg = new Color(0xC94C48);
            } else {
                bg = new Color(0xF1F3F6);
                fg = new Color(0x697B90);
            }
            int width = g.getFontMetrics(getFont()).stringWidth(getText()) + 17, height = 23;
            g.setColor(bg);
            g.fillRoundRect((getWidth() - width) / 2, (getHeight() - height) / 2, width, height, 4, 4);
            g.dispose();
            setForeground(fg);
            super.paintComponent(graphics);
        }
    }

    /**
     * Biểu đồ cột doanh thu theo ngày.
     */
    private static final class BieuDoDoanhThu extends JPanel {

        private List<DoanhThuNgay> points = List.of();

        BieuDoDoanhThu() {
            setOpaque(false);
            setPreferredSize(new Dimension(300, 130));
            setMinimumSize(new Dimension(0, 45));
        }

        /**
         * Đặt dữ liệu doanh thu cho biểu đồ.
         */
        void setPoints(List<DoanhThuNgay> points) {
            this.points = List.copyOf(points);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int base = getHeight() - 23;
            int max = Math.max(0, base - 24);
            double step = getWidth() / (double) Math.max(1, points.size());
            double highest = points.stream().mapToDouble(p -> p.soTien().doubleValue()).max().orElse(0);
            double scale = Math.max(1, highest * 1.15);
            g.setFont(font(9));
            FontMetrics fm = g.getFontMetrics();
            for (int i = 0; i < points.size(); i++) {
                DoanhThuNgay point = points.get(i);
                String amount = number(point.soTien().divide(BigDecimal.valueOf(1_000_000), 2, RoundingMode.HALF_UP), "0.##");
                int width = Math.max(12, Math.min(24, (int) step - 22));
                int height = (int) (point.soTien().doubleValue() / scale * max);
                int x = (int) (step * i + (step - width) / 2);
                int y = base - height;
                g.setColor(i == points.size() - 1 ? TEAL_DARK : new Color(0xB6DEDC));
                g.fill(new RoundRectangle2D.Double(x, y, width, height, 2, 2));
                g.setColor(MUTED);
                g.drawString(amount, x + (width - fm.stringWidth(amount)) / 2, Math.max(10, y - 8));
                String date = point.ngay().format(DateTimeFormatter.ofPattern("dd/MM"));
                g.drawString(date, (int) (step * i + (step - fm.stringWidth(date)) / 2), base + 18);
            }
            if (!points.isEmpty() && highest == 0) {
                String empty = "Chưa phát sinh doanh thu";
                g.setFont(font(11));
                g.setColor(MUTED);
                g.drawString(empty, Math.max(2, (getWidth() - g.getFontMetrics().stringWidth(empty)) / 2), Math.max(14, base / 2));
            }
            g.dispose();
        }
    }
}
