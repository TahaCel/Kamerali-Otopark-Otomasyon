# Kameralı Otopark Otomasyon

Nesne Tabanlı Programlama dersi projesi. Java Swing ile yazılmış, 16 slotluk (10 normal, 2 engelli, 4 elektrikli şarj) bir akıllı otopark kontrol uygulaması. Kameradan veya görselden plaka okuyup araç girişini otomatik yapabilir.

## Özellikler
- Araç tipleri: otomobil, motosiklet, minibüs, engelli aracı, elektrikli araç
- Araca uygun slotu otomatik seçme (şarj / engelli / normal)
- Araç tipine göre sabit tarife (ilk saat + ek saat)
- Timer ile saatlik otomasyon (3 saniye = 1 saat)
- Doluluk oranı, çıkış sayısı ve toplam kazanç göstergeleri
- Kamera ve Tesseract OCR ile plaka okuma (iki satırlı motosiklet plakası dahil)
- Hata yönetimi: plaka doğrulama, özel `OtoparkDoluException`

## Tarife
| Araç tipi | İlk saat | Sonraki her saat |
|---|---|---|
| Otomobil | 100 TL | +25 TL |
| Minibüs | 150 TL | +50 TL |
| Motosiklet | 50 TL | +15 TL |
| Elektrikli araç | 120 TL | +30 TL |
| Engelli aracı | 50 TL | +10 TL |

## Kurulum
Ayrıntılar için `README_KURULUM.txt` dosyasına bakın. Kısaca:
1. IntelliJ IDEA'da `pom.xml` dosyasını "Open as Project" ile açın (JDK 11+).
2. Tesseract OCR'ı kurun (Windows: github.com/UB-Mannheim/tesseract/wiki).
3. `src/Main.java` dosyasını çalıştırın.

## Paket yapısı
- `model`: Arac (abstract) ve alt sınıfları, Slot
- `servis`: OtoparkYoneticisi, OtoparkDoluException
- `arayuz`: AnaPencere, AracGirisDiyalog, KameraGirisDiyalog
- `kamera`: Kamera, PlakaOkuyucu, PlakaDuzeltici
- `bilesenler`, `Tasarımlar`: tema ve hazır tasarım sınıfları

## Not
Proje ders kapsamında geliştirilmiştir; kodun hazırlanmasında üretken yapay zekâ (Claude) kullanılmıştır, ayrıntılar proje raporunda belirtilmiştir.
