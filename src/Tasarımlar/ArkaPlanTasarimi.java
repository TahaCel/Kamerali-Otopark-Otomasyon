package Tasarımlar;
import javax.swing.*;
import java.awt.*;
public class ArkaPlanTasarimi extends JPanel {
    private Color ustRenk;
    private Color altRenk;

    public ArkaPlanTasarimi(Color ustRenk, Color altRenk) {
        this.ustRenk = ustRenk;
        this.altRenk = altRenk;
    }
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        // Pürüzsüz renk geçişi ayarı
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        GradientPaint gradyan = new GradientPaint(0, 0, ustRenk, 0, getHeight(), altRenk);
        g2.setPaint(gradyan);
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame pencere = new JFrame("1. Arka Plan Tasarımı");
            pencere.setSize(650, 400);
            pencere.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            pencere.setLocationRelativeTo(null);
            ArkaPlanTasarimi arkaPlan = new ArkaPlanTasarimi(
                    new Color(24, 26, 31),   // Üst: Koyu Gece Mavisi
                    new Color(38, 42, 50)    // Alt: Koyu Arduvaz Grisi
            );
            arkaPlan.setLayout(new GridBagLayout());
            JLabel lblBilgi = new JLabel("Özel Gradyan Koyu Arka Plan Tasarımı");
            lblBilgi.setForeground(new Color(236, 238, 242));
            lblBilgi.setFont(new Font("Segoe UI", Font.BOLD, 20));
            arkaPlan.add(lblBilgi);
            pencere.setContentPane(arkaPlan);
            pencere.setVisible(true);
        });
    }
}