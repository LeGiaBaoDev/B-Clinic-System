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
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;

import com.quanlynhakhoa.config.QuyDinhLichHen;
import com.quanlynhakhoa.dao.DichVuDAO;
import com.quanlynhakhoa.dao.KhachHangDAO;
import com.quanlynhakhoa.dao.PhieuKhamDAO;
import com.quanlynhakhoa.entity.ChiTietPhieuKham;
import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.KhachHang;
import com.quanlynhakhoa.entity.PhieuKham;
import com.quanlynhakhoa.entity.TaiKhoan;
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
import com.quanlynhakhoa.ui.dialog.DlgHoSoKhachHang;
import com.quanlynhakhoa.ui.dialog.HopThoaiLoi;
import com.quanlynhakhoa.util.DinhDang;
import com.toedter.calendar.JDateChooser;

/**
 * Màn khám của nha sĩ: danh sách phiếu chờ và khám một trang.
 */
public class PnlKham extends JPanel {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter NGAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter NGAY_GIO = DateTimeFormatter.ofPattern("dd/MM/yyyy · HH:mm");
    /**
     * Gợi ý dịch vụ: tính trên 90 ngày gần nhất, hiện tối đa 10 dịch vụ.
     */
    private static final int SO_NGAY_PHO_BIEN = 90;
    private static final int SO_DICH_VU_PHO_BIEN = 10;
    private static final String THE_DANH_SACH = "danh-sach";
    private static final String THE_KHAM = "kham";
    private static final Color AMBER = new Color(0x9A5A00);
    private static final Color AMBER_BG = new Color(0xFFF2DB);
    private static final String[] GIO_SLOT = taoGioSlot();

    private final TaiKhoan taiKhoan;
    private final PhieuKhamDAO phieuKhamDAO = new PhieuKhamDAO();
    private final DichVuDAO dichVuDAO = new DichVuDAO();
    private final com.quanlynhakhoa.dao.LichHenDAO lichHenDAO = new com.quanlynhakhoa.dao.LichHenDAO();
    private final CardLayout theTrang = new CardLayout();
    private final JPanel pnlTrang = new JPanel(theTrang);
    private final List<PhieuKham> dsPhieu = new ArrayList<>();
    private final List<DichVu> dsDichVu = new ArrayList<>();
    private final List<DichVu> dsHienThi = new ArrayList<>();
    /**
     * Mã dịch vụ hay dùng nhất (đã sắp), hiện khi chưa gõ từ khóa.
     */
    private final List<String> maPhoBien = new ArrayList<>();
    private final Set<DichVu> daChon = new LinkedHashSet<>();
    private final DefaultTableModel modelPhieu = new DefaultTableModel(new String[]{
        "STT", "Mã phiếu", "Bệnh nhân", "Ngày sinh", "Ngày hẹn", "Giờ hẹn", "Dịch vụ", "Trạng thái"
    }, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tblPhieu = new JTable(modelPhieu);
    private final JButton btnBatDau = PnlTongQuanQuanLy.button("Bắt đầu khám", LineIcon.Type.ARROW, true);
    private PhieuKham dangKham;
    private boolean dangDungBang;
    private Runnable khiQuayLai;

    // --- tiêu đề màn khám ---
    private final JLabel lblTieuDe = new JLabel();
    private final JLabel lblPhuDe = new JLabel();
    private final JButton btnHeaderBack = PnlTongQuanQuanLy.button("Quay lại", null, false);

    // --- patient card ---
    private final JLabel lblAvatar = new JLabel("BN", SwingConstants.CENTER);
    private final JLabel lblTen = new JLabel(" ");
    private final JLabel lblMeta = new JLabel(" ");
    private final JLabel lblDichVuTop = new JLabel(" ");
    private final JLabel lblLichHen = new JLabel(" ");
    private final JLabel lblThoiLuong = new JLabel(" ");
    private String rangChanDoan;
    private final JButton btnRangChanDoan = new JButton("Chọn răng");
    private static final String CLS_KHAC = "Khác";
    private final JComboBox<String> cboCls = new JComboBox<>(new String[]{"Không chỉ định", "Panorama",
        "Cephalometric", "Phim quanh chóp", "CBCT", "Bitewing", CLS_KHAC});
    private final JTextField txtClsKhac = new JTextField();
    /**
     * Giờ tái khám còn trống của ngày đang chọn; giờ ngoài tập này bị làm mờ và
     * không chọn được.
     */
    private final java.util.Set<String> gioTrong = new java.util.HashSet<>();
    private boolean gioDaTai;
    private boolean dangDatGio;

    // --- khám và chẩn đoán ---
    private final JTextArea txtTrieuChung = area(3);
    /**
     * Răng số theo FDI của từng thủ thuật đã chọn ("16,17"); thiếu nghĩa là
     * không gắn răng, số lượng 1.
     */
    private final java.util.Map<DichVu, String> rangTheoDV = new java.util.LinkedHashMap<>();
    /**
     * Tình trạng răng nhập riêng cho từng dịch vụ làm theo răng (in trên kế
     * hoạch, lưu vào chi tiết phiếu).
     */
    private final java.util.Map<DichVu, String> tinhTrangTheoDV = new java.util.LinkedHashMap<>();
    private final JCheckBox chkXacNhan = new JCheckBox(
            "Xác minh tiền sử, dị ứng và thuốc đang dùng trước khi điều trị.");
    private final JTextField txtChanDoan = new JTextField();
    private final TruongChon tcTrieuChung = new TruongChon("Triệu chứng *", txtTrieuChung, null);
    private final TruongChon tcChanDoan = new TruongChon("Chẩn đoán *", txtChanDoan, null);

    // --- dịch vụ điều trị ---
    private final JTextField txtTimDichVu = new JTextField();
    private final JComboBox<String> cboLoaiDichVu = new JComboBox<>();
    private final DefaultTableModel modelDichVu = new DefaultTableModel(
            new String[]{"Chọn", "Dịch vụ", "Lộ trình", "Đơn giá", "Đơn vị"}, 0) {
        @Override
        public Class<?> getColumnClass(int column) {
            return column == 0 ? Boolean.class : String.class;
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            return column == 0;
        }
    };
    private final JTable tblDichVu = new JTable(modelDichVu) {
        @Override
        public Component prepareRenderer(javax.swing.table.TableCellRenderer r, int row, int column) {
            Component c = super.prepareRenderer(r, row, column);
            return c;
        }
    };
    private final JLabel lblDaChon = new JLabel("Chưa chọn dịch vụ");
    private final JLabel lblChanDoanTomTat = new JLabel(" ");
    private final JPanel pnlDongTomTat = new JPanel();
    private JScrollPane cuonTomTat;
    private final javax.swing.JPopupMenu popGoiY = new javax.swing.JPopupMenu();
    private final javax.swing.DefaultListModel<DichVu> modelGoiY = new javax.swing.DefaultListModel<>();
    private final javax.swing.JList<DichVu> lstGoiY = new javax.swing.JList<>(modelGoiY);
    private final JLabel lblTong = new JLabel("0 đ");

    // --- lời dặn và tái khám ---
    private final JTextArea txtLoiDan = area(3);
    private final JDateChooser dpTaiKham = new JDateChooser();
    private final JComboBox<String> cboGioTaiKham = new JComboBox<>(GIO_SLOT);
    private final JTextField txtNoiDungTaiKham = new JTextField();
    private List<com.quanlynhakhoa.ui.dialog.DlgLoTrinh.Buoi> loTrinh;
    private final JLabel lblLoTrinh = new JLabel(" ");
    private final JButton btnLoTrinh = new JButton("Lập lộ trình");
    private final JPanel pnlTaiKhamDon = new JPanel();
    private final JPanel pnlLoTrinh = new JPanel();

    /**
     * Tạo màn khám cho nha sĩ đang đăng nhập.
     */
    public PnlKham(TaiKhoan taiKhoan, Runnable dangXuat) {
        super(new BorderLayout());
        this.taiKhoan = java.util.Objects.requireNonNull(taiKhoan);
        setBackground(BACKGROUND);
        setBorder(new EmptyBorder(24, 24, 20, 24));
        pnlTrang.setOpaque(false);
        pnlTrang.add(taoDanhSach(), THE_DANH_SACH);
        pnlTrang.add(taoKham(), THE_KHAM);
        add(pnlTrang, BorderLayout.CENTER);
        taiDanhSach();
    }

    /**
     * Tải lại danh sách phiếu khi chuyển vào trang.
     */
    public void lamMoi() {
        taiDanhSach();
        theTrang.show(pnlTrang, THE_DANH_SACH);
    }

    // ---------------------------------------------------------------- danh sách
    /**
     * Dựng màn danh sách phiếu khám.
     */
    private JPanel taoDanhSach() {
        JPanel p = new JPanel(new BorderLayout(0, 14));
        p.setOpaque(false);

        JPanel dau = new JPanel(new BorderLayout());
        dau.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Phiếu khám hôm nay");
        title.setFont(bold(21));
        title.setForeground(TEXT);
        JLabel sub = new JLabel("Chọn phiếu đang chờ/đang khám để bắt đầu.");
        sub.setFont(font(12));
        sub.setForeground(MUTED);
        text.add(title);
        text.add(Box.createVerticalStrut(4));
        text.add(sub);
        dau.add(text, BorderLayout.WEST);
        JButton refresh = PnlTongQuanQuanLy.button("Làm mới", LineIcon.Type.CHART, false);
        refresh.addActionListener(e -> taiDanhSach());
        dau.add(refresh, BorderLayout.EAST);

        cauHinhBang();
        JScrollPane scr = new JScrollPane(tblPhieu);
        scr.setBorder(BorderFactory.createLineBorder(BORDER));
        scr.getViewport().setBackground(Color.WHITE);

        JPanel body = new SurfacePanel(new BorderLayout());
        body.setBorder(new EmptyBorder(14, 16, 14, 16));
        body.add(scr, BorderLayout.CENTER);
        p.add(dau, BorderLayout.NORTH);
        p.add(body, BorderLayout.CENTER);

        JPanel chan = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        chan.setOpaque(false);
        btnBatDau.setEnabled(false);
        btnBatDau.addActionListener(e -> moPhieuDangChon());
        chan.add(btnBatDau);
        p.add(chan, BorderLayout.SOUTH);
        return p;
    }

    /**
     * Cấu hình cột và hiển thị của bảng phiếu.
     */
    private void cauHinhBang() {
        tblPhieu.setRowHeight(42);
        tblPhieu.setFont(font(12));
        tblPhieu.getTableHeader().setFont(bold(10));
        tblPhieu.getTableHeader().setBackground(new Color(0xF7F9FB));
        tblPhieu.getTableHeader().setForeground(MUTED);
        tblPhieu.setShowVerticalLines(false);
        tblPhieu.setGridColor(new Color(0xEDF1F5));
        tblPhieu.setSelectionBackground(new Color(0xEFF6F5));
        tblPhieu.setSelectionForeground(TEXT);
        tblPhieu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblPhieu.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                btnBatDau.setEnabled(tblPhieu.getSelectedRow() >= 0);
            }
        });
        tblPhieu.setRowSorter(new javax.swing.table.TableRowSorter<>(modelPhieu));
        int[] rong = {42, 110, 190, 95, 100, 60, 190, 100};
        for (int i = 0; i < rong.length; i++) {
            tblPhieu.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
        }
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        tblPhieu.getColumnModel().getColumn(0).setCellRenderer(center);
        tblPhieu.getColumnModel().getColumn(7).setCellRenderer(center);
        tblPhieu.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    moPhieuDangChon();
                }
            }
        });
    }

    /**
     * Tải danh sách phiếu khám chạy nền.
     */
    private void taiDanhSach() {
        new SwingWorker<List<PhieuKham>, Void>() {
            @Override
            protected List<PhieuKham> doInBackground() {
                LocalDate today = LocalDate.now(ZONE);
                return phieuKhamDAO.timKiem(today, today);
            }

            @Override
            protected void done() {
                try {
                    dsPhieu.clear();
                    for (PhieuKham pk : get()) {
                        if (pk.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM
                                || pk.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM) {
                            dsPhieu.add(pk);
                        }
                    }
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
     * Đưa danh sách phiếu lên bảng.
     */
    private void hienDanhSach() {
        dsPhieu.sort(java.util.Comparator.comparing(PhieuKham::getNgayLap)
                .thenComparing(PhieuKham::getMaPK));
        modelPhieu.setRowCount(0);
        for (int i = 0; i < dsPhieu.size(); i++) {
            PhieuKham pk = dsPhieu.get(i);
            modelPhieu.addRow(new Object[]{
                i + 1,
                pk.getMaPK(),
                pk.getLichHen().getKhachHang().getTenKH(),
                pk.getLichHen().getKhachHang().getNgaySinh() == null ? ""
                : pk.getLichHen().getKhachHang().getNgaySinh().format(NGAY),
                pk.getLichHen().getNgayGioHen().format(NGAY),
                pk.getLichHen().getNgayGioHen().format(DateTimeFormatter.ofPattern("HH:mm")),
                pk.getLichHen().getDichVu().getTenDV(),
                pk.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM ? "Chờ khám" : "Đang khám"});
        }
    }

    /**
     * Mở phiếu đang chọn trong bảng để khám.
     */
    private void moPhieuDangChon() {
        int row = tblPhieu.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn một phiếu khám.", "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        khiQuayLai = null;
        PhieuKham pk = dsPhieu.get(tblPhieu.convertRowIndexToModel(row));
        moKham(pk);
    }

    /**
     * Mở phiếu khám của một khách hàng từ trang khác.
     */
    public void moKhamTheoKhachHang(String maKH, Runnable truocKhiMo, Runnable khiQuayLai) {
        this.khiQuayLai = khiQuayLai;
        new SwingWorker<PhieuKham, Void>() {
            @Override
            protected PhieuKham doInBackground() {
                LocalDate today = LocalDate.now(ZONE);
                for (PhieuKham pk : phieuKhamDAO.timKiem(today, today)) {
                    if ((pk.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM
                            || pk.getTrangThai() == TrangThaiPhieuKham.DANG_KHAM)
                            && pk.getLichHen().getKhachHang().getMaKH().equals(maKH)) {
                        return pk;
                    }
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    PhieuKham pk = get();
                    if (pk == null) {
                        JOptionPane.showMessageDialog(PnlKham.this,
                                "Bệnh nhân chưa có phiếu khám chờ/đang khám hôm nay.",
                                "Thông báo", JOptionPane.INFORMATION_MESSAGE);
                        return;
                    }
                    if (truocKhiMo != null) {
                        truocKhiMo.run();
                    }
                    moKham(pk);
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    baoLoi(e.getCause());
                }
            }
        }.execute();
    }

    // ---------------------------------------------------------------- màn khám
    /**
     * Dựng màn khám gồm tiêu đề, thông tin bệnh nhân và nội dung khám.
     */
    private JPanel taoKham() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setOpaque(false);

        JPanel tren = new JPanel(new BorderLayout(0, 12));
        tren.setOpaque(false);
        tren.add(taoWizardHeader(), BorderLayout.NORTH);
        JPanel giua = new JPanel(new BorderLayout(0, 12));
        giua.setOpaque(false);
        giua.add(taoBenhNhan(), BorderLayout.CENTER);
        tren.add(giua, BorderLayout.CENTER);
        p.add(tren, BorderLayout.NORTH);

        p.add(taoMotMan(), BorderLayout.CENTER);
        return p;
    }

    /**
     * Dựng tiêu đề màn khám kèm nút quay lại.
     */
    private JPanel taoWizardHeader() {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        lblTieuDe.setFont(bold(21));
        lblTieuDe.setForeground(TEXT);
        lblTieuDe.setAlignmentX(LEFT_ALIGNMENT);
        lblPhuDe.setFont(font(12));
        lblPhuDe.setForeground(MUTED);
        lblPhuDe.setAlignmentX(LEFT_ALIGNMENT);
        text.add(lblTieuDe);
        text.add(Box.createVerticalStrut(4));
        text.add(lblPhuDe);
        p.add(text, BorderLayout.WEST);

        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.setOpaque(false);
        nut.add(btnHeaderBack);
        p.add(nut, BorderLayout.EAST);
        return p;
    }

    /**
     * Dựng thẻ thông tin bệnh nhân và lịch hẹn.
     */
    private JPanel taoBenhNhan() {
        SurfacePanel card = new SurfacePanel(new BorderLayout(16, 0));
        card.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel trai = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        trai.setOpaque(false);
        lblAvatar.setFont(bold(14));
        lblAvatar.setForeground(TEAL);
        lblAvatar.setPreferredSize(new Dimension(48, 48));
        JPanel ten = new JPanel();
        ten.setOpaque(false);
        ten.setLayout(new BoxLayout(ten, BoxLayout.Y_AXIS));
        lblTen.setFont(bold(18));
        lblTen.setForeground(TEXT);
        lblMeta.setFont(font(11));
        lblMeta.setForeground(MUTED);
        ten.add(lblTen);
        ten.add(Box.createVerticalStrut(4));
        ten.add(lblMeta);
        trai.add(new AvatarLabel(lblAvatar));
        trai.add(ten);
        card.add(trai, BorderLayout.WEST);

        JPanel giua = new JPanel();
        giua.setOpaque(false);
        giua.setLayout(new BoxLayout(giua, BoxLayout.Y_AXIS));
        giua.setBorder(new EmptyBorder(2, 10, 0, 0));
        lblDichVuTop.setFont(font(12));
        lblDichVuTop.setForeground(TEXT);
        lblLichHen.setFont(font(11));
        lblLichHen.setForeground(MUTED);
        giua.add(lblDichVuTop);
        giua.add(Box.createVerticalStrut(4));
        giua.add(lblLichHen);
        card.add(giua, BorderLayout.CENTER);

        JPanel phai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        phai.setOpaque(false);
        JLabel link = linkLabel("Xem hồ sơ →");
        link.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                moHoSoBenhNhan();
            }
        });
        phai.add(link);
        card.add(phai, BorderLayout.EAST);
        return card;
    }

    /**
     * Dựng màn khám một trang: chẩn đoán, dịch vụ, lời dặn, tái khám.
     */
    private JPanel taoMotMan() {
        SurfacePanel kham = new SurfacePanel(new BorderLayout(0, 10));
        kham.setBorder(new EmptyBorder(14, 16, 14, 16));
        kham.add(tieuDeThe("Khám và chẩn đoán", null), BorderLayout.NORTH);
        JPanel formKham = new JPanel();
        formKham.setOpaque(false);
        formKham.setLayout(new BoxLayout(formKham, BoxLayout.Y_AXIS));
        formKham.add(taoKhungTienSu());
        formKham.add(Box.createVerticalStrut(8));
        formKham.add(tcTrieuChung);
        JPanel hangCd = new JPanel(new GridLayout(1, 2, 12, 0));
        hangCd.setOpaque(false);
        hangCd.add(tcChanDoan);
        btnRangChanDoan.setFont(font(11));
        btnRangChanDoan.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnRangChanDoan.setPreferredSize(new Dimension(0, 34));
        btnRangChanDoan.addActionListener(e -> {
            String moi = com.quanlynhakhoa.ui.dialog.DlgChonRang.chon(
                    javax.swing.SwingUtilities.getWindowAncestor(this), "Răng liên quan chẩn đoán", rangChanDoan);
            if (moi != null) {
                rangChanDoan = moi.isEmpty() ? null : moi;
                btnRangChanDoan.setText(rangChanDoan == null ? "Chọn răng"
                        : com.quanlynhakhoa.util.SoRang.hienThi(rangChanDoan));
                capNhatTomTat();
            }
        });
        hangCd.add(oNhap("Răng liên quan", btnRangChanDoan));
        formKham.add(hangCd);
        JPanel hangCls = new JPanel(new GridLayout(1, 2, 12, 0));
        hangCls.setOpaque(false);
        hangCls.add(cboCls);
        txtClsKhac.putClientProperty("JTextField.placeholderText", "Nhập chỉ định khác...");
        txtClsKhac.setVisible(false);
        cboCls.addActionListener(e -> {
            txtClsKhac.setVisible(CLS_KHAC.equals(cboCls.getSelectedItem()));
            hangCls.revalidate();
        });
        hangCls.add(txtClsKhac);
        formKham.add(oNhap("Chỉ định cận lâm sàng", hangCls));
        chkXacNhan.setOpaque(false);
        chkXacNhan.setFont(font(10));
        chkXacNhan.setForeground(MUTED);
        JPanel oChk = new JPanel(new BorderLayout());
        oChk.setBackground(new Color(0xF7F9FB));
        oChk.setBorder(new EmptyBorder(8, 10, 8, 10));
        oChk.add(chkXacNhan, BorderLayout.CENTER);
        formKham.add(oChk);
        kham.add(formKham, BorderLayout.CENTER);
        pnlDongTomTat.setOpaque(false);
        pnlDongTomTat.setLayout(new BoxLayout(pnlDongTomTat, BoxLayout.Y_AXIS));
        pnlDongTomTat.setAlignmentX(LEFT_ALIGNMENT);
        // Danh sách dịch vụ đã chọn hiện tối đa 5 dòng rồi cuộn, để phần tổng tiền bên dưới không bị đẩy xuống.
        cuonTomTat = new JScrollPane(pnlDongTomTat, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER) {
            @Override
            public Dimension getPreferredSize() {
                Dimension d = super.getPreferredSize();
                d.height = Math.min(d.height, 260); // tối đa khoảng 5 dịch vụ rồi cuộn
                return d;
            }

            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }
        };
        cuonTomTat.setBorder(null);
        cuonTomTat.setOpaque(false);
        cuonTomTat.getViewport().setOpaque(false);
        cuonTomTat.getVerticalScrollBar().setUnitIncrement(16);
        cuonTomTat.setAlignmentX(LEFT_ALIGNMENT);
        SurfacePanel trai = new SurfacePanel(new BorderLayout(0, 10));
        trai.setBorder(new EmptyBorder(14, 16, 14, 16));
        lblDaChon.setFont(font(11));
        lblDaChon.setForeground(TEAL);
        trai.add(tieuDeThe("Chọn dịch vụ điều trị", lblDaChon), BorderLayout.NORTH);

        JPanel giua = new JPanel(new BorderLayout(0, 10));
        giua.setOpaque(false);
        JPanel loc = new JPanel(new BorderLayout(8, 0));
        loc.setOpaque(false);
        txtTimDichVu.setFont(font(11));
        txtTimDichVu.putClientProperty("JTextField.placeholderText",
                "Gõ tên hoặc mã dịch vụ (không cần dấu), Enter để thêm");
        txtTimDichVu.putClientProperty("JTextField.leadingIcon", new LineIcon(LineIcon.Type.SEARCH, MUTED, 15));
        // Enter: thêm ngay dịch vụ đầu tiên chưa chọn trong kết quả đang lọc rồi xóa ô tìm
        txtTimDichVu.addActionListener(e -> {
            DichVu dv = popGoiY.isVisible() ? lstGoiY.getSelectedValue() : null;
            if (dv == null && !txtTimDichVu.getText().isBlank()) {
                dv = dsHienThi.stream().filter(d -> !daChon.contains(d)).findFirst().orElse(null);
            }
            if (dv != null) {
                themTuGoiY(dv);
            }
        });
        txtTimDichVu.addKeyListener(new java.awt.event.KeyAdapter() {
            @Override
            public void keyPressed(java.awt.event.KeyEvent e) {
                int n = modelGoiY.size();
                if (e.getKeyCode() == java.awt.event.KeyEvent.VK_DOWN) {
                    if (!popGoiY.isVisible()) {
                        capNhatGoiY(true);
                    } else if (n > 0) {
                        lstGoiY.setSelectedIndex((lstGoiY.getSelectedIndex() + 1) % n);
                    }
                    e.consume();
                } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_UP && popGoiY.isVisible() && n > 0) {
                    lstGoiY.setSelectedIndex((lstGoiY.getSelectedIndex() - 1 + n) % n);
                    e.consume();
                } else if (e.getKeyCode() == java.awt.event.KeyEvent.VK_ESCAPE && popGoiY.isVisible()) {
                    popGoiY.setVisible(false);
                    e.consume();
                }
            }
        });
        txtTimDichVu.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                popGoiY.setVisible(false);
            }
        });
        taoGoiY();
        txtTimDichVu.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                locDichVu();
            }

            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                locDichVu();
            }

            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                locDichVu();
            }
        });
        loc.add(txtTimDichVu, BorderLayout.CENTER);
        giua.add(loc, BorderLayout.NORTH);
        cauHinhBangDichVu(); // bảng chỉ còn là nguồn lọc cho danh sách gợi ý, không hiển thị
        giua.add(cuonTomTat, BorderLayout.CENTER); // dịch vụ đã chọn nằm ngay dưới ô tìm
        trai.add(giua, BorderLayout.CENTER);

        SurfacePanel phai = new SurfacePanel(new BorderLayout(0, 10));
        phai.setBorder(new EmptyBorder(14, 16, 14, 16));
        phai.add(tieuDeThe("Tổng hợp lượt khám", null), BorderLayout.NORTH);
        JPanel tomTat = new JPanel();
        tomTat.setOpaque(false);
        tomTat.setLayout(new BoxLayout(tomTat, BoxLayout.Y_AXIS));
        JLabel nhanCd = new JLabel("Chẩn đoán");
        nhanCd.setFont(font(10));
        nhanCd.setForeground(MUTED);
        nhanCd.setAlignmentX(LEFT_ALIGNMENT);
        tomTat.add(nhanCd);
        lblChanDoanTomTat.setFont(bold(11));
        lblChanDoanTomTat.setForeground(TEXT);
        lblChanDoanTomTat.setAlignmentX(LEFT_ALIGNMENT);
        tomTat.add(lblChanDoanTomTat);
        tomTat.add(Box.createVerticalStrut(12));
        lblThoiLuong.setFont(font(11));
        lblThoiLuong.setForeground(MUTED);
        lblThoiLuong.setAlignmentX(LEFT_ALIGNMENT);
        tomTat.add(lblThoiLuong);
        tomTat.add(Box.createVerticalStrut(10));
        JPanel ngan = new JPanel();
        ngan.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        ngan.setBackground(BORDER);
        ngan.setAlignmentX(LEFT_ALIGNMENT);
        tomTat.add(ngan);
        tomTat.add(Box.createVerticalStrut(10));
        JPanel dongTong = new JPanel(new BorderLayout());
        dongTong.setOpaque(false);
        dongTong.setAlignmentX(LEFT_ALIGNMENT);
        dongTong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        JLabel nhanTong = new JLabel("Tổng chi phí dự kiến");
        nhanTong.setFont(bold(12));
        nhanTong.setForeground(TEXT);
        lblTong.setFont(bold(20));
        lblTong.setForeground(TEAL);
        dongTong.add(nhanTong, BorderLayout.WEST);
        dongTong.add(lblTong, BorderLayout.EAST);
        tomTat.add(dongTong);
        tomTat.add(Box.createVerticalStrut(8));
        JLabel note = new JLabel("<html><div style='width:250px'>Chỉ định sẽ chuyển đến bộ phận "
                + "lễ tân để lập hóa đơn sau khi hoàn tất. Chưa ghi nhận thanh toán.</div></html>");
        note.setFont(font(10));
        note.setForeground(MUTED);
        note.setAlignmentX(LEFT_ALIGNMENT);
        tomTat.add(note);
        tomTat.add(Box.createVerticalStrut(10));
        inKeHoach = linkLabel("In lộ trình điều trị");
        inKeHoach.setVisible(false); // chỉ hiện khi đã lập lộ trình
        inKeHoach.setAlignmentX(LEFT_ALIGNMENT);
        inKeHoach.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                inKeHoachDieuTri();
            }
        });
        tomTat.add(inKeHoach);
        phai.add(tomTat, BorderLayout.NORTH);

        SurfacePanel cuoi = new SurfacePanel(new BorderLayout(0, 10));
        cuoi.setBorder(new EmptyBorder(14, 16, 14, 16));
        cuoi.add(tieuDeThe("Lời dặn & hẹn tái khám", null), BorderLayout.NORTH);
        JPanel formCuoi = new JPanel();
        formCuoi.setOpaque(false);
        formCuoi.setLayout(new BoxLayout(formCuoi, BoxLayout.Y_AXIS));
        JPanel coTrai = new JPanel(new BorderLayout(0, 6));
        coTrai.setOpaque(false);
        coTrai.add(oVanBan("Lời dặn sau điều trị *", txtLoiDan), BorderLayout.CENTER);
        coTrai.setAlignmentX(LEFT_ALIGNMENT);
        coTrai.setPreferredSize(new Dimension(0, 110));
        coTrai.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        formCuoi.add(coTrai);
        formCuoi.add(Box.createVerticalStrut(8));
        JPanel coPhai = pnlTaiKhamDon;
        coPhai.setOpaque(false);
        coPhai.setLayout(new BoxLayout(coPhai, BoxLayout.Y_AXIS));
        coPhai.setAlignmentX(LEFT_ALIGNMENT);
        JPanel hangNgay = new JPanel(new GridLayout(1, 2, 12, 0));
        hangNgay.setOpaque(false);
        hangNgay.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        hangNgay.add(oNhap("Ngày tái khám (nếu cần)", taoONgay()));
        cboGioTaiKham.setRenderer(new javax.swing.DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(javax.swing.JList<?> list, Object value, int index,
                    boolean isSelected, boolean cellHasFocus) {
                boolean kin = index >= 0 && gioDaTai && value != null && !"—".equals(value.toString())
                        && !gioTrong.contains(value.toString());
                Component c = super.getListCellRendererComponent(list, kin ? value + "  · đã có lịch" : value,
                        index, isSelected && !kin, cellHasFocus);
                if (kin) {
                    c.setForeground(new Color(0xA8B3BF));
                }
                return c;
            }
        });
        cboGioTaiKham.addActionListener(e -> {
            Object chon = cboGioTaiKham.getSelectedItem();
            if (!dangDatGio && gioDaTai && chon != null && !"—".equals(chon.toString())
                    && !gioTrong.contains(chon.toString())) {
                dangDatGio = true;
                cboGioTaiKham.setSelectedIndex(0); // khung đã có lịch: không cho chọn để tránh trùng
                dangDatGio = false;
            }
        });
        hangNgay.add(oNhap("Giờ hẹn", cboGioTaiKham));
        coPhai.add(hangNgay);
        coPhai.add(oNhap("Nội dung tái khám", txtNoiDungTaiKham));
        formCuoi.add(coPhai);
        pnlLoTrinh.setOpaque(false);
        pnlLoTrinh.setLayout(new BoxLayout(pnlLoTrinh, BoxLayout.Y_AXIS));
        pnlLoTrinh.setAlignmentX(LEFT_ALIGNMENT);
        lblLoTrinh.setFont(font(11));
        lblLoTrinh.setForeground(MUTED);
        btnLoTrinh.setPreferredSize(new Dimension(150, 36));
        btnLoTrinh.setAlignmentX(LEFT_ALIGNMENT);
        lblLoTrinh.setAlignmentX(LEFT_ALIGNMENT);
        btnLoTrinh.addActionListener(e -> moLoTrinh());
        pnlLoTrinh.add(lblLoTrinh);
        pnlLoTrinh.add(Box.createVerticalStrut(6));
        pnlLoTrinh.add(btnLoTrinh);
        pnlLoTrinh.setVisible(false);
        formCuoi.add(pnlLoTrinh);
        cuoi.add(formCuoi, BorderLayout.CENTER);

        JPanel noiDung = new JPanel();
        noiDung.setOpaque(false);
        noiDung.setLayout(new BoxLayout(noiDung, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[]{kham, trai, cuoi}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
        }
        noiDung.add(kham);
        noiDung.add(Box.createVerticalStrut(12));
        noiDung.add(trai);
        noiDung.add(Box.createVerticalStrut(12));
        SurfacePanel soDo = taoSoDoRang();
        soDo.setAlignmentX(LEFT_ALIGNMENT);
        noiDung.add(soDo);
        JScrollPane cuonTrai = new JScrollPane(noiDung, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuonTrai.setBorder(null);
        cuonTrai.setOpaque(false);
        cuonTrai.getViewport().setOpaque(false);
        cuonTrai.getVerticalScrollBar().setUnitIncrement(16);

        JButton huy = PnlTongQuanQuanLy.button("Hủy thay đổi", null, false);
        huy.addActionListener(e -> {
            int chon = JOptionPane.showConfirmDialog(this,
                    "Hủy các thay đổi chưa lưu của phiếu khám?", "Xác nhận hủy",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (chon == JOptionPane.YES_OPTION) {
                xoaForm();
            }
        });
        JButton luu = PnlTongQuanQuanLy.button("Lưu & hoàn tất khám", LineIcon.Type.CHECK, true);
        luu.addActionListener(e -> hoanTat());
        JPanel thanTrang = bocBuoc(cuonTrai,
                "* Thông tin bắt buộc · Kiểm tra nội dung trước khi lưu vào bệnh án.", huy, luu);
        JPanel out = new JPanel(new BorderLayout(14, 0));
        out.setOpaque(false);
        out.add(thanTrang, BorderLayout.CENTER);
        JPanel cotPhai = new JPanel();
        cotPhai.setOpaque(false);
        cotPhai.setLayout(new BoxLayout(cotPhai, BoxLayout.Y_AXIS));
        phai.setAlignmentX(LEFT_ALIGNMENT);
        cuoi.setAlignmentX(LEFT_ALIGNMENT);
        cotPhai.add(phai);
        cotPhai.add(Box.createVerticalStrut(12));
        cotPhai.add(cuoi);
        JScrollPane cuonPhai = new JScrollPane(cotPhai, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        cuonPhai.setBorder(null);
        cuonPhai.setOpaque(false);
        cuonPhai.getViewport().setOpaque(false);
        cuonPhai.getVerticalScrollBar().setUnitIncrement(16);
        cuonPhai.setPreferredSize(new Dimension(390, 0));
        out.add(cuonPhai, BorderLayout.EAST);
        return out;
    }

    private final JLabel lblTienSu = new JLabel(" ");
    private final JPanel khungTienSu = new JPanel(new BorderLayout(0, 2)) {
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }
    };

    /**
     * Dựng khung tiền sử chỉ xem của bệnh nhân.
     */
    private JPanel taoKhungTienSu() {
        khungTienSu.setBorder(new EmptyBorder(8, 12, 8, 12));
        khungTienSu.setBackground(new Color(0xF5F7F8));
        JLabel nhan = new JLabel("Tiền sử · dị ứng · thuốc đang dùng");
        nhan.setFont(font(10));
        nhan.setForeground(MUTED);
        lblTienSu.setFont(font(12));
        lblTienSu.setForeground(TEXT);
        khungTienSu.add(nhan, BorderLayout.NORTH);
        khungTienSu.add(lblTienSu, BorderLayout.CENTER);
        return khungTienSu;
    }

    /**
     * Hiện tiền sử, dị ứng và thuốc đang dùng của bệnh nhân.
     */
    private void hienTienSu(String tienSu) {
        boolean co = tienSu != null && !tienSu.isBlank();
        lblTienSu.setText(co ? "<html>" + tienSu.trim().replace("&", "&amp;").replace("<", "&lt;")
                .replace("\n", "<br>") + "</html>" : "Chưa ghi nhận tiền sử, dị ứng");
        lblTienSu.setForeground(co ? TEXT : MUTED);
        khungTienSu.revalidate();
    }

    /**
     * Nút chip bo tròn, đổi màu khi được chọn.
     */
    private static final class ChipToggle extends javax.swing.JToggleButton {

        /**
         * Tạo chip với nhãn cho trước.
         */
        ChipToggle(String text) {
            super(text);
            setFont(font(11));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setBorder(new EmptyBorder(6, 14, 6, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            boolean on = isSelected();
            g2.setColor(on ? new Color(0xE6F4F5) : Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.setColor(on ? TEAL : BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
            g2.dispose();
            setForeground(on ? new Color(0x00696F) : MUTED);
            super.paintComponent(g);
        }
    }

    /**
     * Đặt kiểu chung cho nút chip.
     */
    private static void kieuChip(javax.swing.JToggleButton c) {
        if (c instanceof ChipToggle) {
            return;
        }
        c.setFont(font(11));
        c.setFocusPainted(false);
        c.setContentAreaFilled(false);
        c.setOpaque(true);
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Runnable ve = () -> {
            boolean on = c.isSelected();
            c.setBackground(on ? new Color(0xE6F4F5) : Color.WHITE);
            c.setForeground(on ? new Color(0x00696F) : MUTED);
            c.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(on ? TEAL : BORDER), new EmptyBorder(4, 12, 4, 12)));
        };
        c.addItemListener(e -> ve.run());
        ve.run();
    }

    // ---- sơ đồ răng nhúng trong màn Khám: chỉ hiện khi có dịch vụ làm theo răng ----
    private static final int[][] HANG_RANG = {
        {18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28},
        {48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38}};
    private final java.util.Map<Integer, javax.swing.JToggleButton> nutRang = new java.util.HashMap<>();
    private final JPanel hangDichVuRang = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final SurfacePanel theSoDoRang = new SurfacePanel(new BorderLayout(0, 10));
    private DichVu dvDangChonRang;
    private boolean dangVeSoDo;

    /**
     * Dựng sơ đồ 32 răng để chọn răng.
     */
    private SurfacePanel taoSoDoRang() {
        theSoDoRang.setBorder(new EmptyBorder(14, 16, 14, 16));
        theSoDoRang.add(tieuDeThe("Chọn răng", null), BorderLayout.NORTH);
        JPanel gia = new JPanel();
        gia.setOpaque(false);
        gia.setLayout(new BoxLayout(gia, BoxLayout.Y_AXIS));
        hangDichVuRang.setOpaque(false);
        hangDichVuRang.setAlignmentX(LEFT_ALIGNMENT);
        gia.add(hangDichVuRang);
        gia.add(Box.createVerticalStrut(10));
        for (int[] hang : HANG_RANG) {
            JPanel h = new JPanel(new FlowLayout(FlowLayout.CENTER, 4, 0));
            h.setOpaque(false);
            h.setAlignmentX(LEFT_ALIGNMENT);
            for (int i = 0; i < hang.length; i++) {
                int so = hang[i];
                javax.swing.JToggleButton b = new javax.swing.JToggleButton(String.valueOf(so));
                b.setFont(font(10));
                b.setFocusPainted(false);
                b.setMargin(new java.awt.Insets(0, 0, 0, 0));
                b.setPreferredSize(new Dimension(38, 44));
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                b.addActionListener(e -> {
                    if (!dangVeSoDo) {
                        doiRang(so, b.isSelected());
                    }
                });
                nutRang.put(so, b);
                h.add(b);
                if (i == 7) {
                    h.add(Box.createHorizontalStrut(10));
                }
            }
            gia.add(h);
            gia.add(Box.createVerticalStrut(6));
        }
        JLabel chuThich = new JLabel("Chữ xanh đậm, viền xanh: răng làm hôm nay · viền cam: dịch vụ khác");
        chuThich.setFont(font(10));
        chuThich.setForeground(MUTED);
        chuThich.setAlignmentX(LEFT_ALIGNMENT);
        gia.add(chuThich);
        theSoDoRang.add(gia, BorderLayout.CENTER);
        theSoDoRang.setVisible(false);
        return theSoDoRang;
    }

    /**
     * Chọn hoặc bỏ chọn một răng cho dịch vụ đang chọn.
     */
    private void doiRang(int so, boolean chon) {
        if (dvDangChonRang == null) {
            return;
        }
        java.util.TreeSet<Integer> ds = new java.util.TreeSet<>(
                com.quanlynhakhoa.util.SoRang.tach(rangTheoDV.get(dvDangChonRang)));
        if (chon) {
            ds.add(so);
        } else {
            ds.remove(so);
        }
        String moi = com.quanlynhakhoa.util.SoRang.ghep(new ArrayList<>(ds));
        if (moi == null || moi.isBlank()) {
            rangTheoDV.remove(dvDangChonRang);
        } else {
            rangTheoDV.put(dvDangChonRang, moi);
        }
        capNhatTomTat();
    }

    /**
     * Dựng lại chip dịch vụ và tô màu răng theo dịch vụ đang chọn.
     */
    private void capNhatSoDoRang() {
        List<DichVu> theoRang = daChon.stream().filter(DichVu::isTheoRang).toList();
        theSoDoRang.setVisible(!theoRang.isEmpty());
        if (theoRang.isEmpty()) {
            dvDangChonRang = null;
            return;
        }
        if (dvDangChonRang == null || !theoRang.contains(dvDangChonRang)) {
            dvDangChonRang = theoRang.get(0);
        }
        hangDichVuRang.removeAll();
        for (DichVu dv : theoRang) {
            javax.swing.JToggleButton chip = new ChipToggle(dv.getTenDV());
            kieuChip(chip);
            chip.setSelected(dv.equals(dvDangChonRang));
            chip.addActionListener(e -> {
                dvDangChonRang = dv;
                capNhatSoDoRang();
            });
            hangDichVuRang.add(chip);
        }
        dangVeSoDo = true;
        java.util.Set<Integer> hienTai = new java.util.HashSet<>(
                com.quanlynhakhoa.util.SoRang.tach(rangTheoDV.get(dvDangChonRang)));
        java.util.Set<Integer> khac = new java.util.HashSet<>();
        for (DichVu dv : daChon) {
            if (!dv.equals(dvDangChonRang)) {
                khac.addAll(com.quanlynhakhoa.util.SoRang.tach(rangTheoDV.get(dv)));
            }
        }
        for (var en : nutRang.entrySet()) {
            int so = en.getKey();
            javax.swing.JToggleButton b = en.getValue();
            boolean on = hienTai.contains(so);
            b.setSelected(on);
            b.setOpaque(true);
            b.setContentAreaFilled(false);
            b.setBackground(on ? new Color(0xBFE5E8) : Color.WHITE);
            b.setForeground(on ? new Color(0x00494D) : TEXT); // nền nút không tô được nên chữ trắng bị mất, dùng xanh đậm
            Color vien = khac.contains(so) ? new Color(0xC26A00) : (on ? TEAL : BORDER);
            b.setBorder(BorderFactory.createLineBorder(vien, khac.contains(so) ? 2 : 1));
        }
        dangVeSoDo = false;
        hangDichVuRang.revalidate();
        hangDichVuRang.repaint();
        theSoDoRang.revalidate();
    }

    /**
     * Đặt tiêu đề và nút quay lại mỗi khi mở phiếu.
     */
    private void datManKham() {
        lblTieuDe.setText("Thực hiện khám");
        lblPhuDe.setText("BS. " + taiKhoan.getNhanVien().getHoTenNV() + " · Phòng khám B-Clinic");
        btnHeaderBack.setText("Quay lại");
        setAction(btnHeaderBack, this::thoatKham);
        capNhatTomTat();
    }

    /**
     * Liệt kê mục còn thiếu trước khi in hoặc hoàn tất kế hoạch.
     */
    private List<String> mucConThieu() {
        List<String> thieu = new ArrayList<>();
        if (tcTrieuChung.giaTri().isBlank()) {
            thieu.add("Triệu chứng");
        }
        if (tcChanDoan.giaTri().isBlank()) {
            thieu.add("Chẩn đoán");
        }
        if (daChon.isEmpty()) {
            thieu.add("Dịch vụ điều trị");
        }
        for (DichVu dv : daChon) {
            if (laNhieuBuoi(dv) && dv.isTheoRang()) {
                if (!rangTheoDV.containsKey(dv)) {
                    thieu.add("Răng của \"" + dv.getTenDV() + "\"");
                } else if (!tinhTrangTheoDV.containsKey(dv)) {
                    thieu.add("Tình trạng răng của \"" + dv.getTenDV() + "\"");
                }
            }
        }
        if (coNhieuBuoi() && dpTaiKham.getDate() == null) {
            thieu.add("Ngày tái khám (dịch vụ nhiều buổi)");
        }
        return thieu;
    }

    /**
     * In kế hoạch điều trị ra PDF.
     */
    private void inKeHoachDieuTri() {
        if (dangKham == null || loTrinh == null || loTrinh.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Hãy lập lộ trình các buổi tiếp theo trước khi in.",
                    "Chưa thể in lộ trình", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        var kh = dangKham.getLichHen().getKhachHang();
        var hn = LocalDate.now(ZONE);
        String dichVuDot = daChon.stream().filter(this::laNhieuBuoi).map(DichVu::getTenDV)
                .collect(java.util.stream.Collectors.joining(", "));
        String rangHomNay = daChon.stream().filter(dv -> laNhieuBuoi(dv) && rangTheoDV.containsKey(dv))
                .map(rangTheoDV::get).collect(java.util.stream.Collectors.joining(","));
        List<com.quanlynhakhoa.ui.dialog.DlgKeHoachDieuTri.Buoi> buoi = new ArrayList<>();
        buoi.add(new com.quanlynhakhoa.ui.dialog.DlgKeHoachDieuTri.Buoi(hn.format(NGAY), "Hôm nay", rangHomNay,
                "Khám và điều trị đợt đầu"));
        for (var b : loTrinh) {
            buoi.add(new com.quanlynhakhoa.ui.dialog.DlgKeHoachDieuTri.Buoi(b.ngay().format(NGAY),
                    b.gio().toString(), b.rang(), b.noiDung()));
        }
        var hs = dangKham.getHoSoBenhAn();
        com.quanlynhakhoa.ui.dialog.DlgKeHoachDieuTri.hien(
                javax.swing.SwingUtilities.getWindowAncestor(this),
                new com.quanlynhakhoa.ui.dialog.DlgKeHoachDieuTri.DuLieu(
                        hs == null ? null : hs.getMaHSBA(), kh.getTenKH(),
                        kh.getNgaySinh() == null ? null : kh.getNgaySinh().format(NGAY), kh.getSdt(),
                        "Ngày " + hn.getDayOfMonth() + " tháng " + hn.getMonthValue() + " năm " + hn.getYear(),
                        taiKhoan.getNhanVien().getHoTenNV(), tcChanDoan.giaTri().trim(), dichVuDot, buoi));
    }

    /**
     * Gom các ô đang nhập thành bản nháp.
     */
    private String taoBanNhap() {
        java.util.Properties p = new java.util.Properties();
        java.util.function.BiConsumer<String, String> dat = (k, v) -> {
            if (v != null && !v.isBlank()) {
                p.setProperty(k, v);
            }
        };
        dat.accept("trieuChung", tcTrieuChung.giaTri());
        dat.accept("chanDoan", tcChanDoan.giaTri());
        dat.accept("rangChanDoan", rangChanDoan);
        if (cboCls.getSelectedIndex() > 0) {
            p.setProperty("clsChon", cboCls.getSelectedItem().toString());
        }
        dat.accept("clsKhac", txtClsKhac.getText());
        if (chkXacNhan.isSelected()) {
            p.setProperty("xacNhan", "1");
        }
        dat.accept("loiDan", txtLoiDan.getText());
        dat.accept("noiDungTaiKham", txtNoiDungTaiKham.getText());
        int n = 0;
        for (DichVu dv : daChon) {
            p.setProperty("dv." + n, dv.getMaDV() + "|" + rangTheoDV.getOrDefault(dv, "") + "|"
                    + "|" + tinhTrangTheoDV.getOrDefault(dv, ""));
            n++;
        }
        if (p.isEmpty()) {
            return null;
        }
        java.io.StringWriter w = new java.io.StringWriter();
        try {
            p.store(w, null);
        } catch (java.io.IOException e) {
            return null;
        }
        return w.toString();
    }

    /**
     * Khôi phục các ô nhập từ bản nháp.
     */
    private void khoiPhucBanNhap(String nhap) {
        java.util.Properties p = new java.util.Properties();
        try {
            p.load(new java.io.StringReader(nhap));
        } catch (java.io.IOException | IllegalArgumentException e) {
            return;
        }
        txtTrieuChung.setText(p.getProperty("trieuChung", txtTrieuChung.getText()));
        txtChanDoan.setText(p.getProperty("chanDoan", ""));
        rangChanDoan = p.getProperty("rangChanDoan");
        btnRangChanDoan.setText(rangChanDoan == null ? "Chọn răng"
                : com.quanlynhakhoa.util.SoRang.hienThi(rangChanDoan));
        String chonCls = p.getProperty("clsChon");
        for (int i = 1; chonCls == null && i < cboCls.getItemCount() - 1; i++) { // bản nháp cũ: lấy mục đầu tiên đã tích
            if (p.containsKey("cls." + (i - 1))) {
                chonCls = cboCls.getItemAt(i);
            }
        }
        if (chonCls == null && !p.getProperty("clsKhac", "").isBlank()) {
            chonCls = CLS_KHAC;
        }
        cboCls.setSelectedItem(chonCls == null ? cboCls.getItemAt(0) : chonCls);
        txtClsKhac.setText(p.getProperty("clsKhac", ""));
        chkXacNhan.setSelected(p.containsKey("xacNhan"));
        txtLoiDan.setText(p.getProperty("loiDan", ""));
        txtNoiDungTaiKham.setText(p.getProperty("noiDungTaiKham", ""));
        daChon.clear();
        rangTheoDV.clear();
        tinhTrangTheoDV.clear();
        for (int n = 0; p.containsKey("dv." + n); n++) {
            String[] kv = p.getProperty("dv." + n).split("\\|", 4);
            for (DichVu dv : dsDichVu) {
                if (dv.getMaDV().equals(kv[0])) {
                    daChon.add(dv);
                    if (kv.length > 1 && !kv[1].isBlank()) {
                        rangTheoDV.put(dv, kv[1]);
                    }
                    if (kv.length > 3 && !kv[3].isBlank()) {
                        tinhTrangTheoDV.put(dv, kv[3]);
                    }
                    break;
                }
            }
        }
        dungBangDichVu();
        capNhatTomTat();
    }

    /**
     * Lấy chỉ định cận lâm sàng đang chọn.
     */
    private String chiDinhCls() {
        if (cboCls.getSelectedIndex() <= 0) {
            return null;
        }
        if (CLS_KHAC.equals(cboCls.getSelectedItem())) {
            return txtClsKhac.getText().isBlank() ? null : txtClsKhac.getText().trim();
        }
        return cboCls.getSelectedItem().toString();
    }

    /**
     * Cấu hình bảng dịch vụ dùng làm nguồn lọc.
     */
    private void cauHinhBangDichVu() {
        tblDichVu.setRowHeight(48);
        tblDichVu.setFont(font(11));
        tblDichVu.setShowVerticalLines(false);
        tblDichVu.setGridColor(new Color(0xEDF1F5));
        tblDichVu.setFillsViewportHeight(true);
        tblDichVu.setSelectionBackground(Color.WHITE);
        tblDichVu.setSelectionForeground(TEXT);
        tblDichVu.getTableHeader().setFont(bold(10));
        tblDichVu.getTableHeader().setBackground(new Color(0xF7F9FB));
        tblDichVu.getTableHeader().setForeground(MUTED);
        tblDichVu.getTableHeader().setReorderingAllowed(false);
        int[] rong = {48, 210, 250, 90, 60};
        for (int i = 0; i < rong.length; i++) {
            tblDichVu.getColumnModel().getColumn(i).setPreferredWidth(rong[i]);
            tblDichVu.getColumnModel().getColumn(i).setMaxWidth(
                    i == 1 || i == 2 ? Integer.MAX_VALUE : rong[i] + 20);
        }
        DefaultTableCellRenderer phai = new DefaultTableCellRenderer();
        phai.setHorizontalAlignment(SwingConstants.RIGHT);
        tblDichVu.getColumnModel().getColumn(3).setCellRenderer(phai);
        modelDichVu.addTableModelListener(e -> {
            if (!dangDungBang && e.getColumn() == 0) {
                dongBoChon();
                capNhatTomTat();
            }
        });
    }

    // ---------------------------------------------------------------- helpers UI
    /**
     * Tạo ô nhập văn bản nhiều dòng.
     */
    private static JTextArea area(int rows) {
        JTextArea a = new JTextArea(rows, 20);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setFont(font(11));
        a.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
        return a;
    }

    /**
     * Tạo ô văn bản nhiều dòng có nhãn.
     */
    private static JPanel oVanBan(String nhan, JTextArea area) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(nhan);
        l.setFont(font(10));
        l.setForeground(MUTED);
        p.add(l, BorderLayout.NORTH);
        p.add(new JScrollPane(area), BorderLayout.CENTER);
        p.setBorder(new EmptyBorder(0, 0, 8, 0));
        return p;
    }

    /**
     * Tạo ô nhập có nhãn từ một thành phần bất kỳ.
     */
    private static JPanel oNhap(String nhan, Component field) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setOpaque(false);
        JLabel l = new JLabel(nhan);
        l.setFont(font(10));
        l.setForeground(MUTED);
        if (field instanceof JTextField tf) {
            tf.setFont(font(11));
            tf.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
        }
        if (field instanceof JComboBox<?> cb) {
            cb.setFont(font(11));
        }
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        p.setBorder(new EmptyBorder(0, 0, 8, 0));
        return p;
    }

    /**
     * Tạo tiêu đề cho thẻ, kèm thành phần bên phải.
     */
    private static JPanel tieuDeThe(String tieuDe, Component phai) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JLabel t = new JLabel(tieuDe);
        t.setFont(bold(14));
        t.setForeground(TEXT);
        p.add(t, BorderLayout.WEST);
        if (phai != null) {
            JPanel wrap = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            wrap.setOpaque(false);
            wrap.add(phai);
            p.add(wrap, BorderLayout.EAST);
        }
        p.setBorder(new EmptyBorder(0, 0, 2, 0));
        return p;
    }

    /**
     * Bọc nội dung kèm ghi chú và nút ở chân.
     */
    private static JPanel bocBuoc(Component noiDung, String ghiChu, JButton trai, JButton phai) {
        JPanel wrap = new JPanel(new BorderLayout(0, 12));
        wrap.setOpaque(false);
        wrap.add(noiDung, BorderLayout.CENTER);
        JPanel chan = new JPanel(new BorderLayout(10, 0));
        chan.setOpaque(false);
        JLabel note = new JLabel(ghiChu);
        note.setFont(font(10));
        note.setForeground(MUTED);
        chan.add(note, BorderLayout.WEST);
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.setOpaque(false);
        if (trai != null) {
            nut.add(trai);
        }
        nut.add(phai);
        chan.add(nut, BorderLayout.EAST);
        wrap.add(chan, BorderLayout.SOUTH);
        return wrap;
    }

    /**
     * Tạo nhãn dạng chip: đã nhập thì nền xanh nhạt, chưa nhập thì nền xám.
     */
    private static JLabel chip(String text, boolean daCo) {
        JLabel l = new JLabel(text);
        l.setFont(font(10));
        l.setForeground(daCo ? TEAL : MUTED);
        l.setOpaque(true);
        l.setBackground(daCo ? new Color(0xE6F4F5) : new Color(0xF1F4F8));
        l.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(daCo ? new Color(0xB5DDE0) : new Color(0xDCE4EE)),
                new EmptyBorder(1, 8, 1, 8)));
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return l;
    }

    /**
     * Tạo nhãn dạng liên kết bấm được.
     */
    private static JLabel linkLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(bold(11));
        l.setForeground(TEAL);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return l;
    }

    /**
     * Tạo nhãn dạng viên thuốc có màu chữ và nền.
     */
    private static PillLabel pill(String text, Color fg, Color bg) {
        PillLabel l = new PillLabel();
        l.setFont(bold(10));
        l.set(text, fg, bg);
        return l;
    }

    // ---------------------------------------------------------------- logic
    /**
     * Mở phiếu để khám và nạp dữ liệu vào màn khám.
     */
    private void moKham(PhieuKham pk) {
        dangKham = pk;
        var kh = pk.getLichHen().getKhachHang();
        lblAvatar.setText(initials(kh.getTenKH()));
        lblTen.setText(kh.getTenKH());
        String tuoi = kh.getNgaySinh() == null ? ""
                : " (" + Period.between(kh.getNgaySinh(), LocalDate.now(ZONE)).getYears() + " tuổi)";
        lblMeta.setText(kh.getMaKH() + " · " + (kh.isGioiTinh() ? "Nam" : "Nữ") + " · "
                + (kh.getNgaySinh() == null ? "—" : kh.getNgaySinh().format(NGAY)) + tuoi);
        lblDichVuTop.setText(pk.getLichHen().getDichVu().getTenDV());
        hienTienSu(pk.getHoSoBenhAn() == null ? null : pk.getHoSoBenhAn().getTienSuBenh());
        lblLichHen.setText(pk.getLichHen().getNgayGioHen().format(NGAY_GIO) + " · Phòng khám B-Clinic");
        xoaForm();
        theTrang.show(pnlTrang, THE_KHAM);
        datManKham();
        // triệu chứng khách khai lúc đặt lịch / tiếp nhận: điền sẵn để nha sĩ không nhập lại
        String khaiLucDat = pk.getLichHen().getGhiChu();
        if (khaiLucDat != null && !khaiLucDat.isBlank()) {
            txtTrieuChung.setText(khaiLucDat.trim());
        }
        if (dsDichVu.isEmpty()) {
            taiDichVu();
        } else {
            chonDichVuGoc();
        }
    }

    /**
     * Chọn sẵn dịch vụ gốc của lịch hẹn hoặc khôi phục bản nháp.
     */
    private void chonDichVuGoc() {
        if (dangKham != null && dangKham.getBanNhap() != null && !dangKham.getBanNhap().isBlank()) {
            khoiPhucBanNhap(dangKham.getBanNhap()); // có bản nháp thì dùng, không chọn lại dịch vụ gốc
            return;
        }
        if (dangKham == null || dangKham.getLichHen() == null
                || dangKham.getLichHen().getDichVu() == null) {
            return;
        }
        String maGoc = dangKham.getLichHen().getDichVu().getMaDV();
        for (DichVu dv : dsDichVu) {
            if (maGoc.equals(dv.getMaDV())) {
                daChon.add(dv);
                dungBangDichVu();
                capNhatTomTat();
                return;
            }
        }
    }

    /**
     * Mở hồ sơ bệnh nhân đang khám.
     */
    private void moHoSoBenhNhan() {
        if (dangKham == null || dangKham.getLichHen() == null) {
            JOptionPane.showMessageDialog(this, "Chưa có phiếu khám để xem hồ sơ.",
                    "Thông báo", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        KhachHang kh = dangKham.getLichHen().getKhachHang();
        new javax.swing.SwingWorker<KhachHangDAO.TomTat, Void>() {
            @Override
            protected KhachHangDAO.TomTat doInBackground() {
                return new KhachHangDAO().timKiemTomTat(kh.getMaKH()).stream()
                        .filter(t -> t.khachHang().getMaKH().equals(kh.getMaKH()))
                        .findFirst().orElse(null);
            }

            @Override
            protected void done() {
                try {
                    KhachHangDAO.TomTat tt = get();
                    if (tt == null) {
                        JOptionPane.showMessageDialog(PnlKham.this,
                                "Không tìm thấy hồ sơ bệnh nhân.", "Thông báo",
                                JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    DlgHoSoKhachHang.hien(javax.swing.SwingUtilities.getWindowAncestor(PnlKham.this),
                            tt, () -> {
                            });
                } catch (java.util.concurrent.ExecutionException e) {
                    HopThoaiLoi.hien(PnlKham.this, e.getCause(), "Không thể mở hồ sơ bệnh nhân.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Thoát phiếu đang mở, lưu bản nháp và trả phiếu về chờ khám.
     */
    private void thoatKham() {
        PhieuKham pk = dangKham;
        if (pk == null) {
            quayLaiDanhSach();
            return;
        }
        String nhap = taoBanNhap();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                phieuKhamDAO.datLaiChoKham(pk.getMaPK());
                phieuKhamDAO.luuBanNhap(pk.getMaPK(), nhap); // mở lại phiếu sẽ khôi phục phần đã nhập
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    baoLoi(e.getCause());
                }
                quayLaiDanhSach();
            }
        }.execute();
    }

    /**
     * Quay về danh sách phiếu.
     */
    private void quayLaiDanhSach() {
        if (khiQuayLai != null) {
            Runnable callback = khiQuayLai;
            khiQuayLai = null;
            callback.run();
            return;
        }
        theTrang.show(pnlTrang, THE_DANH_SACH);
        taiDanhSach();
    }

    /**
     * Xóa trắng các ô nhập của màn khám.
     */
    private void xoaForm() {
        tcTrieuChung.reset();
        tcChanDoan.reset();
        txtLoiDan.setText("");
        for (JTextField f : new JTextField[]{txtNoiDungTaiKham}) {
            f.setText("");
        }
        rangChanDoan = null;
        btnRangChanDoan.setText("Chọn răng");
        txtClsKhac.setText("");
        cboCls.setSelectedIndex(0);
        dpTaiKham.setDate(null);
        cboGioTaiKham.setSelectedIndex(0);
        loTrinh = null;
        chkXacNhan.setSelected(false);
        daChon.clear();
        rangTheoDV.clear();
        tinhTrangTheoDV.clear();
        dungBangDichVu();
        capNhatTomTat();
    }

    /**
     * Lấy chuỗi hiển thị vị trí răng chẩn đoán.
     */
    private String giaTriViTri() {
        return rangChanDoan == null ? "" : com.quanlynhakhoa.util.SoRang.hienThi(rangChanDoan);
    }

    /**
     * Kiểm tra đã nhập triệu chứng và chẩn đoán.
     */
    private boolean kiemTraBuoc1() {
        if (tcTrieuChung.giaTri().isBlank() || tcChanDoan.giaTri().isBlank()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập đủ các trường bắt buộc (*).",
                    "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        return true;
    }

    /**
     * Gán một hành động duy nhất cho nút.
     */
    private static void setAction(JButton b, Runnable r) {
        for (var al : b.getActionListeners()) {
            b.removeActionListener(al);
        }
        b.addActionListener(e -> r.run());
    }

    /**
     * Tải danh mục dịch vụ chạy nền.
     */
    private void taiDichVu() {
        /**
         * Kết quả tải dịch vụ: danh sách và mã dịch vụ hay dùng.
         */
        record DuLieuDichVu(List<DichVu> ds, List<String> phoBien) {

        }
        new SwingWorker<DuLieuDichVu, Void>() {
            @Override
            protected DuLieuDichVu doInBackground() {
                return new DuLieuDichVu(dichVuDAO.timKiem("", true),
                        dichVuDAO.layMaPhoBien(SO_NGAY_PHO_BIEN, SO_DICH_VU_PHO_BIEN));
            }

            @Override
            protected void done() {
                try {
                    DuLieuDichVu dl = get();
                    dsDichVu.clear();
                    dsDichVu.addAll(dl.ds());
                    maPhoBien.clear();
                    maPhoBien.addAll(dl.phoBien());
                    napLoaiDichVu();
                    chonDichVuGoc();
                    dungBangDichVu();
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
     * Nạp danh sách loại dịch vụ vào ô chọn danh mục.
     */
    private void napLoaiDichVu() {
        Set<String> loai = new LinkedHashSet<>();
        for (DichVu dv : dsDichVu) {
            if (dv.getLoaiDichVu() != null && dv.getLoaiDichVu().getTenLoaiDV() != null) {
                loai.add(dv.getLoaiDichVu().getTenLoaiDV());
            }
        }
        cboLoaiDichVu.removeAllItems();
        cboLoaiDichVu.addItem("Tất cả danh mục");
        loai.forEach(cboLoaiDichVu::addItem);
    }

    /**
     * Dựng lại bảng dịch vụ theo từ khóa và danh mục.
     */
    private void dungBangDichVu() {
        String khoa = txtTimDichVu.getText() == null ? "" : txtTimDichVu.getText();
        Object loaiSel = cboLoaiDichVu.getSelectedItem();
        String loai = loaiSel == null || cboLoaiDichVu.getSelectedIndex() <= 0 ? null : loaiSel.toString();
        dangDungBang = true;
        modelDichVu.setRowCount(0);
        dsHienThi.clear();
        for (DichVu dv : nguonDichVu(khoa.isBlank() && loai == null)) {
            boolean hopKhoa = khoa.isBlank()
                    || DinhDang.khopTuKhoa(dv.getTenDV() + " " + dv.getMaDV(), khoa);
            boolean hopLoai = loai == null || (dv.getLoaiDichVu() != null
                    && loai.equals(dv.getLoaiDichVu().getTenLoaiDV()));
            if (hopKhoa && hopLoai) {
                dsHienThi.add(dv);
                String loTrinh = dv.getLoTrinhDichVu();
                String ten = "<html><b>" + escapeHtml(dv.getTenDV()) + "</b>";
                if (dv.isNhieuBuoi()) {
                    ten += "<br><span style='color:#007B83;font-size:9px'>Nhiều buổi</span>";
                }
                ten += "</html>";
                String lo = loTrinh == null ? "—"
                        : "<html><div style='width:230px'>" + escapeHtml(loTrinh) + "</div></html>";
                modelDichVu.addRow(new Object[]{
                    daChon.contains(dv),
                    ten,
                    lo,
                    money(dv.getDonGia()),
                    "Lần"});
            }
        }
        dangDungBang = false;
    }

    /**
     * Dựng danh sách gợi ý dịch vụ dưới ô tìm.
     */
    private void taoGoiY() {
        popGoiY.setFocusable(false);
        popGoiY.setBorder(BorderFactory.createLineBorder(BORDER));
        lstGoiY.setFocusable(false);
        lstGoiY.setFixedCellHeight(38);
        lstGoiY.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        lstGoiY.setCellRenderer((list, dv, i, chon, focus) -> {
            JPanel p = new JPanel(new BorderLayout(10, 0));
            p.setBorder(new EmptyBorder(0, 12, 0, 12));
            p.setBackground(chon ? new Color(0xE6F4F5) : Color.WHITE);
            String nhan = escapeHtml(dv.getTenDV()) + (dv.isTheoRang() ? " <font color='#007B83' size='2'>· Theo răng</font>" : "")
                    + (dv.isNhieuBuoi() ? " <font color='#B26B00' size='2'>· Nhiều buổi</font>" : "");
            JLabel ten = new JLabel("<html>" + nhan + "</html>");
            ten.setFont(font(11));
            JLabel gia = new JLabel(money(dv.getDonGia()));
            gia.setFont(font(11));
            gia.setForeground(MUTED);
            p.add(ten, BorderLayout.CENTER);
            p.add(gia, BorderLayout.EAST);
            return p;
        });
        lstGoiY.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                int i = lstGoiY.locationToIndex(e.getPoint());
                if (i >= 0) {
                    themTuGoiY(modelGoiY.get(i));
                }
            }
        });
        popGoiY.setLayout(new BorderLayout());
        popGoiY.add(lstGoiY, BorderLayout.CENTER); // kéo giãn hết bề rộng popup
    }

    /**
     * Cập nhật danh sách gợi ý theo từ khóa đang gõ.
     */
    private void capNhatGoiY(boolean dauKhiTrong) {
        modelGoiY.clear();
        if (txtTimDichVu.getText().isBlank() && !dauKhiTrong) {
            popGoiY.setVisible(false);
            return;
        }
        dsHienThi.stream().filter(dv -> !daChon.contains(dv)).limit(6).forEach(modelGoiY::addElement);
        if (modelGoiY.isEmpty() || !txtTimDichVu.isShowing()) {
            popGoiY.setVisible(false);
            return;
        }
        lstGoiY.setSelectedIndex(0);
        popGoiY.setPopupSize(txtTimDichVu.getWidth(), modelGoiY.size() * 38 + 4);
        if (!popGoiY.isVisible()) {
            popGoiY.show(txtTimDichVu, 0, txtTimDichVu.getHeight() + 2);
        } else {
            popGoiY.revalidate();
            popGoiY.repaint();
        }
        txtTimDichVu.requestFocusInWindow();
    }

    /**
     * Thêm dịch vụ được chọn từ gợi ý.
     */
    private void themTuGoiY(DichVu dv) {
        popGoiY.setVisible(false);
        if (!daChon.contains(dv)) {
            daChon.add(dv);
        }
        txtTimDichVu.setText("");
        dungBangDichVu();
        capNhatTomTat();
        txtTimDichVu.requestFocusInWindow();
    }

    /**
     * Lọc lại dịch vụ theo từ khóa và danh mục.
     */
    private void locDichVu() {
        dungBangDichVu();
        capNhatGoiY(false);
    }

    /**
     * Lấy danh sách dịch vụ nguồn: hay dùng khi chưa lọc, ngược lại toàn bộ.
     */
    private List<DichVu> nguonDichVu(boolean chiPhoBien) {
        if (!chiPhoBien) {
            return dsDichVu;
        }
        List<DichVu> kq = new ArrayList<>();
        for (String ma : maPhoBien) {
            dsDichVu.stream().filter(dv -> ma.equals(dv.getMaDV())).findFirst().ifPresent(kq::add);
        }
        for (DichVu dv : daChon) {
            if (!kq.contains(dv)) {
                kq.add(dv);
            }
        }
        return kq;
    }

    /**
     * Đồng bộ dịch vụ đã chọn từ bảng.
     */
    private void dongBoChon() {
        for (int i = 0; i < dsHienThi.size() && i < modelDichVu.getRowCount(); i++) {
            DichVu dv = dsHienThi.get(i);
            boolean sel = Boolean.TRUE.equals(modelDichVu.getValueAt(i, 0));
            if (sel) {
                daChon.add(dv);
            } else {
                daChon.remove(dv);
                rangTheoDV.remove(dv);
            }
        }
    }

    /**
     * Tính số lượng của thủ thuật theo số răng đã chọn.
     */
    private int soLuong(DichVu dv) {
        int n = com.quanlynhakhoa.util.SoRang.dem(rangTheoDV.get(dv));
        return n == 0 ? 1 : n;
    }

    /**
     * Tính tổng tiền các dịch vụ đã chọn.
     */
    private BigDecimal tongTien() {
        return daChon.stream().map(dv -> dv.getDonGia().multiply(BigDecimal.valueOf(soLuong(dv))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /**
     * Cập nhật phần tóm tắt dịch vụ và tổng tiền.
     */
    private void capNhatTomTat() {
        pnlDongTomTat.removeAll();
        for (DichVu dv : daChon) {
            JPanel dong = new JPanel(new BorderLayout());
            dong.setOpaque(false);
            dong.setAlignmentX(LEFT_ALIGNMENT);
            dong.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
            dong.setBorder(new EmptyBorder(3, 0, 3, 0));
            int sl = soLuong(dv);
            String rang = rangTheoDV.get(dv);
            JLabel ten = new JLabel(dv.getTenDV()
                    + (dv.isNhieuBuoi() ? " (nhiều buổi)" : "") + " × " + sl);
            ten.setFont(font(11));
            ten.setForeground(TEXT);
            JLabel gia = new JLabel(money(dv.getDonGia().multiply(BigDecimal.valueOf(sl))));
            gia.setFont(font(11));
            gia.setForeground(TEXT);
            gia.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
            gia.setPreferredSize(new Dimension(92, 22)); // cố định bề rộng để các nút Chọn răng thẳng cột
            JButton btnRang = new JButton(rang == null ? "Chọn răng" : com.quanlynhakhoa.util.SoRang.hienThi(rang));
            btnRang.setFont(font(10));
            btnRang.setMargin(new java.awt.Insets(1, 6, 1, 6));
            btnRang.setToolTipText("Chọn răng trên sơ đồ ở phía trên; số lượng bằng số răng đã chọn");
            btnRang.addActionListener(e -> {
                dvDangChonRang = dv; // bấm răng trên sơ đồ phía trên để chọn cho dịch vụ này
                capNhatSoDoRang();
                theSoDoRang.scrollRectToVisible(new java.awt.Rectangle(0, 0, theSoDoRang.getWidth(), theSoDoRang.getHeight()));
            });
            JPanel phaiDong = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            phaiDong.setOpaque(false);
            if (dv.isTheoRang()) {
                phaiDong.add(btnRang);
            } else {
                rangTheoDV.remove(dv);
                tinhTrangTheoDV.remove(dv);
            }
            phaiDong.add(gia);
            JLabel bo = new JLabel("✕");
            bo.setFont(bold(11));
            bo.setForeground(MUTED);
            bo.setToolTipText("Bỏ dịch vụ này khỏi chỉ định");
            bo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            bo.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    daChon.remove(dv);
                    rangTheoDV.remove(dv);
                    tinhTrangTheoDV.remove(dv);
                    dungBangDichVu(); // bỏ tích ở bảng chọn
                    capNhatTomTat();
                }
            });
            phaiDong.add(bo);
            dong.add(ten, BorderLayout.CENTER); // tên dài thì bị cắt, giá và nút chọn răng luôn thẳng cột bên phải
            dong.add(phaiDong, BorderLayout.EAST);
            pnlDongTomTat.add(dong);
            if (dv.isTheoRang() && rang != null) {
                String tt = tinhTrangTheoDV.get(dv);
                JLabel tinhTrang = chip(tt == null ? "+ Tình trạng răng" : "Tình trạng: " + tt, tt != null);
                tinhTrang.setToolTipText("Tình trạng của răng đã chọn cho dịch vụ này, ví dụ: sâu răng, viêm tủy");
                tinhTrang.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseClicked(MouseEvent e) {
                        String moi = JOptionPane.showInputDialog(PnlKham.this,
                                "Tình trạng răng (" + dv.getTenDV() + "):", tinhTrangTheoDV.getOrDefault(dv, ""));
                        if (moi == null) {
                            return;
                        }
                        moi = moi.replace('|', '/').trim();
                        if (moi.length() > 200) {
                            moi = moi.substring(0, 200);
                        }
                        if (moi.isEmpty()) {
                            tinhTrangTheoDV.remove(dv);
                        } else {
                            tinhTrangTheoDV.put(dv, moi);
                        }
                        capNhatTomTat();
                    }
                });
                JPanel hangPhu = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                hangPhu.setOpaque(false);
                hangPhu.setAlignmentX(LEFT_ALIGNMENT);
                hangPhu.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
                hangPhu.add(tinhTrang);
                pnlDongTomTat.add(hangPhu);
            }
            pnlDongTomTat.add(Box.createVerticalStrut(4));
        }
        if (daChon.isEmpty()) {
            JLabel trong = new JLabel("Chưa chọn dịch vụ điều trị.");
            trong.setFont(font(11));
            trong.setForeground(MUTED);
            trong.setAlignmentX(LEFT_ALIGNMENT);
            pnlDongTomTat.add(trong);
        }
        // lịch hẹn chỉ giữ chỗ theo dịch vụ khám mặc định; chọn nhiều dịch vụ có thể vượt khung đó
        int tong = daChon.stream().mapToInt(DichVu::getThoiLuong).sum();
        lblThoiLuong.setText("Thời lượng dự kiến: " + tong + " phút");
        tblDichVu.repaint();
        boolean nhieuBuoi = coNhieuBuoi();
        pnlTaiKhamDon.setVisible(!nhieuBuoi);
        pnlLoTrinh.setVisible(nhieuBuoi);
        capNhatNhanLoTrinh();
        lblDaChon.setText(daChon.isEmpty() ? "Chưa chọn dịch vụ"
                : "Đã chọn " + daChon.size() + " dịch vụ"
                + (nhieuBuoi ? " · cần hẹn buổi kế tiếp" : ""));
        lblTong.setText(money(tongTien()));
        String cd = tcChanDoan.giaTri().isBlank() ? "Chưa có chẩn đoán" : tcChanDoan.giaTri().trim();
        if (!giaTriViTri().isBlank()) {
            cd += " · " + giaTriViTri();
        }
        lblChanDoanTomTat.setText(cd);
        pnlDongTomTat.revalidate();
        pnlDongTomTat.repaint();
        capNhatSoDoRang();
    }

    private JLabel inKeHoach;

    /**
     * Mở hộp lập lộ trình các buổi tiếp theo.
     */
    private void moLoTrinh() {
        if (dangKham == null || dangKham.getLichHen() == null) {
            return;
        }
        var lh = dangKham.getLichHen();
        String tenDot = daChon.stream().filter(this::laNhieuBuoi).map(DichVu::getTenDV)
                .collect(java.util.stream.Collectors.joining(", "));
        var kq = com.quanlynhakhoa.ui.dialog.DlgLoTrinh.mo(javax.swing.SwingUtilities.getWindowAncestor(this), tenDot,
                lh.getKhachHang().getMaKH(), lh.getNhaSi().getMaNV(), lh.getDichVu().getMaDV(), loTrinh);
        if (kq != null) {
            loTrinh = kq;
            capNhatNhanLoTrinh();
        }
    }

    /**
     * Cập nhật nhãn và nút theo lộ trình đã lập.
     */
    private void capNhatNhanLoTrinh() {
        boolean co = loTrinh != null && !loTrinh.isEmpty();
        if (inKeHoach != null) {
            inKeHoach.setVisible(co);
        }
        btnLoTrinh.setText(co ? "Thay đổi lộ trình" : "Lập lộ trình");
        lblLoTrinh.setText(!co ? "Chưa có lộ trình các buổi tiếp theo."
                : "Đã lập " + (loTrinh.size() + 1) + " buổi, kết thúc " + loTrinh.get(loTrinh.size() - 1).ngay()
                .format(NGAY) + ".");
    }

    /**
     * Kiểm tra dịch vụ có làm nhiều buổi.
     */
    private boolean laNhieuBuoi(DichVu dv) {
        return dv.isNhieuBuoi();
    }

    /**
     * Kiểm tra có dịch vụ nhiều buổi đang chọn.
     */
    private boolean coNhieuBuoi() {
        return daChon.stream().anyMatch(this::laNhieuBuoi);
    }

    /**
     * Lấy nội dung tái khám đã nhập.
     */
    private String noiDungTaiKham() {
        return txtNoiDungTaiKham.getText().trim();
    }

    /**
     * Lưu và hoàn tất phiếu khám.
     */
    private void hoanTat() {
        if (!kiemTraBuoc1()) {
            return;
        }
        for (DichVu dv : daChon) {
            if (dv.isTheoRang() && !rangTheoDV.containsKey(dv)) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn răng cho dịch vụ \"" + dv.getTenDV() + "\".",
                        "Thiếu răng điều trị", JOptionPane.WARNING_MESSAGE);
                return;
            }
        }
        if (daChon.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa chọn dịch vụ điều trị.",
                    "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (coNhieuBuoi() && (loTrinh == null || loTrinh.isEmpty())) {
            JOptionPane.showMessageDialog(this,
                    "Dịch vụ đã chọn điều trị nhiều buổi. Vui lòng bấm \"Lập lộ trình\" để chọn các buổi tiếp theo.",
                    "Thiếu lộ trình điều trị", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (txtLoiDan.getText().isBlank()) {
            int chon = JOptionPane.showConfirmDialog(this,
                    "Bạn chưa nhập lời dặn, vẫn muốn hoàn tất?", "Xác nhận",
                    JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (chon != JOptionPane.YES_OPTION) {
                return;
            }
        }
        // ô giờ tái khám có dạng "08:00–08:30": lấy 5 ký tự đầu làm giờ bắt đầu
        boolean theoLoTrinh = coNhieuBuoi();
        Object gio = cboGioTaiKham.getSelectedItem();
        LocalDate ngayTK = theoLoTrinh ? loTrinh.get(0).ngay() : dpTaiKham.getDate() == null ? null
                : dpTaiKham.getDate().toInstant().atZone(ZONE).toLocalDate();
        java.time.LocalTime gioTK = theoLoTrinh ? loTrinh.get(0).gio()
                : ngayTK == null || gio == null || "—".equals(gio.toString()) ? null
                : java.time.LocalTime.parse(gio.toString().substring(0, 5));
        String noiDungTK = theoLoTrinh && loTrinh.get(0).noiDung() != null ? loTrinh.get(0).noiDung() : noiDungTaiKham();
        List<ChiTietPhieuKham> chiTiet = new ArrayList<>();
        try {
            dangKham.setLoiDan(txtLoiDan.getText());
            dangKham.setLamSang(new PhieuKham.LamSang(tcTrieuChung.giaTri(), tcChanDoan.giaTri(), giaTriViTri(),
                    ngayTK, gioTK, noiDungTK,
                    chkXacNhan.isSelected() ? taiKhoan.getNhanVien().getMaNV() : null, null,
                    chiDinhCls()));
            for (DichVu dv : daChon) {
                ChiTietPhieuKham ct = new ChiTietPhieuKham(0, null, null, dv.getDonGia(), soLuong(dv),
                        rangTheoDV.containsKey(dv) ? "Răng" : "Lần", BigDecimal.ZERO,
                        null, dangKham, dv, taiKhoan.getNhanVien());
                ct.setRangSo(rangTheoDV.get(dv));
                ct.setTinhTrangRang(tinhTrangTheoDV.get(dv));
                chiTiet.add(ct);
            }
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cảnh báo", JOptionPane.WARNING_MESSAGE);
            return;
        }
        java.time.LocalDateTime henTaiKham = ngayTK == null || gioTK == null ? null : ngayTK.atTime(gioTK);
        String ghiChuTaiKham = noiDungTK == null || noiDungTK.isBlank() ? null : noiDungTK;
        List<PhieuKhamDAO.BuoiThem> buoiThem = new ArrayList<>();
        if (theoLoTrinh) {
            for (var b : loTrinh.subList(1, loTrinh.size())) {
                buoiThem.add(new PhieuKhamDAO.BuoiThem(b.ngay().atTime(b.gio()), b.rang(), b.noiDung()));
            }
        }
        boolean nhieuBuoiLuc = coNhieuBuoi();
        String tenDot = daChon.stream().filter(this::laNhieuBuoi).map(DichVu::getTenDV)
                .collect(java.util.stream.Collectors.joining(", "));
        String rangLanSau = theoLoTrinh ? loTrinh.get(0).rang() : null;
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                boolean vuaBatDau = false;
                if (dangKham.getTrangThai() == TrangThaiPhieuKham.CHO_KHAM) {
                    vuaBatDau = phieuKhamDAO.batDauKham(dangKham.getMaPK());
                }
                try {
                    phieuKhamDAO.hoanTatPhieuKham(dangKham, chiTiet, henTaiKham == null ? null
                            : new PhieuKhamDAO.TaiKham(henTaiKham, ghiChuTaiKham,
                                    nhieuBuoiLuc ? "Điều trị " + tenDot : null, rangLanSau == null || rangLanSau.isBlank() ? null : rangLanSau,
                                    buoiThem));
                } catch (RuntimeException ex) {
                    if (vuaBatDau) {
                        try {
                            phieuKhamDAO.datLaiChoKham(dangKham.getMaPK()); // lưu lỗi thì phiếu không kẹt ở "Đang khám"
                        } catch (RuntimeException ignored) {
                            // giữ lỗi gốc để báo cho người dùng
                        }
                    }
                    throw ex;
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    String canhBao = get();
                    JOptionPane.showMessageDialog(PnlKham.this,
                            "Đã hoàn tất khám và tạo hóa đơn chờ thanh toán."
                            + (henTaiKham != null && canhBao == null ? "\nĐã đặt lịch tái khám." : "")
                            + (canhBao == null ? "" : "\n" + canhBao),
                            canhBao == null ? "Thành công" : "Cảnh báo",
                            canhBao == null ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
                    quayLaiDanhSach();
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
     * Hiện thông báo lỗi khi lưu thất bại.
     */
    private void baoLoi(Throwable loi) {
        if (loi instanceof BusinessException) {
            JOptionPane.showMessageDialog(this, loi.getMessage(), "Cảnh báo", JOptionPane.WARNING_MESSAGE);
        } else if (loi instanceof DataAccessException) {
            JOptionPane.showMessageDialog(this, "Không thể tải/ lưu dữ liệu khám.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Đã xảy ra lỗi, vui lòng thử lại.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Thoát ký tự đặc biệt của HTML.
     */
    private static String escapeHtml(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    /**
     * Lấy chữ cái đầu của tên để làm avatar.
     */
    private static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "BN";
        }
        String[] tu = name.trim().split("\\s+");
        if (tu.length == 1) {
            return tu[0].substring(0, Math.min(2, tu[0].length())).toUpperCase(Locale.ROOT);
        }
        String a = tu[tu.length - 2].substring(0, 1);
        String b = tu[tu.length - 1].substring(0, 1);
        return (a + b).toUpperCase(Locale.ROOT);
    }

    /**
     * Định dạng số tiền hiển thị.
     */
    private static String money(BigDecimal value) {
        NumberFormat nf = NumberFormat.getNumberInstance(Locale.of("vi", "VN"));
        nf.setMaximumFractionDigits(0);
        return nf.format(value) + " đ";
    }

    /**
     * Nạp ô giờ tái khám bằng các khung còn trống của chính nha sĩ khám; khung
     * đã có lịch thì ẩn.
     */
    private int dotNapGio;

    /**
     * Nạp các giờ tái khám còn trống của ngày đã chọn.
     */
    private void napGioTaiKham() {
        final int dot = ++dotNapGio; // bỏ kết quả của lần nạp cũ khi đổi ngày/đổi phiếu nhanh
        gioDaTai = false;
        gioTrong.clear();
        cboGioTaiKham.setModel(new javax.swing.DefaultComboBoxModel<>(new String[]{"—"}));
        cboGioTaiKham.setToolTipText(null);
        if (dpTaiKham.getDate() == null || dangKham == null || dangKham.getLichHen() == null) {
            return;
        }
        LocalDate ngay = dpTaiKham.getDate().toInstant().atZone(ZONE).toLocalDate();
        var lh = dangKham.getLichHen();
        String maKH = lh.getKhachHang().getMaKH();
        new SwingWorker<List<java.time.LocalDateTime>, Void>() {
            @Override
            protected List<java.time.LocalDateTime> doInBackground() {
                return lichHenDAO.goiYKhungTrong(maKH, lh.getNhaSi().getMaNV(), lh.getDichVu().getMaDV(), ngay);
            }

            @Override
            protected void done() {
                if (dot != dotNapGio) {
                    return;
                }
                try {
                    List<java.time.LocalDateTime> ds = get();
                    ds.forEach(g -> gioTrong.add(g.toLocalTime().toString()));
                    // hiện cả khung đã có lịch (làm mờ, không chọn được) để thấy rõ ngày kín giờ nào
                    List<String> tatCa = new ArrayList<>();
                    tatCa.add("—");
                    for (int h = 8; h < 17; h++) {
                        tatCa.add(String.format("%02d:00", h));
                        tatCa.add(String.format("%02d:30", h));
                    }
                    ds.forEach(g -> {
                        if (!tatCa.contains(g.toLocalTime().toString())) {
                            tatCa.add(g.toLocalTime().toString());
                        }
                    });
                    gioDaTai = true;
                    cboGioTaiKham.setModel(new javax.swing.DefaultComboBoxModel<>(tatCa.toArray(new String[0])));
                    if (ds.isEmpty()) {
                        cboGioTaiKham.setToolTipText("Ngày này nha sĩ không còn giờ trống, chọn ngày khác.");
                    }
                } catch (CancellationException ignored) {
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    cboGioTaiKham.setToolTipText(e.getCause().getMessage());
                }
            }
        }.execute();
    }

    /**
     * Tạo danh sách các khung giờ tái khám.
     */
    private static String[] taoGioSlot() {
        List<String> slot = new ArrayList<>();
        slot.add("—");
        for (int h = 8; h < 17; h++) {
            slot.add(String.format("%02d:00–%02d:30", h, h));
            slot.add(String.format("%02d:30–%02d:00", h, h + 1));
        }
        return slot.toArray(new String[0]);
    }

    /**
     * Tạo ô chọn ngày tái khám.
     */
    private JPanel taoONgay() {
        dpTaiKham.setDateFormatString("dd/MM/yyyy");
        QuyDinhLichHen quyDinh = QuyDinhLichHen.macDinh();
        LocalDate homNay = LocalDate.now(ZONE);
        LocalDate min = homNay.plusDays(quyDinh.taiKhamMinNgay());
        LocalDate max = homNay.plusDays(quyDinh.taiKhamMaxNgay());
        dpTaiKham.setMinSelectableDate(Date.from(min.atStartOfDay(ZONE).toInstant()));
        dpTaiKham.setMaxSelectableDate(Date.from(max.atTime(23, 59, 59).atZone(ZONE).toInstant()));
        dpTaiKham.setDate(null);
        dpTaiKham.addPropertyChangeListener("date", e -> napGioTaiKham());
        dpTaiKham.setFont(font(11));
        dpTaiKham.setOpaque(false);
        dpTaiKham.setBorder(null);
        try {
            com.toedter.calendar.JCalendar jc = dpTaiKham.getJCalendar();
            jc.setLocale(Locale.of("vi", "VN"));
            jc.setPreferredSize(new Dimension(360, 300));
            jc.setWeekOfYearVisible(false);
            jc.setDecorationBackgroundVisible(false);
            jc.setDecorationBordersVisible(false);
            jc.setTodayButtonVisible(false); // ngày tối thiểu là sau hôm nay vài ngày
            jc.setNullDateButtonVisible(false);
            jc.getDayChooser().setBackground(Color.WHITE);
            jc.getDayChooser().setDecorationBackgroundColor(TEAL_LIGHT);
            jc.getDayChooser().setWeekdayForeground(TEXT);
            jc.getMonthChooser().setFont(bold(13));
            jc.getYearChooser().setFont(bold(13));
        } catch (RuntimeException ignored) {
        }
        if (dpTaiKham.getDateEditor().getUiComponent() instanceof JComponent c) {
            c.setFont(font(11));
            c.setForeground(TEXT);
            c.setOpaque(false);
            c.setBorder(null);
            c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            c.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    dpTaiKham.getCalendarButton().doClick();
                }
            });
        }
        JButton btn = dpTaiKham.getCalendarButton();
        btn.setText("");
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(1, 32));
        JLabel icon = new JLabel(new LineIcon(LineIcon.Type.CALENDAR, MUTED, 16));
        icon.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        icon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                btn.doClick();
            }
        });
        JPanel oNgay = new JPanel(new BorderLayout(8, 0));
        oNgay.setBackground(Color.WHITE);
        oNgay.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER), new EmptyBorder(4, 9, 4, 9)));
        oNgay.add(dpTaiKham, BorderLayout.CENTER);
        oNgay.add(icon, BorderLayout.EAST);
        return oNgay;
    }

    /**
     * Ô nhập có nhãn, cho nhập tự do.
     */
    private final class TruongChon extends JPanel {

        private final JComponent input;

        /**
         * Tạo ô nhập với nhãn và thành phần nhập.
         */
        TruongChon(String nhan, JComponent input, Runnable ignored) {
            super(new BorderLayout(0, 4));
            setOpaque(false);
            setBorder(new EmptyBorder(0, 0, 8, 0));
            this.input = input;
            JLabel l = new JLabel(nhan);
            l.setFont(font(10));
            l.setForeground(MUTED);
            if (input instanceof JTextField tf) {
                tf.setFont(font(11));
                tf.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER), new EmptyBorder(6, 8, 6, 8)));
            }
            add(l, BorderLayout.NORTH);
            add(input instanceof JTextField ? input : new JScrollPane(input), BorderLayout.CENTER);
        }

        /**
         * Lấy nội dung đã nhập.
         */
        String giaTri() {
            return input instanceof JTextArea a ? a.getText().trim()
                    : ((JTextField) input).getText().trim();
        }

        /**
         * Xóa nội dung đã nhập.
         */
        void reset() {
            if (input instanceof JTextArea a) {
                a.setText("");
            } else {
                ((JTextField) input).setText("");
            }
        }
    }

    /**
     * Nền tròn cho avatar viết tắt tên bệnh nhân.
     */
    private static final class AvatarLabel extends JPanel {

        /**
         * Tạo avatar bọc nhãn viết tắt.
         */
        AvatarLabel(JLabel noiDung) {
            super(new BorderLayout());
            setOpaque(false);
            setPreferredSize(new Dimension(48, 48));
            add(noiDung, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(TEAL_LIGHT);
            int d = Math.min(getWidth(), getHeight());
            g2.fillOval((getWidth() - d) / 2, (getHeight() - d) / 2, d, d);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /**
     * Nhãn dạng viên thuốc bo tròn có nền màu.
     */
    private static final class PillLabel extends JLabel {

        private Color bg = new Color(0xF0F2F5);

        /**
         * Tạo nhãn viên thuốc rỗng.
         */
        PillLabel() {
            super("", SwingConstants.CENTER);
            setOpaque(false);
            setBorder(new EmptyBorder(4, 10, 4, 10));
        }

        /**
         * Đặt chữ, màu chữ và màu nền của nhãn.
         */
        void set(String text, Color fg, Color bg) {
            setText(text);
            setForeground(fg);
            this.bg = bg;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
