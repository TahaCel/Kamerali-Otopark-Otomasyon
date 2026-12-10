package kamera;

import com.github.sarxos.webcam.Webcam;

import java.awt.Dimension;
import java.awt.image.BufferedImage;

// Bilgisayarın kamerasını açıp kare (fotoğraf) almamızı sağlayan küçük sınıf.
// Kütüphane: webcam-capture (pom.xml ile otomatik iner)
public class Kamera {
    private Webcam webcam;
    private String hata = null;

    // Kamerayı açar. Başarılıysa true döner; olmadıysa getHata() nedeni söyler.
    public boolean ac() {
        try {
            webcam = Webcam.getDefault();
            if (webcam == null) {
                hata = "Bilgisayarda kamera bulunamadı.";
                return false;
            }

            // Desteklenen boyutlardan 1920 piksel genişliği geçmeyen en büyüğünü seç
            Dimension secilen = null;
            for (Dimension d : webcam.getViewSizes()) {
                if (d.width <= 1920 && (secilen == null || d.width > secilen.width)) {
                    secilen = d;
                }
            }
            if (secilen != null) {
                webcam.setViewSize(secilen);
            }
            webcam.open();
            return webcam.isOpen();
        } catch (Throwable e) {   // kütüphane yüklenemezse (UnsatisfiedLinkError) de yakala
            hata = "Kamera açılamadı: " + e.getMessage();
            webcam = null;
            return false;
        }
    }

    // O anki görüntüyü döndürür (kamera kapalıysa null)
    public BufferedImage kareAl() {
        try {
            if (webcam != null && webcam.isOpen()) {
                return webcam.getImage();
            }
        } catch (Throwable e) {
            hata = "Görüntü alınamadı: " + e.getMessage();
        }
        return null;
    }

    public void kapat() {
        try {
            if (webcam != null) {
                webcam.close();
            }
        } catch (Throwable e) {
            // kapatırken hata olursa önemli değil
        }
        webcam = null;
    }

    public String getHata() {
        return hata;
    }
}
