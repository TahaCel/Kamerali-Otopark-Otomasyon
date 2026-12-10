package model;

public class Minibus extends Arac {

    public Minibus(String plaka, int girisSaati) {
        super(plaka, girisSaati);
    }

    @Override
    public double ilkSaatUcreti() {
        return 150;
    }

    @Override
    public double ekSaatUcreti() {
        return 50;
    }

    @Override
    public String getTip() {
        return "Minibüs";
    }
}
