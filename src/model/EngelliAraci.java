package model;

public class EngelliAraci extends Arac {

    public EngelliAraci(String plaka, int girisSaati) {
        super(plaka, girisSaati);
    }

    @Override
    public double ilkSaatUcreti() {
        return 50;
    }

    @Override
    public double ekSaatUcreti() {
        return 10;
    }

    @Override
    public String getTip() {
        return "Engelli Aracı";
    }
}
