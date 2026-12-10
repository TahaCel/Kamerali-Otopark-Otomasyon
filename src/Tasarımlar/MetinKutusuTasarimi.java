package Tasarımlar;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

public class MetinKutusuTasarimi extends JTextField {
    private Color pasifKenarlik = new Color(64, 70, 82);
    private Color aktifKenarlik = new Color(94, 170, 140); // Odaklanınca yeşil yanar

    public MetinKutusuTasarimi(int sutunSayisi) {
        super(sutunSayisi);

        setBackground(new Color(38, 42, 50));
        setForeground(new Color(236, 238, 242));
        setCaretColor(new Color(94, 170, 140)); // Yanıp sönen imleç rengi
        setFont(new Font("Segoe UI", Font.PLAIN, 14));

        kenarlikAyarla(pasifKenarlik);

        // Kutuya tıklandığında ve çıkıldığında kenarlık rengini değiştirir
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                kenarlikAyarla(aktifKenarlik);
            }

            @Override
            public void focusLost(FocusEvent e) {
                kenarlikAyarla(pasifKenarlik);
            }
        });
    }

    private void kenarlikAyarla(Color renk) {
        // Dışta renkli ince çizgi + İçte metnin yapışmasını önleyen boşluk -padding özelliği
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(renk, 1),
                new EmptyBorder(8, 12, 8, 12)
        ));
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame pencere = new JFrame("4. Modern Metin Kutusu Tasarımı");
            pencere.setSize(420, 220);
            pencere.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            pencere.setLocationRelativeTo(null);
            pencere.getContentPane().setBackground(new Color(24, 26, 31));
            pencere.setLayout(new GridLayout(4, 1, 8, 8));
            ((JPanel) pencere.getContentPane()).setBorder(new EmptyBorder(20, 30, 20, 30));

            JLabel lbl1 = new JLabel("Bitki Adı (Tıklayıp Odaklanmayı Test Edin):");
            lbl1.setForeground(new Color(150, 157, 170));
            lbl1.setFont(new Font("Segoe UI", Font.BOLD, 12));

            JLabel lbl2 = new JLabel("Sıcaklık Değeri:");
            lbl2.setForeground(new Color(150, 157, 170));
            lbl2.setFont(new Font("Segoe UI", Font.BOLD, 12));

            pencere.add(lbl1);
            pencere.add(new MetinKutusuTasarimi(20));
            pencere.add(lbl2);
            pencere.add(new MetinKutusuTasarimi(20));

            pencere.setVisible(true);
        });
    }
}