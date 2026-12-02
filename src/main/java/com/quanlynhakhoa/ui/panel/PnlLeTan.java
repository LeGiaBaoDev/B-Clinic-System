package com.quanlynhakhoa.ui.panel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.KeyStroke;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.dao.LichHenDAO;
import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.entity.enums.TrangThaiLichHen;
import com.quanlynhakhoa.entity.enums.VaiTro;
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
 * Màn làm việc của lễ tân: tiếp nhận, lịch hẹn, hóa đơn và báo cáo.
 */
public class PnlLeTan extends JPanel {

    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DONG_HO
            = DateTimeFormatter.ofPattern("HH:mm · EEEE, dd/MM/yyyy", Locale.of("vi", "VN"));
    private static final DateTimeFormatter GIO = DateTimeFormatter.ofPattern("HH:mm");
    private static final Color AMBER = new Color(0xB26B00);
    private static final Color AMBER_LIGHT = new Color(0xFFF4DE);

    private final TaiKhoan taiKhoan;
    private final Runnable dangXuat;
    private PnlTongQuanLeTan pnlTongQuan;
    private PnlKhachHang pnlKhachHang;
    private PnlTiepNhan pnlTiepNhan;
    private PnlLichCaNhan pnlLichCaNhan;
    private PnlDoanhThuNgay pnlDoanhThuNgay;
    private PnlLichHen pnlLichHen;
    private PnlHoaDon pnlHoaDon;
    private final CardLayout cards = new CardLayout();
    private final JPanel pnlCards = new JPanel(cards);
    private final Map<String, JButton> menu = new LinkedHashMap<>();
    private final JLabel lblTrang = new JLabel("Bệnh nhân");
    private final JLabel lblDongHo = new JLabel();
    private final javax.swing.Timer dongHo = new javax.swing.Timer(1000, e -> capNhatDongHo());
    private final javax.swing.Timer huyQuaGio = com.quanlynhakhoa.util.TuHuyLichQuaGio.tao();
    private NutChuong btnThongBao;

    /**
     * Dựng màn lễ tân cho tài khoản đang đăng nhập.
     */
    public PnlLeTan(TaiKhoan taiKhoan, Runnable dangXuat) {
        super(new BorderLayout());
        this.taiKhoan = java.util.Objects.requireNonNull(taiKhoan);
        this.dangXuat = java.util.Objects.requireNonNull(dangXuat);
        if (taiKhoan.getVaiTro() != VaiTro.LETAN) {
            throw new IllegalArgumentException("Màn hình này chỉ dành cho lễ tân.");
        }
        setBackground(BACKGROUND);
        pnlCards.setOpaque(false);
        add(taoSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(BACKGROUND);
        main.add(taoHeader(), BorderLayout.NORTH);
        main.add(pnlCards, BorderLayout.CENTER);
        main.add(taoTrangThai(), BorderLayout.SOUTH);
        add(main, BorderLayout.CENTER);
        capNhatDongHo();
        dongHo.start();

        // Binding phím F5 để làm mới trang hiện tại
        getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .put(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), "lamMoiTrangHienTai");
        getActionMap().put("lamMoiTrangHienTai", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                lamMoiTrangHienTai();
            }
        });

        moTrang("Tổng quan");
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
            JLabel logo = new JLabel(new ImageIcon(original.getImage()
                    .getScaledInstance(164, 58, java.awt.Image.SCALE_SMOOTH)));
            logo.setAlignmentX(LEFT_ALIGNMENT);
            brand.add(logo);
        } else {
            brand.add(menuLabel("B-CLINIC", bold(26), TEAL));
        }
        brand.add(Box.createVerticalStrut(9));
        brand.add(menuLabel("PHÒNG KHÁM NHA KHOA", font(10), new Color(0x608480)));
        top.add(brand);

        top.add(menuItem("Tổng quan", LineIcon.Type.GRID, () -> moTrang("Tổng quan")));
        top.add(Box.createVerticalStrut(5));
        top.add(menuItem("Lịch hẹn", LineIcon.Type.CALENDAR, () -> moTrang("Lịch hẹn")));
        top.add(Box.createVerticalStrut(5));
        top.add(menuItem("Lịch trực", LineIcon.Type.CALENDAR, () -> moTrang("Lịch trực")));
        top.add(Box.createVerticalStrut(5));
        top.add(menuItem("Bệnh nhân", LineIcon.Type.PEOPLE, () -> moTrang("Bệnh nhân")));
        top.add(Box.createVerticalStrut(5));
        top.add(menuItem("Tiếp nhận", LineIcon.Type.CLIPBOARD, () -> moTrang("Tiếp nhận")));
        top.add(Box.createVerticalStrut(5));
        top.add(Box.createVerticalStrut(5));
        top.add(menuItem("Hóa đơn", LineIcon.Type.INVOICE, () -> moTrang("Hóa đơn")));
        top.add(Box.createVerticalStrut(5));
        top.add(menuItem("Báo cáo", LineIcon.Type.CHART, () -> moTrang("Báo cáo"))); // doanh thu trong ngày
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
        branch.add(menuLabel("Chi nhánh Quận 3", bold(12), TEXT));
        branch.add(Box.createVerticalStrut(7));
        branch.add(menuLabel("Ca sáng · 08:00–12:00", font(11), new Color(0x3C6E6A)));
        branch.add(Box.createVerticalStrut(6));
        branch.add(menuLabel("● Đã kết nối máy chủ", font(10), GREEN));
        bottom.add(branch);
        bottom.add(Box.createVerticalStrut(16));
        JButton help = new JButton("Trợ giúp & hướng dẫn", new LineIcon(LineIcon.Type.HELP, MUTED, 17));
        help.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        help.setFont(font(12));
        help.setForeground(MUTED);
        help.setContentAreaFilled(false);
        help.setBorderPainted(false);
        help.setFocusPainted(false);
        help.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        help.setAlignmentX(LEFT_ALIGNMENT);
        help.addActionListener(e -> com.quanlynhakhoa.ui.dialog.DlgTroGiup.hien(this, VaiTro.LETAN));
        bottom.add(help);
        bottom.add(Box.createVerticalStrut(8));
        bottom.add(taoNutDangXuat());
        sidebar.add(bottom, BorderLayout.SOUTH);
        return sidebar;
    }

    /**
     * Tạo một mục menu trên sidebar.
     */
    private JButton menuItem(String text, LineIcon.Type icon, Runnable action) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                if (Boolean.TRUE.equals(getClientProperty("menu.selected"))) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(TEAL_LIGHT);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 5, 5);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        button.setFont(font(14));
        button.setForeground(TEXT);
        button.setIcon(new LineIcon(icon, MUTED, 17));
        button.setIconTextGap(13);
        button.setBorder(new EmptyBorder(10, 14, 10, 12));
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setAlignmentX(LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        button.setPreferredSize(new Dimension(184, 44));
        menu.put(text, button);
        if (action != null) {
            button.addActionListener(e -> action.run());
        }
        return button;
    }

    /**
     * Chuyển sang trang theo tên và làm mới nội dung.
     */
    private void moTrang(String trang) {
        boolean moi = false;
        switch (trang) {
            case "Tổng quan" -> {
                if (pnlTongQuan == null) {
                    pnlTongQuan = new PnlTongQuanLeTan(taiKhoan, this::moTrang);
                    pnlCards.add(pnlTongQuan, trang);
                    moi = true;
                }
            }
            case "Bệnh nhân" -> {
                if (pnlKhachHang == null) {
                    pnlKhachHang = new PnlKhachHang(VaiTro.LETAN);
                    pnlCards.add(pnlKhachHang, trang);
                }
            }
            case "Tiếp nhận" -> {
                if (pnlTiepNhan == null) {
                    pnlTiepNhan = new PnlTiepNhan();
                    pnlCards.add(pnlTiepNhan, trang);
                    moi = true;
                }
            }
            case "Lịch hẹn" -> {
                if (pnlLichHen == null) {
                    pnlLichHen = new PnlLichHen();
                    pnlCards.add(pnlLichHen, trang);
                    moi = true;
                }
            }
            case "Hóa đơn" -> {
                if (pnlHoaDon == null) {
                    pnlHoaDon = new PnlHoaDon();
                    pnlCards.add(pnlHoaDon, trang);
                    moi = true;
                }
            }
        }
        if ("Tổng quan".equals(trang) && !moi) {
            pnlTongQuan.lamMoi();
        }
        if ("Lịch trực".equals(trang)) {
            if (pnlLichCaNhan == null) {
                pnlLichCaNhan = new PnlLichCaNhan();
                pnlCards.add(pnlLichCaNhan, trang);
            }
            pnlLichCaNhan.lamMoiDuLieu();
        }
        if ("Báo cáo".equals(trang)) { // trang doanh thu trong ngày, tạo khi mở lần đầu
            if (pnlDoanhThuNgay == null) {
                pnlDoanhThuNgay = new PnlDoanhThuNgay();
                pnlCards.add(pnlDoanhThuNgay, trang);
            }
            pnlDoanhThuNgay.lamMoi();
        }
        cards.show(pnlCards, trang);
        lblTrang.setText(trang);
        if ("Tiếp nhận".equals(trang) && !moi) {
            pnlTiepNhan.lamMoi();
        } else if ("Hóa đơn".equals(trang) && !moi) {
            pnlHoaDon.lamMoi();
        }
        if ("Lịch hẹn".equals(trang) && !moi) {
            pnlLichHen.lamMoi();
        }
        if ("Bệnh nhân".equals(trang) && pnlKhachHang != null) {
            pnlKhachHang.lamMoiDuLieu();
        }
        menu.forEach((ten, nut) -> {
            boolean chon = ten.equals(trang);
            nut.putClientProperty("menu.selected", chon);
            nut.setFont(chon ? bold(14) : font(14));
            nut.setForeground(chon ? TEAL : TEXT);
            nut.setIcon(new LineIcon(iconCua(ten), chon ? TEAL : MUTED, 17));
            nut.repaint();
        });
    }

    /**
     * Chọn biểu tượng theo tên mục menu.
     */
    private static LineIcon.Type iconCua(String ten) {
        return switch (ten) {
            case "Tổng quan" ->
                LineIcon.Type.GRID;
            case "Lịch hẹn", "Lịch trực" ->
                LineIcon.Type.CALENDAR;
            case "Bệnh nhân" ->
                LineIcon.Type.PEOPLE;
            case "Tiếp nhận" ->
                LineIcon.Type.CLIPBOARD;
            case "Hóa đơn" ->
                LineIcon.Type.INVOICE;
            case "Báo cáo" ->
                LineIcon.Type.CHART;
            default ->
                LineIcon.Type.SETTINGS;
        };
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
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER), new EmptyBorder(14, 24, 14, 24)));
        lblTrang.setFont(bold(18));
        lblTrang.setForeground(TEXT);
        header.add(lblTrang, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        right.setOpaque(false);
        NutChuong bell = new NutChuong();
        btnThongBao = bell;
        capNhatBadge();
        new javax.swing.Timer(60_000, e -> capNhatBadge()).start();
        bell.addActionListener(e -> hienThongBao());
        right.add(bell);
        JSeparator sep = new JSeparator(SwingConstants.VERTICAL);
        sep.setPreferredSize(new Dimension(1, 30));
        right.add(sep);
        right.add(taoHoSo());
        header.add(right, BorderLayout.EAST);
        return header;
    }

    /**
     * Cập nhật số lịch hôm nay đang chờ trên chuông.
     */
    private void capNhatBadge() {
        LocalDate homNay = LocalDate.now(ZONE);
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() {
                return (int) new LichHenDAO().layTomTat(homNay, homNay).stream()
                        .filter(lh -> lh.trangThai() == TrangThaiLichHen.DA_DAT
                                || lh.trangThai() == TrangThaiLichHen.DA_DEN).count();
            }

            @Override
            protected void done() {
                try {
                    btnThongBao.setSoLuong(get());
                } catch (Exception ignored) {
                    // giữ badge cũ nếu tải lỗi
                }
            }
        }.execute();
    }

    /**
     * Hiện danh sách lịch đang chờ hôm nay.
     */
    private void hienThongBao() {
        if (!btnThongBao.isEnabled()) {
            return;
        }
        btnThongBao.setEnabled(false);
        LocalDate homNay = LocalDate.now(ZONE);
        new SwingWorker<List<LichHenDAO.TomTat>, Void>() {
            @Override
            protected List<LichHenDAO.TomTat> doInBackground() {
                return new LichHenDAO().layTomTat(homNay, homNay).stream()
                        .filter(lh -> lh.trangThai() == TrangThaiLichHen.DA_DAT
                                || lh.trangThai() == TrangThaiLichHen.DA_DEN)
                        .toList();
            }

            @Override
            protected void done() {
                btnThongBao.setEnabled(true);
                try {
                    List<PopupThongBao.Dong> ds = get().stream().map(lh -> {
                        boolean daDen = lh.trangThai() == TrangThaiLichHen.DA_DEN;
                        return new PopupThongBao.Dong(
                                lh.ngayGioHen().format(GIO),
                                lh.tenKH(),
                                lh.tenDV(),
                                daDen ? "Đã đến" : "Đã đặt",
                                daDen ? GREEN : AMBER,
                                daDen ? new Color(0xE7F7EF) : AMBER_LIGHT,
                                () -> moTrang("Lịch hẹn"));
                    }).toList();
                    btnThongBao.setSoLuong(ds.size());
                    PopupThongBao.hien(btnThongBao, "Lịch hẹn đang chờ hôm nay", ds,
                            "Không có lịch hẹn nào đang chờ.");
                } catch (java.util.concurrent.ExecutionException ex) {
                    JOptionPane.showMessageDialog(PnlLeTan.this,
                            "Không tải được thông báo lịch hẹn.", "Lỗi", JOptionPane.ERROR_MESSAGE);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    /**
     * Dựng nút tài khoản ở góc phải header.
     */
    private JButton taoHoSo() {
        JButton profile = new JButton();
        profile.setLayout(new BorderLayout(12, 0));
        profile.setContentAreaFilled(false);
        profile.setBorderPainted(false);
        profile.setFocusPainted(false);
        profile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        profile.setPreferredSize(new Dimension(228, 45));

        JLabel avatar = new JLabel(vietTat(), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(TEAL_LIGHT);
                g2.fillOval(1, 1, getWidth() - 2, getHeight() - 2);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setFont(bold(13));
        avatar.setForeground(TEAL);
        avatar.setPreferredSize(new Dimension(38, 38));

        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(menuLabel(tenDayDu(), bold(12), TEXT));
        info.add(Box.createVerticalStrut(3));
        info.add(menuLabel("Lễ tân", font(10), MUTED));

        profile.add(avatar, BorderLayout.WEST);
        profile.add(info, BorderLayout.CENTER);
        profile.setCursor(Cursor.getDefaultCursor());
        return profile;
    }

    /**
     * Dựng thanh trạng thái cuối trang.
     */
    private JPanel taoTrangThai() {
        JPanel footer = new JPanel(new BorderLayout());
        footer.setBackground(SURFACE);
        footer.setPreferredSize(new Dimension(0, 24));
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER), new EmptyBorder(2, 16, 2, 16)));
        footer.add(menuLabel("B-Clinic 1.0.0  |  Máy trạm  |  Dữ liệu đã đồng bộ", font(10), MUTED),
                BorderLayout.WEST);
        lblDongHo.setFont(font(10));
        lblDongHo.setForeground(MUTED);
        footer.add(lblDongHo, BorderLayout.EAST);
        return footer;
    }

    /**
     * Cập nhật đồng hồ trên thanh trạng thái.
     */
    private void capNhatDongHo() {
        lblDongHo.setText(LocalDateTime.now(ZONE).format(DONG_HO));
    }

    /**
     * Làm mới trang đang mở.
     */
    private void lamMoiTrangHienTai() {
        String trang = lblTrang.getText();
        if ("Tổng quan".equals(trang) && pnlTongQuan != null) {
            pnlTongQuan.lamMoi();
        } else if ("Bệnh nhân".equals(trang) && pnlKhachHang != null) {
            pnlKhachHang.lamMoiDuLieu();
        } else if ("Tiếp nhận".equals(trang) && pnlTiepNhan != null) {
            pnlTiepNhan.lamMoi();
        } else if ("Lịch trực".equals(trang) && pnlLichCaNhan != null) {
            pnlLichCaNhan.lamMoiDuLieu();
        } else if ("Lịch hẹn".equals(trang) && pnlLichHen != null) {
            pnlLichHen.lamMoi();
        } else if ("Hóa đơn".equals(trang) && pnlHoaDon != null) {
            pnlHoaDon.lamMoi();
        } else if ("Báo cáo".equals(trang) && pnlDoanhThuNgay != null) {
            pnlDoanhThuNgay.lamMoi();
        }
    }

    /**
     * Lấy họ tên đầy đủ của người dùng.
     */
    private String tenDayDu() {
        return taiKhoan.getNhanVien() == null ? "Lễ tân" : taiKhoan.getNhanVien().getHoTenNV();
    }

    /**
     * Lấy chữ viết tắt tên cho ảnh đại diện.
     */
    private String vietTat() {
        String[] phan = tenDayDu().trim().split("\\s+");
        if (phan.length == 1) {
            return phan[0].substring(0, Math.min(2, phan[0].length())).toUpperCase(Locale.ROOT);
        }
        return (phan[0].charAt(0) + "" + phan[phan.length - 1].charAt(0)).toUpperCase(Locale.ROOT);
    }

    /**
     * Tạo nhãn dùng trên thanh menu.
     */
    private static JLabel menuLabel(String text, java.awt.Font font, Color color) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(font);
        lbl.setForeground(color);
        return lbl;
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
}
