package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.concurrent.ExecutionException;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.JViewport;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.dao.TaiKhoanDAO;
import com.quanlynhakhoa.entity.NhanVien;
import com.quanlynhakhoa.entity.TaiKhoan;
import com.quanlynhakhoa.entity.enums.VaiTro;
import com.quanlynhakhoa.exception.BusinessException;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.quanlynhakhoa.util.QuyTacTaiKhoan;
import com.quanlynhakhoa.util.SessionManager;

/**
 * Hộp thoại thêm nhân viên cùng tài khoản.
 */
public class DlgThemNhanVien extends JDialog {

    /**
     * Form thêm nhân viên dạng panel để nhúng cạnh danh sách (PnlNhanVien);
     * dialog bên dưới dùng lại cùng form.
     */
    public static JPanel taoForm(Consumer<NhanVien> daTao, Runnable dong) {
        NoiDung form = new NoiDung(new TaiKhoanDAO()::taoNhanVienVaTaiKhoan, daTao, dong);
        new SwingWorker<java.util.List<String>, Void>() {
            protected java.util.List<String> doInBackground() {
                return new TaiKhoanDAO().layTatCa().stream().map(TaiKhoan::getTenTK).toList();
            }

            protected void done() {
                try {
                    form.capNhatTenDaDung(get());
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException ex) {
                    form.txtTenTaiKhoan.setToolTipText("Tên chính thức sẽ được cấp khi lưu.");
                }
            }
        }.execute();
        return form;
    }

    /**
     * Tạo hộp thoại thêm nhân viên.
     */
    public DlgThemNhanVien(Window owner, Consumer<NhanVien> daTao) {
        super(owner, "Thêm nhân viên và tài khoản", ModalityType.APPLICATION_MODAL);
        NoiDung form = (NoiDung) taoForm(nv -> {
            dispose();
            daTao.accept(nv);
        }, this::dispose);
        setContentPane(form);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                form.yeuCauDong();
            }
        });
        getRootPane().setDefaultButton(form.btnLuu);
        getRootPane().registerKeyboardAction(e -> form.yeuCauDong(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        Rectangle bounds = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(680, bounds.width - 32), Math.min(690, bounds.height - 40));
        setMinimumSize(new Dimension(560, 480));
        setLocationRelativeTo(owner);
    }

    /**
     * Nội dung tách khỏi cửa sổ để kiểm tra nhập liệu và luồng lưu không cần mở
     * dialog.
     */
    static final class NoiDung extends JPanel {

        private static final Logger LOG = Logger.getLogger(DlgThemNhanVien.class.getName());
        private final JTextField txtHoTen = new JTextField();
        private final JComboBox<String> cboGioiTinh = new JComboBox<>(new String[]{"Nam", "Nữ"});
        private final JTextField txtSdt = new JTextField();
        private final JTextField txtEmail = new JTextField();
        private final JComboBox<String> cboChuyenMon = new JComboBox<>(
                new String[]{"Nha sĩ", "Lễ tân", "Quản lý"});
        private final JTextField txtTenTaiKhoan = new JTextField();
        private final JComboBox<VaiTro> cboVaiTro = new JComboBox<>(VaiTro.values());
        private final JTextField txtMatKhau = new JTextField(QuyTacTaiKhoan.MAT_KHAU_MAC_DINH);
        private final JButton btnLuu = new JButton("Tạo nhân viên");
        private final JButton btnHuy = new JButton("Hủy");
        private final JLabel lblThongBao = new JLabel(" ");
        private final BiPredicate<NhanVien, TaiKhoan> luu;
        private final Consumer<NhanVien> daTao;
        private final Runnable dong;
        private final TaiKhoan banDau;
        private final java.util.function.BooleanSupplier xacNhanKhoa;
        private final JComboBox<String> cboTrangThai = new JComboBox<>(new String[]{"Hoạt động", "Đã khóa"});
        private boolean dangLuu;
        private String hoTenDaNhap = "";
        private java.util.List<String> tenDaDung = java.util.List.of();

        /**
         * Cập nhật danh sách tên đăng nhập đã dùng.
         */
        void capNhatTenDaDung(java.util.List<String> ten) {
            tenDaDung = java.util.List.copyOf(ten);
            if (!dangLuu) {
                dongBoVaiTro();
            }
        }

        JButton nutLuu() {
            return btnLuu;
        }

        /**
         * Tạo form thêm nhân viên.
         */
        NoiDung(BiPredicate<NhanVien, TaiKhoan> luu, Consumer<NhanVien> daTao, Runnable dong) {
            this(luu, daTao, dong, null, () -> true);
        }

        /**
         * Tạo form thêm hoặc sửa nhân viên và tài khoản.
         */
        NoiDung(BiPredicate<NhanVien, TaiKhoan> luu, Consumer<NhanVien> daTao, Runnable dong,
                TaiKhoan banDau, java.util.function.BooleanSupplier xacNhanKhoa) {
            super(new BorderLayout(0, 16));
            this.banDau = banDau == null ? null : new TaiKhoan(banDau);
            this.xacNhanKhoa = java.util.Objects.requireNonNull(xacNhanKhoa);
            this.luu = java.util.Objects.requireNonNull(luu);
            this.daTao = java.util.Objects.requireNonNull(daTao);
            this.dong = java.util.Objects.requireNonNull(dong);
            setBorder(new EmptyBorder(22, 24, 22, 24));
            setBackground(SURFACE);
            JLabel title = new JLabel(banDau == null ? "Thêm nhân viên và tài khoản" : "Cập nhật nhân viên và tài khoản");
            title.setFont(bold(22));
            title.setForeground(TEXT);
            add(title, BorderLayout.NORTH);

            JPanel fields = new JPanel(new GridBagLayout());
            fields.setBackground(SURFACE);
            themMuc(fields, 0, "THÔNG TIN NHÂN VIÊN");
            themTruong(fields, 1, 0, "Họ tên *", txtHoTen, "hoTen");
            themTruong(fields, 1, 1, "Giới tính *", cboGioiTinh, "gioiTinh");
            themTruong(fields, 2, 0, "Số điện thoại *", txtSdt, "sdt");
            themTruong(fields, 2, 1, "Email *", txtEmail, "email");
            themTruong(fields, 3, 0, "Chuyên môn *", cboChuyenMon, "chuyenMon");
            themMuc(fields, 4, "TÀI KHOẢN ĐĂNG NHẬP");
            themTruong(fields, 5, 0, banDau == null ? "Tên đăng nhập tự động" : "Tên đăng nhập", txtTenTaiKhoan, "tenTaiKhoan");
            themTruong(fields, 5, 1, "Vai trò *", cboVaiTro, "vaiTro");
            if (banDau == null) {
                themTruong(fields, 6, 0, "Mật khẩu mặc định", txtMatKhau, "matKhau");
            } else {
                themTruong(fields, 6, 0, "Trạng thái", cboTrangThai, "trangThai");
            }
            txtTenTaiKhoan.setEditable(false);
            txtMatKhau.setEditable(false);
            txtHoTen.addFocusListener(new FocusAdapter() {
                @Override
                public void focusLost(FocusEvent e) {
                    if (!dangLuu) {
                        chotHoTen();
                    }
                }
            });
            cboChuyenMon.setEditable(false);
            cboChuyenMon.addActionListener(e -> dongBoVaiTro());
            dongBoVaiTro();
            cboVaiTro.setToolTipText("Vai trò được chọn tự động theo chuyên môn.");
            cboVaiTro.setRenderer(new DefaultListCellRenderer() {
                @Override
                public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                        boolean selected, boolean focus) {
                    super.getListCellRendererComponent(list, value, index, selected, focus);
                    setText(value == null ? "" : switch ((VaiTro) value) {
                        case QUANLY ->
                            "Quản lý";
                        case NHASI ->
                            "Nha sĩ";
                        case LETAN ->
                            "Lễ tân";
                    });
                    return this;
                }
            });
            JPanel body = new JPanel(new BorderLayout(0, 8));
            body.setBackground(SURFACE);
            body.add(fields, BorderLayout.NORTH);
            JPanel notes = new JPanel(new GridLayout(0, 1, 0, 6));
            notes.setOpaque(false);
            JLabel note = new JLabel(banDau == null
                    ? "<html>Tên đăng nhập và mật khẩu được cấp tự động.<br>Tài khoản mới ở trạng thái Hoạt động.</html>"
                    : "<html>Tên đăng nhập và mật khẩu hiện có được giữ nguyên.<br>Chuyên môn tự đồng bộ vai trò.</html>");
            note.setFont(font(12));
            note.setForeground(MUTED);
            notes.add(note);
            body.add(notes, BorderLayout.CENTER);
            JScrollPane scroll = new JScrollPane(body);
            scroll.setBorder(null);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            add(scroll, BorderLayout.CENTER);

            JPanel footer = new JPanel(new BorderLayout(0, 10));
            footer.setOpaque(false);
            lblThongBao.setName("thongBao");
            lblThongBao.setForeground(new Color(0xC94C48));
            lblThongBao.setFont(font(12));
            footer.add(lblThongBao, BorderLayout.NORTH);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.setOpaque(false);
            btnLuu.setName("luuNhanVien");
            btnHuy.setName("huyNhanVien");
            btnLuu.setBackground(TEAL);
            btnLuu.setForeground(Color.WHITE);
            for (JButton b : new JButton[]{btnHuy, btnLuu}) {
                b.setFont(bold(12));
                b.setPreferredSize(new Dimension(145, 38));
                buttons.add(b);
            }
            footer.add(buttons, BorderLayout.SOUTH);
            add(footer, BorderLayout.SOUTH);
            btnLuu.addActionListener(e -> taoNhanVien());
            btnHuy.addActionListener(e -> yeuCauDong());
            for (JTextField field : cacTruong()) {
                field.addFocusListener(new FocusAdapter() {
                    @Override
                    public void focusLost(FocusEvent e) {
                        if (!dangLuu) {
                            hienLoiTruong(field);
                        }
                    }
                });
            }
            setFocusable(true);
            choPhepRoiOTrenNen(this);
            if (banDau != null) {
                NhanVien nv = banDau.getNhanVien();
                txtHoTen.setText(nv.getHoTenNV());
                txtSdt.setText(nv.getSdt());
                txtEmail.setText(nv.getEmail());
                cboGioiTinh.setSelectedIndex(nv.isGioiTinh() ? 0 : 1);
                cboChuyenMon.setSelectedIndex(switch (banDau.getVaiTro()) {
                    case NHASI ->
                        0;
                    case LETAN ->
                        1;
                    case QUANLY ->
                        2;
                });
                cboTrangThai.setSelectedIndex(banDau.isTrangThai() ? 0 : 1);
                chotHoTen();
                btnLuu.setText("Lưu thay đổi");
            }
        }

        /**
         * Nền và nhãn nhận click để kết thúc nhập; giữ thao tác riêng của các
         * ô/nút.
         */
        private void choPhepRoiOTrenNen(Component component) {
            if (!(component instanceof JPanel || component instanceof JLabel
                    || component instanceof JViewport || component instanceof JScrollPane)) {
                return;
            }
            component.addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e) && !dangLuu) {
                        NoiDung.this.requestFocusInWindow();
                    }
                }
            });
            if (component instanceof Container container) {
                for (Component child : container.getComponents()) {
                    choPhepRoiOTrenNen(child);
                }
            }
        }

        /**
         * Lấy các ô nhập văn bản của form.
         */
        private JTextField[] cacTruong() {
            return new JTextField[]{txtHoTen, txtSdt, txtEmail};
        }

        /**
         * Suy ra vai trò từ chuyên môn đã chọn.
         */
        private VaiTro vaiTroTheoChuyenMon() {
            return switch (cboChuyenMon.getSelectedIndex()) {
                case 0 ->
                    VaiTro.NHASI;
                case 1 ->
                    VaiTro.LETAN;
                case 2 ->
                    VaiTro.QUANLY;
                default ->
                    throw new IllegalStateException("Chuyên môn chưa được chọn.");
            };
        }

        /**
         * Đồng bộ vai trò với chuyên môn.
         */
        private void dongBoVaiTro() {
            cboVaiTro.setSelectedItem(vaiTroTheoChuyenMon());
            cboVaiTro.setEnabled(false);
            txtMatKhau.setText(QuyTacTaiKhoan.MAT_KHAU_MAC_DINH);
            if (banDau != null) {
                txtTenTaiKhoan.setText(banDau.getTenTK());
                return;
            }
            try {
                txtTenTaiKhoan.setText(QuyTacTaiKhoan.tenDangNhap(hoTenDaNhap, vaiTroTheoChuyenMon(), tenDaDung));
            } catch (IllegalArgumentException ex) {
                txtTenTaiKhoan.setText("");
            }
        }

        /**
         * Chuẩn hóa họ tên khi rời ô nhập.
         */
        private void chotHoTen() {
            String ten = java.text.Normalizer.normalize(txtHoTen.getText(), java.text.Normalizer.Form.NFC)
                    .replaceAll("(?U)\\s+", " ").trim().toLowerCase(java.util.Locale.ROOT);
            StringBuilder result = new StringBuilder();
            boolean dauTu = true;
            for (int cp : ten.codePoints().toArray()) {
                result.appendCodePoint(dauTu ? Character.toTitleCase(cp) : cp);
                dauTu = cp == ' ';
            }
            hoTenDaNhap = result.toString();
            txtHoTen.setText(hoTenDaNhap);
            dongBoVaiTro();
        }

        /**
         * Thêm tiêu đề mục vào form.
         */
        private void themMuc(JPanel form, int row, String text) {
            JLabel label = new JLabel(text);
            label.setFont(bold(11));
            label.setForeground(TEAL);
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = 0;
            c.gridy = row;
            c.gridwidth = 2;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(row == 0 ? 0 : 12, 0, 10, 0);
            form.add(label, c);
        }

        /**
         * Thêm một ô nhập kèm nhãn vào form.
         */
        private void themTruong(JPanel form, int row, int col, String text, JComponent input, String name) {
            JPanel group = new JPanel(new BorderLayout(0, 5));
            group.setOpaque(false);
            JLabel label = new JLabel(text);
            label.setFont(font(12));
            label.setForeground(TEXT);
            label.setLabelFor(input);
            input.setName(name);
            input.setFont(font(13));
            input.setPreferredSize(new Dimension(230, 36));
            group.add(label, BorderLayout.NORTH);
            group.add(input, BorderLayout.CENTER);
            if (input == txtHoTen || input == txtSdt || input == txtEmail) {
                JLabel error = new JLabel(" ");
                error.setName(name + "Loi");
                error.setFont(font(11));
                error.setForeground(new Color(190, 35, 45));
                error.setVisible(false);
                input.putClientProperty("nhanLoi", error);
                group.add(error, BorderLayout.SOUTH);
            }
            GridBagConstraints c = new GridBagConstraints();
            c.gridx = col;
            c.gridy = row;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(0, col == 0 ? 0 : 10, 12, col == 0 ? 10 : 0);
            form.add(group, c);
        }

        /**
         * Kiểm tra một ô và trả lỗi nếu có.
         */
        private String loiTruong(JTextField field) {
            try {
                NhanVien nv = new NhanVien();
                if (field == txtHoTen) {
                    nv.setHoTenNV(field.getText());
                } else if (field == txtSdt) {
                    nv.setSdt(field.getText());
                } else if (field == txtEmail) {
                    if (field.getText().trim().length() > 100) {
                        return "Email tối đa 100 ký tự.";
                    }
                    nv.setEmail(field.getText());
                }
                return null;
            } catch (IllegalArgumentException ex) {
                if (field == txtHoTen) {
                    return "Họ tên cần ít nhất 2 từ, tối đa 100 ký tự.";
                }
                if (field == txtSdt) {
                    return "10 số, bắt đầu 03/05/07/08/09.";
                }
                if (field == txtEmail) {
                    return "Email dạng ten@example.com (≤100 ký tự).";
                }
                return ex.getMessage();
            }
        }

        /**
         * Kiểm tra một ô và hiện lỗi ngay dưới ô.
         */
        private String hienLoiTruong(JTextField field) {
            String error = loiTruong(field);
            field.putClientProperty("JComponent.outline", error == null ? null : "error");
            JLabel label = (JLabel) field.getClientProperty("nhanLoi");
            label.setText(error == null ? " " : error);
            label.setVisible(error != null);
            revalidate();
            repaint();
            return error;
        }

        /**
         * Kiểm tra và lưu nhân viên cùng tài khoản.
         */
        private void taoNhanVien() {
            if (dangLuu) {
                return;
            }
            TaiKhoan actor = SessionManager.getInstance().getCurrentUser();
            if (actor == null || actor.getVaiTro() != VaiTro.QUANLY) {
                lblThongBao.setText("Chỉ Quản lý được quản lý nhân viên và tài khoản.");
                return;
            }
            chotHoTen();
            for (JTextField field : cacTruong()) {
                String error = hienLoiTruong(field);
                if (error != null) {
                    lblThongBao.setText(error);
                    field.requestFocusInWindow();
                    return;
                }
            }
            NhanVien nv = new NhanVien(banDau == null ? null : banDau.getNhanVien().getMaNV(), txtHoTen.getText(), cboGioiTinh.getSelectedIndex() == 0,
                    txtSdt.getText(), txtEmail.getText(), (String) cboChuyenMon.getSelectedItem());
            dongBoVaiTro();
            TaiKhoan tk;
            try {
                tk = new TaiKhoan(banDau == null ? null : banDau.getMaTK(),
                        banDau == null ? QuyTacTaiKhoan.goiYTenDangNhap(vaiTroTheoChuyenMon(), tenDaDung) : banDau.getTenTK(),
                        banDau == null ? QuyTacTaiKhoan.MAT_KHAU_MAC_DINH : "[Ẩn]", vaiTroTheoChuyenMon(), true, nv);
                if (banDau != null) {
                    tk.setTrangThai(cboTrangThai.getSelectedIndex() == 0);
                }
            } catch (IllegalArgumentException ex) {
                lblThongBao.setText(ex.getMessage());
                return;
            }
            if (banDau != null && banDau.isTrangThai() && !tk.isTrangThai() && !xacNhanKhoa.getAsBoolean()) {
                return;
            }
            datDangLuu(true);
            lblThongBao.setText("Đang lưu nhân viên và tài khoản...");
            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() {
                    return luu.test(nv, tk);
                }

                @Override
                protected void done() {
                    boolean success = false;
                    try {
                        success = get();
                        if (!success) {
                            lblThongBao.setText("Chưa lưu được nhân viên. Vui lòng thử lại.");
                        }
                    } catch (ExecutionException ex) {
                        Throwable cause = ex.getCause();
                        lblThongBao.setText(cause instanceof BusinessException || cause instanceof IllegalArgumentException
                                ? cause.getMessage() : "Không thể lưu dữ liệu. Vui lòng thử lại.");
                        // Không ghi exception vì có thể chứa tham số nhạy cảm của thao tác tạo tài khoản.
                        LOG.log(Level.WARNING, "Lưu nhân viên thất bại: {0}", cause.getClass().getSimpleName());
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        lblThongBao.setText("Đã gián đoạn thao tác tạo nhân viên.");
                    } finally {
                        tk.setMatKhau("[Ẩn]");
                        datDangLuu(false);
                    }
                    if (success) {
                        daTao.accept(nv);
                    }
                }
            }.execute();
        }

        /**
         * Khóa hoặc mở form khi đang lưu.
         */
        private void datDangLuu(boolean value) {
            dangLuu = value;
            for (JTextField field : cacTruong()) {
                field.setEnabled(!value);
            }
            cboGioiTinh.setEnabled(!value);
            cboChuyenMon.setEnabled(!value);
            cboTrangThai.setEnabled(!value);
            cboVaiTro.setEnabled(false);
            txtTenTaiKhoan.setEnabled(!value);
            txtMatKhau.setEnabled(!value);
            btnLuu.setEnabled(!value);
            btnLuu.setText(value ? "Đang lưu..." : banDau == null ? "Tạo nhân viên" : "Lưu thay đổi");
            btnHuy.setEnabled(!value);
        }

        /**
         * Đóng form, hỏi lại nếu có thay đổi chưa lưu.
         */
        void yeuCauDong() {
            if (!dangLuu) {
                dong.run();
            }
        }
    }
}
