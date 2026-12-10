package servis;

import model.*;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Random;

// Otoparkın iş kurallarının hepsi bu sınıfta
public class OtoparkYoneticisi {
    private ArrayList<Slot> slotlar = new ArrayList<>();
    private int simdikiSaat = 8;        // simülasyon saati, 08:00'de başlar
    private double toplamKazanc = 0;    // çıkış yapan araçlardan toplanan ücret
    private int cikisSayisi = 0;
    private Random rastgele = new Random();

    public OtoparkYoneticisi() {
        // 1-10 normal, 11-12 engelli, 13-16 şarj slotu
        for (int i = 1; i <= 10; i++) {
            slotlar.add(new Slot(i, "NORMAL"));
        }
        slotlar.add(new Slot(11, "ENGELLI"));
        slotlar.add(new Slot(12, "ENGELLI"));
        for (int i = 13; i <= 16; i++) {
            slotlar.add(new Slot(i, "SARJ"));
        }
    }

    public ArrayList<Slot> getSlotlar() {
        return slotlar;
    }

    public int getSimdikiSaat() {
        return simdikiSaat;
    }

    public double getToplamKazanc() {
        return toplamKazanc;
    }

    public int getCikisSayisi() {
        return cikisSayisi;
    }

    // ---------- ARAÇ GİRİŞİ ----------
    public Slot aracGirisi(String plaka, String tip) throws OtoparkDoluException {
        // 1) Plaka kontrolleri (hatalı veri girişi)
        plaka = plakaDuzenle(plaka);
        if (plaka.isEmpty()) {
            throw new IllegalArgumentException("Plaka boş olamaz!");
        }
        if (!plaka.matches("\\d{2}[A-Z]{1,3}\\d{2,4}")) {
            throw new IllegalArgumentException("Plaka formatı hatalı! Örnek: 34ABC123");
        }
        if (slotBul(plaka) != null) {
            throw new IllegalArgumentException("Bu plakalı araç zaten otoparkta!");
        }

        // 2) Seçilen tipe göre doğru nesneyi oluştur
        Arac arac;
        switch (tip) {
            case "Otomobil":
                arac = new Otomobil(plaka, simdikiSaat);
                break;
            case "Motosiklet":
                arac = new Motosiklet(plaka, simdikiSaat);
                break;
            case "Minibüs":
                arac = new Minibus(plaka, simdikiSaat);
                break;
            case "Engelli Aracı":
                arac = new EngelliAraci(plaka, simdikiSaat);
                break;
            case "Elektrikli Araç":
                arac = new ElektrikliArac(plaka, simdikiSaat);
                break;
            default:
                throw new IllegalArgumentException("Geçersiz araç tipi!");
        }

        // 3) Uygun boş slot bul
        Slot slot = bosSlotBul(arac);
        if (slot == null) {
            throw new OtoparkDoluException("Uygun boş slot kalmadı!");
        }
        slot.aracPark(arac);
        return slot;
    }

    public String girisMesaji(Slot slot) {
        Arac a = slot.getArac();
        return "[GİRİŞ] " + a.getPlaka() + " (" + a.getTip() + ") -> Slot " + slot.getNo();
    }

    // Araç tipine göre uygun slotu arar. Özel slot doluysa NORMAL slota bakar.
    private Slot bosSlotBul(Arac arac) {
        String tercih = "NORMAL";
        if (arac instanceof ElektrikliArac) {
            tercih = "SARJ";
        } else if (arac instanceof EngelliAraci) {
            tercih = "ENGELLI";
        }

        for (Slot s : slotlar) {
            if (!s.isDolu() && s.getTip().equals(tercih)) {
                return s;
            }
        }
        for (Slot s : slotlar) {
            if (!s.isDolu() && s.getTip().equals("NORMAL")) {
                return s;
            }
        }
        return null;
    }

    // ---------- ARAÇ ÇIKIŞI ----------
    // Çıkışı yapar, ücreti kasaya ekler ve log mesajını döndürür
    public String aracCikisi(String plaka) {
        Slot slot = slotBul(plaka);
        if (slot == null) {
            throw new IllegalArgumentException("Bu plakalı araç otoparkta bulunamadı!");
        }
        Arac arac = slot.getArac();
        double ucret = ucretHesapla(arac);
        int sure = Math.max(1, aracSuresi(arac));

        toplamKazanc += ucret;
        cikisSayisi++;
        slot.aracCikar();
        return String.format("[ÇIKIŞ] %s (%s) -> %d saat, %.2f TL", arac.getPlaka(), arac.getTip(), sure, ucret);
    }

    // Plakaya göre aracın bulunduğu slotu döndürür, yoksa null
    public Slot slotBul(String plaka) {
        if (plaka == null) {
            return null;
        }
        plaka = plakaDuzenle(plaka);
        for (Slot s : slotlar) {
            if (s.isDolu() && s.getArac().getPlaka().equals(plaka)) {
                return s;
            }
        }
        return null;
    }

    private String plakaDuzenle(String plaka) {
        return plaka.trim().toUpperCase(Locale.ENGLISH).replace(" ", "");
    }

    // ---------- ÜCRET ve TARİFE ----------
    public int aracSuresi(Arac arac) {
        return simdikiSaat - arac.getGirisSaati();
    }

    // Ücret = ilk saat ücreti + (kalınan diğer saatler x ek saat ücreti)
    public double ucretHesapla(Arac arac) {
        int sure = aracSuresi(arac);
        if (sure < 1) {
            sure = 1;   // en az 1 saat ücretlendirilir
        }
        return arac.ilkSaatUcreti() + (sure - 1) * arac.ekSaatUcreti();
    }

    public String tarifeAciklamasi() {
        return "Ücret her araç tipi için ilk saat ve sonraki saatler olarak hesaplanır.\n"
                + "En az 1 saat ücretlendirilir. Gece, gündüz veya doluluk farkı yoktur.\n\n"
                + "Motosiklet: ilk saat 50 TL, sonraki her saat +15 TL\n"
                + "Otomobil: ilk saat 100 TL, sonraki her saat +25 TL\n"
                + "Minibüs: ilk saat 150 TL, sonraki her saat +50 TL\n"
                + "Elektrikli araç: ilk saat 120 TL, sonraki her saat +30 TL\n"
                + "Engelli aracı: ilk saat 50 TL, sonraki her saat +10 TL\n\n"
                + "Örnek: Otomobil 3 saat kalırsa 100 + 25 + 25 = 150 TL öder.";
    }

    // ---------- İSTATİSTİK ----------
    public int doluSlotSayisi() {
        int sayac = 0;
        for (Slot s : slotlar) {
            if (s.isDolu()) {
                sayac++;
            }
        }
        return sayac;
    }

    public double dolulukYuzdesi() {
        return doluSlotSayisi() * 100.0 / slotlar.size();
    }

    // ---------- SİMÜLASYON (Timer veya butonla tetiklenir) ----------
    public ArrayList<String> saatiIlerlet() {
        simdikiSaat++;
        ArrayList<String> mesajlar = new ArrayList<>();

        for (Slot s : slotlar) {
            if (!s.isDolu()) {
                continue;
            }
            Arac a = s.getArac();

            // Elektrikli araçların şarjı artar
            if (a instanceof ElektrikliArac) {
                ElektrikliArac e = (ElektrikliArac) a;
                int eski = e.getSarjYuzdesi();
                e.sarjArtir();
                if (eski < 100 && e.getSarjYuzdesi() == 100) {
                    mesajlar.add("[ŞARJ] " + e.getPlaka() + " şarjı tamamlandı.");
                }
            }

            // Çok uzun kalan araçlar için uyarı
            if (aracSuresi(a) == 6) {
                mesajlar.add("[UYARI] " + a.getPlaka() + " 6 saattir otoparkta.");
            }
        }
        return mesajlar;
    }

    // Simülasyon için rastgele plakalı bir araç girişi yapar
    public Slot rastgeleAracGirisi() throws OtoparkDoluException {
        String harfler = "ABCDEFGHJKLMNPRSTUVYZ";
        String plaka = String.format("%02d", 1 + rastgele.nextInt(81));
        for (int i = 0; i < 3; i++) {
            plaka = plaka + harfler.charAt(rastgele.nextInt(harfler.length()));
        }
        plaka = plaka + (100 + rastgele.nextInt(900));

        int zar = rastgele.nextInt(10);
        String tip;
        if (zar < 5) {
            tip = "Otomobil";
        } else if (zar == 5) {
            tip = "Motosiklet";
        } else if (zar == 6) {
            tip = "Minibüs";
        } else if (zar == 7) {
            tip = "Engelli Aracı";
        } else {
            tip = "Elektrikli Araç";
        }
        return aracGirisi(plaka, tip);
    }

    // Simülasyon için içerideki rastgele bir aracı çıkarır. Araç yoksa null döner.
    public String rastgeleAracCikisi() {
        ArrayList<Slot> doluSlotlar = new ArrayList<>();
        for (Slot s : slotlar) {
            if (s.isDolu()) {
                doluSlotlar.add(s);
            }
        }
        if (doluSlotlar.isEmpty()) {
            return null;
        }
        Slot secilen = doluSlotlar.get(rastgele.nextInt(doluSlotlar.size()));
        return aracCikisi(secilen.getArac().getPlaka());
    }
}
