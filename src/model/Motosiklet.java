package model;

public class Motosiklet extends Arac {

    public Motosiklet(String plaka, int girisSaati) {
        super(plaka, girisSaati);
    }

    @Override
    public double ilkSaatUcreti() {
        return 50;
    }

    @Override
    public double ekSaatUcreti() {
        return 15;
    }

    @Override
    public String getTip() {
        return "Motosiklet";
    }
}
