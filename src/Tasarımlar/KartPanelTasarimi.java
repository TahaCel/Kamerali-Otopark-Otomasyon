package Tasarımlar;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class KartPanelTasarimi extends JPanel {
    private int koseYaricapi;
    private Color kartRengi;
    private Color kenarlikRengi;

    public KartPanelTasarimi(int koseYaricapi, Color kartRengi, Color kenarlikRengi) {
        this.koseYaricapi = koseYaricapi;
        this.kartRengi = kartRengi;
        this.kenarlikRengi = kenarlikRengi;
        setOpaque(false);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        //Kartın iç dolgu
        g2.setColor(kartRengi);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, koseYaricapi, koseYaricapi);

        //Kartın ince dış kenarlığı
        g2.setColor(kenarlikRengi);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, koseYaricapi, koseYaricapi);

        g2.dispose();
        super.paintComponent(g);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame pencere = new JFrame("2. Yuvarlak Kart Tasarımı");
            pencere.setSize(680, 230);
            pencere.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            pencere.setLocationRelativeTo(null);
            pencere.getContentPane().setBackground(new Color(24, 26, 31));

            JPanel kapsayici = new JPanel(new GridLayout(1, 3, 16, 0));
            kapsayici.setOpaque(false);
            kapsayici.setBorder(new EmptyBorder(30, 30, 30, 30));

            // Örnek kartlar
            String[] basliklar = {"TOPLAM BİTKİ", "ORTALAMA NEM", "HASATA HAZIR"};
            String[] degerler = {"12", "%64", "4"};
            Color[] renkler = {new Color(236, 238, 242), new Color(110, 150, 200), new Color(94, 170, 140)};

            for (int i = 0; i < 3; i++) {
                KartPanelTasarimi kart = new KartPanelTasarimi(18, new Color(38, 42, 50), new Color(64, 70, 82));
                kart.setLayout(new BorderLayout(0, 8));
                kart.setBorder(new EmptyBorder(16, 20, 16, 20));

                JLabel lblBaslik = new JLabel(basliklar[i]);
                lblBaslik.setForeground(new Color(150, 157, 170));
                lblBaslik.setFont(new Font("Segoe UI", Font.BOLD, 12));

                JLabel lblDeger = new JLabel(degerler[i]);
                lblDeger.setForeground(renkler[i]);
                lblDeger.setFont(new Font("Segoe UI", Font.BOLD, 28));

                kart.add(lblBaslik, BorderLayout.NORTH);
                kart.add(lblDeger, BorderLayout.CENTER);
                kapsayici.add(kart);
            }

            pencere.add(kapsayici);
            pencere.setVisible(true);
        });
    }
}