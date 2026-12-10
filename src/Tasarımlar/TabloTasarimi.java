package Tasarımlar;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;

public class TabloTasarimi extends JTable {

    public TabloTasarimi(DefaultTableModel model) {
        super(model);

        setBackground(new Color(38, 42, 50));
        setForeground(new Color(236, 238, 242));
        setFont(new Font("Segoe UI", Font.PLAIN, 13));
        setRowHeight(36);
        setShowVerticalLines(false); // Dikey çizgileri kaldırır
        setGridColor(new Color(64, 70, 82));
        setSelectionBackground(new Color(64, 70, 82));
        setSelectionForeground(Color.WHITE);

        // Üst başlık tasarımı
        JTableHeader baslik = getTableHeader();
        baslik.setBackground(new Color(24, 26, 31));
        baslik.setForeground(new Color(150, 157, 170));
        baslik.setFont(new Font("Segoe UI", Font.BOLD, 13));
        baslik.setPreferredSize(new Dimension(0, 38));

        // Hücre renklendirme motoru
        setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                setBorder(new EmptyBorder(0, 12, 0, 12));

                // Zebra deseni
                if (!isSelected) {
                    c.setBackground(row % 2 == 0 ? new Color(38, 42, 50) : new Color(33, 37, 45));
                }
                c.setForeground(new Color(236, 238, 242));
                setFont(new Font("Segoe UI", Font.PLAIN, 13));

                // Durum sütunu (4. sütun) metnine göre renk verme
                // [Otopark projesi için uyarlandı: Şarj Oluyor / Şarj Doldu / Uzun Süre! / Normal]
                String metin = value != null ? value.toString() : "";
                if (column == 3) {
                    setFont(new Font("Segoe UI", Font.BOLD, 13));
                    if (metin.startsWith("Şarj Oluyor")) c.setForeground(new Color(110, 150, 200));   // mavi
                    else if (metin.equals("Şarj Doldu")) c.setForeground(new Color(94, 170, 140));   // yeşil
                    else if (metin.equals("Uzun Süre!")) c.setForeground(new Color(205, 100, 105));    // kırmızı
                    else c.setForeground(new Color(150, 157, 170));                                  // normal: gri
                }
                return c;
            }
        });
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame pencere = new JFrame("5. Özel Tablo Tasarımı");
            pencere.setSize(680, 280);
            pencere.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            pencere.setLocationRelativeTo(null);
            pencere.getContentPane().setBackground(new Color(24, 26, 31));

            String[] sutunlar = {"Slot", "Plaka", "Araç Tipi", "Durum"};
            DefaultTableModel model = new DefaultTableModel(sutunlar, 0);
            model.addRow(new Object[]{1, "34ABC123", "Otomobil", "Normal"});
            model.addRow(new Object[]{13, "06EV2026", "Elektrikli Araç", "Şarj Oluyor %40"});
            model.addRow(new Object[]{14, "35EL77", "Elektrikli Araç", "Şarj Doldu"});
            model.addRow(new Object[]{2, "16TT909", "Minibüs", "Uzun Süre!"});

            TabloTasarimi tablo = new TabloTasarimi(model);
            JScrollPane kaydirma = new JScrollPane(tablo);
            kaydirma.setBorder(new EmptyBorder(20, 20, 20, 20));
            kaydirma.getViewport().setBackground(new Color(38, 42, 50));
            kaydirma.setBackground(new Color(24, 26, 31));

            pencere.add(kaydirma);
            pencere.setVisible(true);
        });
    }
}
