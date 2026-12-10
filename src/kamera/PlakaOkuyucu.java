package kamera;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

// Bir görüntüdeki plakayı okur.
// Adımlar: 1) görüntüyü iyileştir (gri yap, büyüt, kontrast artır)
//          2) Tesseract OCR programına okut
//          3) PlakaDuzeltici ile geçerli plakaya çevir
public class PlakaOkuyucu {
    private static final String IZIN_VERILEN = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
    private static final int HEDEF_YUKSEKLIK = 100;   // OCR için görüntü yüksekliği (piksel)

    private String tesseractYolu;      // bulunamazsa null
    private String sonHamMetin = "";   // son okumada OCR'ın ham çıktısı (ekranda ipucu için)

    public PlakaOkuyucu() {
        tesseractYolu = tesseractBul();
    }

    public boolean hazirMi() {
        return tesseractYolu != null;
    }

    public String getSonHamMetin() {
        return sonHamMetin;
    }

    // Görüntüdeki plakayı döndürür. Okunamazsa null döner.
    public String oku(BufferedImage kaynak) {
        if (!hazirMi() || kaynak == null) {
            return null;
        }

        // Aynı görüntüyü 3 farklı şekilde hazırlayıp okutuyoruz, sonuçları oylayıp seçiyoruz
        BufferedImage gri = olcekle(griYap(kaynak), HEDEF_YUKSEKLIK);
        BufferedImage[] varyantlar = {
                kenarCizgileriniTemizle(ikiliYap(gri)),
                kenarCizgileriniTemizle(ikiliYap(bulaniklastir(gri))),
                kontrastGerdir(gri)
        };

        Map<String, Integer> oylar = new LinkedHashMap<>();
        StringBuilder ham = new StringBuilder();
        String[] modlar = {"7", "8"};   // 7: tek satır, 8: tek kelime (ikisini de deniyoruz)
        outer:
        for (String mod : modlar)
        for (BufferedImage varyant : varyantlar) {
            String metin = tesseractCalistir(kenarlikEkle(varyant, 20), mod);
            ham.append(metin.trim()).append(" | ");

            String plaka = PlakaDuzeltici.duzelt(metin);
            if (plaka != null) {
                int oy = oylar.getOrDefault(plaka, 0) + 1;
                oylar.put(plaka, oy);
                if (oy >= 2) {
                    break outer;   // iki yöntem aynı sonucu verdi, yeterli
                }
            }
        }
        sonHamMetin = ham.toString();

        String kazanan = null;
        int enCokOy = 0;
        for (Map.Entry<String, Integer> e : oylar.entrySet()) {
            if (e.getValue() > enCokOy) {
                enCokOy = e.getValue();
                kazanan = e.getKey();
            }
        }
        if (kazanan == null) {
            kazanan = ikiSatirliOku(kaynak);   // tek satır okunamadıysa motor plakası olabilir
        }
        return kazanan;
    }

    // Motosiklet plakaları iki satırlıdır (üstte il kodu + harf, altta rakam).
    // Görüntüyü ortadan ikiye bölüp iki satırı ayrı okur, sonra birleştirir.
    private String ikiSatirliOku(BufferedImage kaynak) {
        int w = kaynak.getWidth();
        int h = kaynak.getHeight();
        if (h < 40) {
            return null;
        }
        BufferedImage ust = kaynak.getSubimage(0, 0, w, h / 2);
        BufferedImage alt = kaynak.getSubimage(0, h / 2, w, h - h / 2);

        String ustMetin = satirOku(ust);
        String altMetin = satirOku(alt);
        if (ustMetin.isEmpty() || altMetin.isEmpty()) {
            return null;
        }
        sonHamMetin = sonHamMetin + "[2 satır] " + ustMetin + " / " + altMetin;
        return PlakaDuzeltici.duzelt(ustMetin + altMetin);
    }

    private String satirOku(BufferedImage parca) {
        BufferedImage gri = olcekle(griYap(parca), HEDEF_YUKSEKLIK);
        BufferedImage ikili = kenarCizgileriniTemizle(ikiliYap(gri));
        return tesseractCalistir(kenarlikEkle(ikili, 20), "7").trim().replaceAll("\\s+", "");
    }

    // ================= TESSERACT =================
    private String tesseractCalistir(BufferedImage goruntu, String mod) {
        File gecici = null;
        try {
            gecici = File.createTempFile("plaka_", ".png");
            ImageIO.write(goruntu, "png", gecici);

            // --psm 7: görüntüde tek satır yazı var
            ProcessBuilder pb = new ProcessBuilder(tesseractYolu, gecici.getAbsolutePath(), "stdout",
                    "--psm", mod, "-l", "eng", "-c", "tessedit_char_whitelist=" + IZIN_VERILEN);
            pb.redirectError(ProcessBuilder.Redirect.DISCARD);
            Process surec = pb.start();
            if (!surec.waitFor(15, TimeUnit.SECONDS)) {
                surec.destroyForcibly();
                return "";
            }
            return new String(surec.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        } finally {
            if (gecici != null) {
                gecici.delete();
            }
        }
    }

    // Tesseract'ın bilgisayarda nerede kurulu olduğunu bulur
    private String tesseractBul() {
        ArrayList<String> adaylar = new ArrayList<>();

        // 1) Kendi yolunu tesseract_yolu.txt dosyasına yazdıysa önce onu dene
        try {
            File ayar = new File("tesseract_yolu.txt");
            if (ayar.exists()) {
                String yol = new String(Files.readAllBytes(ayar.toPath()), StandardCharsets.UTF_8).trim();
                if (!yol.isEmpty()) {
                    adaylar.add(yol);
                }
            }
        } catch (Exception e) {
            // dosya okunamadıysa diğer yollara bakılır
        }

        // 2) PATH'e eklenmişse ve 3) bilinen kurulum yerleri
        adaylar.add("tesseract");
        adaylar.add("C:\\Program Files\\Tesseract-OCR\\tesseract.exe");
        adaylar.add("C:\\Program Files (x86)\\Tesseract-OCR\\tesseract.exe");
        adaylar.add("/opt/homebrew/bin/tesseract");
        adaylar.add("/usr/local/bin/tesseract");
        adaylar.add("/usr/bin/tesseract");

        for (String aday : adaylar) {
            try {
                ProcessBuilder pb = new ProcessBuilder(aday, "--version");
                pb.redirectErrorStream(true);
                pb.redirectOutput(ProcessBuilder.Redirect.DISCARD);
                Process surec = pb.start();
                if (surec.waitFor(5, TimeUnit.SECONDS) && surec.exitValue() == 0) {
                    return aday;
                }
            } catch (Exception e) {
                // bu yolda yok, sıradakini dene
            }
        }
        return null;
    }

    // ================= GÖRÜNTÜ İYİLEŞTİRME =================
    private BufferedImage griYap(BufferedImage kaynak) {
        BufferedImage gri = new BufferedImage(kaynak.getWidth(), kaynak.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = gri.createGraphics();
        g.drawImage(kaynak, 0, 0, null);
        g.dispose();
        return gri;
    }

    // Görüntüyü hedef yüksekliğe getirir (en/boy oranı korunur)
    private BufferedImage olcekle(BufferedImage gri, int hedefYukseklik) {
        int yeniGenislik = Math.max(1, gri.getWidth() * hedefYukseklik / gri.getHeight());
        BufferedImage sonuc = new BufferedImage(yeniGenislik, hedefYukseklik, BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = sonuc.createGraphics();
        if (gri.getHeight() > hedefYukseklik) {
            // küçültürken kaliteyi korumak için alan ortalaması
            Image kucuk = gri.getScaledInstance(yeniGenislik, hedefYukseklik, Image.SCALE_AREA_AVERAGING);
            g.drawImage(kucuk, 0, 0, null);
        } else {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(gri, 0, 0, yeniGenislik, hedefYukseklik, null);
        }
        g.dispose();
        return sonuc;
    }

    private byte[] pikseller(BufferedImage gri) {
        return ((DataBufferByte) gri.getRaster().getDataBuffer()).getData();
    }

    // En koyu %2 siyah, en açık %2 beyaz olacak şekilde kontrastı açar
    private BufferedImage kontrastGerdir(BufferedImage gri) {
        byte[] veri = pikseller(gri);
        int[] histogram = new int[256];
        for (byte b : veri) {
            histogram[b & 0xFF]++;
        }
        int alt = yuzdelikBul(histogram, veri.length, 0.02);
        int ust = yuzdelikBul(histogram, veri.length, 0.98);
        if (ust <= alt) {
            return gri;
        }

        BufferedImage sonuc = new BufferedImage(gri.getWidth(), gri.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        byte[] cikti = pikseller(sonuc);
        for (int i = 0; i < veri.length; i++) {
            int deger = ((veri[i] & 0xFF) - alt) * 255 / (ust - alt);
            cikti[i] = (byte) Math.max(0, Math.min(255, deger));
        }
        return sonuc;
    }

    private int yuzdelikBul(int[] histogram, int toplam, double oran) {
        int hedef = (int) (toplam * oran);
        int sayac = 0;
        for (int i = 0; i < 256; i++) {
            sayac += histogram[i];
            if (sayac >= hedef) {
                return i;
            }
        }
        return 255;
    }

    // Otsu yöntemiyle siyah-beyaza çevirir. Yazı siyah, zemin beyaz olacak şekilde ayarlar.
    private BufferedImage ikiliYap(BufferedImage gri) {
        byte[] veri = pikseller(gri);
        int[] histogram = new int[256];
        for (byte b : veri) {
            histogram[b & 0xFF]++;
        }

        // Otsu: iki grubu en iyi ayıran eşik değerini bul
        double toplamDeger = 0;
        for (int i = 0; i < 256; i++) {
            toplamDeger += i * histogram[i];
        }
        double solToplam = 0;
        int solSayi = 0;
        double enIyiVaryans = -1;
        int esik = 128;
        for (int t = 0; t < 256; t++) {
            solSayi += histogram[t];
            if (solSayi == 0) {
                continue;
            }
            int sagSayi = veri.length - solSayi;
            if (sagSayi == 0) {
                break;
            }
            solToplam += t * histogram[t];
            double solOrtalama = solToplam / solSayi;
            double sagOrtalama = (toplamDeger - solToplam) / sagSayi;
            double varyans = (double) solSayi * sagSayi * (solOrtalama - sagOrtalama) * (solOrtalama - sagOrtalama);
            if (varyans > enIyiVaryans) {
                enIyiVaryans = varyans;
                esik = t;
            }
        }

        BufferedImage sonuc = new BufferedImage(gri.getWidth(), gri.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        byte[] cikti = pikseller(sonuc);
        int koyuSayisi = 0;
        for (int i = 0; i < veri.length; i++) {
            if ((veri[i] & 0xFF) > esik) {
                cikti[i] = (byte) 255;
            } else {
                cikti[i] = 0;
                koyuSayisi++;
            }
        }

        // Görüntünün çoğu siyahsa zemin siyah demektir, renkleri ters çevir
        if (koyuSayisi > veri.length / 2) {
            for (int i = 0; i < cikti.length; i++) {
                cikti[i] = (byte) (255 - (cikti[i] & 0xFF));
            }
        }
        return sonuc;
    }

    // Plakanın siyah çerçevesi ve mavi "TR" şeridi OCR'ı bozar (harf gibi okunur).
    // Bu yüzden siyah-beyaz görüntüde kenara değen büyük siyah parçaları siliyoruz.
    private BufferedImage kenarCizgileriniTemizle(BufferedImage ikili) {
        int w = ikili.getWidth();
        int h = ikili.getHeight();
        byte[] veri = pikseller(ikili);
        BufferedImage sonuc = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        byte[] cikti = pikseller(sonuc);
        System.arraycopy(veri, 0, cikti, 0, veri.length);

        boolean[] gezildi = new boolean[w * h];
        int[] kuyruk = new int[w * h];

        for (int baslangic = 0; baslangic < w * h; baslangic++) {
            if (gezildi[baslangic] || (veri[baslangic] & 0xFF) != 0) {
                continue;   // beyaz piksel veya zaten gezilmiş
            }

            // Bu siyah parçayı (birbirine bitişik siyah pikselleri) bul
            int bas = 0;
            int son = 0;
            kuyruk[son++] = baslangic;
            gezildi[baslangic] = true;
            int minX = w, maxX = 0, minY = h, maxY = 0;

            while (bas < son) {
                int p = kuyruk[bas++];
                int x = p % w;
                int y = p / w;
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minY = Math.min(minY, y);
                maxY = Math.max(maxY, y);

                int[] komsular = {p - 1, p + 1, p - w, p + w};
                for (int k = 0; k < 4; k++) {
                    int n = komsular[k];
                    if (n < 0 || n >= w * h) {
                        continue;
                    }
                    if ((k == 0 && x == 0) || (k == 1 && x == w - 1)) {
                        continue;   // satır sınırını aşma
                    }
                    if (!gezildi[n] && (veri[n] & 0xFF) == 0) {
                        gezildi[n] = true;
                        kuyruk[son++] = n;
                    }
                }
            }

            // Parça kenara değiyor ve çok büyükse çerçeve/şerit demektir, sil
            int pay = 6;   // kenara çok yakın olması da yeterli
            boolean kenaraDegiyor = (minX <= pay || minY <= pay || maxX >= w - 1 - pay || maxY >= h - 1 - pay);
            boolean cokBuyuk = ((maxX - minX + 1) > w * 0.3) || ((maxY - minY + 1) >= h * 0.9);
            // Mavi "TR" şeridi: yüksek, dolu (içi çoğunlukla siyah) ve geniş bir parça (harflerin içi boştur)
            int kutuAlani = (maxX - minX + 1) * (maxY - minY + 1);
            boolean seritMi = (maxY - minY + 1) >= h * 0.6 && (maxX - minX + 1) >= w * 0.06
                    && son > kutuAlani * 0.55;
            if ((kenaraDegiyor && cokBuyuk) || seritMi) {
                for (int i = 0; i < son; i++) {
                    cikti[kuyruk[i]] = (byte) 255;
                }
            }
        }
        return sonuc;
    }

    // 3x3 ortalama ile hafif bulanıklaştırır (ekran noktalarını ve gürültüyü azaltır)
    private BufferedImage bulaniklastir(BufferedImage gri) {
        int w = gri.getWidth();
        int h = gri.getHeight();
        byte[] veri = pikseller(gri);
        BufferedImage sonuc = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        byte[] cikti = pikseller(sonuc);

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int toplam = 0;
                int sayac = 0;
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int yy = y + dy;
                        int xx = x + dx;
                        if (yy >= 0 && yy < h && xx >= 0 && xx < w) {
                            toplam += veri[yy * w + xx] & 0xFF;
                            sayac++;
                        }
                    }
                }
                cikti[y * w + x] = (byte) (toplam / sayac);
            }
        }
        return sonuc;
    }

    // OCR kenara dayanmış yazıyı sevmez, etrafına beyaz boşluk ekliyoruz
    private BufferedImage kenarlikEkle(BufferedImage gri, int piksel) {
        BufferedImage sonuc = new BufferedImage(gri.getWidth() + 2 * piksel, gri.getHeight() + 2 * piksel,
                BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g = sonuc.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, sonuc.getWidth(), sonuc.getHeight());
        g.drawImage(gri, piksel, piksel, null);
        g.dispose();
        return sonuc;
    }
}
