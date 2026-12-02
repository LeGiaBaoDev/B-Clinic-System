package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.ui.component.LineIcon;
import com.quanlynhakhoa.ui.component.NutChuong;
import com.quanlynhakhoa.ui.component.PopupThongBao;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.GREEN;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.RED;
import static com.quanlynhakhoa.ui.component.UiConstants.RED_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL_LIGHT;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;

/**
 * Màn làm việc của quản lý: tổng quan, nhân viên, dịch vụ, báo cáo, voucher và
 * sao lưu.
 */
public class PnlQuanLy extends JPanel {

    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color AMBER = new Color(0xB26B00);
    private static final Color AMBER_LIGHT = new Color(0xFFF4DE);

    private final TaiKhoan taiKhoan;
    private final Runnable dangXuat;
    private final CardLayout cards = new CardLayout();
    private final JPanel pnlCards = new JPanel(cards);
    private final Map<String, JButton> menu = new LinkedHashMap<>();
    private final JLabel lblTrang = label("Tổng quan", bold(18), TEXT);
    private final PnlTongQuanQuanLy pnlTongQuan;
    private PnlNhanVien pnlNhanVien;
    private PnlLichLamViec pnlLichLamViec;
    private PnlLichCaNhan pnlLichCaNhan;
    private PnlDichVu pnlDichVu;
    private PnlVoucher pnlVoucher;
    private PnlBaoCao pnlBaoCao;
    private final JLabel lblCaHienTai = label("Đang tải ca làm việc...", font(11), MUTED);
    private final JLabel lblKetNoi = label("● Đang tải dữ liệu", font(10), MUTED);
    private final JLabel lblDongBo = label("Đang tải dữ liệu...", font(10), MUTED);
    private final JLabel lblDongHo = label("", font(10), MUTED);
    private final javax.swing.Timer dongHo = new javax.swing.Timer(1000, e -> capNhatDongHo());
    private final javax.swing.Timer huyQuaGio = com.quanlynhakhoa.util.TuHuyLichQuaGio.tao();
    private JButton btnLamMoi;
    private NutChuong btnThongBao;
    private java.util.List<com.quanlynhakhoa.entity.DonNghiPhep> donChoDuyet = java.util.List.of();

    /**
     * Dựng màn quản lý cho tài khoản đang đăng nhập.
     */
    public PnlQuanLy(TaiKhoan taiKhoan, Runnable dangXuat) {
        super(new BorderLayout());
        this.taiKhoan = java.util.Objects.requireNonNull(taiKhoan);
        this.dangXuat = java.util.Objects.requireNonNull(dangXuat);
        setBackground(BACKGROUND);
        pnlTongQuan = new PnlTongQuanQuanLy(tenNgan(), this::moTrang);
        pnlCards.add(pnlTongQuan, "Tổng quan");
        add(taoSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(taoHeader(), BorderLayout.NORTH);
        main.add(pnlCards, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
        add(taoTrangThai(), BorderLayout.SOUTH);
        pnlTongQuan.langNgheTaiDuLieu(this::capNhatTrangThaiTai);
        capNhatDongHo();
        moTrang("Tổng quan");
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "refresh");
        getActionMap().put("refresh", new AbstractAction() {
            public void actionPerformed(ActionEvent e) {
                lamMoiTrangHienTai();
            }
        });
    }

    /**
     * Dựng thanh điều hướng dọc bên trái.
     */
    private JPanel taoSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SURFACE);
        sidebar.setPreferredSize(new Dimension(208, 0));
        sidebar.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER));
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setBorder(new EmptyBorder(24, 12, 0, 12));
        JPanel brand = new JPanel();
        brand.setOpaque(false);
        brand.setLayout(new BoxLayout(brand, BoxLayout.Y_AXIS));
        brand.setBorder(new EmptyBorder(2, 9, 21, 9));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        var resource = getClass().getResource("/images/logo.png");
        if (resource != null) {
            ImageIcon original = new ImageIcon(resource);
            JLabel logo = new JLabel(new ImageIcon(original.getImage().getScaledInstance(164, 58, Image.SCALE_SMOOTH)));
            logo.setAlignmentX(LEFT_ALIGNMENT);
            brand.add(logo);
        } else {
            brand.add(label("B-CLINIC", bold(26), TEAL));
        }
        brand.add(Box.createVerticalStrut(9));
        brand.add(label("PHÒNG KHÁM NHA KHOA", font(10), new Color(0x608480)));
        top.add(brand);
        addMenu(top, "Tổng quan", LineIcon.Type.GRID);
        addMenu(top, "Nhân viên", LineIcon.Type.PEOPLE);
        addMenu(top, "Dịch vụ", LineIcon.Type.CLIPBOARD);
        addMenu(top, "Lịch làm việc", LineIcon.Type.CALENDAR);
        addMenu(top, "Lịch trực", LineIcon.Type.CALENDAR);
        addMenu(top, "Báo cáo", LineIcon.Type.CHART);
        addMenu(top, "Voucher", LineIcon.Type.VOUCHER);
        addMenu(top, "Sao lưu", LineIcon.Type.CLIPBOARD);
        JScrollPane scrollMenu = new JScrollPane(top);
        scrollMenu.setBorder(BorderFactory.createEmptyBorder());
        scrollMenu.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollMenu.getViewport().setBackground(SURFACE);
        scrollMenu.getVerticalScrollBar().setUnitIncrement(16);
        sidebar.add(scrollMenu, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(new EmptyBorder(12, 12, 10, 12));
        JPanel branch = new JPanel();
        branch.setBackground(TEAL_LIGHT);
        branch.setLayout(new BoxLayout(branch, BoxLayout.Y_AXIS));
        branch.setBorder(new EmptyBorder(13, 13, 13, 10));
        branch.setAlignmentX(LEFT_ALIGNMENT);
        branch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 88));
        branch.add(label("Phòng khám B-Clinic", bold(12), TEXT));
        branch.add(Box.createVerticalStrut(7));
        lblCaHienTai.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        lblKetNoi.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        branch.add(lblCaHienTai);
        branch.add(Box.createVerticalStrut(6));
        branch.add(lblKetNoi);
        bottom.add(branch);
        bottom.add(Box.createVerticalStrut(16));
        JButton help = plainButton("Trợ giúp & hướng dẫn", LineIcon.Type.HELP, MUTED);
        help.setFont(font(12));
        help.setAlignmentX(LEFT_ALIGNMENT);
        help.addActionListener(e -> com.quanlynhakhoa.ui.dialog.DlgTroGiup.hien(this, com.quanlynhakhoa.entity.enums.VaiTro.QUANLY));
        bottom.add(help);
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(taoNutDangXuat());
        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    /**
     * Thêm một mục menu vào sidebar.
     */
    private void addMenu(JPanel parent, String text, LineIcon.Type icon) {
        JButton button = plainButton(text, icon, MUTED);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        button.setPreferredSize(new Dimension(184, 44));
        button.setBorder(new EmptyBorder(10, 14, 10, 12));
        button.setIconTextGap(13);
        button.addActionListener(e -> moTrang(text));
        menu.put(text, button);
        parent.add(button);
        parent.add(Box.createVerticalStrut(5));
    }

    /**
     * Dựng nút Đăng xuất dưới thanh điều hướng.
     */
    private JButton taoNutDangXuat() {
        JButton logout = new JButton("Đăng xuất");
        logout.setLayout(new BorderLayout());
        logout.setHorizontalAlignment(SwingConstants.LEFT);
        logout.setFont(bold(13));
        logout.setForeground(RED);
        logout.setIcon(new LineIcon(LineIcon.Type.LOGOUT, RED, 16));
        logout.setIconTextGap(11);
        logout.setBorder(new EmptyBorder(10, 13, 10, 12));
        logout.setBackground(RED_LIGHT);
        logout.setContentAreaFilled(true);
        logout.setOpaque(true);
        logout.setBorderPainted(false);
        logout.setFocusPainted(false);
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.setAlignmentX(LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        logout.addActionListener(e -> dangXuat.run());
        return logout;
    }

    /**
     * Dựng thanh tiêu đề phía trên.
     */
    private JPanel taoHeader() {
        JPanel header = new JPanel(new BorderLayout(20, 0));
        header.setBackground(SURFACE);
        header.setPreferredSize(new Dimension(0, 78));
        header.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(14, 24, 14, 24)));
        header.add(lblTrang, BorderLayout.WEST);
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        controls.setOpaque(false);

        NutChuong bell = new NutChuong();
        btnThongBao = bell;
        bell.addActionListener(e -> hienThongBao());
        controls.add(bell);
        JSeparator separator = new JSeparator(SwingConstants.VERTICAL);
        separator.setPreferredSize(new Dimension(1, 30));
        controls.add(separator);
        JButton profile = taoTaiKhoan();
        controls.add(profile);
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(controls);
        header.add(center, BorderLayout.EAST);
        return header;
    }

    /**
     * Cập nhật số việc cần xử lý trên chuông.
     */
    private void capNhatBadge() {
        btnThongBao.setSoLuong(pnlTongQuan.thongBaoLich().size() + donChoDuyet.size());
        new SwingWorker<java.util.List<com.quanlynhakhoa.entity.DonNghiPhep>, Void>() {
            @Override
            protected java.util.List<com.quanlynhakhoa.entity.DonNghiPhep> doInBackground() {
                return new com.quanlynhakhoa.dao.DonNghiPhepDAO().layDonQuanLy().stream()
                        .filter(d -> d.getTrangThai() == com.quanlynhakhoa.entity.enums.TrangThaiDonNghiPhep.CHO_DUYET).toList();
            }

            @Override
            protected void done() {
                try {
                    donChoDuyet = get();
                    btnThongBao.setSoLuong(pnlTongQuan.thongBaoLich().size() + donChoDuyet.size());
                } catch (Exception ignored) {
                    // giữ số cũ nếu tải lỗi
                }
            }
        }.execute();
    }

    /**
     * Hiện danh sách lịch và đơn đang chờ.
     */
    private void hienThongBao() {
        java.util.List<PopupThongBao.Dong> ds = new java.util.ArrayList<>();
        for (var d : donChoDuyet) {
            ds.add(new PopupThongBao.Dong(null, "Đơn nghỉ phép chờ duyệt", d.getLyDo(), "Chờ duyệt",
                    AMBER, AMBER_LIGHT, () -> moTrang("Lịch làm việc")));
        }
        ds.addAll(pnlTongQuan.thongBaoLich().stream().map(lh -> {
            boolean daDen = lh.trangThai() == TrangThaiLichHen.DA_DEN;
            String nhaSi = lh.nhaSi() == null || lh.nhaSi().isBlank()
                    ? "Chưa phân công nha sĩ" : "Nha sĩ: " + lh.nhaSi();
            return new PopupThongBao.Dong(
                    lh.ngayGio().format(GIO),
                    lh.benhNhan(),
                    nhaSi,
                    daDen ? "Đã đến" : "Đã đặt",
                    daDen ? GREEN : AMBER,
                    daDen ? new Color(0xE7F7EF) : AMBER_LIGHT,
                    () -> moTrang("Tổng quan"));
        }).toList());
        PopupThongBao.hien(btnThongBao, "Thông báo", ds, "Không có thông báo mới.");
    }

    /**
     * Dựng nút tài khoản ở góc phải header.
     */
    private JButton taoTaiKhoan() {
        JButton profile = new JButton();
        stylePlain(profile);
        profile.setLayout(new BorderLayout(12, 0));
        profile.setPreferredSize(new Dimension(228, 45));
        JLabel avatar = new JLabel(vietTat(), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(TEAL_LIGHT);
                g.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
                g.dispose();
                super.paintComponent(graphics);
            }
        };
        avatar.setFont(bold(13));
        avatar.setForeground(TEAL);
        avatar.setPreferredSize(new Dimension(38, 38));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.add(label(tenDayDu(), bold(12), TEXT));
        text.add(Box.createVerticalStrut(3));
        text.add(label("Quản lý", font(10), MUTED));
        profile.add(avatar, BorderLayout.WEST);
        profile.add(text, BorderLayout.CENTER);
        profile.setCursor(Cursor.getDefaultCursor());
        profile.setToolTipText("Tài khoản " + taiKhoan.getTenTK());
        return profile;
    }

    /**
     * Dựng thanh trạng thái cuối trang.
     */
    private JPanel taoTrangThai() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(SURFACE);
        footer.setPreferredSize(new Dimension(0, 24));
        footer.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER), new EmptyBorder(2, 16, 2, 16)));
        JPanel status = new JPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        status.setOpaque(false);
        status.add(label("B-Clinic   |", font(10), MUTED));
        status.add(lblDongBo);
        btnLamMoi = new JButton("Làm mới (F5)");
        stylePlain(btnLamMoi);
        btnLamMoi.setFont(font(10));
        btnLamMoi.setForeground(TEAL);
        btnLamMoi.setBorder(BorderFactory.createEmptyBorder());
        btnLamMoi.addActionListener(e -> lamMoiTrangHienTai());
        status.add(btnLamMoi);
        footer.add(status, BorderLayout.WEST);
        footer.add(lblDongHo, BorderLayout.EAST);
        return footer;
    }

    @Override
    public void addNotify() {
        super.addNotify();
        dongHo.start();
        huyQuaGio.start();
    }

    @Override
    public void removeNotify() {
        dongHo.stop();
        huyQuaGio.stop();
        super.removeNotify();
    }

    /**
     * Cập nhật đồng hồ trên thanh trạng thái.
     */
    private void capNhatDongHo() {
        LocalDateTime now = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        lblDongHo.setText(now.format(DateTimeFormatter.ofPattern("HH:mm · EEEE, dd/MM/yyyy", java.util.Locale.forLanguageTag("vi-VN"))));
    }

    /**
     * Hiện trạng thái tải dữ liệu tổng quan.
     */
    private void capNhatTrangThaiTai(PnlTongQuanQuanLy.TrangThaiTai state) {
        btnLamMoi.setEnabled(!state.dangTai());
        if (state.dangTai()) {
            lblDongBo.setText("Đang cập nhật dữ liệu...");
            lblDongBo.setForeground(MUTED);
            return;
        }
        if (state.loi() != null) {
            lblDongBo.setText(state.duLieu() == null ? "Không tải được dữ liệu" : "Cập nhật lỗi · dữ liệu lúc " + state.duLieu().capNhatLuc().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
            lblDongBo.setForeground(new Color(0xC94C48));
            lblDongBo.setToolTipText(state.loi());
            lblKetNoi.setText("● Chưa cập nhật được");
            lblKetNoi.setForeground(new Color(0xC94C48));
            return;
        }
        var data = state.duLieu();
        lblDongBo.setText("Đã cập nhật lúc " + data.capNhatLuc().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        lblDongBo.setForeground(MUTED);
        lblDongBo.setToolTipText(null);
        lblKetNoi.setText("● Đã cập nhật dữ liệu");
        lblKetNoi.setForeground(GREEN);
        var ca = data.caHienTai();
        String name = ca == null ? "" : switch (ca.caTruc()) {
            case "CA_SANG" ->
                "Ca sáng";
            case "CA_CHIEU" ->
                "Ca chiều";
            default ->
                "Ca cả ngày";
        };
        lblCaHienTai.setText(ca == null ? "Không có ca hiện tại" : name + " · " + ca.batDau().format(DateTimeFormatter.ofPattern("HH:mm")) + "–" + ca.ketThuc().format(DateTimeFormatter.ofPattern("HH:mm")));
        capNhatBadge();
    }

    /**
     * Làm mới trang đang mở.
     */
    private void lamMoiTrangHienTai() {
        if ("Lịch trực".equals(lblTrang.getText()) && pnlLichCaNhan != null) {
            pnlLichCaNhan.lamMoiDuLieu();
        } else if ("Nhân viên".equals(lblTrang.getText()) && pnlNhanVien != null) {
            pnlNhanVien.lamMoiDuLieu();
        } else if ("Lịch làm việc".equals(lblTrang.getText()) && pnlLichLamViec != null) {
            pnlLichLamViec.lamMoiDuLieu();
        } else if ("Dịch vụ".equals(lblTrang.getText()) && pnlDichVu != null) {
            pnlDichVu.lamMoiDuLieu();
        } else if ("Báo cáo".equals(lblTrang.getText()) && pnlBaoCao != null) {
            pnlBaoCao.lamMoi();
        } else if ("Voucher".equals(lblTrang.getText()) && pnlVoucher != null) {
            pnlVoucher.lamMoiDuLieu();
        } else {
            pnlTongQuan.lamMoiDuLieu();
        }
    }

    /**
     * Chuyển sang trang theo tên và làm mới nội dung.
     */
    public void moTrang(String name) {
        if (!"Tổng quan".equals(name) && !menu.containsKey(name)) {
            return;
        }
        if ("Sao lưu".equals(name) && java.util.Arrays.stream(pnlCards.getComponents()).noneMatch(c -> name.equals(c.getName()))) {
            pnlCards.add(new PnlSaoLuu(() -> {
                com.quanlynhakhoa.util.SessionManager.getInstance().logout();
                Window owner = SwingUtilities.getWindowAncestor(this);
                if (owner != null) {
                    owner.dispose();
                }
                new com.quanlynhakhoa.ui.frame.FrmDangNhap().setVisible(true);
            }), name);
        }
        if ("Lịch trực".equals(name)) {
            if (pnlLichCaNhan == null) {
                pnlLichCaNhan = new PnlLichCaNhan();
                pnlCards.add(pnlLichCaNhan, name);
            }
            pnlLichCaNhan.lamMoiDuLieu();
        }
        if ("Nhân viên".equals(name)) {
            if (pnlNhanVien == null) {
                pnlNhanVien = new PnlNhanVien();
                pnlCards.add(pnlNhanVien, name);
            }
            pnlNhanVien.lamMoiDuLieu();
        }
        if ("Lịch làm việc".equals(name) && pnlLichLamViec == null) {
            pnlLichLamViec = new PnlLichLamViec();
            pnlCards.add(pnlLichLamViec, name);
        }
        if ("Lịch làm việc".equals(name)) {
            pnlLichLamViec.lamMoiDuLieu();
        }
        if ("Dịch vụ".equals(name) && pnlDichVu == null) {
            pnlDichVu = new PnlDichVu();
            pnlCards.add(pnlDichVu, name);
        }
        if ("Dịch vụ".equals(name)) {
            pnlDichVu.lamMoiDuLieu();
        }
        if ("Voucher".equals(name)) {
            if (pnlVoucher == null) {
                pnlVoucher = new PnlVoucher();
                pnlCards.add(pnlVoucher, name);
            }
            pnlVoucher.lamMoiDuLieu();
        }
        if ("Báo cáo".equals(name)) { // trang Báo cáo hoạt động (doanh thu, dịch vụ, lịch hẹn)
            if (pnlBaoCao == null) {
                pnlBaoCao = new PnlBaoCao();
                pnlCards.add(pnlBaoCao, name);
            }
            pnlBaoCao.lamMoi();
        }

        cards.show(pnlCards, name);
        lblTrang.setText(name);
        menu.forEach((title, button) -> {
            boolean selected = title.equals(name);
            button.setOpaque(false);
            button.putClientProperty("dashboard.selected", selected);
            button.repaint();
            button.setForeground(selected ? TEAL : TEXT);
            button.setFont(selected ? bold(14) : font(14));
            LineIcon.Type icon = switch (title) {
                case "Tổng quan" ->
                    LineIcon.Type.GRID;
                case "Nhân viên" ->
                    LineIcon.Type.PEOPLE;
                case "Dịch vụ" ->
                    LineIcon.Type.CLIPBOARD;
                case "Lịch làm việc", "Lịch trực" ->
                    LineIcon.Type.CALENDAR;
                case "Báo cáo" ->
                    LineIcon.Type.CHART;
                case "Voucher" ->
                    LineIcon.Type.VOUCHER;
                default ->
                    LineIcon.Type.SETTINGS;
            };
            button.setIcon(new LineIcon(icon, selected ? TEAL : MUTED, 17));
        });
    }

    /**
     * Lấy họ tên đầy đủ của người dùng.
     */
    private String tenDayDu() {
        return taiKhoan.getNhanVien() == null ? "Quản lý" : taiKhoan.getNhanVien().getHoTenNV();
    }

    /**
     * Lấy tên ngắn của người dùng.
     */
    private String tenNgan() {
        String[] words = tenDayDu().trim().split("\\s+");
        return words.length > 1 ? words[words.length - 2] + " " + words[words.length - 1] : words[0];
    }

    /**
     * Lấy chữ viết tắt tên cho ảnh đại diện.
     */
    private String vietTat() {
        String[] words = tenNgan().split("\\s+");
        StringBuilder s = new StringBuilder();
        for (String word : words) {
            if (!word.isEmpty()) {
                s.append(word.charAt(0));
            }
        }
        return s.toString().toUpperCase(java.util.Locale.ROOT);
    }

    /**
     * Tạo nút phẳng có biểu tượng.
     */
    private static JButton plainButton(String text, LineIcon.Type icon, Color color) {
        JButton button = new JButton(text, new LineIcon(icon, color, 17)) {
            @Override
            protected void paintComponent(Graphics graphics) {
                if (Boolean.TRUE.equals(getClientProperty("dashboard.selected"))) {
                    Graphics2D g = (Graphics2D) graphics.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(TEAL_LIGHT);
                    g.fillRoundRect(0, 0, getWidth(), getHeight(), 5, 5);
                    g.dispose();
                }
                super.paintComponent(graphics);
            }
        };
        stylePlain(button);
        button.setFont(font(14));
        button.setForeground(TEXT);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        return button;
    }

    /**
     * Áp kiểu nút phẳng.
     */
    private static void stylePlain(JButton button) {
        button.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty("JButton.buttonType", "borderless");
    }

    /**
     * Tạo nhãn với font và màu.
     */
    static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }
}
