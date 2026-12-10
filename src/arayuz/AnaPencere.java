package arayuz;

import Tasarımlar.ArkaPlanTasarimi;
import Tasarımlar.ButonTasarimi;
import Tasarımlar.KartPanelTasarimi;
import Tasarımlar.MetinKutusuTasarimi;
import Tasarımlar.TabloTasarimi;
import bilesenler.Tema;
import model.Arac;
import model.ElektrikliArac;
import model.Slot;
import servis.OtoparkDoluException;
import servis.OtoparkYoneticisi;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Locale;

public class AnaPencere extends JFrame {
    private OtoparkYoneticisi yonetici = new OtoparkYoneticisi();

    // KPI kartlarındaki değerler
    private JLabel lblKpiDolu = new JLabel();
    private JLabel lblKpiDoluluk = new JLabel();
    private JLabel lblKpiCikis = new JLabel();
    private JLabel lblKpiKazanc = new JLabel();
    private JLabel lblSaat = new JLabel();

    private MetinKutusuTasarimi txtArama = new MetinKutusuTasarimi(12);
    private JComboBox<String> cmbFiltre = new JComboBox<>(
            new String[]{"Tüm Araçlar", "Otomobil", "Motosiklet", "Minibüs", "Engelli Aracı", "Elektrikli Araç"});

    private DefaultTableModel tabloModeli = new DefaultTableModel(
            new String[]{"Slot", "Plaka", "Araç Tipi", "Durum", "Giriş", "Süre", "Anlık Ücret"}, 0) {
        @Override
        public boolean isCellEditable(int satir, int sutun) {
            return false;   // tablo sadece gösterim için
        }
    };
    private TabloTasarimi tablo = new TabloTasarimi(tabloModeli);

    private JPanel pnlHarita = new JPanel(new GridLayout(4, 4, 12, 12));   // 16 slotluk harita
    private JTextArea txtLog = new JTextArea();
    private JLabel lblDurumCubugu = new JLabel("Hazır.");

    private ButonTasarimi btnOtomatik;
    private Timer zamanlayici;

    private String seciliPlaka = null;      // tablodan veya haritadan seçilen araç
    private boolean yenileniyor = false;    // tablo yenilenirken seçim olayını yok saymak için
    private boolean dolulukUyarisi = false; // uyarı mesajı tekrar tekrar yazılmasın diye

    public AnaPencere() {
        setTitle("Kameralı Otopark Otomasyon");
        Dimension ekran = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1340, ekran.width), Math.min(920, ekran.height - 40));
        setMinimumSize(new Dimension(1280, 700));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        // Pencerenin tamamı:
        ArkaPlanTasarimi arkaPlan = new ArkaPlanTasarimi(Tema.ARKA_PLAN, Tema.KART_ARKA_PLAN);
        arkaPlan.setLayout(new BorderLayout(14, 12));
        arkaPlan.setBorder(new EmptyBorder(16, 16, 16, 16));
        setContentPane(arkaPlan);

        arkaPlan.add(ustCubukOlustur(), BorderLayout.NORTH);     // butonlar artık üstte
        arkaPlan.add(kpiSutunuOlustur(), BorderLayout.WEST);     // KPI kartları solda alt alta
        arkaPlan.add(anaIcerikOlustur(), BorderLayout.CENTER);   // harita + tablo
        arkaPlan.add(altPanelOlustur(), BorderLayout.SOUTH);     // kayıtlar altta

        // Tablodan satır seçilince haritada o araç vurgulanır
        tablo.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting() || yenileniyor) {
                return;
            }
            int satir = tablo.getSelectedRow();
            if (satir >= 0) {
                seciliPlaka = String.valueOf(tablo.getValueAt(satir, 1));
            } else {
                seciliPlaka = null;
            }
            haritaCiz();
        });

        // Her 3 saniyede 1 saat geçen otomatik simülasyon
        zamanlayici = new Timer(3000, e -> otomatikAdim());

        ornekAraclariEkle();
        verileriYenile();
        logYaz("Sistem hazır. Toplam slot sayısı: " + yonetici.getSlotlar().size());
    }

    // Program açılınca ekran boş görünmesin diye 3 örnek araç
    private void ornekAraclariEkle() {
        try {
            yonetici.aracGirisi("34ABC123", "Otomobil");
            yonetici.aracGirisi("06EV2026", "Elektrikli Araç");
            yonetici.aracGirisi("35MTR45", "Motosiklet");
        } catch (Exception ex) {
            logYaz("[HATA] Örnek araçlar eklenemedi: " + ex.getMessage());
        }
    }

    //  ÜST ÇUBUK (MARKA + BUTONLAR + SAAT) ==
    private JPanel ustCubukOlustur() {
        KartPanelTasarimi cubuk = new KartPanelTasarimi(18, Tema.SOL_MENU, Tema.KART_KENARLIK);
        cubuk.setLayout(new BorderLayout(8, 0));
        cubuk.setPreferredSize(new Dimension(0, 78));
        cubuk.setBorder(new EmptyBorder(10, 16, 10, 16));

        // Sol: marka
        JPanel marka = new JPanel();
        marka.setOpaque(false);
        marka.setLayout(new BoxLayout(marka, BoxLayout.Y_AXIS));
        JLabel lblMarka = new JLabel("OTOPARK");
        lblMarka.setFont(Tema.BASLIK_ORTA);
        lblMarka.setForeground(Tema.ANA_YESIL);
        JLabel lblAlt = new JLabel("OOP Projesi");
        lblAlt.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblAlt.setForeground(Tema.METIN_IKINCIL);
        marka.add(Box.createVerticalGlue());
        marka.add(lblMarka);
        marka.add(lblAlt);
        marka.add(Box.createVerticalGlue());
        cubuk.add(marka, BorderLayout.WEST);

        // Orta: butonlar yan yana
        ButonTasarimi btnGiris = menuButonu("+ Araç Girişi", new Color(116, 128, 190), new Color(98, 110, 172));
        btnGiris.addActionListener(e -> aracGirisPenceresiAc());

        ButonTasarimi btnKamera = menuButonu("📷 Kamera", new Color(139, 125, 200), new Color(120, 106, 182));
        btnKamera.addActionListener(e -> kameraPenceresiAc());

        ButonTasarimi btnCikis = menuButonu("Seçili Aracı Çıkar", new Color(205, 100, 105), new Color(184, 82, 88));
        btnCikis.addActionListener(e -> seciliAraciCikar());

        ButonTasarimi btnSaat = menuButonu("+1 Saat", new Color(100, 160, 175), new Color(82, 140, 155));
        btnSaat.addActionListener(e -> saatIlerlet());

        btnOtomatik = menuButonu("▶ Otomatik: KAPALI", new Color(150, 120, 190), new Color(132, 102, 172));
        btnOtomatik.addActionListener(e -> otomatikModDegistir());

        ButonTasarimi btnRastgele = menuButonu("Rastgele Araç", new Color(214, 160, 90), new Color(190, 138, 70));
        btnRastgele.addActionListener(e -> rastgeleAracGonder());

        ButonTasarimi btnTarife = menuButonu("Tarife", Tema.KART_KENARLIK, Tema.MAVI_VURGU);
        btnTarife.addActionListener(e -> JOptionPane.showMessageDialog(this,
                yonetici.tarifeAciklamasi(), "Tarife Kuralları", JOptionPane.INFORMATION_MESSAGE));

        JPanel butonlar = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 6));
        butonlar.setOpaque(false);
        butonlar.add(btnGiris);
        butonlar.add(btnKamera);
        butonlar.add(btnCikis);
        butonlar.add(btnRastgele);
        butonlar.add(btnSaat);
        butonlar.add(btnOtomatik);
        butonlar.add(btnTarife);
        cubuk.add(butonlar, BorderLayout.CENTER);

        // Sağ: saat
        lblSaat.setFont(Tema.BASLIK_ORTA);
        lblSaat.setForeground(Tema.MAVI_VURGU);
        cubuk.add(lblSaat, BorderLayout.EAST);
        return cubuk;
    }

    // ================= SOL SÜTUN: KPI KARTLARI + RENK AÇIKLAMASI =================
    private JPanel kpiSutunuOlustur() {
        JPanel sutun = new JPanel(new BorderLayout(0, 12));
        sutun.setOpaque(false);
        sutun.setPreferredSize(new Dimension(215, 0));

        JPanel kartlar = new JPanel(new GridLayout(4, 1, 0, 12));
        kartlar.setOpaque(false);
        kartlar.add(kpiKartiOlustur("DOLU SLOT", lblKpiDolu, Tema.METIN_ANA));
        kartlar.add(kpiKartiOlustur("DOLULUK ORANI", lblKpiDoluluk, Tema.ANA_YESIL));
        kartlar.add(kpiKartiOlustur("ÇIKIŞ YAPAN ARAÇ", lblKpiCikis, Tema.MAVI_VURGU));
        kartlar.add(kpiKartiOlustur("TOPLAM KAZANÇ", lblKpiKazanc, Tema.TURUNCU_UYARI));
        sutun.add(kartlar, BorderLayout.CENTER);

        KartPanelTasarimi renkKarti = new KartPanelTasarimi(18, Tema.KART_ARKA_PLAN, Tema.KART_KENARLIK);
        renkKarti.setLayout(new BorderLayout());
        renkKarti.setBorder(new EmptyBorder(12, 16, 12, 16));
        JLabel lblRenkler = new JLabel("<html>"
                + "<font color='#5eaa8c'>■</font> Boş normal slot<br>"
                + "<font color='#d6a05a'>■</font> Boş engelli slotu<br>"
                + "<font color='#6e96c8'>■</font> Boş şarj slotu<br>"
                + "<font color='#cd6469'>■</font> Dolu slot<br>"
                + "<font color='#ffffff'>■</font> Seçili araç</html>");
        lblRenkler.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblRenkler.setForeground(Tema.METIN_IKINCIL);
        renkKarti.add(lblRenkler, BorderLayout.CENTER);
        sutun.add(renkKarti, BorderLayout.SOUTH);
        return sutun;
    }

    private ButonTasarimi menuButonu(String metin, Color normal, Color hover) {
        ButonTasarimi btn = new ButonTasarimi(metin, normal, hover);
        btn.setPreferredSize(new Dimension((int) (metin.length() * 7.6 + 36), 40));
        return btn;
    }

    // ================= ORTA KISIM =================
    private JPanel anaIcerikOlustur() {
        JPanel icerik = new JPanel(new BorderLayout(0, 14));
        icerik.setOpaque(false);



        // ---- Orta: slot haritası + araç tablosu ----
        JPanel orta = new JPanel(new BorderLayout(0, 12));
        orta.setOpaque(false);

        pnlHarita.setOpaque(false);
        pnlHarita.setPreferredSize(new Dimension(0, 316));
        orta.add(pnlHarita, BorderLayout.NORTH);

        JPanel tabloBolumu = new JPanel(new BorderLayout(0, 8));
        tabloBolumu.setOpaque(false);

        JPanel tabloUst = new JPanel(new BorderLayout());
        tabloUst.setOpaque(false);
        JLabel lblTabloBaslik = new JLabel("Park Halindeki Araçlar");
        lblTabloBaslik.setFont(Tema.BASLIK_ORTA);
        lblTabloBaslik.setForeground(Tema.METIN_ANA);

        JPanel filtre = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        filtre.setOpaque(false);
        JLabel lblAra = new JLabel("Plaka ara:");
        lblAra.setFont(Tema.KALIN);
        lblAra.setForeground(Tema.METIN_IKINCIL);
        txtArama.setToolTipText("Plakanın bir kısmını yazın...");
        txtArama.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { tabloyuDoldur(); }
            public void removeUpdate(DocumentEvent e) { tabloyuDoldur(); }
            public void changedUpdate(DocumentEvent e) { tabloyuDoldur(); }
        });
        cmbFiltre.setBackground(Tema.KART_ARKA_PLAN);
        cmbFiltre.setForeground(Tema.METIN_ANA);
        cmbFiltre.setFont(Tema.NORMAL);
        cmbFiltre.addActionListener(e -> tabloyuDoldur());
        filtre.add(lblAra);
        filtre.add(txtArama);
        filtre.add(cmbFiltre);

        tabloUst.add(lblTabloBaslik, BorderLayout.WEST);
        tabloUst.add(filtre, BorderLayout.EAST);
        tabloBolumu.add(tabloUst, BorderLayout.NORTH);

        int[] sutunGenislikleri = {50, 110, 130, 140, 70, 80, 110};
        for (int i = 0; i < sutunGenislikleri.length; i++) {
            tablo.getColumnModel().getColumn(i).setPreferredWidth(sutunGenislikleri[i]);
        }
        JScrollPane tabloKaydirma = new JScrollPane(tablo);
        tabloKaydirma.setBorder(BorderFactory.createLineBorder(Tema.KART_KENARLIK, 1));
        tabloKaydirma.getViewport().setBackground(Tema.KART_ARKA_PLAN);
        tabloBolumu.add(tabloKaydirma, BorderLayout.CENTER);

        orta.add(tabloBolumu, BorderLayout.CENTER);
        icerik.add(orta, BorderLayout.CENTER);

        // ---- Alt: durum çubuğu ----
        lblDurumCubugu.setFont(Tema.NORMAL);
        lblDurumCubugu.setForeground(Tema.METIN_IKINCIL);
        icerik.add(lblDurumCubugu, BorderLayout.SOUTH);

        return icerik;
    }

    private KartPanelTasarimi kpiKartiOlustur(String baslik, JLabel degerEtiketi, Color renk) {
        KartPanelTasarimi kart = new KartPanelTasarimi(18, Tema.KART_ARKA_PLAN, Tema.KART_KENARLIK);
        kart.setLayout(new BorderLayout(0, 6));
        kart.setBorder(new EmptyBorder(12, 18, 12, 18));

        JLabel lblBaslik = new JLabel(baslik);
        lblBaslik.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblBaslik.setForeground(Tema.METIN_IKINCIL);

        degerEtiketi.setFont(new Font("Segoe UI", Font.BOLD, 24));
        degerEtiketi.setForeground(renk);

        kart.add(lblBaslik, BorderLayout.NORTH);
        kart.add(degerEtiketi, BorderLayout.CENTER);
        return kart;
    }

    // ================= SAĞ PANEL: LOG + RENK AÇIKLAMASI =================
    private JPanel altPanelOlustur() {
        KartPanelTasarimi kart = new KartPanelTasarimi(18, Tema.KART_ARKA_PLAN, Tema.KART_KENARLIK);
        kart.setLayout(new BorderLayout(0, 10));
        kart.setBorder(new EmptyBorder(16, 16, 16, 16));
        kart.setPreferredSize(new Dimension(0, 125));

        JLabel lblBaslik = new JLabel("İŞLEM KAYITLARI");
        lblBaslik.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblBaslik.setForeground(Tema.METIN_IKINCIL);

        txtLog.setEditable(false);
        txtLog.setLineWrap(true);
        txtLog.setWrapStyleWord(true);
        txtLog.setBackground(Tema.KART_ARKA_PLAN);
        txtLog.setForeground(Tema.METIN_ANA);
        txtLog.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        JScrollPane kaydirma = new JScrollPane(txtLog);
        kaydirma.setBorder(null);
        kaydirma.getViewport().setBackground(Tema.KART_ARKA_PLAN);

        kart.add(lblBaslik, BorderLayout.NORTH);
        kart.add(kaydirma, BorderLayout.CENTER);
        return kart;
    }

    // ================= BUTON İŞLEMLERİ =================
    private void aracGirisPenceresiAc() {
        AracGirisDiyalog diyalog = new AracGirisDiyalog(this, yonetici);
        diyalog.setVisible(true);   // pencere kapanana kadar burada bekler

        String mesaj = diyalog.getSonucMesaji();
        if (mesaj != null) {         // null ise kullanıcı iptal etmiştir
            logYaz(mesaj);
            durumGuncelle("Yeni araç otoparka alındı.");
            verileriYenile();
        }
    }

    // Kamera / görselden plaka okuyarak giriş yapma penceresi
    private void kameraPenceresiAc() {
        KameraGirisDiyalog diyalog = new KameraGirisDiyalog(this, yonetici);
        diyalog.setVisible(true);   // pencere kapanana kadar bekler

        ArrayList<String> mesajlar = diyalog.getSonucMesajlari();
        for (String mesaj : mesajlar) {
            logYaz(mesaj);
        }
        if (!mesajlar.isEmpty()) {
            durumGuncelle(mesajlar.size() + " araç kamera ile otoparka alındı.");
            verileriYenile();
        }
    }

    private void seciliAraciCikar() {
        if (seciliPlaka == null) {
            uyariGoster("Önce tablodan veya slot haritasından bir araç seçin!");
            return;
        }
        Slot slot = yonetici.slotBul(seciliPlaka);
        if (slot == null) {
            uyariGoster("Seçili araç otoparkta bulunamadı!");
            return;
        }

        // Önce ücreti göster, onay gelirse çıkışı yap
        Arac arac = slot.getArac();
        int sure = Math.max(1, yonetici.aracSuresi(arac));
        double ucret = yonetici.ucretHesapla(arac);
        String ozet = String.format("%s (%s)%nSlot: %d%nSüre: %d saat%nÖdenecek ücret: %.2f TL%n%nÇıkış onaylansın mı?",
                arac.getPlaka(), arac.getTip(), slot.getNo(), sure, ucret);
        int cevap = JOptionPane.showConfirmDialog(this, ozet, "Çıkış Onayı", JOptionPane.YES_NO_OPTION);
        if (cevap != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            logYaz(yonetici.aracCikisi(arac.getPlaka()));
            durumGuncelle(arac.getPlaka() + " çıkış yaptı.");
            seciliPlaka = null;
        } catch (IllegalArgumentException ex) {
            uyariGoster(ex.getMessage());
        } catch (Exception ex) {
            uyariGoster("Beklenmeyen hata: " + ex.getMessage());
        }
        verileriYenile();
    }

    private void saatIlerlet() {
        for (String mesaj : yonetici.saatiIlerlet()) {
            logYaz(mesaj);
        }
        durumGuncelle("1 saat ilerletildi.");
        verileriYenile();
    }

    private void rastgeleAracGonder() {
        try {
            Slot slot = yonetici.rastgeleAracGirisi();
            logYaz(yonetici.girisMesaji(slot));
            durumGuncelle("Rastgele bir araç geldi.");
        } catch (OtoparkDoluException ex) {
            uyariGoster(ex.getMessage());
        } catch (Exception ex) {
            uyariGoster("Rastgele araç eklenemedi: " + ex.getMessage());
        }
        verileriYenile();
    }

    private void otomatikModDegistir() {
        if (zamanlayici.isRunning()) {
            zamanlayici.stop();
            btnOtomatik.setText("▶ Otomatik: KAPALI");
            durumGuncelle("Otomatik mod durduruldu.");
        } else {
            zamanlayici.start();
            btnOtomatik.setText("⏸ Otomatik: AÇIK");
            durumGuncelle("Otomatik mod açık: her 3 saniyede 1 saat geçer, araçlar gelir ve çıkar.");
        }
    }

    // Timer her çalıştığında: saat ilerler, araç gelir veya çıkar
    private void otomatikAdim() {
        for (String mesaj : yonetici.saatiIlerlet()) {
            logYaz(mesaj);
        }
        if (Math.random() < 0.55) {   // %55 ihtimalle yeni araç gelir
            try {
                Slot slot = yonetici.rastgeleAracGirisi();
                logYaz(yonetici.girisMesaji(slot));
            } catch (OtoparkDoluException ex) {
                logYaz("[DOLU] " + ex.getMessage());
            }
        }
        if (Math.random() < 0.30) {   // %30 ihtimalle bir araç çıkar
            String mesaj = yonetici.rastgeleAracCikisi();
            if (mesaj != null) {
                logYaz(mesaj);
            }
        }
        verileriYenile();
    }

    // ================= EKRANI YENİLEME =================
    private void verileriYenile() {
        // Seçili araç çıkış yaptıysa seçimi temizle
        if (seciliPlaka != null && yonetici.slotBul(seciliPlaka) == null) {
            seciliPlaka = null;
        }
        tabloyuDoldur();
        haritaCiz();
        kpiGuncelle();
    }

    private void tabloyuDoldur() {
        yenileniyor = true;
        try {
            String aranan = txtArama.getText().trim().toUpperCase(Locale.ENGLISH).replace(" ", "");
            String filtre = (String) cmbFiltre.getSelectedItem();

            tabloModeli.setRowCount(0);
            for (Slot s : yonetici.getSlotlar()) {
                if (!s.isDolu()) {
                    continue;
                }
                Arac a = s.getArac();
                if (!filtre.equals("Tüm Araçlar") && !a.getTip().equals(filtre)) {
                    continue;
                }
                if (!aranan.isEmpty() && !a.getPlaka().contains(aranan)) {
                    continue;
                }
                tabloModeli.addRow(new Object[]{s.getNo(), a.getPlaka(), a.getTip(),
                        a.getDurumMetni(yonetici.getSimdikiSaat()),
                        String.format("%02d:00", a.getGirisSaati() % 24),
                        yonetici.aracSuresi(a) + " saat",
                        String.format("%.2f TL", yonetici.ucretHesapla(a))});
            }

            // Seçili aracı tabloda tekrar seç
            if (seciliPlaka != null) {
                for (int i = 0; i < tablo.getRowCount(); i++) {
                    if (String.valueOf(tablo.getValueAt(i, 1)).equals(seciliPlaka)) {
                        tablo.setRowSelectionInterval(i, i);
                        break;
                    }
                }
            }
        } finally {
            yenileniyor = false;
        }
    }

    // 16 slotu kart olarak yeniden çizer
    private void haritaCiz() {
        pnlHarita.removeAll();
        for (Slot s : yonetici.getSlotlar()) {
            pnlHarita.add(slotKartiOlustur(s));
        }
        pnlHarita.revalidate();
        pnlHarita.repaint();
    }

    private KartPanelTasarimi slotKartiOlustur(Slot slot) {
        Color zemin;
        Color kenar;
        if (slot.isDolu()) {
            zemin = new Color(69, 26, 36);   // koyu kırmızı
            kenar = Tema.KIRMIZI_KRITIK;
            if (slot.getArac().getPlaka().equals(seciliPlaka)) {
                kenar = Color.WHITE;         // seçili araç beyaz çerçeveli
            }
        } else {
            zemin = Tema.KART_ARKA_PLAN;
            if (slot.getTip().equals("SARJ")) {
                kenar = Tema.MAVI_VURGU;
            } else if (slot.getTip().equals("ENGELLI")) {
                kenar = Tema.TURUNCU_UYARI;
            } else {
                kenar = Tema.ANA_YESIL;
            }
        }

        KartPanelTasarimi kart = new KartPanelTasarimi(14, zemin, kenar);
        kart.setLayout(new BoxLayout(kart, BoxLayout.Y_AXIS));
        kart.setBorder(new EmptyBorder(6, 12, 6, 12));

        JLabel lblUst = new JLabel("SLOT " + slot.getNo() + " • " + slot.getTip());
        lblUst.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lblUst.setForeground(Tema.METIN_IKINCIL);
        lblUst.setAlignmentX(Component.LEFT_ALIGNMENT);
        kart.add(lblUst);
        kart.add(Box.createVerticalStrut(3));

        if (slot.isDolu()) {
            Arac a = slot.getArac();
            JLabel lblPlaka = new JLabel(a.getPlaka());
            lblPlaka.setFont(new Font("Segoe UI", Font.BOLD, 15));
            lblPlaka.setForeground(Tema.METIN_ANA);
            lblPlaka.setAlignmentX(Component.LEFT_ALIGNMENT);

            String altYazi = a.getTip();
            if (a instanceof ElektrikliArac) {
                altYazi = altYazi + " • Şarj %" + ((ElektrikliArac) a).getSarjYuzdesi();
            }
            JLabel lblAlt = new JLabel(altYazi);
            lblAlt.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            lblAlt.setForeground(Tema.METIN_IKINCIL);
            lblAlt.setAlignmentX(Component.LEFT_ALIGNMENT);

            kart.add(lblPlaka);
            kart.add(Box.createVerticalStrut(1));
            kart.add(lblAlt);

            // Karta tıklayınca o araç seçilir
            kart.setCursor(new Cursor(Cursor.HAND_CURSOR));
            final String plaka = a.getPlaka();
            kart.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    seciliPlaka = plaka;
                    tabloyuDoldur();
                    haritaCiz();
                }
            });
        } else {
            JLabel lblBos = new JLabel("BOŞ");
            lblBos.setFont(new Font("Segoe UI", Font.BOLD, 15));
            lblBos.setForeground(kenar);
            lblBos.setAlignmentX(Component.LEFT_ALIGNMENT);
            kart.add(lblBos);
        }
        return kart;
    }

    private void kpiGuncelle() {
        double doluluk = yonetici.dolulukYuzdesi();
        lblKpiDolu.setText(yonetici.doluSlotSayisi() + " / " + yonetici.getSlotlar().size());
        lblKpiDoluluk.setText("%" + (int) doluluk);
        lblKpiCikis.setText(String.valueOf(yonetici.getCikisSayisi()));
        lblKpiKazanc.setText(String.format("%.0f TL", yonetici.getToplamKazanc()));
        lblSaat.setText(String.format("Saat: %02d:00", yonetici.getSimdikiSaat() % 24));

        // Doluluk %90'ı geçerse kırmızı uyarı
        if (doluluk >= 90) {
            lblKpiDoluluk.setForeground(Tema.KIRMIZI_KRITIK);
            if (!dolulukUyarisi) {
                logYaz("[UYARI] Otopark doluluğu %90'ı geçti!");
                dolulukUyarisi = true;
            }
        } else {
            lblKpiDoluluk.setForeground(Tema.ANA_YESIL);
            dolulukUyarisi = false;
        }
    }

    private void logYaz(String mesaj) {
        txtLog.append(String.format("[%02d:00] %s%n", yonetici.getSimdikiSaat() % 24, mesaj));
        txtLog.setCaretPosition(txtLog.getDocument().getLength());
    }

    private void durumGuncelle(String mesaj) {
        lblDurumCubugu.setText(mesaj);
    }

    private void uyariGoster(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Uyarı", JOptionPane.WARNING_MESSAGE);
    }
}
