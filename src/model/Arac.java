package model;

// Tüm araçların ortak üst sınıfı (abstract: doğrudan new Arac() yapılamaz)
public abstract class Arac {
    private String plaka;
    private int girisSaati;   // araç otoparka hangi simülasyon saatinde girdi

    public Arac(String plaka, int girisSaati) {
        this.plaka = plaka;
        this.girisSaati = girisSaati;
    }

    public String getPlaka() {
        return plaka;
    }

    public int getGirisSaati() {
        return girisSaati;
    }

    // Her araç tipi kendi ücretini belirler (polimorfizm)
    public abstract double ilkSaatUcreti();   // ilk saat için ödenen ücret (TL)

    public abstract double ekSaatUcreti();    // ilk saatten sonraki her saat için eklenen ücret (TL)

    public abstract String getTip();

    // Tabloda gösterilen durum yazısı. Elektrikli araç bunu kendine göre değiştirir.
    public String getDurumMetni(int simdikiSaat) {
        if (simdikiSaat - girisSaati >= 6) {
            return "Uzun Süre!";
        }
        return "Normal";
    }
}
