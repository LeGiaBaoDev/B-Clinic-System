package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import com.quanlynhakhoa.dao.HoaDonDAO;
import com.quanlynhakhoa.dao.HoaDonDAO.CachChonVoucher;
import com.quanlynhakhoa.dao.HoaDonDAO.DongXemTruoc;
import com.quanlynhakhoa.dao.HoaDonDAO.DuLieuThanhToan;
import com.quanlynhakhoa.dao.HoaDonDAO.VoucherGoiY;
import com.quanlynhakhoa.dao.HoaDonDAO.XemTruocThanhToan;
import com.quanlynhakhoa.entity.HoaDon;
import com.quanlynhakhoa.entity.KhachHang;
import com.quanlynhakhoa.entity.LichHen;
import com.quanlynhakhoa.entity.Voucher;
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

/**
 * Hộp thoại thu tiền hóa đơn và in phiếu thu.
 */
public class DlgThanhToan extends JDialog {

    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Color RED = new Color(0xC0392B);
    private static final Color AMBER = new Color(0xB26B00);

    /**
     * Một lựa chọn voucher trong ô chọn.
     */
    private record LuaChonVoucher(String nhan, Voucher voucher, CachChonVoucher cach) {

        @Override
        public String toString() {
            return nhan;
        }
    }

    private final HoaDon hoaDon;
    private final Runnable sauThanhToan;
    private final HoaDonDAO hoaDonDAO = new HoaDonDAO();

    private DuLieuThanhToan duLieuThanhToan;
    private XemTruocThanhToan ketQua;
    private final DefaultTableModel modelDong = new DefaultTableModel(
            new String[]{"DỊCH VỤ", "ĐVT", "SL", "ĐƠN GIÁ", "THUẾ", "TIỀN HÀNG"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblDong = new JTable(modelDong);
    private final JComboBox<LuaChonVoucher> cboVoucher = new JComboBox<>();
    private final JLabel lblMaTuAp = new JLabel(" ");
    private final JRadioButton radTienMat = new JRadioButton("Tiền mặt", true);
    private final JRadioButton radChuyenKhoan = new JRadioButton("Chuyển khoản");
    private final JTextField txtKhachDua = new JTextField();
    private final JLabel lblTongHang = new JLabel("0 đ");
    private final JLabel lblTongThue = new JLabel("0 đ");
    private final JLabel lblKCT = new JLabel("Không chịu thuế: 0 đ");
    private final JLabel lblThue5 = new JLabel("Thuế 5%: 0 đ");
    private final JLabel lblThue10 = new JLabel("Thuế 10%: 0 đ");
    private final JLabel lblGiam = new JLabel("0 đ");
    private final JLabel lblTong = new JLabel("0 đ");
    private final JLabel lblTienThoi = new JLabel("0 đ");
    private final JLabel lblThongBao = new JLabel(" ");
    private final JButton btnThanhToan = new JButton("Thanh toán");
    private final JButton btnIn = new JButton("In phiếu thu PDF");
    private final JButton btnDong = new JButton("Đóng");
    private final javax.swing.JCheckBox chkMotPhan = new javax.swing.JCheckBox("Thu một phần (khách trả nhiều đợt)");
    private String khoaMotPhan;
    private BigDecimal soTienKhoa;
    private final com.quanlynhakhoa.dao.PhieuThuDAO phieuThuDAO = new com.quanlynhakhoa.dao.PhieuThuDAO();

    private BigDecimal tongHang = BigDecimal.ZERO;
    private BigDecimal tongThue = BigDecimal.ZERO;
    private BigDecimal tienGiam = BigDecimal.ZERO;
    private BigDecimal tongThanhToan = BigDecimal.ZERO;
    private boolean daThanhToan;
    private boolean dangTai;
    private boolean dangCapNhatTien;

    /**
     * Tạo hộp thoại thanh toán hóa đơn.
     */
    private DlgThanhToan(Window owner, HoaDon hoaDon, Runnable sauThanhToan) {
        super(owner, "Thanh toán hóa đơn", ModalityType.APPLICATION_MODAL);
        this.hoaDon = hoaDon;
        this.sauThanhToan = sauThanhToan;
        khoiTao();
        addEvents();
        taiDuLieu();
        pack();
        setMinimumSize(new Dimension(980, 680));
        setSize(1040, 740);
        setLocationRelativeTo(owner);
    }

    /**
     * Mở hộp thoại thanh toán hóa đơn.
     */
    public static void hien(Window owner, HoaDon hoaDon, Runnable sauThanhToan) {
        new DlgThanhToan(owner, hoaDon, sauThanhToan).setVisible(true);
    }

    /**
     * Dựng giao diện hộp thoại.
     */
    private void khoiTao() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(BACKGROUND);
        root.setBorder(new EmptyBorder(20, 24, 16, 24));
        root.add(taoHeader(), BorderLayout.NORTH);

        JPanel noiDung = new JPanel(new GridLayout(1, 2, 16, 0));
        noiDung.setOpaque(false);
        noiDung.add(taoHoaDon());
        noiDung.add(taoThanhToan());
        root.add(noiDung, BorderLayout.CENTER);
        root.add(taoChan(), BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnThanhToan);
        btnIn.setEnabled(false);
    }

    /**
     * Dựng phần tiêu đề.
     */
    private JPanel taoHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel tieuDe = new JLabel("Thanh toán hóa đơn");
        tieuDe.setFont(bold(21));
        tieuDe.setForeground(TEXT);
        JLabel phuDe = new JLabel(hoaDon.getMaHD() + " · Lập lúc "
                + hoaDon.getNgayLap().format(NGAY_GIO));
        phuDe.setFont(font(12));
        phuDe.setForeground(MUTED);
        text.add(tieuDe);
        text.add(Box.createVerticalStrut(4));
        text.add(phuDe);
        header.add(text, BorderLayout.WEST);
        JLabel trangThai = new JLabel(hoaDon.isTrangThai() ? "Đã thanh toán" : "Chờ thanh toán");
        trangThai.setFont(bold(11));
        trangThai.setForeground(hoaDon.isTrangThai() ? GREEN : AMBER);
        trangThai.setBorder(new EmptyBorder(5, 12, 5, 12));
        trangThai.setOpaque(true);
        trangThai.setBackground(hoaDon.isTrangThai() ? new Color(0xE8F6EE) : new Color(0xFFF4DE));
        header.add(trangThai, BorderLayout.EAST);
        return header;
    }

    /**
     * Dựng cột bên trái chứa thông tin hóa đơn.
     */
    private JPanel taoHoaDon() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 12));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));
        card.add(taoThongTinBenhNhan(), BorderLayout.NORTH);

        JPanel giua = new JPanel(new BorderLayout(0, 12));
        giua.setOpaque(false);
        giua.add(taoBangDichVu(), BorderLayout.CENTER);
        giua.add(taoTongHop(), BorderLayout.SOUTH);
        card.add(giua, BorderLayout.CENTER);
        return card;
    }

    /**
     * Dựng khối thông tin bệnh nhân.
     */
    private JPanel taoThongTinBenhNhan() {
        JPanel p = new JPanel(new GridLayout(4, 1, 0, 5));
        p.setOpaque(false);
        LichHen lh = hoaDon.getPhieuKham().getLichHen();
        KhachHang kh = lh == null ? null : lh.getKhachHang();
        p.add(dongThongTin("Bệnh nhân", kh == null ? "—" : kh.getTenKH()));
        p.add(dongThongTin("Mã bệnh nhân", kh == null ? "—" : kh.getMaKH()));
        p.add(dongThongTin("Nha sĩ", lh == null ? "—" : lh.getNhaSi().getHoTenNV()));
        p.add(dongThongTin("Phiếu khám", hoaDon.getPhieuKham().getMaPK()));
        return p;
    }

    /**
     * Dựng một dòng nhãn và giá trị.
     */
    private JPanel dongThongTin(String nhan, String giaTri) {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(nhan);
        l.setFont(font(10));
        l.setForeground(MUTED);
        JLabel v = new JLabel(giaTri == null ? "—" : giaTri, SwingConstants.RIGHT);
        v.setFont(bold(12));
        v.setForeground(TEXT);
        p.add(l, BorderLayout.WEST);
        p.add(v, BorderLayout.EAST);
        return p;
    }

    /**
     * Dựng bảng dịch vụ của hóa đơn.
     */
    private JPanel taoBangDichVu() {
        tblDong.setRowHeight(34);
        tblDong.setFont(font(11));
        tblDong.getTableHeader().setFont(bold(9));
        tblDong.getTableHeader().setBackground(new Color(0xF7F9FB));
        tblDong.getTableHeader().setForeground(MUTED);
        tblDong.setSelectionBackground(new Color(0xEFF6F5));
        tblDong.setSelectionForeground(TEXT);
        tblDong.setShowVerticalLines(false);
        tblDong.setGridColor(new Color(0xEDF1F5));
        tblDong.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] rong = {170, 45, 34, 82, 58, 100};
        for (int i = 0; i < rong.length; i++) {
            tblDong.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
        }
        DefaultTableCellRenderer renderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f,
                    int row, int column) {
                super.getTableCellRendererComponent(t, v, false, false, row, column);
                setHorizontalAlignment(switch (column) {
                    case 0 ->
                        SwingConstants.LEFT;
                    case 1, 2, 4 ->
                        SwingConstants.CENTER;
                    default ->
                        SwingConstants.RIGHT;
                });
                return this;
            }
        };
        for (int i = 0; i < modelDong.getColumnCount(); i++) {
            tblDong.getColumnModel().getColumn(i).setCellRenderer(renderer);
        }

        JScrollPane scr = new JScrollPane(tblDong);
        scr.setBorder(BorderFactory.createLineBorder(BORDER));
        scr.getViewport().setBackground(Color.WHITE);
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel tieuDe = new JLabel("Chi tiết dịch vụ");
        tieuDe.setFont(bold(13));
        tieuDe.setForeground(TEXT);
        p.add(tieuDe, BorderLayout.NORTH);
        p.add(scr, BorderLayout.CENTER);
        return p;
    }

    /**
     * Dựng khối tổng hợp tiền.
     */
    private JPanel taoTongHop() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(2, 0, 0, 0));
        int dong = 0;
        themDongTong(p, dong++, "Tổng tiền hàng", lblTongHang, false);
        themDongTong(p, dong++, "Tổng thuế GTGT", lblTongThue, false);
        JPanel thue = new JPanel();
        thue.setOpaque(false);
        thue.setLayout(new BoxLayout(thue, BoxLayout.Y_AXIS));
        for (JLabel l : new JLabel[]{lblKCT, lblThue5, lblThue10}) {
            l.setFont(font(10));
            l.setForeground(MUTED);
            l.setHorizontalAlignment(SwingConstants.RIGHT);
            l.setAlignmentX(Component.RIGHT_ALIGNMENT);
            thue.add(l);
        }
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = dong++;
        c.gridx = 1;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(1, 0, 3, 0);
        p.add(thue, c);
        themDongTong(p, dong++, "Giảm voucher", lblGiam, false);
        themDongTong(p, dong++, "Tổng thanh toán", lblTong, true);
        return p;
    }

    /**
     * Thêm một dòng vào khối tổng hợp.
     */
    private void themDongTong(JPanel p, int dong, String nhan, JLabel giaTri, boolean lon) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = dong;
        c.gridx = 0;
        c.weightx = 1; // nhãn bám trái, số bám phải trên hết chiều ngang thẻ
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(lon ? 8 : 2, 0, lon ? 0 : 2, 12);
        JLabel l = new JLabel(nhan);
        l.setFont(lon ? bold(13) : font(11));
        l.setForeground(lon ? TEXT : MUTED);
        p.add(l, c);
        if (giaTri != null) {
            giaTri.setFont(lon ? bold(19) : font(11));
            giaTri.setForeground(lon ? TEAL : TEXT);
            c.gridx = 1;
            c.weightx = 0;
            c.anchor = GridBagConstraints.EAST;
            c.insets = new Insets(lon ? 8 : 2, 0, lon ? 0 : 2, 0);
            p.add(giaTri, c);
        }
    }

    /**
     * Dựng cột bên phải để thu tiền.
     */
    private JPanel taoThanhToan() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(16, 18, 16, 18));

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        int dong = 0;
        themDongForm(form, dong++, "Hình thức thanh toán", taoHinhThuc());
        cboVoucher.setFont(font(12));
        cboVoucher.setPreferredSize(new Dimension(280, 34));
        lblMaTuAp.setFont(font(10));
        lblMaTuAp.setForeground(MUTED);
        lblMaTuAp.setHorizontalAlignment(SwingConstants.RIGHT);
        lblMaTuAp.setPreferredSize(new Dimension(280, 16));
        JPanel hopVoucher = new JPanel();
        hopVoucher.setOpaque(false);
        hopVoucher.setLayout(new BoxLayout(hopVoucher, BoxLayout.Y_AXIS));
        cboVoucher.setAlignmentX(Component.RIGHT_ALIGNMENT);
        lblMaTuAp.setAlignmentX(Component.RIGHT_ALIGNMENT);
        hopVoucher.add(cboVoucher);
        hopVoucher.add(Box.createVerticalStrut(3));
        hopVoucher.add(lblMaTuAp);
        themDongForm(form, dong++, "Voucher", hopVoucher);

        txtKhachDua.setFont(bold(15));
        txtKhachDua.setPreferredSize(new Dimension(280, 38));
        txtKhachDua.setHorizontalAlignment(SwingConstants.RIGHT);
        chkMotPhan.setFont(font(12));
        chkMotPhan.setOpaque(false);
        chkMotPhan.setFocusPainted(false);
        chkMotPhan.setHorizontalAlignment(SwingConstants.RIGHT);
        chkMotPhan.setPreferredSize(new Dimension(280, 30));
        themDongForm(form, dong++, "Trả nhiều đợt", chkMotPhan);
        themDongForm(form, dong++, "Tiền khách đưa", txtKhachDua);

        lblTienThoi.setFont(bold(16));
        lblTienThoi.setForeground(GREEN);
        JPanel pThoi = new JPanel(new BorderLayout());
        pThoi.setOpaque(false);
        pThoi.setPreferredSize(new Dimension(280, 34));
        pThoi.add(lblTienThoi, BorderLayout.EAST);
        themDongForm(form, dong++, "Tiền thối", pThoi);

        lblThongBao.setFont(font(10));
        lblThongBao.setForeground(MUTED);
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = dong;
        c.gridx = 1;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(4, 0, 0, 0);
        form.add(lblThongBao, c);

        card.add(form, BorderLayout.NORTH);
        card.add(taoHopDong(), BorderLayout.CENTER);
        return card;
    }

    /**
     * Dựng phần chọn hình thức thanh toán.
     */
    private JPanel taoHinhThuc() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(280, 34));
        ButtonGroup nhom = new ButtonGroup();
        for (JRadioButton r : new JRadioButton[]{radTienMat, radChuyenKhoan}) {
            r.setFont(font(12));
            r.setOpaque(false);
            r.setFocusPainted(false);
            nhom.add(r);
            p.add(r);
        }
        return p;
    }

    /**
     * Dựng ô nhập mã voucher và số tiền thu.
     */
    private JPanel taoHopDong() {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel tieuDe = new JLabel("Số tiền cần thu");
        tieuDe.setFont(font(11));
        tieuDe.setForeground(MUTED);
        tieuDe.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel hop = new JPanel(new BorderLayout());
        hop.setOpaque(true);
        hop.setBackground(TEAL_LIGHT);
        hop.setBorder(new EmptyBorder(14, 16, 14, 16));
        hop.setMaximumSize(new Dimension(Integer.MAX_VALUE, 82));
        JLabel tong = new JLabel("0 đ", SwingConstants.LEFT);
        tong.setFont(bold(26));
        tong.setForeground(TEAL_DARK);
        hop.add(tong, BorderLayout.WEST);
        JLabel nhan = new JLabel("Tổng thanh toán", SwingConstants.RIGHT);
        nhan.setFont(bold(12));
        nhan.setForeground(TEAL_DARK);
        hop.add(nhan, BorderLayout.EAST);
        p.add(tieuDe);
        p.add(Box.createVerticalStrut(5));
        p.add(hop);
        tong.setText("0 đ");
        lblTong.putClientProperty("tongHop", tong);
        return p;
    }

    /**
     * Dựng hàng nút ở cuối hộp thoại.
     */
    private JPanel taoChan() {
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        footer.setOpaque(false);
        btnDong.setFont(font(13));
        btnDong.setPreferredSize(new Dimension(100, 38));
        btnIn.setFont(bold(13));
        btnIn.setPreferredSize(new Dimension(160, 38));
        btnThanhToan.setFont(bold(13));
        btnThanhToan.setBackground(TEAL);
        btnThanhToan.setForeground(Color.WHITE);
        btnThanhToan.setPreferredSize(new Dimension(190, 38));
        btnThanhToan.setIcon(new LineIcon(LineIcon.Type.INVOICE, Color.WHITE, 16));
        btnThanhToan.setIconTextGap(7);
        footer.add(btnDong);
        footer.add(btnIn);
        footer.add(btnThanhToan);
        return footer;
    }

    /**
     * Thêm một hàng nhãn và ô nhập vào form.
     */
    private void themDongForm(JPanel p, int dong, String nhan, Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = dong;
        c.gridx = 0;
        c.anchor = GridBagConstraints.WEST;
        c.insets = new Insets(7, 0, 7, 16);
        JLabel l = new JLabel(nhan);
        l.setFont(font(11));
        l.setForeground(MUTED);
        p.add(l, c);
        c.gridx = 1;
        c.weightx = 1;
        c.fill = GridBagConstraints.NONE;
        c.anchor = GridBagConstraints.EAST;
        c.insets = new Insets(7, 0, 7, 0);
        p.add(field, c);
    }

    /**
     * Gắn sự kiện cho các ô và nút.
     */
    private void addEvents() {
        btnDong.addActionListener(e -> dispose());
        btnThanhToan.addActionListener(e -> thanhToan());
        btnIn.addActionListener(e -> luuPhieuThuPdf());
        radTienMat.addActionListener(e -> capNhatHinhThuc());
        radChuyenKhoan.addActionListener(e -> capNhatHinhThuc());
        chkMotPhan.addActionListener(e -> capNhatHinhThuc());
        cboVoucher.addActionListener(e -> capNhatTong());
        ((AbstractDocument) txtKhachDua.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offset, String text, AttributeSet attr)
                    throws BadLocationException {
                super.insertString(fb, offset, chiGiuSoTien(text), attr);
            }

            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                super.replace(fb, offset, length, chiGiuSoTien(text), attrs);
            }
        });
        txtKhachDua.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                capNhatTienThoi();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                capNhatTienThoi();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                capNhatTienThoi();
            }
        });
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /**
     * Tải hóa đơn và voucher có thể áp dụng.
     */
    private void taiDuLieu() {
        dangTai = true;
        btnThanhToan.setEnabled(false);
        cboVoucher.setEnabled(false);
        new SwingWorker<DuLieuThanhToan, Void>() {
            @Override
            protected DuLieuThanhToan doInBackground() {
                return hoaDonDAO.taiDuLieuThanhToan(hoaDon.getMaHD());
            }

            @Override
            protected void done() {
                try {
                    duLieuThanhToan = get();
                    dangTai = false;
                    boolean khoaVoucher = hoaDon.isTrangThai() || hoaDon.getTongDaThu().signum() > 0;
                    cboVoucher.removeAllItems();
                    if (khoaVoucher) {
                        XemTruocThanhToan tt = HoaDonDAO.tomTatDaLuu(duLieuThanhToan.dong());
                        ketQua = tt;
                        String nhan = tt.maVoucherDaAp().isEmpty()
                                ? "Đã lưu: không áp dụng"
                                : "Đã lưu: " + String.join(", ", tt.maVoucherDaAp());
                        cboVoucher.addItem(new LuaChonVoucher(nhan, null, CachChonVoucher.GIU_NGUYEN));
                        cboVoucher.setEnabled(false);
                        hienThiKetQua(tt, !hoaDon.isTrangThai());
                        lblMaTuAp.setForeground(MUTED);
                        lblMaTuAp.setText(tt.maVoucherDaAp().isEmpty()
                                ? "Không áp dụng voucher"
                                : "Mã đã lưu: " + String.join(", ", tt.maVoucherDaAp()));
                        if (hoaDon.isTrangThai()) {
                            khoaDaThanhToan();
                        } else {
                            capNhatHinhThuc();
                            btnThanhToan.setEnabled(!duLieuThanhToan.dong().isEmpty());
                        }
                    } else {
                        cboVoucher.addItem(new LuaChonVoucher("Tự động chọn mã tốt nhất",
                                null, CachChonVoucher.TU_DONG));
                        for (VoucherGoiY g : duLieuThanhToan.voucher()) {
                            cboVoucher.addItem(new LuaChonVoucher(g.voucher().getMaVoucher() + " · "
                                    + g.voucher().getTenVoucher(), g.voucher(), CachChonVoucher.MA_CU_THE));
                        }
                        cboVoucher.addItem(new LuaChonVoucher("Không áp dụng",
                                null, CachChonVoucher.KHONG_AP_DUNG));
                        cboVoucher.setEnabled(true);
                        cboVoucher.setSelectedIndex(0);
                        capNhatTong();
                        btnThanhToan.setEnabled(!duLieuThanhToan.dong().isEmpty());
                    }
                    lblThongBao.setText(" ");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    HopThoaiLoi.hien(DlgThanhToan.this, e, "Không thể tải chi tiết hóa đơn.");
                } finally {
                    dangTai = false;
                }
            }
        }.execute();
    }

    /**
     * Tính lại tổng tiền theo voucher đang chọn.
     */
    private void capNhatTong() {
        if (dangTai || duLieuThanhToan == null || duLieuThanhToan.dong().isEmpty()) {
            return;
        }
        LuaChonVoucher lc = (LuaChonVoucher) cboVoucher.getSelectedItem();
        try {
            ketQua = HoaDonDAO.tinhXemTruoc(duLieuThanhToan,
                    lc == null ? null : lc.voucher(),
                    lc == null ? CachChonVoucher.TU_DONG : lc.cach());
        } catch (com.quanlynhakhoa.exception.BusinessException ex) {
            btnThanhToan.setEnabled(false);
            lblThongBao.setForeground(RED);
            lblThongBao.setText(ex.getMessage());
            return;
        }
        hienThiKetQua(ketQua, true);
        capNhatMaTuAp(lc, ketQua);
        capNhatHinhThuc();
        btnThanhToan.setEnabled(!duLieuThanhToan.dong().isEmpty());
    }

    /**
     * Điền mã voucher tự áp dụng.
     */
    private void capNhatMaTuAp(LuaChonVoucher lc, XemTruocThanhToan tt) {
        if (lc == null) {
            lblMaTuAp.setText(" ");
            return;
        }
        switch (lc.cach()) {
            case TU_DONG -> {
                lblMaTuAp.setForeground(tt.maVoucherDaAp().isEmpty() ? MUTED : GREEN);
                lblMaTuAp.setText(tt.maVoucherDaAp().isEmpty()
                        ? "Tự động: không có mã phù hợp"
                        : "Mã tự áp: " + String.join(", ", tt.maVoucherDaAp()));
            }
            case MA_CU_THE -> {
                lblMaTuAp.setForeground(GREEN);
                lblMaTuAp.setText("Đang áp: " + lc.voucher().getMaVoucher());
            }
            default -> {
                lblMaTuAp.setForeground(MUTED);
                lblMaTuAp.setText("Không áp dụng voucher");
            }
        }
    }

    /**
     * Đổ kết quả do DAO tính lên bảng và các nhãn; không tự cộng lại số tiền.
     */
    private void hienThiKetQua(XemTruocThanhToan tt, boolean chiConLai) {
        modelDong.setRowCount(0);
        for (DongXemTruoc d : tt.dong()) {
            // Bảng chỉ liệt kê dịch vụ; giảm voucher hiển thị một lần ở phần tổng bên dưới.
            modelDong.addRow(new Object[]{
                d.tenDichVu(), d.donViTinh(), d.soLuong(), money(d.donGia()),
                nhanThue(d.thueSuatGTGT()), money(d.tienHang())});
        }
        tongHang = tt.tienHang();
        tongThue = tt.tienThue();
        tienGiam = tt.tienGiam();
        tongThanhToan = chiConLai
                ? tt.tongThanhToan().subtract(hoaDon.getTongDaThu()).max(BigDecimal.ZERO)
                : tt.tongThanhToan();
        lblTongHang.setText(money(tongHang));
        lblTongThue.setText(money(tongThue));
        lblKCT.setText("Không chịu thuế: " + money(tt.doanhSoKCT()));
        lblThue5.setText("Thuế 5%: " + money(tt.thue5()));
        lblThue10.setText("Thuế 10%: " + money(tt.thue10()));
        lblGiam.setText(tienGiam.signum() > 0 ? "-" + money(tienGiam) : "0 đ");
        lblGiam.setForeground(tienGiam.signum() > 0 ? GREEN : TEXT);
        lblTong.setText(money(tongThanhToan));
        JLabel tongHop = (JLabel) lblTong.getClientProperty("tongHop");
        if (tongHop != null) {
            tongHop.setText(money(tongThanhToan));
        }
    }

    /**
     * Đổi ô nhập theo hình thức thanh toán.
     */
    private void capNhatHinhThuc() {
        boolean tienMat = radTienMat.isSelected();
        dangCapNhatTien = true;
        boolean nhapDuoc = tienMat || chkMotPhan.isSelected();
        txtKhachDua.setEditable(nhapDuoc);
        txtKhachDua.setBackground(nhapDuoc ? SURFACE : new Color(0xF4F6F8));
        txtKhachDua.setText(moneySo(tongThanhToan));
        dangCapNhatTien = false;
        lblThongBao.setForeground(MUTED);
        lblThongBao.setText(" ");
        capNhatTienThoi();
    }

    /**
     * Tính tiền thối theo số tiền khách đưa.
     */
    private void capNhatTienThoi() {
        if (dangCapNhatTien || daThanhToan) {
            return;
        }
        BigDecimal khachDua = soTienNhap();
        if (chkMotPhan.isSelected()) {
            lblTienThoi.setForeground(MUTED);
            lblTienThoi.setText(khachDua == null ? "—" : "Còn lại " + money(tongThanhToan.subtract(khachDua).max(BigDecimal.ZERO)));
            return;
        }
        if (radChuyenKhoan.isSelected()) {
            lblTienThoi.setForeground(GREEN);
            lblTienThoi.setText("0 đ");
            return;
        }
        if (khachDua == null) {
            lblTienThoi.setForeground(MUTED);
            lblTienThoi.setText("—");
            return;
        }
        BigDecimal thoi = HoaDonDAO.tinhTienThoi(khachDua, tongThanhToan);
        if (thoi.signum() < 0) {
            lblTienThoi.setForeground(RED);
            lblTienThoi.setText("Thiếu " + money(thoi.abs()));
        } else {
            lblTienThoi.setForeground(GREEN);
            lblTienThoi.setText(money(thoi));
        }
    }

    /**
     * Kiểm tra và thu tiền hóa đơn.
     */
    private void thanhToan() {
        if (daThanhToan || dangTai) {
            return;
        }
        if (duLieuThanhToan == null || duLieuThanhToan.dong().isEmpty()) {
            lblThongBao.setForeground(RED);
            lblThongBao.setText("Hóa đơn chưa có dịch vụ để thanh toán.");
            return;
        }
        boolean tienMat = radTienMat.isSelected();
        if (chkMotPhan.isSelected()) {
            thuMotPhan(tienMat ? HoaDon.TIEN_MAT : HoaDon.CHUYEN_KHOAN);
            return;
        }
        BigDecimal khachDua = tienMat ? soTienNhap() : tongThanhToan;
        if (khachDua == null) {
            lblThongBao.setForeground(RED);
            lblThongBao.setText("Vui lòng nhập số tiền khách đưa.");
            txtKhachDua.requestFocusInWindow();
            return;
        }
        if (tienMat && khachDua.compareTo(tongThanhToan) < 0) {
            lblThongBao.setForeground(RED);
            lblThongBao.setText("Số tiền khách đưa chưa đủ.");
            txtKhachDua.requestFocusInWindow();
            return;
        }
        LuaChonVoucher lc = (LuaChonVoucher) cboVoucher.getSelectedItem();
        String maVoucher = lc == null || lc.voucher() == null ? null : lc.voucher().getMaVoucher();
        CachChonVoucher cach = lc == null ? CachChonVoucher.TU_DONG : lc.cach();
        String hinhThuc = tienMat ? HoaDon.TIEN_MAT : HoaDon.CHUYEN_KHOAN;
        btnThanhToan.setEnabled(false);
        btnDong.setEnabled(false);
        lblThongBao.setForeground(MUTED);
        lblThongBao.setText("Đang xử lý thanh toán...");
        new SwingWorker<BigDecimal, Void>() {
            @Override
            protected BigDecimal doInBackground() {
                return hoaDonDAO.thanhToan(hoaDon.getMaHD(), hinhThuc, khachDua, maVoucher, cach);
            }

            @Override
            protected void done() {
                try {
                    BigDecimal thoi = get();
                    daThanhToan = true;
                    hoaDon.setHinhThucThanhToan(hinhThuc);
                    khoaDaThanhToan();
                    lblTienThoi.setText(money(thoi));
                    lblThongBao.setForeground(GREEN);
                    lblThongBao.setText("Đã thanh toán thành công.");
                    if (sauThanhToan != null) {
                        sauThanhToan.run();
                    }
                    int chon = JOptionPane.showConfirmDialog(DlgThanhToan.this,
                            "Thanh toán thành công.\nTiền thối: " + money(thoi)
                            + "\n\nXuất phiếu thu PDF ngay bây giờ?",
                            "Thanh toán thành công", JOptionPane.YES_NO_OPTION,
                            JOptionPane.INFORMATION_MESSAGE);
                    if (chon == JOptionPane.YES_OPTION) {
                        luuPhieuThuPdf();
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    btnThanhToan.setEnabled(true);
                    btnDong.setEnabled(true);
                    lblThongBao.setForeground(RED);
                    lblThongBao.setText("Thanh toán thất bại.");
                    HopThoaiLoi.hien(DlgThanhToan.this, e, "Không thể thanh toán hóa đơn.");
                }
            }
        }.execute();
    }

    /**
     * Thu một đợt: số tiền nhỏ hơn phần còn phải trả, hóa đơn chuyển sang
     * "thanh toán một phần".
     */
    private void thuMotPhan(String hinhThuc) {
        BigDecimal soTien = soTienNhap();
        if (soTien == null || soTien.signum() <= 0 || soTien.compareTo(tongThanhToan) > 0) {
            lblThongBao.setForeground(RED);
            lblThongBao.setText("Số tiền đợt này phải lớn hơn 0 và không vượt quá " + money(tongThanhToan) + ".");
            txtKhachDua.requestFocusInWindow();
            return;
        }
        btnThanhToan.setEnabled(false);
        btnDong.setEnabled(false);
        lblThongBao.setForeground(MUTED);
        lblThongBao.setText("Đang ghi nhận đợt thu...");
        LuaChonVoucher lc = (LuaChonVoucher) cboVoucher.getSelectedItem();
        String maVoucher = lc == null || lc.voucher() == null ? null : lc.voucher().getMaVoucher();
        CachChonVoucher cach = lc == null ? CachChonVoucher.TU_DONG : lc.cach();
        // giữ một khóa cho cùng số tiền: bấm lại sau khi lỗi mạng không thu hai lần
        if (khoaMotPhan == null || !soTien.equals(soTienKhoa)) {
            khoaMotPhan = java.util.UUID.randomUUID().toString();
            soTienKhoa = soTien;
        }
        String khoa = khoaMotPhan;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                phieuThuDAO.thuTien(hoaDon.getMaHD(), soTien, hinhThuc, khoa, null, cach, maVoucher);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    try {
                        if (sauThanhToan != null) {
                            sauThanhToan.run();
                        }
                    } catch (RuntimeException ignored) {
                        // tiền đã ghi; lỗi tải lại danh sách không được giữ dialog bị khóa
                    }
                    JOptionPane.showMessageDialog(DlgThanhToan.this, "Đã ghi nhận thu " + money(soTien)
                            + ".\nCòn lại " + money(tongThanhToan.subtract(soTien)) + " (thanh toán một phần).",
                            "Đã thu một đợt", JOptionPane.INFORMATION_MESSAGE);
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    btnThanhToan.setEnabled(true);
                    btnDong.setEnabled(true);
                    lblThongBao.setForeground(RED);
                    lblThongBao.setText("Không ghi nhận được đợt thu.");
                    HopThoaiLoi.hien(DlgThanhToan.this, e, "Không thể thu tiền.");
                }
            }
        }.execute();
    }

    /**
     * Khóa form sau khi đã thanh toán đủ.
     */
    private void khoaDaThanhToan() {
        daThanhToan = true;
        btnThanhToan.setEnabled(false);
        btnIn.setEnabled(true);
        btnDong.setEnabled(true);
        txtKhachDua.setEditable(false);
        cboVoucher.setEnabled(false);
        radTienMat.setEnabled(false);
        radChuyenKhoan.setEnabled(false);
        if (HoaDon.CHUYEN_KHOAN.equals(hoaDon.getHinhThucThanhToan())) {
            radChuyenKhoan.setSelected(true);
        } else {
            radTienMat.setSelected(true);
        }
        capNhatTienThoi();
    }

    /**
     * Lưu phiếu thu ra file PDF.
     */
    private void luuPhieuThuPdf() {
        JPanel phieu = taoPhieuThu();
        Dimension kichThuoc = phieu.getPreferredSize();
        phieu.setSize(new Dimension(720, kichThuoc.height));
        phieu.doLayout();
        JFileChooser chon = new JFileChooser();
        chon.setSelectedFile(new File("phieu-thu-" + hoaDon.getMaHD() + ".pdf"));
        if (chon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chon.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }
        try {
            BufferedImage image = new BufferedImage(phieu.getWidth() * 4,
                    phieu.getHeight() * 4, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, image.getWidth(), image.getHeight());
            g2.scale(4, 4);
            phieu.printAll(g2);
            g2.dispose();

            try (PDDocument doc = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                PDImageXObject pdfImage = LosslessFactory.createFromImage(doc, image);
                float margin = 28;
                float rong = page.getMediaBox().getWidth() - margin * 2;
                float cao = page.getMediaBox().getHeight() - margin * 2;
                float tiLe = Math.min(rong / image.getWidth(), cao / image.getHeight());
                float veRong = image.getWidth() * tiLe;
                float veCao = image.getHeight() * tiLe;
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.drawImage(pdfImage, margin + (rong - veRong) / 2,
                            page.getMediaBox().getHeight() - margin - veCao, veRong, veCao);
                }
                doc.save(file);
            }
            JOptionPane.showMessageDialog(this, "Đã lưu phiếu thu:\n" + file.getAbsolutePath(),
                    "Lưu PDF thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | SecurityException e) {
            JOptionPane.showMessageDialog(this, "Không thể lưu file PDF. Kiểm tra thư mục lưu rồi thử lại.",
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Dựng phiếu thu để in.
     */
    private JPanel taoPhieuThu() {
        JPanel phieu = new JPanel();
        phieu.setBackground(Color.WHITE);
        phieu.setLayout(new BoxLayout(phieu, BoxLayout.Y_AXIS));
        phieu.setBorder(new EmptyBorder(24, 30, 24, 30));

        JPanel dau = new JPanel(new BorderLayout());
        dau.setOpaque(false);
        JPanel clinic = new JPanel();
        clinic.setOpaque(false);
        clinic.setLayout(new BoxLayout(clinic, BoxLayout.Y_AXIS));
        JLabel ten = new JLabel("NHA KHOA B-CLINIC");
        ten.setFont(bold(16));
        ten.setForeground(TEXT);
        JLabel diaChi = new JLabel("12 Nguyễn Văn Bảo, phường Hạnh Thông, TP. Hồ Chí Minh");
        diaChi.setFont(font(9));
        diaChi.setForeground(MUTED);
        JLabel dienThoai = new JLabel("Điện thoại: 0372415720");
        dienThoai.setFont(font(9));
        dienThoai.setForeground(MUTED);
        clinic.add(ten);
        clinic.add(diaChi);
        clinic.add(dienThoai);
        dau.add(clinic, BorderLayout.WEST);
        JPanel tieuDe = new JPanel();
        tieuDe.setOpaque(false);
        tieuDe.setLayout(new BoxLayout(tieuDe, BoxLayout.Y_AXIS));
        JLabel phieuThu = new JLabel("PHIẾU THU");
        phieuThu.setFont(bold(20));
        phieuThu.setForeground(TEXT);
        JLabel so = new JLabel("Số: " + hoaDon.getMaHD());
        so.setFont(font(10));
        so.setForeground(MUTED);
        tieuDe.add(phieuThu);
        tieuDe.add(so);
        dau.add(tieuDe, BorderLayout.EAST);
        phieu.add(dau);
        phieu.add(Box.createVerticalStrut(8));
        phieu.add(duong());
        phieu.add(Box.createVerticalStrut(10));

        LichHen lh = hoaDon.getPhieuKham().getLichHen();
        KhachHang kh = lh == null ? null : lh.getKhachHang();
        phieu.add(dongPhieu("Bệnh nhân", kh == null ? "—" : kh.getTenKH()));
        phieu.add(dongPhieu("Mã bệnh nhân", kh == null ? "—" : kh.getMaKH()));
        phieu.add(dongPhieu("Nha sĩ điều trị", lh == null ? "—" : lh.getNhaSi().getHoTenNV()));
        phieu.add(dongPhieu("Ngày lập", hoaDon.getNgayLap().format(NGAY_GIO)));
        phieu.add(dongPhieu("Hình thức", radTienMat.isSelected()
                ? HoaDon.TIEN_MAT : HoaDon.CHUYEN_KHOAN));
        phieu.add(Box.createVerticalStrut(10));
        phieu.add(duong());
        phieu.add(Box.createVerticalStrut(8));

        JPanel cot = new JPanel(new BorderLayout());
        cot.setOpaque(false);
        JLabel dv = new JLabel("DỊCH VỤ");
        dv.setFont(bold(9));
        dv.setForeground(MUTED);
        JLabel tt = new JLabel("THÀNH TIỀN");
        tt.setFont(bold(9));
        tt.setForeground(MUTED);
        cot.add(dv, BorderLayout.WEST);
        cot.add(tt, BorderLayout.EAST);
        phieu.add(cot);
        phieu.add(Box.createVerticalStrut(6));
        for (DongXemTruoc d : ketQua.dong()) {
            JPanel dong = new JPanel(new BorderLayout(8, 0));
            dong.setOpaque(false);
            dong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            JLabel trai = new JLabel("<html><b>" + escape(d.tenDichVu()) + "</b><br>"
                    + d.soLuong() + " × " + money(d.donGia()) + " · " + nhanThue(d.thueSuatGTGT())
                    + " · " + escape(d.donViTinh()) + "</html>");
            trai.setFont(font(9));
            trai.setForeground(TEXT);
            // Dòng dịch vụ in tiền hàng trước giảm; phiếu thu ghi tiền giảm một lần ở phần tổng.
            JLabel phai = new JLabel(money(d.tienHang()));
            phai.setFont(font(10));
            phai.setForeground(TEXT);
            dong.add(trai, BorderLayout.CENTER);
            dong.add(phai, BorderLayout.EAST);
            phieu.add(dong);
        }
        phieu.add(Box.createVerticalStrut(8));
        phieu.add(duong());
        phieu.add(Box.createVerticalStrut(8));
        phieu.add(dongTien("Tổng tiền hàng", money(tongHang), false));
        phieu.add(dongTien("Thuế GTGT", money(tongThue), false));
        if (tienGiam.signum() > 0) {
            phieu.add(dongTien("Giảm voucher", "-" + money(tienGiam), false));
        }
        phieu.add(dongTien("Tổng thanh toán", money(tongThanhToan), true));
        BigDecimal khachDua = radTienMat.isSelected() ? soTienNhap() : tongThanhToan;
        if (khachDua == null) {
            khachDua = tongThanhToan;
        }
        phieu.add(dongTien("Tiền khách đưa", money(khachDua), false));
        phieu.add(dongTien("Tiền thối", money(HoaDonDAO.tinhTienThoi(khachDua, tongThanhToan).max(BigDecimal.ZERO)), false));
        phieu.add(Box.createVerticalStrut(18));

        JPanel ky = new JPanel(new GridLayout(1, 2, 30, 0));
        ky.setOpaque(false);
        ky.add(taoChuKy("Người nộp tiền"));
        ky.add(taoChuKy("Thu ngân"));
        phieu.add(ky);
        return phieu;
    }

    /**
     * Dựng một dòng nhãn và giá trị của phiếu thu.
     */
    private JPanel dongPhieu(String nhan, String giaTri) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 20));
        JLabel l = new JLabel(nhan);
        l.setFont(font(9));
        l.setForeground(MUTED);
        JLabel v = new JLabel(giaTri == null ? "—" : giaTri);
        v.setFont(font(10));
        v.setForeground(TEXT);
        p.add(l, BorderLayout.WEST);
        p.add(v, BorderLayout.EAST);
        return p;
    }

    /**
     * Dựng một dòng số tiền của phiếu thu.
     */
    private JPanel dongTien(String nhan, String giaTri, boolean dam) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, dam ? 30 : 22));
        JLabel l = new JLabel(nhan);
        l.setFont(dam ? bold(12) : font(10));
        l.setForeground(dam ? TEXT : MUTED);
        JLabel v = new JLabel(giaTri);
        v.setFont(dam ? bold(15) : font(10));
        v.setForeground(dam ? TEAL : TEXT);
        p.add(l, BorderLayout.WEST);
        p.add(v, BorderLayout.EAST);
        return p;
    }

    /**
     * Dựng ô chữ ký của phiếu thu.
     */
    private JPanel taoChuKy(String vaiTro) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(vaiTro);
        l.setFont(font(9));
        l.setForeground(MUTED);
        l.setAlignmentX(Component.CENTER_ALIGNMENT);
        JLabel phu = new JLabel("(Ký và ghi rõ họ tên)");
        phu.setFont(font(8));
        phu.setForeground(MUTED);
        phu.setAlignmentX(Component.CENTER_ALIGNMENT);
        p.add(l);
        p.add(phu);
        p.add(Box.createVerticalStrut(42));
        return p;
    }

    /**
     * Tạo đường kẻ phân cách.
     */
    private JSeparator duong() {
        JSeparator s = new JSeparator();
        s.setForeground(BORDER);
        s.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return s;
    }

    /**
     * Thoát ký tự đặc biệt để đưa vào HTML.
     */
    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Đổi mức thuế thành chữ hiển thị.
     */
    private static String nhanThue(BigDecimal muc) {
        return muc == null || muc.signum() == 0 ? "Không chịu thuế" : muc.stripTrailingZeros().toPlainString() + "%";
    }

    /**
     * Định dạng số tiền kèm đơn vị đ.
     */
    private static String money(BigDecimal v) {
        return moneySo(v) + " đ";
    }

    /**
     * Định dạng số tiền không kèm đơn vị.
     */
    private static String moneySo(BigDecimal v) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.of("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(v == null ? BigDecimal.ZERO : v.setScale(0, RoundingMode.HALF_UP));
    }

    /**
     * Giữ lại chữ số của chuỗi tiền.
     */
    private static String chiGiuSoTien(String text) {
        return text == null ? "" : text.replaceAll("[^0-9.,]", "");
    }

    /**
     * Đọc số tiền khách nhập.
     */
    private BigDecimal soTienNhap() {
        String digits = txtKhachDua.getText() == null ? "" : txtKhachDua.getText().replaceAll("[^0-9]", "");
        return digits.isBlank() ? null : new BigDecimal(digits);
    }
}
