package Tasarımlar;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class ButonTasarimi extends JButton {
    private Color normalRenk;
    private Color hoverRenk;
    private Color aktifRenk;
    private int koseYaricapi = 14;

    public ButonTasarimi(String metin, Color normalRenk, Color hoverRenk) {
        super(metin);
        this.normalRenk = normalRenk;
        this.hoverRenk = hoverRenk;
        this.aktifRenk = normalRenk;

        setForeground(Color.WHITE);
        setFont(new Font("Segoe UI", Font.BOLD, 13));
        setPreferredSize(new Dimension(180, 42));

        // Standart Java buton görünümünü sıfırlama komutları
        setFocusPainted(false);
        setBorderPainted(false);
        setContentAreaFilled(false);

        // Fare üzerine gelince el işareti çıkar
        setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Fare hareketlerini dinleyerek renk değiştirme-Hover özelliği
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                aktifRenk = hoverRenk;
                repaint(); // Butonu yeni renkle tekrar boyar
            }

            @Override
            public void mouseExited(MouseEvent e) {
                aktifRenk = normalRenk;
                repaint();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(aktifRenk);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), koseYaricapi, koseYaricapi);

        g2.dispose();
        // Buton üzerindeki yazının çizilmesi için super çağrılır
        super.paintComponent(g);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame pencere = new JFrame("3. Özel Buton Tasarımı");
            pencere.setSize(460, 220);
            pencere.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            pencere.setLocationRelativeTo(null);
            pencere.getContentPane().setBackground(new Color(24, 26, 31));
            pencere.setLayout(new FlowLayout(FlowLayout.CENTER, 16, 25));

            ButonTasarimi btnEkle = new ButonTasarimi("+ Yeni Kayıt", new Color(94, 170, 140), new Color(76, 148, 120));
            ButonTasarimi btnGuncelle = new ButonTasarimi("Verileri Güncelle", new Color(110, 150, 200), new Color(90, 130, 180));
            ButonTasarimi btnUyar = new ButonTasarimi("Otomatik Sula", new Color(214, 160, 90), new Color(190, 138, 70));
            ButonTasarimi btnSil = new ButonTasarimi("Kaydı Sil", new Color(205, 100, 105), new Color(184, 82, 88));

            pencere.add(btnEkle);
            pencere.add(btnGuncelle);
            pencere.add(btnUyar);
            pencere.add(btnSil);

            pencere.setVisible(true);
        });
    }
}