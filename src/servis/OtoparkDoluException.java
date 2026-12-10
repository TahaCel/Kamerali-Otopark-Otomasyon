package servis;

// Bizim yazdığımız özel hata türü: uygun boş slot kalmadığında fırlatılır
public class OtoparkDoluException extends Exception {

    public OtoparkDoluException(String mesaj) {
        super(mesaj);
    }
}
