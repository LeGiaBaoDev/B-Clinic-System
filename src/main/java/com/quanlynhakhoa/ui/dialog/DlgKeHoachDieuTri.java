package com.quanlynhakhoa.ui.dialog;

import static com.quanlynhakhoa.ui.component.UiConstants.BORDER;
import static com.quanlynhakhoa.ui.component.UiConstants.MUTED;
import static com.quanlynhakhoa.ui.component.UiConstants.TEAL;
import static com.quanlynhakhoa.ui.component.UiConstants.TEXT;
import static com.quanlynhakhoa.ui.component.UiConstants.bold;
import static com.quanlynhakhoa.ui.component.UiConstants.font;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

/** Kế hoạch điều trị một trang A4 để nha sĩ đưa bệnh nhân; vẽ từ Swing rồi lưu PDF (không cần nhúng font). */
public final class DlgKeHoachDieuTri extends JDialog {

    /** Một dòng thủ thuật; rangSo và rangConLai ở dạng "16,17" hoặc null. */
    public record Dong(String tenDV, String rangSo, String rangConLai, int soLuong, BigDecimal donGia) {
        BigDecimal thanhTien() {
            return donGia.multiply(BigDecimal.valueOf(soLuong));
        }
    }

    /** Dữ liệu in; các chuỗi có thể null. */
    public record DuLieu(String tenBenhNhan, String maKH, String tuoiGioiTinh, String nhaSi, String ngay,
            String trieuChung, String chanDoan, String canLamSang, List<Dong> dong,
            String loiDan, String taiKham) {
    }

    private static final double[] CAN = {0.06, 0.40, 0.16, 0.07, 0.14, 0.17};
    private static final int RONG = 620;
    private static final int CAO = 877; // tỉ lệ A4

    private final DuLieu dl;
    private final JPanel trang;

    private DlgKeHoachDieuTri(Window owner, DuLieu dl) {
        super(owner, "Kế hoạch điều trị", ModalityType.APPLICATION_MODAL);
        this.dl = dl;
        this.trang = taoTrang();
        JPanel root = new JPanel(new BorderLayout(0, 10));
        root.setBorder(new EmptyBorder(12, 14, 12, 14));
        JScrollPane cuon = new JScrollPane(trang);
        cuon.getVerticalScrollBar().setUnitIncrement(16);
        root.add(cuon, BorderLayout.CENTER);
        JButton luu = new JButton("Lưu PDF");
        luu.setBackground(TEAL);
        luu.setForeground(Color.WHITE);
        luu.setFont(bold(12));
        luu.addActionListener(e -> luuPdf());
        JButton dong = new JButton("Đóng");
        dong.addActionListener(e -> dispose());
        JPanel nut = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        nut.add(dong);
        nut.add(luu);
        root.add(nut, BorderLayout.SOUTH);
        setContentPane(root);
        setSize(RONG + 70, 760);
        setLocationRelativeTo(owner);
    }

    public static void hien(Window owner, DuLieu dl) {
        new DlgKeHoachDieuTri(owner, dl).setVisible(true);
    }

    private JPanel taoTrang() {
        JPanel p = new JPanel(new BorderLayout(0, 12)) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(RONG, CAO);
            }
        };
        p.setBackground(Color.WHITE);
        p.setBorder(new EmptyBorder(30, 36, 30, 36));

        JPanel dau = new JPanel();
        dau.setOpaque(false);
        dau.setLayout(new BoxLayout(dau, BoxLayout.Y_AXIS));
        dau.add(chu("B-CLINIC · PHÒNG KHÁM NHA KHOA", bold(11), TEAL));
        dau.add(Box.createVerticalStrut(6));
        dau.add(chu("KẾ HOẠCH ĐIỀU TRỊ", bold(22), TEXT));
        dau.add(Box.createVerticalStrut(8));
        dau.add(chu("Bệnh nhân: " + gt(dl.tenBenhNhan()) + (dl.maKH() == null ? "" : "  (" + dl.maKH() + ")")
                + (dl.tuoiGioiTinh() == null ? "" : " · " + dl.tuoiGioiTinh()), bold(12), TEXT));
        dau.add(chu("Nha sĩ: " + gt(dl.nhaSi()) + " · Ngày: " + gt(dl.ngay()), font(11), MUTED));
        dau.add(Box.createVerticalStrut(10));
        dau.add(muc("Triệu chứng", dl.trieuChung()));
        dau.add(muc("Chẩn đoán", dl.chanDoan()));
        if (dl.canLamSang() != null && !dl.canLamSang().isBlank()) {
            dau.add(muc("Cận lâm sàng", dl.canLamSang()));
        }
        p.add(dau, BorderLayout.NORTH);

        JPanel giua = new JPanel(new BorderLayout(0, 8));
        giua.setOpaque(false);
        giua.add(bang(), BorderLayout.NORTH);
        p.add(giua, BorderLayout.CENTER);

        JPanel chan = new JPanel();
        chan.setOpaque(false);
        chan.setLayout(new BoxLayout(chan, BoxLayout.Y_AXIS));
        if (dl.loiDan() != null && !dl.loiDan().isBlank()) {
            chan.add(muc("Lời dặn", dl.loiDan()));
        }
        if (dl.taiKham() != null && !dl.taiKham().isBlank()) {
            chan.add(muc("Hẹn tái khám", dl.taiKham()));
        }
        chan.add(Box.createVerticalStrut(8));
        chan.add(chu("Kế hoạch dự kiến, số tiền chưa gồm giảm giá; thanh toán theo hóa đơn sau khi hoàn tất.",
                font(10), MUTED));
        p.add(chan, BorderLayout.SOUTH);
        return p;
    }

    private JPanel bang() {
        JPanel b = new JPanel(new GridBagLayout());
        b.setOpaque(false);
        String[] tieuDe = {"STT", "Thủ thuật", "Răng", "SL", "Đơn giá", "Thành tiền"};
        int y = 0;
        hang(b, y++, tieuDe, true);
        BigDecimal tong = BigDecimal.ZERO;
        int stt = 1;
        for (Dong d : dl.dong()) {
            String rang = d.rangSo() == null ? "—" : com.quanlynhakhoa.util.SoRang.hienThi(d.rangSo());
            String ten = d.tenDV() + (d.rangConLai() == null ? ""
                    : "  (lần sau: " + com.quanlynhakhoa.util.SoRang.hienThi(d.rangConLai()) + ")");
            hang(b, y++, new String[]{String.valueOf(stt++), ten, rang, String.valueOf(d.soLuong()),
                tien(d.donGia()), tien(d.thanhTien())}, false);
            tong = tong.add(d.thanhTien());
        }
        hang(b, y, new String[]{"", "Tổng cộng", "", "", "", tien(tong)}, true);
        return b;
    }

    private static void hang(JPanel b, int y, String[] o, boolean dam) {
        for (int i = 0; i < o.length; i++) {
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = i;
            g.gridy = y;
            g.weightx = CAN[i];
            g.fill = GridBagConstraints.HORIZONTAL;
            g.anchor = GridBagConstraints.NORTHWEST;
            g.insets = new Insets(0, 0, 0, 0);
            JLabel l = new JLabel("<html><div style='width:" + (int) (CAN[i] * 540 - 8) + "px'>"
                    + esc(o[i]) + "</div></html>");
            l.setFont(dam ? bold(11) : font(11));
            l.setForeground(TEXT);
            l.setHorizontalAlignment(i >= 4 ? JLabel.RIGHT : JLabel.LEFT);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, dam ? TEXT : BORDER), new EmptyBorder(5, 3, 5, 3)));
            b.add(l, g);
        }
    }

    private static JLabel chu(String text, java.awt.Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    private static JPanel muc(String nhan, String giaTri) {
        JPanel p = new JPanel(new BorderLayout(8, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setBorder(new EmptyBorder(2, 0, 2, 0));
        JLabel n = new JLabel(nhan + ":");
        n.setFont(bold(11));
        n.setForeground(MUTED);
        n.setPreferredSize(new Dimension(88, 18));
        n.setVerticalAlignment(JLabel.TOP);
        JLabel v = new JLabel("<html><div style='width:420px'>" + esc(gt(giaTri)) + "</div></html>");
        v.setFont(font(11));
        v.setForeground(TEXT);
        p.add(n, BorderLayout.WEST);
        p.add(v, BorderLayout.CENTER);
        return p;
    }

    private static String gt(String s) {
        return s == null || s.isBlank() ? "—" : s.trim();
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String tien(BigDecimal v) {
        return NumberFormat.getInstance(Locale.of("vi", "VN")).format(v) + " đ";
    }

    private void luuPdf() {
        JFileChooser chon = new JFileChooser();
        chon.setSelectedFile(new File("ke-hoach-dieu-tri-" + (dl.maKH() == null ? "bn" : dl.maKH()) + ".pdf"));
        if (chon.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chon.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }
        try {
            BufferedImage image = new BufferedImage(RONG * 4, CAO * 4, BufferedImage.TYPE_INT_RGB);
            Graphics2D g2 = image.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRect(0, 0, image.getWidth(), image.getHeight());
            g2.scale(4, 4);
            trang.setSize(RONG, CAO);
            trang.doLayout();
            trang.printAll(g2);
            g2.dispose();
            try (PDDocument doc = new PDDocument()) {
                PDPage page = new PDPage(PDRectangle.A4);
                doc.addPage(page);
                PDImageXObject img = LosslessFactory.createFromImage(doc, image);
                try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                    cs.drawImage(img, 0, 0, page.getMediaBox().getWidth(), page.getMediaBox().getHeight());
                }
                doc.save(file);
            }
            JOptionPane.showMessageDialog(this, "Đã lưu kế hoạch điều trị:\n" + file.getAbsolutePath(),
                    "Lưu PDF thành công", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | SecurityException e) {
            JOptionPane.showMessageDialog(this, "Không thể lưu file PDF: " + e.getMessage(),
                    "Lỗi", JOptionPane.ERROR_MESSAGE);
        }
    }
}
