package com.quanlynhakhoa.ui.panel;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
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
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.quanlynhakhoa.dao.LichHenDAO;
import com.quanlynhakhoa.dao.PhieuKhamDAO;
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
import static com.quanlynhakhoa.ui.component.UiConstants.GREEN;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.quanlynhakhoa.ui.dialog.DlgPhieuTiepNhan;
import com.quanlynhakhoa.util.SessionManager;

/**
 * Trang tiếp nhận của lễ tân: xác nhận bệnh nhân đến và tạo phiếu khám.
 */
public class PnlTiepNhan extends JPanel {

    /**
     * Dữ liệu một lần tải: lịch hẹn và phiếu khám.
     */
    private record DuLieu(List<LichHen> lichHen, List<PhieuKham> phieuKham) {

    }

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter NGAY_HIEN_THI = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");

    private final LichHenDAO lichHenDAO = new LichHenDAO();
    private final PhieuKhamDAO phieuKhamDAO = new PhieuKhamDAO();
    private final javax.swing.JTextArea txtTienSu = new javax.swing.JTextArea(2, 20);
    private final JButton btnInPhieu = PnlTongQuanQuanLy.button("In phiếu tiếp nhận",
            LineIcon.Type.PRINTER, false);
    private final JButton btnXacNhan = PnlTongQuanQuanLy.button("Xác nhận tiếp nhận",
            LineIcon.Type.CHECK, true);
    private final JCheckBox chkXacNhan = new JCheckBox(
            "Đã đối chiếu họ tên, ngày sinh và SĐT với bệnh nhân.");
    private final JComboBox<String> cboNguon = new JComboBox<>(new String[]{"Lịch hẹn trước"});

    private final JLabel lblBanner = new JLabel();
    private final JLabel lblBannerPhu = new JLabel();
    private final JPanel pnlBanner = new JPanel(new BorderLayout(10, 0));
    private final javax.swing.JTextField txtTim = new javax.swing.JTextField();
    private final Avatar avatar = new Avatar();
    private final JLabel lblBadge = pill("Chờ tiếp nhận", MUTED, new Color(0xF0F2F5));
    private final JLabel lblTen = new JLabel("Chưa chọn lịch hẹn");
    private final JLabel lblMaHoSo = new JLabel(" ");
    private final JLabel lblNgaySinh = new JLabel(" ");
    private final JLabel lblSdt = new JLabel(" ");
    private final JLabel lblLichHen = new JLabel(" ");
    private final JLabel lblBacSi = new JLabel(" ");
    private final JLabel lblDichVu = new JLabel(" ");
    private final JLabel lblPhong = new JLabel("Phòng khám B-Clinic");
    private final JLabel lblGioDen = new JLabel(" ");
    private final JLabel lblNguoiTiepNhan = new JLabel(" ");
    private final JLabel lblSomTre = new JLabel(" ");

    private final DefaultTableModel modelLich = new DefaultTableModel(
            new String[]{"GIỜ", "BỆNH NHÂN", "DỊCH VỤ", "NHA SĨ", "TRẠNG THÁI"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblLich = new JTable(modelLich);
    private final JLabel lblTieuDeLich = new JLabel("Lịch hẹn");
    private boolean dangCapNhatLich;
    private List<LichHen> dsLich = new ArrayList<>();
    private List<LichHen> dsLoc = new ArrayList<>();
    private List<PhieuKham> dsCho = new ArrayList<>();
    private LichHen dangChon;
    private String maPKMoi;
    private LocalDate ngay = LocalDate.now(ZONE);
    private LocalDateTime gioDen = LocalDateTime.now(ZONE);
    private SwingWorker<DuLieu, Void> worker;
    private boolean dangXuLy;
    private boolean vuaTiepNhan;
    private String maLHCanChon;

    /**
     * Dựng trang tiếp nhận.
     */
    public PnlTiepNhan() {
        super(new BorderLayout(0, 14));
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 20, 24));
        initComponents();
        addEvents();
        taiDuLieu();
    }

    /**
     * Tải lại lịch hẹn và phiếu của ngày đang chọn khi chuyển trang.
     */
    public void lamMoi() {
        taiDuLieu();
    }

    // ---------------------------------------------------------------- giao diện
    /**
     * Ghép các khối giao diện của trang.
     */
    private void initComponents() {
        add(taoDau(), BorderLayout.NORTH);
        add(taoHaiCot(), BorderLayout.CENTER);
    }

    /**
     * Dựng tiêu đề trang.
     */
    private JPanel taoDau() {
        JPanel dau = new JPanel(new BorderLayout(0, 14));
        dau.setOpaque(false);

        JPanel hang = new JPanel(new BorderLayout());
        hang.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel tieuDe = new JLabel("Tiếp nhận bệnh nhân");
        tieuDe.setFont(bold(21));
        tieuDe.setForeground(TEXT);
        JLabel phuDe = new JLabel("Xác nhận lịch hẹn và ghi nhận bệnh nhân đến phòng khám.");
        phuDe.setFont(font(12));
        phuDe.setForeground(MUTED);
        text.add(tieuDe);
        text.add(Box.createVerticalStrut(4));
        text.add(phuDe);
        hang.add(text, BorderLayout.WEST);
        dau.add(hang, BorderLayout.NORTH);

        pnlBanner.setOpaque(true);
        pnlBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xCDEBD8)),
                new EmptyBorder(10, 14, 10, 14)));
        pnlBanner.setBackground(new Color(0xEAF8EF));
        pnlBanner.setVisible(false);
        JLabel icon = new JLabel(new LineIcon(LineIcon.Type.CHECK, GREEN, 18));
        pnlBanner.add(icon, BorderLayout.WEST);
        JPanel bannerText = new JPanel();
        bannerText.setOpaque(false);
        bannerText.setLayout(new BoxLayout(bannerText, BoxLayout.Y_AXIS));
        lblBanner.setFont(bold(12));
        lblBanner.setForeground(GREEN);
        lblBannerPhu.setFont(font(11));
        lblBannerPhu.setForeground(new Color(0x3C6E6A));
        bannerText.add(lblBanner);
        bannerText.add(Box.createVerticalStrut(2));
        bannerText.add(lblBannerPhu);
        pnlBanner.add(bannerText, BorderLayout.CENTER);

        JPanel giua = new JPanel();
        giua.setOpaque(false);
        giua.setLayout(new BoxLayout(giua, BoxLayout.Y_AXIS));
        pnlBanner.setAlignmentX(LEFT_ALIGNMENT);
        pnlBanner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        giua.add(pnlBanner);
        giua.add(Box.createVerticalStrut(10));
        giua.add(taoThanhTim());
        dau.add(giua, BorderLayout.CENTER);
        return dau;
    }

    /**
     * Dựng ô tìm kiếm và chọn ngày.
     */
    private JPanel taoThanhTim() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(12, 0));
        card.setBorder(new EmptyBorder(10, 14, 10, 14));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));

        JLabel nhan = new JLabel("Hôm nay · " + ngay.format(NGAY_HIEN_THI));
        nhan.setFont(bold(12));
        nhan.setForeground(TEXT);

        JButton btnLamMoi = PnlTongQuanQuanLy.button("Làm mới", LineIcon.Type.CHART, false);
        btnLamMoi.addActionListener(e -> taiDuLieu());
        JPanel benPhai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        benPhai.setOpaque(false);
        benPhai.add(btnLamMoi);
        txtTim.setFont(font(12));
        txtTim.putClientProperty("JTextField.placeholderText", "Tìm theo tên, số điện thoại, mã lịch hoặc nha sĩ...");
        txtTim.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                locLich();
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                locLich();
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                locLich();
            }
        });
        card.add(nhan, BorderLayout.WEST);
        card.add(txtTim, BorderLayout.CENTER);
        card.add(benPhai, BorderLayout.EAST);
        return card;
    }

    /**
     * Dựng hai cột: danh sách lịch và thẻ xác nhận.
     */
    private JPanel taoHaiCot() {
        JPanel hang = new JPanel(new BorderLayout(16, 0));
        hang.setOpaque(false);
        hang.add(taoDanhSachLich(), BorderLayout.CENTER);
        JPanel thanhPhai = taoTheXacNhan();
        thanhPhai.setPreferredSize(new Dimension(440, 0));
        hang.add(thanhPhai, BorderLayout.EAST);
        return hang;
    }

    /**
     * Dựng danh sách lịch hẹn chờ tiếp nhận.
     */
    private JPanel taoDanhSachLich() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(10, 14, 10, 14));
        lblTieuDeLich.setFont(bold(13));
        lblTieuDeLich.setForeground(TEXT);
        card.add(lblTieuDeLich, BorderLayout.NORTH);
        tblLich.setRowHeight(42);
        tblLich.setFont(font(12));
        tblLich.setIntercellSpacing(new Dimension(0, 1));
        tblLich.getTableHeader().setFont(bold(10));
        tblLich.getTableHeader().setBackground(new Color(0xF7F9FB));
        tblLich.getTableHeader().setForeground(MUTED);
        tblLich.getTableHeader().setPreferredSize(new Dimension(0, 34));
        tblLich.getTableHeader().setReorderingAllowed(false);
        tblLich.setShowVerticalLines(false);
        tblLich.setGridColor(new Color(0xEDF1F5));
        tblLich.setSelectionBackground(new Color(0xEFF6F5));
        tblLich.setSelectionForeground(TEXT);
        tblLich.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] rong = {70, 190, 190, 170, 130};
        for (int i = 0; i < rong.length; i++) {
            tblLich.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
        }
        DefaultTableCellRenderer gio = new DefaultTableCellRenderer();
        gio.setHorizontalAlignment(SwingConstants.CENTER);
        gio.setFont(bold(13));
        tblLich.getColumnModel().getColumn(0).setCellRenderer(gio);
        DefaultTableCellRenderer ten = new DefaultTableCellRenderer();
        ten.setFont(bold(12));
        ten.setBorder(new EmptyBorder(0, 6, 0, 6));
        tblLich.getColumnModel().getColumn(1).setCellRenderer(ten);
        DefaultTableCellRenderer thuong = new DefaultTableCellRenderer();
        thuong.setBorder(new EmptyBorder(0, 6, 0, 6));
        tblLich.getColumnModel().getColumn(2).setCellRenderer(thuong);
        tblLich.getColumnModel().getColumn(3).setCellRenderer(thuong);
        tblLich.getColumnModel().getColumn(4).setCellRenderer(new TrangThaiRenderer());
        JScrollPane scr = new JScrollPane(tblLich);
        scr.setBorder(BorderFactory.createLineBorder(BORDER));
        scr.getViewport().setBackground(Color.WHITE);
        card.add(scr, BorderLayout.CENTER);
        return card;
    }

    /**
     * Dựng thẻ thông tin và nút xác nhận tiếp nhận.
     */
    private JPanel taoTheXacNhan() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        JLabel tieuDe = new JLabel("Xác nhận & thông tin đến khám");
        tieuDe.setFont(bold(14));
        tieuDe.setForeground(TEXT);
        heading.add(tieuDe, BorderLayout.WEST);
        JPanel badge = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        badge.setOpaque(false);
        badge.add(lblBadge);
        heading.add(badge, BorderLayout.EAST);
        card.add(heading, BorderLayout.NORTH);

        JPanel noiDung = new JPanel();
        noiDung.setOpaque(false);
        noiDung.setLayout(new BoxLayout(noiDung, BoxLayout.Y_AXIS));

        JPanel benhNhan = new JPanel(new BorderLayout(12, 0));
        benhNhan.setOpaque(false);
        benhNhan.setAlignmentX(LEFT_ALIGNMENT);
        benhNhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        JPanel tenVaMa = new JPanel();
        tenVaMa.setOpaque(false);
        tenVaMa.setLayout(new BoxLayout(tenVaMa, BoxLayout.Y_AXIS));
        lblTen.setFont(bold(17));
        lblTen.setForeground(TEXT);
        lblMaHoSo.setFont(font(12));
        lblMaHoSo.setForeground(MUTED);
        tenVaMa.add(Box.createVerticalGlue());
        tenVaMa.add(lblTen);
        tenVaMa.add(Box.createVerticalStrut(3));
        tenVaMa.add(lblMaHoSo);
        tenVaMa.add(Box.createVerticalGlue());
        benhNhan.add(avatar, BorderLayout.WEST);
        benhNhan.add(tenVaMa, BorderLayout.CENTER);
        noiDung.add(benhNhan);
        noiDung.add(Box.createVerticalStrut(12));

        JPanel chiTiet = new FieldPanel(new GridBagLayout());
        chiTiet.setBorder(new EmptyBorder(10, 14, 10, 14));
        chiTiet.setAlignmentX(LEFT_ALIGNMENT);
        chiTiet.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        dongChiTiet(chiTiet, 0, "Giờ hẹn", lblLichHen);
        dongChiTiet(chiTiet, 1, "Bác sĩ", lblBacSi);
        dongChiTiet(chiTiet, 2, "Dịch vụ", lblDichVu);
        dongChiTiet(chiTiet, 3, "Phòng khám", lblPhong);
        noiDung.add(chiTiet);
        noiDung.add(Box.createVerticalStrut(12));

        JPanel dongNhap = new JPanel(new GridLayout(1, 2, 14, 0));
        dongNhap.setOpaque(false);
        dongNhap.setAlignmentX(LEFT_ALIGNMENT);
        dongNhap.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        JPanel oGio = oNhap("Giờ đến", taoOGioDen());
        oGio.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        JPanel oNguon = oNhap("Nguồn tiếp nhận", cboNguon);
        oNguon.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        dongNhap.add(oGio);
        dongNhap.add(oNguon);
        cboNguon.setFont(font(12));
        cboNguon.setEnabled(false);
        noiDung.add(dongNhap);
        noiDung.add(Box.createVerticalStrut(8));
        txtTienSu.setLineWrap(true);
        txtTienSu.setWrapStyleWord(true);
        txtTienSu.setFont(font(12));
        txtTienSu.putClientProperty("JTextField.placeholderText", "Dị ứng, bệnh nền, thuốc đang dùng… (nếu có)");
        JPanel oTienSu = oNhap("Tiền sử khách khai thêm (bác sĩ sẽ xem)", new javax.swing.JScrollPane(txtTienSu));
        oTienSu.setAlignmentX(LEFT_ALIGNMENT);
        oTienSu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 90));
        noiDung.add(oTienSu);
        noiDung.add(Box.createVerticalStrut(8));

        chkXacNhan.setOpaque(false);
        chkXacNhan.setFont(font(11));
        chkXacNhan.setForeground(TEXT);
        JPanel dongCheck = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dongCheck.setOpaque(false);
        dongCheck.setAlignmentX(LEFT_ALIGNMENT);
        dongCheck.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        chkXacNhan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        dongCheck.add(chkXacNhan);
        noiDung.add(dongCheck);
        noiDung.add(Box.createVerticalStrut(16));

        JPanel ghiChu = new JPanel(new BorderLayout());
        ghiChu.setOpaque(false);
        lblSomTre.setFont(font(10));
        lblSomTre.setForeground(MUTED);
        lblNguoiTiepNhan.setFont(font(10));
        lblNguoiTiepNhan.setForeground(MUTED);
        ghiChu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        ghiChu.add(lblSomTre, BorderLayout.WEST);
        ghiChu.add(lblNguoiTiepNhan, BorderLayout.EAST);
        noiDung.add(ghiChu);
        noiDung.add(Box.createVerticalStrut(14));

        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.setOpaque(false);
        nut.setAlignmentX(LEFT_ALIGNMENT);
        nut.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        btnInPhieu.setEnabled(false);
        btnXacNhan.setEnabled(false);
        nut.add(btnInPhieu);
        nut.add(btnXacNhan);
        noiDung.add(nut);
        noiDung.add(Box.createVerticalGlue());
        for (java.awt.Component con : noiDung.getComponents()) {
            ((javax.swing.JComponent) con).setAlignmentX(LEFT_ALIGNMENT);
        }
        card.add(noiDung, BorderLayout.CENTER);
        return card;
    }

    /**
     * Dựng ô hiển thị giờ đến.
     */
    private JPanel taoOGioDen() {
        JPanel o = new FieldPanel(new BorderLayout(8, 0));
        o.setBorder(new EmptyBorder(8, 12, 8, 10));
        lblGioDen.setFont(font(12));
        lblGioDen.setForeground(TEXT);
        o.add(lblGioDen, BorderLayout.CENTER);
        o.add(new JLabel(new LineIcon(LineIcon.Type.CLOCK, MUTED, 16)), BorderLayout.EAST);
        return o;
    }

    /**
     * Tạo ô nhập gồm nhãn và trường.
     */
    private static JPanel oNhap(String nhan, java.awt.Component truong) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel lbl = new JLabel(nhan);
        lbl.setFont(font(10));
        lbl.setForeground(MUTED);
        truong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        p.add(lbl, BorderLayout.NORTH);
        p.add(truong, BorderLayout.CENTER);
        return p;
    }

    /**
     * Thêm một dòng nhãn và giá trị vào khung chi tiết.
     */
    private static void dongChiTiet(JPanel khung, int y, String nhan, JLabel giaTri) {
        JLabel lbl = new JLabel(nhan);
        lbl.setFont(font(11));
        lbl.setForeground(MUTED);
        giaTri.setFont(bold(12));
        giaTri.setForeground(TEXT);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = y;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(3, 0, 3, 16);
        c.gridx = 0;
        c.ipadx = 54;
        khung.add(lbl, c);
        c.gridx = 1;
        c.ipadx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        khung.add(giaTri, c);
    }

    /**
     * Ô tròn hiện chữ cái đầu tên bệnh nhân.
     */
    private static final class Avatar extends JPanel {

        private String chu = "?";

        Avatar() {
            setOpaque(false);
            setPreferredSize(new Dimension(48, 48));
        }

        void datTen(String ten) {
            String t = ten == null ? "" : ten.trim();
            int i = t.lastIndexOf(' ');
            chu = t.isEmpty() ? "?" : t.substring(i + 1, i + 2).toUpperCase(Locale.ROOT);
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xE3F4EF));
            g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
            g2.setColor(GREEN);
            g2.setFont(bold(18));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(chu, (getWidth() - fm.stringWidth(chu)) / 2,
                    (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            g2.dispose();
        }
    }

    // ---------------------------------------------------------------- sự kiện
    /**
     * Gắn sự kiện cho các thành phần.
     */
    private void addEvents() {
        chkXacNhan.addActionListener(e -> capNhatNutXacNhan());
        tblLich.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || dangCapNhatLich) {
                return;
            }
            int row = tblLich.getSelectedRow();
            if (row >= 0 && row < dsLoc.size()) {
                LichHen lh = dsLoc.get(row);
                if (dangChon == null || !dangChon.getMaLH().equals(lh.getMaLH())) {
                    chonLich(lh);
                }
            }
        });
        btnInPhieu.addActionListener(e -> inPhieuTiepNhan());
        btnXacNhan.addActionListener(e -> xacNhanTiepNhan());
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "lamMoi");
        getActionMap().put("lamMoi", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                taiDuLieu();
            }
        });
    }

    // ---------------------------------------------------------------- dữ liệu
    /**
     * Tải lịch hẹn và phiếu khám của ngày ở luồng nền.
     */
    private void taiDuLieu() {
        LocalDate homNay = LocalDate.now(ZONE);
        if (worker != null) {
            worker.cancel(true);
        }
        ngay = homNay;
        worker = new SwingWorker<>() {
            @Override
            protected DuLieu doInBackground() {
                return new DuLieu(lichHenDAO.timKiem(ngay, ngay, TrangThaiLichHen.DA_DAT),
                        phieuKhamDAO.timKiem(ngay, ngay));
            }

            @Override
            protected void done() {
                try {
                    DuLieu d = get();
                    dsLich = new ArrayList<>(d.lichHen());
                    dsCho = d.phieuKham().stream()
                            .filter(pk -> pk.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM
                                    || pk.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM)
                            .sorted(Comparator.comparing(PhieuKham::getNgayLap))
                            .toList();
                    locLich();
                    capNhatSoThuTu();
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    baoLoi(e.getCause());
                }
            }
        };
        worker.execute();
    }

    /**
     * Lọc lịch hẹn theo ngày và trạng thái.
     */
    private void locLich() {
        dsLoc = dsLich.stream()
                .filter(lh -> khop(lh, txtTim.getText()))
                .sorted(Comparator.comparing(LichHen::getNgayGioHen))
                .toList();
        hienDanhSachLich();
        boolean boQuaChon = vuaTiepNhan;
        vuaTiepNhan = false;
        if (maLHCanChon != null) {
            for (LichHen lh : dsLoc) {
                if (maLHCanChon.equals(lh.getMaLH())) {
                    chonLich(lh);
                    maLHCanChon = null;
                    return;
                }
            }
        }
        if (!boQuaChon && dangChon != null && dsLoc.stream()
                .noneMatch(l -> l.getMaLH().equals(dangChon.getMaLH()))) {
            chonLich(null);
        }
    }

    /**
     * Đổ danh sách lịch hẹn lên bảng.
     */
    private void hienDanhSachLich() {
        dangCapNhatLich = true;
        modelLich.setRowCount(0);
        for (LichHen lh : dsLoc) {
            modelLich.addRow(new Object[]{
                lh.getNgayGioHen().format(GIO),
                lh.getKhachHang().getTenKH(),
                lh.getDichVu() == null ? "—" : lh.getDichVu().getTenDV(),
                lh.getNhaSi() == null ? "—" : lh.getNhaSi().getHoTenNV(),
                trangThaiDong(lh)});
        }
        lblTieuDeLich.setText("Chờ tiếp nhận · " + dsLoc.size() + " lịch hẹn");
        String ma = maLHCanChon != null ? maLHCanChon
                : (dangChon == null ? null : dangChon.getMaLH());
        for (int i = 0; ma != null && i < dsLoc.size(); i++) {
            if (ma.equals(dsLoc.get(i).getMaLH())) {
                tblLich.setRowSelectionInterval(i, i);
                break;
            }
        }
        dangCapNhatLich = false;
    }

    /**
     * Lọc danh sách theo từ khóa tìm kiếm.
     */
    private void timKiem() {
        locLich();
    }

    /**
     * Kiểm tra lịch hẹn có khớp từ khóa không.
     */
    static boolean khop(LichHen lh, String tuKhoa) {
        String khoa = tuKhoa == null ? "" : tuKhoa.trim().toLowerCase(Locale.ROOT);
        if (khoa.isBlank()) {
            return true;
        }
        return chua(lh.getMaLH(), khoa)
                || chua(lh.getKhachHang().getMaKH(), khoa)
                || chua(lh.getKhachHang().getTenKH(), khoa)
                || chua(lh.getKhachHang().getSdt(), khoa)
                || chua(lh.getNhaSi() == null ? null : lh.getNhaSi().getHoTenNV(), khoa)
                || chua(lh.getDichVu() == null ? null : lh.getDichVu().getTenDV(), khoa);
    }

    /**
     * Kiểm tra chuỗi có chứa từ khóa không.
     */
    private static boolean chua(String value, String tuKhoa) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(tuKhoa);
    }

    /**
     * Chọn một lịch hẹn và hiện thông tin.
     */
    private void chonLich(LichHen lh) {
        dangChon = lh;
        maPKMoi = null;
        gioDen = LocalDateTime.now(ZONE);
        chkXacNhan.setSelected(false);
        txtTienSu.setText("");
        txtTienSu.setEnabled(lh != null && lh.getTrangThai() == TrangThaiLichHen.DA_DAT);
        chkXacNhan.setEnabled(lh != null && lh.getTrangThai() == TrangThaiLichHen.DA_DAT
                && lh.getNgayGioHen().toLocalDate().equals(LocalDate.now(ZONE)));
        btnInPhieu.setEnabled(false);
        if (lh == null) {
            lblTen.setText("Chưa chọn lịch hẹn");
            avatar.datTen("");
            lblMaHoSo.setText(" ");
            lblNgaySinh.setText(" ");
            lblSdt.setText(" ");
            lblLichHen.setText(" ");
            lblBacSi.setText(" ");
            lblDichVu.setText(" ");
            lblGioDen.setText(" ");
            lblSomTre.setText(" ");
            lblNguoiTiepNhan.setText(" ");
            datBadge("Chờ tiếp nhận", MUTED, new Color(0xF0F2F5));
            capNhatNutXacNhan();
            return;
        }
        dienThongTin(lh);
        if (lh.getTrangThai() == TrangThaiLichHen.DA_DAT) {
            datBadge("Chờ tiếp nhận", new Color(0x9A6B00), new Color(0xFFF4DE));
        } else {
            datBadge(nhanTrangThai(lh), lh.getTrangThai() == TrangThaiLichHen.DA_HUY ? new Color(0xC0392B) : GREEN,
                    lh.getTrangThai() == TrangThaiLichHen.DA_HUY ? new Color(0xFDECEA) : new Color(0xE7F7EF));
        }
        capNhatNutXacNhan();
    }

    /**
     * Tính nhãn trạng thái của một dòng theo giờ hẹn so với hiện tại.
     */
    private static String trangThaiDong(LichHen lh) {
        long phut = Duration.between(LocalDateTime.now(ZONE), lh.getNgayGioHen()).toMinutes();
        if (phut < 0) {
            return "Trễ " + Math.abs(phut) + " phút";
        }
        return phut <= 30 ? "Sắp tới" : "Chờ tiếp nhận";
    }

    /**
     * Vẽ ô trạng thái dạng nhãn bo góc, màu theo mức độ.
     */
    private static final class TrangThaiRenderer extends DefaultTableCellRenderer {

        private Color nen = new Color(0xF0F2F5);

        TrangThaiRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setFont(bold(11));
            setOpaque(false);
        }

        @Override
        public java.awt.Component getTableCellRendererComponent(JTable t, Object v, boolean sel,
                boolean focus, int row, int col) {
            super.getTableCellRendererComponent(t, v, sel, false, row, col);
            String chu = String.valueOf(v);
            if (chu.startsWith("Trễ")) {
                setForeground(new Color(0xC0392B));
                nen = new Color(0xFDECEA);
            } else if (chu.startsWith("Sắp")) {
                setForeground(new Color(0x9A6B00));
                nen = new Color(0xFFF4DE);
            } else {
                setForeground(MUTED);
                nen = new Color(0xF0F2F5);
            }
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int rong = Math.min(getWidth() - 8, g2.getFontMetrics(getFont()).stringWidth(getText()) + 22);
            g2.setColor(nen);
            g2.fill(new RoundRectangle2D.Double((getWidth() - rong) / 2.0, (getHeight() - 22) / 2.0, rong, 22, 22, 22));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Điền thông tin lịch hẹn vào thẻ xác nhận.
     */
    private void dienThongTin(LichHen lh) {
        lblTen.setText(lh.getKhachHang().getTenKH());
        avatar.datTen(lh.getKhachHang().getTenKH());
        lblMaHoSo.setText(lh.getKhachHang().getMaKH() + "  ·  "
                + (lh.getKhachHang().getNgaySinh() == null ? "—"
                : lh.getKhachHang().getNgaySinh().format(NGAY_HIEN_THI))
                + "  ·  " + lh.getKhachHang().getSdt());
        lblLichHen.setText(lh.getNgayGioHen().format(GIO) + " – " + lh.getGioKetThuc().format(GIO));
        lblBacSi.setText("BS. " + lh.getNhaSi().getHoTenNV());
        lblDichVu.setText(lh.getDichVu().getTenDV());
        lblGioDen.setText(gioDen.format(GIO));
        lblNguoiTiepNhan.setText("Tiếp nhận bởi " + tenNguoiDung());
        long phut = Duration.between(gioDen, lh.getNgayGioHen()).toMinutes();
        if (phut > 0) {
            lblSomTre.setText("Đến sớm " + phut + " phút · Đúng lịch");
            lblSomTre.setForeground(GREEN);
        } else if (phut < 0) {
            lblSomTre.setText("Đến trễ " + Math.abs(phut) + " phút");
            lblSomTre.setForeground(new Color(0xC0392B));
        } else {
            lblSomTre.setText("Đúng giờ hẹn");
            lblSomTre.setForeground(GREEN);
        }
    }

    /**
     * Bật hoặc tắt nút xác nhận theo lịch đang chọn.
     */
    private void capNhatNutXacNhan() {
        btnXacNhan.setEnabled(!dangXuLy && maPKMoi == null
                && dangChon != null && dangChon.getTrangThai() == TrangThaiLichHen.DA_DAT
                && dangChon.getNgayGioHen().toLocalDate().equals(LocalDate.now(ZONE))
                && chkXacNhan.isSelected());
    }

    /**
     * Xác nhận bệnh nhân đến và tạo phiếu khám.
     */
    private void xacNhanTiepNhan() {
        if (dangChon == null || !chkXacNhan.isSelected() || dangXuLy) {
            return;
        }
        dangXuLy = true;
        capNhatNutXacNhan();
        String maLH = dangChon.getMaLH();
        String tienSu = txtTienSu.getText();
        new SwingWorker<PhieuKham, Void>() {
            @Override
            protected PhieuKham doInBackground() {
                return phieuKhamDAO.taoTuLichHen(maLH, tienSu);
            }

            @Override
            protected void done() {
                dangXuLy = false;
                try {
                    PhieuKham pk = get();
                    maPKMoi = pk.getMaPK();
                    btnInPhieu.setEnabled(true);
                    chkXacNhan.setSelected(false);
                    txtTienSu.setText("");
                    txtTienSu.setEnabled(false);
                    vuaTiepNhan = true;
                    hienBanner(pk);
                    taiDuLieu();
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    baoLoi(e.getCause());
                } finally {
                    capNhatNutXacNhan();
                }
            }
        }.execute();
    }

    /**
     * Hiện thông báo đã tiếp nhận phiếu khám.
     */
    private void hienBanner(PhieuKham pk) {
        pnlBanner.setVisible(true);
        lblBanner.setText("Tiếp nhận thành công");
        lblBannerPhu.setText(pk.getLichHen().getKhachHang().getTenKH()
                + " đã được đưa vào phòng chờ lúc " + pk.getNgayLap().format(GIO)
                + ". BS. " + pk.getLichHen().getNhaSi().getHoTenNV() + " đã được thông báo.");
        datBadge("Đã tiếp nhận", GREEN, new Color(0xE7F7EF));
    }

    /**
     * Hiện số thứ tự của phiếu vừa tiếp nhận hôm nay.
     */
    private void capNhatSoThuTu() {
        for (int i = 0; i < dsCho.size(); i++) {
            if (dsCho.get(i).getMaPK().equals(maPKMoi)) {
                lblBanner.setText("Tiếp nhận thành công · Số thứ tự " + String.format("%02d", i + 1));
                return;
            }
        }
    }

    /**
     * In phiếu tiếp nhận.
     */
    private void inPhieuTiepNhan() {
        if (dangChon == null) {
            return;
        }
        if (maPKMoi == null) {
            JOptionPane.showMessageDialog(this,
                    "Vui lòng xác nhận tiếp nhận trước khi in/lưu phiếu.",
                    "Chưa tiếp nhận", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int stt = -1;
        for (int i = 0; i < dsCho.size(); i++) {
            if (dsCho.get(i).getMaPK().equals(maPKMoi)) {
                stt = i + 1;
                break;
            }
        }
        DlgPhieuTiepNhan.hien(javax.swing.SwingUtilities.getWindowAncestor(this),
                dangChon, maPKMoi, stt, gioDen, tenNguoiDung());
    }

    /**
     * Đặt chữ và màu cho nhãn trạng thái.
     */
    private void datBadge(String text, Color fg, Color bg) {
        lblBadge.setText(text);
        lblBadge.setForeground(fg);
        lblBadge.putClientProperty("pill.bg", bg);
        lblBadge.repaint();
    }

    /**
     * Ghi log và báo lỗi cho người dùng.
     */
    private void baoLoi(Throwable loi) {
        if (loi instanceof BusinessException) {
            JOptionPane.showMessageDialog(this, loi.getMessage(), "Cảnh báo", JOptionPane.WARNING_MESSAGE);
        } else if (loi instanceof DataAccessException) {
            JOptionPane.showMessageDialog(this, "Không thể tải dữ liệu tiếp nhận.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Đã xảy ra lỗi, vui lòng thử lại.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Đổi trạng thái lịch hẹn sang chữ hiển thị.
     */
    private static String nhanTrangThai(LichHen lh) {
        return switch (lh.getTrangThai()) {
            case DA_DAT ->
                "Chờ tiếp nhận";
            case DA_DEN ->
                "Đã đến";
            case HOAN_TAT ->
                "Hoàn tất";
            case DA_HUY ->
                "Đã hủy";
        };
    }

    /**
     * Lấy tên người dùng đang đăng nhập.
     */
    private static String tenNguoiDung() {
        TaiKhoan tk = SessionManager.getInstance().getCurrentUser();
        return tk == null || tk.getNhanVien() == null ? "lễ tân" : tk.getNhanVien().getHoTenNV();
    }

    /**
     * Ô thông tin có viền bo góc.
     */
    private static final class FieldPanel extends JPanel {

        FieldPanel(java.awt.LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(0xF7F9FB));
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - 1, getHeight() - 1, 8, 8));
            g2.setColor(new Color(0xE1E8EF));
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 2, getHeight() - 2, 8, 8));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Tạo nhãn bo góc có màu nền.
     */
    private static JLabel pill(String text, Color fg, Color bg) {
        JLabel lbl = new JLabel(text, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Object mauNen = getClientProperty("pill.bg");
                if (mauNen instanceof Color mau) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    FontMetrics fm = g2.getFontMetrics(getFont());
                    int rong = Math.min(getWidth() - 4, fm.stringWidth(getText()) + 20);
                    g2.setColor(mau);
                    g2.fill(new RoundRectangle2D.Double((getWidth() - rong) / 2.0,
                            (getHeight() - 20) / 2.0, rong, 20, 20, 20));
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        lbl.setOpaque(false);
        lbl.setFont(bold(10));
        lbl.setForeground(fg);
        lbl.putClientProperty("pill.bg", bg);
        lbl.setBorder(new EmptyBorder(4, 10, 4, 10));
        return lbl;
    }
}
