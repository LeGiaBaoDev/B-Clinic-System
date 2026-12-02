package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.dao.KhachHangDAO;
import com.quanlynhakhoa.entity.KhachHang;
import com.quanlynhakhoa.exception.BusinessException;
import com.quanlynhakhoa.exception.DataAccessException;
import com.quanlynhakhoa.ui.component.SurfacePanel;
import com.quanlynhakhoa.ui.component.ThanhBen;
import static com.quanlynhakhoa.ui.component.UiConstants.BACKGROUND;
import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;
import com.toedter.calendar.JDateChooser;

/**
 * Hộp thoại thêm hoặc sửa khách hàng.
 */
public class DlgKhachHang extends JDialog {

    /**
     * Chế độ của form: thêm mới hoặc cập nhật.
     */
    public enum CheDo {
        THEM_MOI, CAP_NHAT
    }

    private static final DateTimeFormatter NGAY
            = DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

    private final CheDo cheDo;
    private final KhachHang goc;
    private final KhachHangDAO khachHangDAO = new KhachHangDAO();

    private final JTextField txtMaKH = new JTextField();
    private final JTextField txtHoTen = new JTextField();
    private final JDateChooser dpNgaySinh = new JDateChooser();
    private final JRadioButton radNam = new JRadioButton("Nam", true);
    private final JRadioButton radNu = new JRadioButton("Nữ");
    private final JTextField txtSdt = new JTextField();
    private final JTextField txtDiaChi = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JTextArea txaTienSu = new JTextArea(4, 20);
    private final JButton btnLuu = new JButton("Lưu");
    private final JButton btnHuy = new JButton("Hủy");

    private KhachHang ketQua;

    /**
     * Tạo hộp thoại thêm hoặc sửa khách hàng.
     */
    private DlgKhachHang(Window owner, CheDo cheDo, KhachHang goc) {
        super(owner, cheDo == CheDo.THEM_MOI ? "Thêm bệnh nhân" : "Cập nhật hồ sơ bệnh nhân",
                ModalityType.APPLICATION_MODAL);
        this.cheDo = cheDo;
        this.goc = goc;
        khoiTao();
        napDuLieu();
        addEvents();
        ThanhBen.gan(this, owner, 520);
    }

    /**
     * Mở form thêm khách hàng mới.
     */
    public static KhachHang themMoi(Window owner) {
        DlgKhachHang dlg = new DlgKhachHang(owner, CheDo.THEM_MOI, null);
        SwingUtilities.invokeLater(dlg::toFront);
        dlg.setVisible(true);
        return dlg.ketQua;
    }

    /**
     * Mở form sửa thông tin khách hàng.
     */
    public static KhachHang capNhat(Window owner, KhachHang khachHang) {
        DlgKhachHang dlg = new DlgKhachHang(owner, CheDo.CAP_NHAT, Objects.requireNonNull(khachHang));
        SwingUtilities.invokeLater(dlg::toFront);
        dlg.setVisible(true);
        return dlg.ketQua;
    }

    public KhachHang getKetQua() {
        return ketQua;
    }

    /**
     * Dựng giao diện form.
     */
    private void khoiTao() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(BACKGROUND);
        root.setBorder(new EmptyBorder(22, 26, 18, 26));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new javax.swing.BoxLayout(header, javax.swing.BoxLayout.Y_AXIS));
        JLabel lblTieuDe = new JLabel(cheDo == CheDo.THEM_MOI ? "Thêm bệnh nhân" : "Cập nhật hồ sơ bệnh nhân");
        lblTieuDe.setFont(bold(20));
        lblTieuDe.setForeground(TEXT);
        JLabel phuDe = new JLabel("Thông tin bắt buộc có dấu *; ngày sinh không sửa sau khi lưu.");
        phuDe.setFont(font(11));
        phuDe.setForeground(MUTED);
        header.add(lblTieuDe);
        header.add(javax.swing.Box.createVerticalStrut(4));
        header.add(phuDe);
        root.add(header, BorderLayout.NORTH);

        SurfacePanel card = new SurfacePanel(new BorderLayout());
        card.setBorder(new EmptyBorder(8, 14, 8, 14));
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        int dong = 0;
        if (cheDo == CheDo.CAP_NHAT) {
            themDong(form, dong++, "Mã bệnh nhân", txtMaKH);
        } else {
            try {
                txtMaKH.setText(khachHangDAO.maKeTiep());
            } catch (RuntimeException e) {
                txtMaKH.setText("Sẽ cấp khi lưu");
            }
            txtMaKH.setEnabled(false);
            themDong(form, dong++, "Mã bệnh nhân", txtMaKH);
        }
        themDong(form, dong++, "Họ và tên *", txtHoTen);
        dpNgaySinh.setDateFormatString("dd/MM/yyyy");
        dpNgaySinh.setFont(font(13));
        ThanhBen.kieuLich(dpNgaySinh);
        dpNgaySinh.setPreferredSize(new Dimension(100, 34));
        dpNgaySinh.setMaxSelectableDate(Date.from(LocalDate.now().atTime(23, 59, 59)
                .atZone(ZoneId.systemDefault()).toInstant()));
        themDong(form, dong++, "Ngày sinh *", dpNgaySinh);
        ButtonGroup nhom = new ButtonGroup();
        nhom.add(radNam);
        nhom.add(radNu);
        JPanel pnlGioiTinh = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        pnlGioiTinh.setOpaque(false);
        radNam.setOpaque(false);
        radNu.setOpaque(false);
        pnlGioiTinh.add(radNam);
        pnlGioiTinh.add(radNu);
        themDong(form, dong++, "Giới tính *", pnlGioiTinh);
        themDong(form, dong++, "Số điện thoại *", txtSdt);
        themDong(form, dong++, "Địa chỉ", txtDiaChi);
        themDong(form, dong++, "Email", txtEmail);
        if (cheDo == CheDo.THEM_MOI) {
            txaTienSu.setLineWrap(true);
            txaTienSu.setWrapStyleWord(true);
            txaTienSu.setFont(font(13));
            JScrollPane scr = new JScrollPane(txaTienSu);
            scr.setBorder(BorderFactory.createLineBorder(BORDER));
            scr.setPreferredSize(new Dimension(100, 90));
            themDong(form, dong++, "Tiền sử bệnh / dị ứng", scr);
        }
        card.add(form, BorderLayout.NORTH);
        JPanel tren = new JPanel(new BorderLayout());
        tren.setOpaque(false);
        tren.add(card, BorderLayout.NORTH);
        root.add(tren, BorderLayout.CENTER);

        JPanel pnlNut = new JPanel(new BorderLayout(8, 0));
        pnlNut.setOpaque(false);
        JLabel batBuoc = new JLabel("* Thông tin bắt buộc");
        batBuoc.setFont(font(10));
        batBuoc.setForeground(MUTED);
        btnLuu.setText("Lưu");
        btnLuu.setFont(bold(13));
        btnLuu.setBackground(TEAL);
        btnLuu.setForeground(Color.WHITE);
        btnLuu.setPreferredSize(new Dimension(96, 36));
        btnHuy.setText("Đóng");
        btnHuy.setFont(font(13));
        btnHuy.setPreferredSize(new Dimension(86, 36));
        JPanel trai = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 8));
        trai.setOpaque(false);
        trai.add(batBuoc);
        JPanel phai = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        phai.setOpaque(false);
        phai.add(btnHuy);
        phai.add(btnLuu);
        pnlNut.add(trai, BorderLayout.WEST);
        pnlNut.add(phai, BorderLayout.EAST);
        root.add(pnlNut, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(btnLuu);
    }

    /**
     * Thêm một hàng nhãn và ô nhập vào form.
     */
    private void themDong(JPanel form, int dong, String nhan, Component truong) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.NORTHWEST;
        JLabel lbl = new JLabel(nhan);
        lbl.setFont(font(11));
        lbl.setForeground(MUTED);
        c.gridy = dong * 2;
        c.insets = new Insets(8, 0, 2, 0);
        form.add(lbl, c);
        if (truong instanceof JTextField tf) {
            tf.setFont(font(13));
            tf.setPreferredSize(new Dimension(100, 34));
        }
        c.gridy = dong * 2 + 1;
        c.insets = new Insets(0, 0, 4, 0);
        form.add(truong, c);
    }

    /**
     * Điền dữ liệu khách hàng vào form.
     */
    private void napDuLieu() {
        if (cheDo != CheDo.CAP_NHAT) {
            return;
        }
        txtMaKH.setText(goc.getMaKH());
        txtHoTen.setText(goc.getTenKH());
        dpNgaySinh.setDate(goc.getNgaySinh() == null ? null
                : Date.from(goc.getNgaySinh().atStartOfDay(ZoneId.systemDefault()).toInstant()));
        radNam.setSelected(goc.isGioiTinh());
        radNu.setSelected(!goc.isGioiTinh());
        txtSdt.setText(goc.getSdt());
        txtDiaChi.setText(goc.getDiaChi() == null ? "" : goc.getDiaChi());
        txtEmail.setText(goc.getEmail() == null ? "" : goc.getEmail());
        for (JComponent khoa : new JComponent[]{txtMaKH, txtHoTen, dpNgaySinh, radNam, radNu}) {
            khoa.setEnabled(false);
        }
    }

    /**
     * Gắn sự kiện cho nút.
     */
    private void addEvents() {
        btnHuy.addActionListener(e -> dispose());
        btnLuu.addActionListener(e -> {
            if (cheDo == CheDo.THEM_MOI) {
                luuThemMoi();
            } else {
                luuCapNhat();
            }
        });
        getRootPane().registerKeyboardAction(e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /**
     * Kiểm tra và lưu khách hàng mới.
     */
    private void luuThemMoi() {
        KhachHang kh;
        try {
            kh = docThemMoi();
        } catch (LoiNhap e) {
            baoLoiNhap(e);
            return;
        }
        String tienSu = txaTienSu.getText();
        datDangXuLy(true);
        new SwingWorker<List<KhachHang>, Void>() {
            @Override
            protected List<KhachHang> doInBackground() {
                return khachHangDAO.timTrung(kh.getTenKH(), kh.getNgaySinh(), kh.getSdt());
            }

            @Override
            protected void done() {
                try {
                    xuLyGoiYTrung(kh, tienSu, get());
                } catch (Exception e) {
                    xuLyLoi(e);
                }
            }
        }.execute();
    }

    /**
     * Hỏi người dùng khi phát hiện khách hàng trùng.
     */
    private void xuLyGoiYTrung(KhachHang kh, String tienSu, List<KhachHang> trung) {
        KhachHang cungSdt = trung.stream().filter(k -> k.getSdt().equals(kh.getSdt())).findFirst().orElse(null);
        if (cungSdt != null) {
            Object[] lua = {"Dùng hồ sơ đã có", "Sửa lại số điện thoại"};
            int chon = JOptionPane.showOptionDialog(this,
                    "Số điện thoại đã được đăng ký.\nHồ sơ trùng: " + cungSdt.getMaKH() + " - "
                    + cungSdt.getTenKH() + (cungSdt.getNgaySinh() == null ? ""
                    : " (" + cungSdt.getNgaySinh().format(NGAY) + ")"),
                    "Trùng số điện thoại", JOptionPane.DEFAULT_OPTION, JOptionPane.WARNING_MESSAGE,
                    null, lua, lua[1]);
            if (chon == 0) {
                ketQua = cungSdt;
                dispose();
            } else {
                datDangXuLy(false);
                txtSdt.requestFocusInWindow();
            }
            return;
        }
        if (!trung.isEmpty()) {
            StringBuilder ds = new StringBuilder();
            trung.stream().limit(5).forEach(k -> ds.append("\n  - ").append(k.getMaKH()).append(" - ")
                    .append(k.getTenKH()));
            int chon = JOptionPane.showConfirmDialog(this,
                    "Có hồ sơ gần giống đã tồn tại:" + ds + "\n\nVẫn tạo hồ sơ mới?",
                    "Hồ sơ gần giống", JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            if (chon != JOptionPane.YES_OPTION) {
                datDangXuLy(false);
                return;
            }
        }
        luuMoi(kh, tienSu);
    }

    /**
     * Lưu khách hàng mới vào hệ thống.
     */
    private void luuMoi(KhachHang kh, String tienSu) {
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return khachHangDAO.them(kh, tienSu);
            }

            @Override
            protected void done() {
                try {
                    if (Boolean.TRUE.equals(get())) {
                        ketQua = kh;
                        JOptionPane.showMessageDialog(DlgKhachHang.this,
                                "Tạo hồ sơ thành công.\nMã bệnh nhân: " + kh.getMaKH(),
                                "Thành công", JOptionPane.INFORMATION_MESSAGE);
                        dispose();
                    } else {
                        datDangXuLy(false);
                        JOptionPane.showMessageDialog(DlgKhachHang.this, "Không thể lưu hồ sơ, vui lòng thử lại.",
                                "Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    xuLyLoi(e);
                }
            }
        }.execute();
    }

    /**
     * Đọc và kiểm tra dữ liệu khách hàng mới từ form.
     */
    private KhachHang docThemMoi() throws LoiNhap {
        String ten = txtHoTen.getText().trim();
        String sdt = txtSdt.getText().trim();
        if (ten.isEmpty()) {
            throw new LoiNhap("Vui lòng nhập đầy đủ thông tin bắt buộc", txtHoTen);
        }
        if (sdt.isEmpty()) {
            throw new LoiNhap("Vui lòng nhập đầy đủ thông tin bắt buộc", txtSdt);
        }
        LocalDate ngaySinh = dpNgaySinh.getDate() == null ? null
                : dpNgaySinh.getDate().toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
        try {
            return new KhachHang(null, ten, ngaySinh, radNam.isSelected(), sdt,
                    txtDiaChi.getText(), txtEmail.getText());
        } catch (IllegalArgumentException e) {
            throw new LoiNhap(e.getMessage(), truongLoi(e.getMessage()));
        }
    }

    /**
     * Kiểm tra và lưu thay đổi của khách hàng.
     */
    private void luuCapNhat() {
        KhachHang moi = new KhachHang(goc);
        try {
            moi.setSdt(txtSdt.getText());
        } catch (IllegalArgumentException e) {
            baoLoiNhap(new LoiNhap("Số điện thoại không hợp lệ", txtSdt));
            return;
        }
        try {
            moi.setEmail(txtEmail.getText());
        } catch (IllegalArgumentException e) {
            baoLoiNhap(new LoiNhap("Email không hợp lệ", txtEmail));
            return;
        }
        try {
            moi.setDiaChi(txtDiaChi.getText());
        } catch (IllegalArgumentException e) {
            baoLoiNhap(new LoiNhap(e.getMessage(), txtDiaChi));
            return;
        }

        boolean khongDoi = Objects.equals(moi.getSdt(), goc.getSdt())
                && Objects.equals(moi.getDiaChi(), goc.getDiaChi())
                && Objects.equals(moi.getEmail(), goc.getEmail());
        if (khongDoi) {
            JOptionPane.showMessageDialog(this, "Không có thay đổi nào để lưu.", "Thông báo",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        datDangXuLy(true);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return khachHangDAO.capNhat(moi);
            }

            @Override
            protected void done() {
                try {
                    if (Boolean.TRUE.equals(get())) {
                        ketQua = moi;
                        JOptionPane.showMessageDialog(DlgKhachHang.this, "Cập nhật hồ sơ thành công.",
                                "Thành công", JOptionPane.INFORMATION_MESSAGE);
                        dispose();
                    } else {
                        datDangXuLy(false);
                        JOptionPane.showMessageDialog(DlgKhachHang.this, "Không thể cập nhật, vui lòng thử lại.",
                                "Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception e) {
                    xuLyLoi(e);
                }
            }
        }.execute();
    }

    /**
     * Khóa hoặc mở form khi đang xử lý.
     */
    private void datDangXuLy(boolean dangXuLy) {
        btnLuu.setEnabled(!dangXuLy);
        btnHuy.setEnabled(!dangXuLy);
        setCursor(dangXuLy ? java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.WAIT_CURSOR)
                : java.awt.Cursor.getDefaultCursor());
    }

    /**
     * Hiện thông báo lỗi khi lưu thất bại.
     */
    private void xuLyLoi(Exception loi) {
        datDangXuLy(false);
        Throwable goc = loi instanceof ExecutionException && loi.getCause() != null ? loi.getCause() : loi;
        if (goc instanceof BusinessException) {
            JOptionPane.showMessageDialog(this, goc.getMessage(), "Cảnh báo", JOptionPane.WARNING_MESSAGE);
        } else if (goc instanceof DataAccessException) {
            JOptionPane.showMessageDialog(this, "Không thể lưu dữ liệu, vui lòng thử lại.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "Đã xảy ra lỗi, vui lòng thử lại.", "Lỗi",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Báo lỗi nhập và đưa con trỏ về ô sai.
     */
    private void baoLoiNhap(LoiNhap loi) {
        JOptionPane.showMessageDialog(this, loi.getMessage(), "Dữ liệu chưa hợp lệ", JOptionPane.WARNING_MESSAGE);
        if (loi.truong != null) {
            SwingUtilities.invokeLater(loi.truong::requestFocusInWindow);
        }
    }

    /**
     * Tạo nhãn báo lỗi dưới ô nhập.
     */
    private JComponent truongLoi(String thongBao) {
        if (thongBao == null) {
            return txtHoTen;
        }
        if (thongBao.contains("điện thoại")) {
            return txtSdt;
        }
        if (thongBao.contains("Email")) {
            return txtEmail;
        }
        if (thongBao.contains("Ngày sinh")) {
            return dpNgaySinh;
        }
        return txtHoTen;
    }

    /**
     * Lỗi nhập gắn với ô bị sai.
     */
    private static final class LoiNhap extends Exception {

        private final transient JComponent truong;

        /**
         * Tạo lỗi nhập kèm ô bị sai.
         */
        LoiNhap(String thongBao, JComponent truong) {
            super(thongBao);
            this.truong = truong;
        }
    }
}
