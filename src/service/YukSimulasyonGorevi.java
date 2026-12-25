package service;

import exception.GecersizSunucuVerisiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.Sunucu;

// Bir sunucuya ayni anda birden fazla istemciden istek gelmesini simule eden Runnable sinifi.
// Ayrica synchronized kullanilmadiginda olusan veri kaybini (race condition) gostermek icin test metodu icerir.
public class YukSimulasyonGorevi implements Runnable {

    private static final long ISTEK_SURESI_SANIYE = 2L;
    private static final long ADIM_BEKLEME_MS = 25L;

    private final String istemciAdi;
    private final Sunucu hedefSunucu;
    private final int istekSayisi;
    private final float istekBasiCpuArtisi;
    private volatile int tamamlananIstekSayisi = 0;

    // Synchronized farkini gostermek icin sadece test sirasinda kullandigimiz yardimci ic sinif
    private static final class SenkronizasyonTestSayaci {
        private int kilitsizSayac = 0;
        private int kilitliSayac = 0;

        // Kilit olmadan sayaci artirir (thread'ler cakisinca bazi artislar kaybolur)
        void kilitsizArtir(int adim) {
            int okunan = this.kilitsizSayac;
            if ((adim & 63) == 0) {
                Thread.yield();
            }
            this.kilitsizSayac = okunan + 1;
        }

        // Synchronized ile ayni anda sadece tek bir thread'in sayaci artirmasina izin verir
        synchronized void kilitliArtir(int adim) {
            int okunan = this.kilitliSayac;
            if ((adim & 63) == 0) {
                Thread.yield();
            }
            this.kilitliSayac = okunan + 1;
        }

        // Kilitsiz sayacin son degerini dondurur
        int getKilitsizSayac() {
            return kilitsizSayac;
        }

        // Synchronized sayacin son degerini dondurur
        synchronized int getKilitliSayac() {
            return kilitliSayac;
        }
    }

    // Istemci adi, hedef sunucu ve istek bilgilerini alarak gorevi olusturan yapici metot
    public YukSimulasyonGorevi(String istemciAdi, Sunucu hedefSunucu,
            int istekSayisi, float istekBasiCpuArtisi) {
        if (hedefSunucu == null) {
            throw new GecersizSunucuVerisiException(
                    "hedefSunucu",
                    "Yuk simulasyonu icin hedef sunucu null olamaz."
            );
        }
        if (istekSayisi <= 0) {
            throw new GecersizSunucuVerisiException(
                    "istekSayisi",
                    "Istek sayisi sifirdan buyuk olmalidir."
            );
        }
        if (istekBasiCpuArtisi < 0.0f) {
            throw new GecersizSunucuVerisiException(
                    "istekBasiCpuArtisi",
                    "Istek basi CPU artisi negatif olamaz."
            );
        }

        if (istemciAdi == null || istemciAdi.trim().isEmpty()) {
            this.istemciAdi = "Istemci-" + hedefSunucu.getSunucuId();
        } else {
            this.istemciAdi = istemciAdi.trim();
        }
        this.hedefSunucu = hedefSunucu;
        this.istekSayisi = istekSayisi;
        this.istekBasiCpuArtisi = istekBasiCpuArtisi;
    }

    // Istemci adi verilmezse sunucu ID'sine gore otomatik isim atayan overloaded yapici
    public YukSimulasyonGorevi(Sunucu hedefSunucu, int istekSayisi, float istekBasiCpuArtisi) {
        this("Istemci-" + (hedefSunucu != null ? hedefSunucu.getSunucuId() : "Bilinmeyen"),
                hedefSunucu, istekSayisi, istekBasiCpuArtisi);
    }

    // Belirtilen sayi kadar hedef sunucuya istek gonderip aralarinda kisa sure bekler
    @Override
    public void run() {
        for (int i = 0; i < istekSayisi; i++) {
            if (Thread.currentThread().isInterrupted()) {
                break;
            }
            // Sunucu uzerindeki synchronized metodu cagirarak CPU yukunu artiriyoruz
            hedefSunucu.istekIsle(istekBasiCpuArtisi, ISTEK_SURESI_SANIYE);
            tamamlananIstekSayisi++;

            try {
                Thread.sleep(ADIM_BEKLEME_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    // Gercek sunuculari etkilemeden kilitsiz ve synchronized sayaclari ayni sartlarda yaristirip sonucu dondurur
    public static List<String> raceConditionKarsilastirmaTestiCalistir(
            final int threadSayisi, final int threadBasiIstek) {
        if (threadSayisi <= 0 || threadBasiIstek <= 0) {
            throw new GecersizSunucuVerisiException("raceConditionTesti",
                    "Thread sayisi ve istek adedi pozitif olmalidir.");
        }

        final SenkronizasyonTestSayaci ortakSayac = new SenkronizasyonTestSayaci();
        int beklenenToplam = threadSayisi * threadBasiIstek;

        // Once synchronized olmadan birden fazla thread ile ayni sayaci artiriyoruz
        Thread[] kilitsizThreadler = new Thread[threadSayisi];
        for (int t = 0; t < threadSayisi; t++) {
            kilitsizThreadler[t] = new Thread(new Runnable() {
                @Override
                public void run() {
                    for (int i = 0; i < threadBasiIstek; i++) {
                        ortakSayac.kilitsizArtir(i);
                    }
                }
            }, "KilitsizThread-" + (t + 1));
            kilitsizThreadler[t].start();
        }
        // Tum kilitsiz thread'lerin bitmesini join ile bekliyoruz
        for (int t = 0; t < threadSayisi; t++) {
            try {
                kilitsizThreadler[t].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        // Simdi ayni islemi synchronized metot kullanarak tekrar calistiriyoruz
        Thread[] kilitliThreadler = new Thread[threadSayisi];
        for (int t = 0; t < threadSayisi; t++) {
            kilitliThreadler[t] = new Thread(new Runnable() {
                @Override
                public void run() {
                    for (int i = 0; i < threadBasiIstek; i++) {
                        ortakSayac.kilitliArtir(i);
                    }
                }
            }, "SynchronizedThread-" + (t + 1));
            kilitliThreadler[t].start();
        }
        for (int t = 0; t < threadSayisi; t++) {
            try {
                kilitliThreadler[t].join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        int kilitsizSonuc = ortakSayac.getKilitsizSayac();
        int kilitliSonuc = ortakSayac.getKilitliSayac();
        int kayipGuncelleme = beklenenToplam - kilitsizSonuc;

        List<String> rapor = new ArrayList<>();
        rapor.add("Senaryo               : " + threadSayisi + " Es Zamanli Thread x "
                + threadBasiIstek + " Istek = Beklenen " + beklenenToplam + " Guncelleme");
        rapor.add(String.format(Locale.US,
                "1) synchronized YOK   : Gerceklesen = %-6d | Kayip Guncelleme (Race Condition) = %d",
                kilitsizSonuc, kayipGuncelleme));
        rapor.add(String.format(Locale.US,
                "2) synchronized VAR   : Gerceklesen = %-6d | Kayip Guncelleme                = %d (%%100 Tutarli)",
                kilitliSonuc, (beklenenToplam - kilitliSonuc)));
        return rapor;
    }

    // Simulasyonu yapan istemcinin adini dondurur
    public String getIstemciAdi() {
        return istemciAdi;
    }

    // Tamamlanan toplam istek sayisini dondurur
    public int getTamamlananIstekSayisi() {
        return tamamlananIstekSayisi;
    }
}
