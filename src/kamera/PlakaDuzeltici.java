package kamera;

import java.util.Locale;

// OCR'dan gelen ham yazıyı geçerli bir Türk plakasına çevirir.
// Plaka kuralı: 2 rakam (il kodu) + 1-3 harf + 2-4 rakam. Örnek: 34ABC123
// OCR bazen O ile 0'ı, I ile 1'i, S ile 5'i karıştırır. Kuralı bildiğimiz için
// "burası rakam olmalı" veya "burası harf olmalı" diyerek bu hataları düzeltiriz.
public class PlakaDuzeltici {
    private static final int EN_FAZLA_HATA = 2;     // en fazla kaç karakter düzeltilebilir
    private static final int EN_FAZLA_ATLANAN = 3;  // baştan/sondan en fazla kaç karakter çöp sayılır
    private static final double EN_FAZLA_PUAN = 2.0; // hata ve atlanan karakterlerin toplam cezası

    // Rakam olması gereken yerde bu harf okunduysa hangi rakam olabilir? (yoksa 0 döner)
    private static char rakamaCevir(char c) {
        switch (c) {
            case 'O': case 'Q': case 'D': return '0';
            case 'I': case 'L': return '1';
            case 'Z': return '2';
            case 'A': return '4';
            case 'S': return '5';
            case 'G': return '6';
            case 'T': return '7';
            case 'B': return '8';
            default: return 0;
        }
    }

    // Harf olması gereken yerde bu rakam okunduysa hangi harf olabilir? (yoksa 0 döner)
    private static char harfeCevir(char c) {
        switch (c) {
            case '0': return 'O';
            case '1': return 'I';
            case '2': return 'Z';
            case '4': return 'A';
            case '5': return 'S';
            case '6': return 'G';
            case '7': return 'T';
            case '8': return 'B';
            default: return 0;
        }
    }

    // Ham yazıdan en uygun plakayı bulur. Bulamazsa null döner.
    public static String duzelt(String hamMetin) {
        if (hamMetin == null) {
            return null;
        }
        // Sadece harf ve rakamları tut
        String temiz = hamMetin.toUpperCase(Locale.ENGLISH).replaceAll("[^A-Z0-9]", "");

        String enIyi = null;
        double enIyiPuan = Double.MAX_VALUE;

        // Yazının her parçasını dene (baştaki "TR" gibi çöpleri atlayabilmek için)
        for (int bas = 0; bas < temiz.length(); bas++) {
            for (int boy = 5; boy <= 9 && bas + boy <= temiz.length(); boy++) {
                String parca = temiz.substring(bas, bas + boy);
                int atlanan = temiz.length() - boy;
                if (atlanan > EN_FAZLA_ATLANAN) {
                    continue;
                }

                for (int harfSayisi = 1; harfSayisi <= 3; harfSayisi++) {
                    int rakamSayisi = boy - 2 - harfSayisi;
                    if (rakamSayisi < 2 || rakamSayisi > 4) {
                        continue;
                    }
                    String aday = uydur(parca, harfSayisi);
                    if (aday == null || !ilKoduGecerliMi(aday)) {
                        continue;
                    }
                    int hata = farkSayisi(parca, aday);
                    if (hata > EN_FAZLA_HATA) {
                        continue;
                    }
                    double puan = hata + atlanan * 0.6;   // az düzeltme ve az atlama = iyi
                    if (puan <= EN_FAZLA_PUAN && puan < enIyiPuan) {
                        enIyiPuan = puan;
                        enIyi = aday;
                    }
                }
            }
        }
        return enIyi;
    }

    // Parçayı "2 rakam + harfSayisi harf + kalan rakam" kalıbına zorlar. Olmuyorsa null.
    private static String uydur(String parca, int harfSayisi) {
        char[] sonuc = new char[parca.length()];
        for (int i = 0; i < parca.length(); i++) {
            char c = parca.charAt(i);
            boolean harfYeri = (i >= 2 && i < 2 + harfSayisi);

            if (harfYeri) {
                if (Character.isLetter(c)) {
                    sonuc[i] = c;
                } else if (harfeCevir(c) != 0) {
                    sonuc[i] = harfeCevir(c);
                } else {
                    return null;
                }
            } else {
                if (Character.isDigit(c)) {
                    sonuc[i] = c;
                } else if (rakamaCevir(c) != 0) {
                    sonuc[i] = rakamaCevir(c);
                } else {
                    return null;
                }
            }
        }
        return new String(sonuc);
    }

    private static int farkSayisi(String a, String b) {
        int fark = 0;
        for (int i = 0; i < a.length(); i++) {
            if (a.charAt(i) != b.charAt(i)) {
                fark++;
            }
        }
        return fark;
    }

    // Türkiye'de il kodları 01 ile 81 arasındadır
    private static boolean ilKoduGecerliMi(String plaka) {
        int il = Integer.parseInt(plaka.substring(0, 2));
        return il >= 1 && il <= 81;
    }
}
