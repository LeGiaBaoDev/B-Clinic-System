package com.quanlynhakhoa.ui.dialog;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.math.BigDecimal;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import com.quanlynhakhoa.dao.DichVuDAO;
import com.quanlynhakhoa.entity.DichVu;
import com.quanlynhakhoa.entity.LoaiDichVu;
import com.quanlynhakhoa.entity.enums.MucThue;
import com.quanlynhakhoa.exception.BusinessException;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.SURFACE;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;

/**
 * Hộp thoại thêm dịch vụ.
 */
public class DlgDichVu extends JDialog {

    /**
     * Hành động lưu; tách ra để test form không cần DB.
     */
    @FunctionalInterface
    public interface LuuDichVu {

        boolean luu(DichVu dv);
    }

    /**
     * Tạo hộp thoại thêm dịch vụ.
     */
    public DlgDichVu(Window owner, Consumer<DichVu> daLuu) {
        this(owner, new DichVuDAO()::them, daLuu);
    }

    /**
     * Tạo hộp thoại với hành động lưu truyền vào.
     */
    DlgDichVu(Window owner, LuuDichVu luu, Consumer<DichVu> daLuu) {
        super(owner, "Thêm dịch vụ mới", ModalityType.APPLICATION_MODAL);
        NoiDung form = new NoiDung(luu, dv -> {
            dispose();
            daLuu.accept(dv);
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
        setSize(600, 560);
        setMinimumSize(new Dimension(520, 500));
        setLocationRelativeTo(owner);
    }

    /**
     * Nội dung form, tách khỏi cửa sổ để test nhập liệu và luồng lưu.
     */
    static final class NoiDung extends JPanel {

        private static final Logger LOG = Logger.getLogger(DlgDichVu.class.getName());
        private static final Color DO = new Color(0xC94C48);

        private static final String[] TEN_PHAN_LOAI = {"-- Chọn phân loại thuế --",
            LoaiDichVu.DIEU_TRI + " (KCT)", LoaiDichVu.VAT_TU + " (5%)", LoaiDichVu.THAM_MY + " (10%)"};
        private static final String[] TEN_LOAI = {null, LoaiDichVu.DIEU_TRI, LoaiDichVu.VAT_TU, LoaiDichVu.THAM_MY};
        private static final MucThue[] MUC_THUE = {null, MucThue.THUE_0, MucThue.THUE_5, MucThue.THUE_10};
        final JTextField txtTenDV = new JTextField();
        final JTextField txtDonGia = new JTextField();
        final JSpinner spnThoiLuong = new JSpinner(new SpinnerNumberModel(30, 0, 600, 5));
        final JComboBox<String> cboPhanLoaiThue = new JComboBox<>(TEN_PHAN_LOAI);
        final JLabel lblMucThue = new JLabel(" ");
        final javax.swing.JCheckBox chkNhieuBuoi = new javax.swing.JCheckBox("Điều trị nhiều buổi (có lộ trình)");
        final javax.swing.JCheckBox chkTheoRang = new javax.swing.JCheckBox("Làm theo từng răng (trám, nhổ... nha sĩ sẽ chọn răng số khi khám)");
        final JButton btnLuu = new JButton("Thêm dịch vụ");
        final JButton btnDong = new JButton("Đóng");
        final JLabel lblThongBao = new JLabel(" ");
        private final LuuDichVu luu;
        private final Consumer<DichVu> daLuu;
        private final Runnable dong;
        private boolean dangLuu;

        /**
         * Tạo form nhập dịch vụ.
         */
        NoiDung(LuuDichVu luu, Consumer<DichVu> daLuu, Runnable dong) {
            super(new BorderLayout(0, 16));
            this.luu = Objects.requireNonNull(luu);
            this.daLuu = Objects.requireNonNull(daLuu);
            this.dong = Objects.requireNonNull(dong);
            setBorder(new EmptyBorder(22, 24, 22, 24));
            setBackground(SURFACE);

            JLabel title = new JLabel("Thêm dịch vụ mới");
            title.setFont(bold(22));
            title.setForeground(TEXT);
            add(title, BorderLayout.NORTH);

            JPanel fields = new JPanel(new GridBagLayout());
            fields.setBackground(SURFACE);
            txtTenDV.setName("tenDichVu");
            txtDonGia.setName("donGia");
            spnThoiLuong.setName("thoiLuong");
            cboPhanLoaiThue.setName("phanLoaiThue");
            lblMucThue.setName("mucThue");
            txtDonGia.putClientProperty("JTextField.placeholderText", "VD: 300000 hoặc 300.000");
            txtTenDV.putClientProperty("JTextField.placeholderText", "VD: Cạo vôi răng");
            themTruong(fields, 0, "Tên dịch vụ *", txtTenDV);
            themTruong(fields, 1, "Đơn giá (VNĐ) *", txtDonGia);
            themTruong(fields, 2, "Thời lượng dự kiến (phút) *", spnThoiLuong);
            themTruong(fields, 3, "Phân loại thuế *", cboPhanLoaiThue);
            lblMucThue.setFont(font(12));
            lblMucThue.setForeground(MUTED);
            themTruong(fields, 4, "", lblMucThue);
            chkNhieuBuoi.setName("nhieuBuoi");
            chkNhieuBuoi.setOpaque(false);
            chkNhieuBuoi.setFont(font(12));
            GridBagConstraints gbcBuoi = new GridBagConstraints();
            gbcBuoi.gridx = 0;
            gbcBuoi.gridy = 12;
            gbcBuoi.anchor = GridBagConstraints.WEST;
            gbcBuoi.insets = new Insets(6, 0, 0, 0);
            fields.add(chkNhieuBuoi, gbcBuoi);
            chkTheoRang.setName("theoRang");
            chkTheoRang.setOpaque(false);
            chkTheoRang.setFont(font(12));
            GridBagConstraints gbcRang = new GridBagConstraints();
            gbcRang.gridx = 0;
            gbcRang.gridy = 13;
            gbcRang.anchor = GridBagConstraints.WEST;
            gbcRang.insets = new Insets(6, 0, 0, 0);
            fields.add(chkTheoRang, gbcRang);
            add(fields, BorderLayout.CENTER);

            JPanel south = new JPanel(new BorderLayout(0, 10));
            south.setOpaque(false);
            lblThongBao.setName("thongBao");
            lblThongBao.setFont(font(12));
            lblThongBao.setForeground(DO);
            south.add(lblThongBao, BorderLayout.NORTH);
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
            buttons.setOpaque(false);
            btnLuu.setName("luuDichVu");
            btnDong.setName("dongDichVu");
            for (JButton b : new JButton[]{btnDong, btnLuu}) {
                b.setFont(bold(12));
                b.setPreferredSize(new Dimension(130, 40));
                buttons.add(b);
            }
            btnLuu.setBackground(TEAL);
            btnLuu.setForeground(Color.WHITE);
            south.add(buttons, BorderLayout.SOUTH);
            add(south, BorderLayout.SOUTH);

            cboPhanLoaiThue.addActionListener(e -> hienMucThue());
            btnLuu.addActionListener(e -> luuDichVu());
            btnDong.addActionListener(e -> yeuCauDong());
            hienMucThue();
        }

        /**
         * Thêm một hàng nhãn và ô nhập vào form.
         */
        private void themTruong(JPanel parent, int row, String nhan, JComponent field) {
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.gridx = 0;
            gbc.gridy = row * 2;
            gbc.anchor = GridBagConstraints.WEST;
            gbc.fill = GridBagConstraints.HORIZONTAL;
            gbc.weightx = 1;
            gbc.insets = new Insets(row == 0 ? 0 : 8, 0, 4, 0);
            if (!nhan.isEmpty()) {
                JLabel label = new JLabel(nhan);
                label.setFont(bold(12));
                label.setForeground(TEXT);
                parent.add(label, gbc);
            }
            gbc.gridy = row * 2 + 1;
            gbc.insets = new Insets(0, 0, 0, 0);
            if (field instanceof JTextField || field instanceof JSpinner || field instanceof JComboBox) {
                field.setPreferredSize(new Dimension(0, 38));
                field.setFont(font(13));
            }
            if (field instanceof JScrollPane) {
                gbc.fill = GridBagConstraints.BOTH;
                gbc.weighty = 1;
            }
            parent.add(field, gbc);
        }

        /**
         * Hiện mức thuế theo loại dịch vụ.
         */
        private void hienMucThue() {
            int i = cboPhanLoaiThue.getSelectedIndex();
            lblMucThue.setText(i <= 0 ? "Mức thuế GTGT sẽ được gán theo phân loại."
                    : "Mức thuế GTGT áp dụng: " + switch (MUC_THUE[i]) {
                case THUE_0 ->
                    "KCT (không chịu thuế)";
                case THUE_5 ->
                    "5%";
                case THUE_10 ->
                    "10%";
            });
        }

        /**
         * Kiểm tra và lưu dịch vụ.
         */
        void luuDichVu() {
            if (dangLuu) {
                return;
            }
            DichVu dv = docForm();
            if (dv == null) {
                return;
            }
            datDangLuu(true);
            lblThongBao.setForeground(MUTED);
            lblThongBao.setText("Đang lưu dịch vụ...");
            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() {
                    return luu.luu(dv);
                }

                @Override
                protected void done() {
                    datDangLuu(false);
                    try {
                        if (Boolean.TRUE.equals(get())) {
                            daLuu.accept(dv);
                        } else {
                            baoLoi("Không thể thêm dịch vụ. Vui lòng thử lại.", txtTenDV);
                        }
                    } catch (ExecutionException ex) {
                        Throwable cause = ex.getCause();
                        if (cause instanceof BusinessException || cause instanceof IllegalArgumentException) {
                            baoLoi(cause.getMessage(), txtTenDV);
                        } else {
                            LOG.log(Level.WARNING, "Không thể thêm dịch vụ", cause);
                            baoLoi("Không thể lưu dữ liệu, vui lòng thử lại.", txtTenDV);
                        }
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }
            }.execute();
        }

        /**
         * Đọc và kiểm tra dữ liệu từ form.
         */
        DichVu docForm() {
            String ten = txtTenDV.getText().trim();
            if (ten.isEmpty()) {
                return baoLoi("Vui lòng nhập tên dịch vụ.", txtTenDV);
            }
            if (ten.length() > DichVu.TEN_TOI_DA) {
                return baoLoi("Tên dịch vụ tối đa " + DichVu.TEN_TOI_DA + " ký tự.", txtTenDV);
            }
            BigDecimal donGia = docDonGia(txtDonGia.getText());
            if (donGia == null) {
                return baoLoi("Đơn giá phải là số tiền hợp lệ (VNĐ).", txtDonGia);
            }
            if (donGia.signum() <= 0) {
                return baoLoi("Đơn giá phải lớn hơn 0.", txtDonGia);
            }
            int thoiLuong = ((Number) spnThoiLuong.getValue()).intValue();
            if (thoiLuong <= 0) {
                return baoLoi("Thời lượng dự kiến phải lớn hơn 0 phút.", spnThoiLuong);
            }
            int loai = cboPhanLoaiThue.getSelectedIndex();
            if (loai <= 0) {
                return baoLoi("Vui lòng chọn phân loại thuế.", cboPhanLoaiThue);
            }
            try {
                DichVu moi = new DichVu(null, ten, donGia, thoiLuong, null, true,
                        new LoaiDichVu(null, TEN_LOAI[loai], MUC_THUE[loai]));
                moi.setNhieuBuoi(chkNhieuBuoi.isSelected());
                moi.setTheoRang(chkTheoRang.isSelected());
                return moi;
            } catch (IllegalArgumentException ex) {
                return baoLoi(ex.getMessage(), txtTenDV);
            }
        }

        /**
         * Nhận "300000", "300.000", "300,000", "300.000 ₫"; không phải số
         * nguyên dương thì null.
         */
        static BigDecimal docDonGia(String text) {
            String so = text == null ? "" : text.replace("₫", "").replace("đ", "").replaceAll("[\\s.,]", "");
            if (so.isEmpty() || !so.matches("\\d{1,15}")) {
                return null;
            }
            return new BigDecimal(so);
        }

        /**
         * Báo lỗi nhập và đưa con trỏ về ô sai.
         */
        private DichVu baoLoi(String thongBao, JComponent field) {
            lblThongBao.setForeground(DO);
            lblThongBao.setText(thongBao);
            field.requestFocusInWindow();
            if (field instanceof JTextField txt) {
                txt.selectAll();
            }
            return null;
        }

        /**
         * Khóa hoặc mở form khi đang lưu.
         */
        private void datDangLuu(boolean dangLuu) {
            this.dangLuu = dangLuu;
            for (JComponent c : new JComponent[]{txtTenDV, txtDonGia, spnThoiLuong, cboPhanLoaiThue,
                chkNhieuBuoi, chkTheoRang, btnLuu, btnDong}) {
                c.setEnabled(!dangLuu);
            }
        }

        /**
         * Đóng form nếu không đang lưu.
         */
        void yeuCauDong() {
            if (!dangLuu) {
                dong.run();
            }
        }
    }
}
