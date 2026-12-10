package model;

public class Otomobil extends Arac {

    public Otomobil(String plaka, int girisSaati) {
        super(plaka, girisSaati);
    }

    @Override
    public double ilkSaatUcreti() {
        return 100;
    }

    @Override
    public double ekSaatUcreti() {
        return 25;
    }

    @Override
    public String getTip() {
        return "Otomobil";
    }
}
