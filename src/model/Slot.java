package model;

// Otoparktaki tek bir park yeri
public class Slot {
    private int no;
    private String tip;   // "NORMAL", "ENGELLI" veya "SARJ"
    private Arac arac;    // null ise slot boştur

    public Slot(int no, String tip) {
        this.no = no;
        this.tip = tip;
        this.arac = null;
    }

    public int getNo() {
        return no;
    }

    public String getTip() {
        return tip;
    }

    public Arac getArac() {
        return arac;
    }

    public boolean isDolu() {
        return arac != null;
    }

    public void aracPark(Arac arac) {
        this.arac = arac;
    }

    public void aracCikar() {
        this.arac = null;
    }
}
