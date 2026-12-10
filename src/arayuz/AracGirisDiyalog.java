package arayuz;

import Tasarımlar.ArkaPlanTasarimi;
import Tasarımlar.ButonTasarimi;
import Tasarımlar.KartPanelTasarimi;
import Tasarımlar.MetinKutusuTasarimi;
import bilesenler.Tema;
import model.Slot;
import servis.OtoparkDoluException;
import servis.OtoparkYoneticisi;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

// "Araç Girişi" butonuna basınca açılan form penceresi
public class AracGirisDiyalog extends JDialog {
    private OtoparkYoneticisi yonetici;

    private MetinKutusuTasarimi txtPlaka = new MetinKutusuTasarimi(20);
    private JComboBox<String> cmbTip = new JComboBox<>(
            new String[]{"Otomobil", "Motosiklet", "Minibüs", "Engelli Aracı", "Elektrikli Araç"});

    // Kayıt başarılı olursa log mesajı burada tutulur, iptal edilirse null kalır
    private String sonucMesaji = null;

    public AracGirisDiyalog(JFrame ebeveyn, OtoparkYoneticisi yonetici) {
        super(ebeveyn, "Yeni Araç Girişi", true);
        this.yonetici = yonetici;

        setSize(440, 400);
        setLocationRelativeTo(ebeveyn);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        ArkaPlanTasarimi arkaPlan = new ArkaPlanTasarimi(Tema.ARKA_PLAN, Tema.KART_ARKA_PLAN);
        arkaPlan.setLayout(new BorderLayout());
        arkaPlan.setBorder(new EmptyBorder(18, 18, 18, 18));
        setContentPane(arkaPlan);

        KartPanelTasarimi kart = new KartPanelTasarimi(18, Tema.KART_ARKA_PLAN, Tema.KART_KENARLIK);
        kart.setLayout(new BoxLayout(kart, BoxLayout.Y_AXIS));
        kart.setBorder(new EmptyBorder(20, 24, 20, 24));

        JLabel lblBaslik = new JLabel("Araç Bilgileri");
        lblBaslik.setFont(Tema.BASLIK_ORTA);
        lblBaslik.setForeground(Tema.METIN_ANA);
        lblBaslik.setAlignmentX(Component.LEFT_ALIGNMENT);
        kart.add(lblBaslik);
        kart.add(Box.createVerticalStrut(14));

        kart.add(etiket("Plaka (örnek: 34ABC123)"));
        txtPlaka.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtPlaka.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        kart.add(txtPlaka);

        kart.add(etiket("Araç Tipi"));
        cmbTip.setBackground(Tema.KART_ARKA_PLAN);
        cmbTip.setForeground(Tema.METIN_ANA);
        cmbTip.setFont(Tema.NORMAL);
        cmbTip.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbTip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        kart.add(cmbTip);

        arkaPlan.add(kart, BorderLayout.CENTER);

        ButonTasarimi btnKaydet = new ButonTasarimi("Kaydet", Tema.ANA_YESIL, Tema.ANA_YESIL_HOVER);
        ButonTasarimi btnIptal = new ButonTasarimi("İptal", Tema.KIRMIZI_KRITIK, Tema.KIRMIZI_HOVER);
        btnKaydet.setPreferredSize(new Dimension(150, 42));
        btnIptal.setPreferredSize(new Dimension(150, 42));
        btnKaydet.addActionListener(e -> kaydet());
        btnIptal.addActionListener(e -> dispose());

        JPanel pnlButonlar = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 12));
        pnlButonlar.setOpaque(false);
        pnlButonlar.add(btnKaydet);
        pnlButonlar.add(btnIptal);
        arkaPlan.add(pnlButonlar, BorderLayout.SOUTH);
    }

    private void kaydet() {
        try {
            Slot slot = yonetici.aracGirisi(txtPlaka.getText(), (String) cmbTip.getSelectedItem());
            sonucMesaji = yonetici.girisMesaji(slot);
            dispose();   // başarılıysa pencereyi kapat
        } catch (OtoparkDoluException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Otopark Dolu", JOptionPane.ERROR_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Hatalı Giriş", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Beklenmeyen hata: " + ex.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    public String getSonucMesaji() {
        return sonucMesaji;
    }

    private JLabel etiket(String metin) {
        JLabel lbl = new JLabel(metin);
        lbl.setFont(Tema.KALIN);
        lbl.setForeground(Tema.METIN_IKINCIL);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(12, 0, 5, 0));
        return lbl;
    }
}
