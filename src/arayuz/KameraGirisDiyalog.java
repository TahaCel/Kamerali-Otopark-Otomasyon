package arayuz;

import Tasarımlar.ArkaPlanTasarimi;
import Tasarımlar.ButonTasarimi;
import Tasarımlar.KartPanelTasarimi;
import Tasarımlar.MetinKutusuTasarimi;
import bilesenler.Tema;
import kamera.Kamera;
import kamera.PlakaOkuyucu;
import model.Slot;
import servis.OtoparkDoluException;
import servis.OtoparkYoneticisi;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;

// Kamera ile (veya bir resim dosyasından) plaka okuyup otoparka giriş yapan pencere
public class KameraGirisDiyalog extends JDialog {
    // Yeşil okuma kutusunun boyutu (büyütmek için bu iki sayıyı değiştir)
    private static final double KUTU_GENISLIK_ORANI = 0.8;   // görüntü genişliğinin yüzde kaçı
    private static final double KUTU_EN_BOY_ORANI = 3.0;     // genişlik / yükseklik (küçüldükçe kutu yükselir)

    private static final int ONIZLEME_GENISLIK = 560;
    private static final int ONIZLEME_YUKSEKLIK = 315;

    private OtoparkYoneticisi yonetici;
    private PlakaOkuyucu okuyucu = new PlakaOkuyucu();
    private Kamera kamera = new Kamera();

    // Kameradan en son gelen kare (arka plandaki thread yazar, ekran okur)
    private volatile BufferedImage sonKare = null;
    private volatile boolean calisiyor = true;
    private boolean kameraAcik = false;

    private JLabel lblOnizleme = new JLabel("Kamera açılıyor...", SwingConstants.CENTER);
    private JLabel lblDurum = new JLabel(" ");
    private MetinKutusuTasarimi txtPlaka = new MetinKutusuTasarimi(14);
    private JComboBox<String> cmbTip = new JComboBox<>(
            new String[]{"Otomobil", "Motosiklet", "Minibüs", "Engelli Aracı", "Elektrikli Araç"});
    private JCheckBox chkOtoGiris = new JCheckBox("Okununca otomatik giriş yap");
    private ButonTasarimi btnOtoTarama = new ButonTasarimi("Otomatik Tarama: KAPALI", Tema.MAVI_VURGU, Tema.MAVI_HOVER);

    private Timer onizlemeTimer;
    private Timer taramaTimer;
    private boolean okuyor = false;           // aynı anda iki okuma başlamasın
    private String oncekiOkunan = null;       // otomatik taramada üst üste aynı sonuç şartı
    private String sonGirilenPlaka = null;    // aynı aracı tekrar tekrar girmemek için

    private ArrayList<String> sonucMesajlari = new ArrayList<>();

    public KameraGirisDiyalog(JFrame ebeveyn, OtoparkYoneticisi yonetici) {
        super(ebeveyn, "Kameradan Plaka Okuma", true);
        this.yonetici = yonetici;

        setSize(1000, 600);
        setLocationRelativeTo(ebeveyn);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);

        ArkaPlanTasarimi arkaPlan = new ArkaPlanTasarimi(Tema.ARKA_PLAN, Tema.KART_ARKA_PLAN);
        arkaPlan.setLayout(new BorderLayout(16, 0));
        arkaPlan.setBorder(new EmptyBorder(16, 16, 16, 16));
        setContentPane(arkaPlan);

        arkaPlan.add(solPanelOlustur(), BorderLayout.CENTER);
        arkaPlan.add(sagPanelOlustur(), BorderLayout.EAST);

        // Pencere kapanırken zamanlayıcıları ve kamerayı durdur
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                temizle();
            }
        });

        if (!okuyucu.hazirMi()) {
            durumYaz("Tesseract bulunamadı! README_KURULUM.txt dosyasına bakın.", Tema.KIRMIZI_KRITIK);
        } else {
            durumYaz("Hazır. Plakayı yeşil çerçevenin içine getirin.", Tema.METIN_IKINCIL);
        }

        kameraBaslat();
    }

    // ================= ARAYÜZ =================
    private JPanel solPanelOlustur() {
        KartPanelTasarimi kart = new KartPanelTasarimi(18, Tema.KART_ARKA_PLAN, Tema.KART_KENARLIK);
        kart.setLayout(new BorderLayout(0, 10));
        kart.setBorder(new EmptyBorder(14, 14, 14, 14));

        JLabel baslik = new JLabel("Kamera Görüntüsü");
        baslik.setFont(Tema.BASLIK_ORTA);
        baslik.setForeground(Tema.METIN_ANA);
        kart.add(baslik, BorderLayout.NORTH);

        lblOnizleme.setPreferredSize(new Dimension(ONIZLEME_GENISLIK, ONIZLEME_YUKSEKLIK));
        lblOnizleme.setOpaque(true);
        lblOnizleme.setBackground(Color.BLACK);
        lblOnizleme.setForeground(Color.WHITE);
        lblOnizleme.setFont(Tema.NORMAL);
        kart.add(lblOnizleme, BorderLayout.CENTER);

        lblDurum.setFont(Tema.KALIN);
        lblDurum.setForeground(Tema.METIN_IKINCIL);
        kart.add(lblDurum, BorderLayout.SOUTH);
        return kart;
    }

    private JPanel sagPanelOlustur() {
        KartPanelTasarimi kart = new KartPanelTasarimi(18, Tema.KART_ARKA_PLAN, Tema.KART_KENARLIK);
        kart.setLayout(new BoxLayout(kart, BoxLayout.Y_AXIS));
        kart.setBorder(new EmptyBorder(16, 18, 16, 18));
        kart.setPreferredSize(new Dimension(300, 500));

        JLabel baslik = new JLabel("Okunan Plaka");
        baslik.setFont(Tema.BASLIK_ORTA);
        baslik.setForeground(Tema.METIN_ANA);
        baslik.setAlignmentX(Component.LEFT_ALIGNMENT);
        kart.add(baslik);

        kart.add(etiket("Plaka (yanlışsa elle düzeltin)"));
        txtPlaka.setAlignmentX(Component.LEFT_ALIGNMENT);
        txtPlaka.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        kart.add(txtPlaka);

        kart.add(etiket("Araç Tipi"));
        cmbTip.setBackground(Tema.KART_ARKA_PLAN);
        cmbTip.setForeground(Tema.METIN_ANA);
        cmbTip.setFont(Tema.NORMAL);
        cmbTip.setAlignmentX(Component.LEFT_ALIGNMENT);
        cmbTip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        kart.add(cmbTip);

        chkOtoGiris.setOpaque(false);
        chkOtoGiris.setForeground(Tema.METIN_IKINCIL);
        chkOtoGiris.setFont(Tema.NORMAL);
        chkOtoGiris.setAlignmentX(Component.LEFT_ALIGNMENT);
        kart.add(Box.createVerticalStrut(10));
        kart.add(chkOtoGiris);
        kart.add(Box.createVerticalStrut(14));

        ButonTasarimi btnOku = new ButonTasarimi("Plakayı Oku", Tema.ANA_YESIL, Tema.ANA_YESIL_HOVER);
        btnOku.addActionListener(e -> kameradanOku());

        ButonTasarimi btnDosya = new ButonTasarimi("Görselden Oku...", Tema.TURUNCU_UYARI, Tema.TURUNCU_HOVER);
        btnDosya.addActionListener(e -> gorseldenOku());

        ButonTasarimi btnGiris = new ButonTasarimi("Girişi Yap", new Color(139, 125, 200), new Color(120, 106, 182));
        btnGiris.addActionListener(e -> girisYap());

        ButonTasarimi btnKapat = new ButonTasarimi("Kapat", Tema.KIRMIZI_KRITIK, Tema.KIRMIZI_HOVER);
        btnKapat.addActionListener(e -> dispose());

        btnOtoTarama.addActionListener(e -> taramaDegistir());

        ButonTasarimi[] butonlar = {btnOku, btnOtoTarama, btnDosya, btnGiris, btnKapat};
        for (ButonTasarimi b : butonlar) {
            b.setAlignmentX(Component.LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
            kart.add(b);
            kart.add(Box.createVerticalStrut(8));
        }
        return kart;
    }

    private JLabel etiket(String metin) {
        JLabel lbl = new JLabel(metin);
        lbl.setFont(Tema.KALIN);
        lbl.setForeground(Tema.METIN_IKINCIL);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        lbl.setBorder(new EmptyBorder(12, 0, 5, 0));
        return lbl;
    }

    // ================= KAMERA =================
    private void kameraBaslat() {
        // Kamerayı açmak yavaş olabilir, arayüz donmasın diye ayrı thread'de yapıyoruz
        Thread t = new Thread(() -> {
            boolean acildi = kamera.ac();
            if (!acildi) {
                SwingUtilities.invokeLater(() -> {
                    lblOnizleme.setText("<html><center>Kamera yok / açılamadı<br>\"Görselden Oku...\" ile devam edebilirsiniz</center></html>");
                    durumYaz(kamera.getHata(), Tema.TURUNCU_UYARI);
                });
                return;
            }
            kameraAcik = true;
            // Sürekli kare al (ekran bu kareyi çizer)
            while (calisiyor) {
                BufferedImage kare = kamera.kareAl();
                if (kare != null) {
                    sonKare = kare;
                }
                try {
                    Thread.sleep(40);
                } catch (InterruptedException e) {
                    break;
                }
            }
            kamera.kapat();
        });
        t.setDaemon(true);
        t.start();

        // Saniyede yaklaşık 15 kez önizlemeyi yenile
        onizlemeTimer = new Timer(66, e -> onizlemeCiz());
        onizlemeTimer.start();
    }

    private void onizlemeCiz() {
        BufferedImage kare = sonKare;
        if (kare == null) {
            return;
        }
        BufferedImage goruntu = new BufferedImage(ONIZLEME_GENISLIK, ONIZLEME_YUKSEKLIK, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = goruntu.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(kare, 0, 0, ONIZLEME_GENISLIK, ONIZLEME_YUKSEKLIK, null);

        // Yeşil okuma çerçevesi (plaka bunun içine gelmeli)
        Rectangle r = okumaBolgesi(ONIZLEME_GENISLIK, ONIZLEME_YUKSEKLIK);
        g.setColor(new Color(34, 197, 94));
        g.setStroke(new BasicStroke(3));
        g.drawRect(r.x, r.y, r.width, r.height);
        g.dispose();

        lblOnizleme.setText("");
        lblOnizleme.setIcon(new ImageIcon(goruntu));
    }

    // Görüntünün ortasında bir okuma bölgesi
    private Rectangle okumaBolgesi(int genislik, int yukseklik) {
        int w = (int) (genislik * KUTU_GENISLIK_ORANI);
        int h = (int) (w / KUTU_EN_BOY_ORANI);
        return new Rectangle((genislik - w) / 2, (yukseklik - h) / 2, w, h);
    }

    private BufferedImage bolgeyiKes(BufferedImage kare) {
        Rectangle r = okumaBolgesi(kare.getWidth(), kare.getHeight());
        return kare.getSubimage(r.x, r.y, r.width, r.height);
    }

    // ================= OKUMA =================
    private void kameradanOku() {
        BufferedImage kare = sonKare;
        if (kare == null) {
            durumYaz("Kameradan görüntü gelmiyor. \"Görselden Oku...\" deneyin.", Tema.TURUNCU_UYARI);
            return;
        }
        coklaKareOku();
    }

    // Tek kare yerine 3 ayrı kare okuyup en çok çıkan plakayı seçer (tek karedeki hata elenir)
    private void coklaKareOku() {
        if (okuyor) {
            return;
        }
        if (!okuyucu.hazirMi()) {
            durumYaz("Tesseract bulunamadı! README_KURULUM.txt dosyasına bakın.", Tema.KIRMIZI_KRITIK);
            return;
        }
        okuyor = true;
        durumYaz("Plaka okunuyor (3 kare)...", Tema.MAVI_VURGU);

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                java.util.HashMap<String, Integer> oylar = new java.util.HashMap<>();
                for (int i = 0; i < 3; i++) {
                    BufferedImage kare = sonKare;
                    if (kare != null) {
                        String plaka = okuyucu.oku(bolgeyiKes(kare));
                        if (plaka != null) {
                            oylar.put(plaka, oylar.getOrDefault(plaka, 0) + 1);
                        }
                    }
                    Thread.sleep(150);   // bir sonraki kare gelsin
                }
                String kazanan = null;
                int enCok = 0;
                for (java.util.Map.Entry<String, Integer> e : oylar.entrySet()) {
                    if (e.getValue() > enCok) {
                        enCok = e.getValue();
                        kazanan = e.getKey();
                    }
                }
                return kazanan;
            }

            @Override
            protected void done() {
                okuyor = false;
                try {
                    okumaSonucu(get(), false);
                } catch (Exception e) {
                    durumYaz("Okuma hatası: " + e.getMessage(), Tema.KIRMIZI_KRITIK);
                }
            }
        }.execute();
    }

    private void gorseldenOku() {
        JFileChooser secici = new JFileChooser(new File("ornek_plakalar").exists() ? "ornek_plakalar" : ".");
        secici.setDialogTitle("Plaka resmi seçin");
        if (secici.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            BufferedImage resim = ImageIO.read(secici.getSelectedFile());
            if (resim == null) {
                durumYaz("Bu dosya bir resim değil.", Tema.KIRMIZI_KRITIK);
                return;
            }
            okumaBaslat(resim, false);   // dosyada tüm resim okunur
        } catch (Exception e) {
            durumYaz("Dosya okunamadı: " + e.getMessage(), Tema.KIRMIZI_KRITIK);
        }
    }

    // Okuma yavaş olabilir (Tesseract çalışır), bu yüzden arka planda yapılır
    private void okumaBaslat(BufferedImage resim, boolean otomatik) {
        if (okuyor) {
            return;
        }
        if (!okuyucu.hazirMi()) {
            durumYaz("Tesseract bulunamadı! README_KURULUM.txt dosyasına bakın.", Tema.KIRMIZI_KRITIK);
            return;
        }
        okuyor = true;
        if (!otomatik) {
            durumYaz("Plaka okunuyor...", Tema.MAVI_VURGU);
        }

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() {
                return okuyucu.oku(resim);
            }

            @Override
            protected void done() {
                okuyor = false;
                try {
                    okumaSonucu(get(), otomatik);
                } catch (Exception e) {
                    durumYaz("Okuma hatası: " + e.getMessage(), Tema.KIRMIZI_KRITIK);
                }
            }
        }.execute();
    }

    private void okumaSonucu(String plaka, boolean otomatik) {
        if (plaka == null) {
            oncekiOkunan = null;
            if (!otomatik) {
                durumYaz("Plaka okunamadı. Plakayı çerçeveye ortalayıp tekrar deneyin.", Tema.TURUNCU_UYARI);
            }
            return;
        }

        txtPlaka.setText(plaka);

        if (!otomatik) {
            durumYaz("Okunan plaka: " + plaka + "  (doğruysa \"Girişi Yap\")", Tema.ANA_YESIL);
            if (chkOtoGiris.isSelected()) {
                girisYap();
            }
            return;
        }

        // Otomatik tarama: aynı plaka üst üste 2 kez okunursa güveniriz
        if (plaka.equals(sonGirilenPlaka)) {
            return;   // bu araç zaten girildi
        }
        if (plaka.equals(oncekiOkunan)) {
            oncekiOkunan = null;
            if (chkOtoGiris.isSelected()) {
                girisYap();
            } else {
                durumYaz("Plaka doğrulandı: " + plaka + "  (\"Girişi Yap\" ile kaydedin)", Tema.ANA_YESIL);
            }
        } else {
            oncekiOkunan = plaka;
            durumYaz("Okunuyor: " + plaka + " (doğrulanıyor...)", Tema.MAVI_VURGU);
        }
    }

    private void taramaDegistir() {
        if (taramaTimer != null && taramaTimer.isRunning()) {
            taramaTimer.stop();
            btnOtoTarama.setText("Otomatik Tarama: KAPALI");
            durumYaz("Otomatik tarama durduruldu.", Tema.METIN_IKINCIL);
            return;
        }
        oncekiOkunan = null;
        taramaTimer = new Timer(1500, e -> {
            BufferedImage kare = sonKare;
            if (kare != null) {
                okumaBaslat(bolgeyiKes(kare), true);
            }
        });
        taramaTimer.start();
        btnOtoTarama.setText("Otomatik Tarama: AÇIK");
        durumYaz("Otomatik tarama açık. Plakayı çerçeveye getirin.", Tema.MAVI_VURGU);
    }

    // ================= GİRİŞ =================
    private void girisYap() {
        String plaka = txtPlaka.getText().trim();
        if (plaka.isEmpty()) {
            durumYaz("Önce bir plaka okutun veya yazın.", Tema.TURUNCU_UYARI);
            return;
        }
        try {
            Slot slot = yonetici.aracGirisi(plaka, (String) cmbTip.getSelectedItem());
            sonucMesajlari.add("📷 " + yonetici.girisMesaji(slot));
            sonGirilenPlaka = plaka.toUpperCase();
            durumYaz("Giriş yapıldı: " + plaka.toUpperCase() + " → " + slot.getNo() + ". slot", Tema.ANA_YESIL);
            txtPlaka.setText("");
        } catch (OtoparkDoluException ex) {
            durumYaz(ex.getMessage(), Tema.KIRMIZI_KRITIK);
        } catch (IllegalArgumentException ex) {
            durumYaz(ex.getMessage(), Tema.TURUNCU_UYARI);
        } catch (Exception ex) {
            durumYaz("Beklenmeyen hata: " + ex.getMessage(), Tema.KIRMIZI_KRITIK);
        }
    }

    private void durumYaz(String mesaj, Color renk) {
        lblDurum.setText(mesaj);
        lblDurum.setForeground(renk);
    }

    private void temizle() {
        calisiyor = false;   // kamera thread'i kendini kapatır
        if (onizlemeTimer != null) {
            onizlemeTimer.stop();
        }
        if (taramaTimer != null) {
            taramaTimer.stop();
        }
    }

    public ArrayList<String> getSonucMesajlari() {
        return sonucMesajlari;
    }
}
