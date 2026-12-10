package model;

public class ElektrikliArac extends Arac {
    private int sarjYuzdesi;   // sadece elektrikli araca ait ekstra alan

    public ElektrikliArac(String plaka, int girisSaati) {
        super(plaka, girisSaati);
        this.sarjYuzdesi = 20;   // araç %20 şarjla gelir
    }

    public int getSarjYuzdesi() {
        return sarjYuzdesi;
    }

    // Her simülasyon saatinde şarj %20 artar, en fazla %100 olur
    public void sarjArtir() {
        sarjYuzdesi = sarjYuzdesi + 20;
        if (sarjYuzdesi > 100) {
            sarjYuzdesi = 100;
        }
    }

    @Override
    public double ilkSaatUcreti() {
        return 120;
    }

    @Override
    public double ekSaatUcreti() {
        return 30;
    }

    @Override
    public String getTip() {
        return "Elektrikli Araç";
    }

    // Üst sınıftaki metodu eziyoruz (override)
    @Override
    public String getDurumMetni(int simdikiSaat) {
        if (sarjYuzdesi < 100) {
            return "Şarj Oluyor %" + sarjYuzdesi;
        }
        if (simdikiSaat - getGirisSaati() >= 6) {
            return "Uzun Süre!";
        }
        return "Şarj Doldu";
    }
}
