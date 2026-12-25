package service;

import exception.GecersizSunucuVerisiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import model.DepolamaSunucusu;
import model.Sunucu;
import util.SistemAraclari;

// ExecutorService thread havuzu kullanarak tum sunucularin saglik ve performans durumunu
// ayni anda kontrol edip rapor cikaran sinif
public final class ParalelSaglikDenetleyici {

    public static final int VARSAYILAN_HAVUZ_BOYUTU = 3;
    public static final int MAKS_HAVUZ_BOYUTU = 16;
    private static final long YOKLAMA_GECIKMESI_MS = 40L;
    private static final long KAPAMA_BEKLEME_SANIYE = 5L;

    // Nesne uretilmesin diye private yapici
    private ParalelSaglikDenetleyici() {
    }

    // Tek bir sunucuyu kontrol edip sonucunu String olarak donduren Callable gorev sinifi
    private static final class SunucuSaglikGorevi implements Callable<String> {

        private final Sunucu sunucu;

        // Kontrol edilecek sunucuyu alan yapici
        SunucuSaglikGorevi(Sunucu sunucu) {
            this.sunucu = sunucu;
        }

        // Sunucunun verisini degistirmeden durum, performans ve kalan bakim gununu okuyup satir uretir
        @Override
        public String call() throws Exception {
            String isciThreadAdi = Thread.currentThread().getName();
            long baslangicNano = System.nanoTime();

            // Gercek bir ag kontrolu gibi kisa bir gecikme veriyoruz
            Thread.sleep(YOKLAMA_GECIKMESI_MS);

            boolean kritik = sunucu.kritikDurumdaMi();
            boolean bakimGerekli = sunucu.bakimGerekliMi();
            double performans = sunucu.performansPuaniHesapla();
            long kalanGun = SistemAraclari.kalanBakimGunuHesapla(sunucu.getSonrakiBakimTarihi());

            String saglikEtiketi = kritik ? "KRITIK" : (bakimGerekli ? "BAKIM_GEREKLI" : "SAGLIKLI");
            String ekBilgi = "";
            // Eger sunucu DepolamaSunucusu ise ek olarak disk dolulugunu da satira ekliyoruz
            if (sunucu instanceof DepolamaSunucusu) {
                DepolamaSunucusu dep = (DepolamaSunucusu) sunucu;
                ekBilgi = String.format(Locale.US, " | Disk: %%%.1f", dep.dolulukOraniHesapla());
            }

            long gecenMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - baslangicNano);

            return String.format(
                    Locale.US,
                    "[%s] %-7s (%-22s) -> %-13s | Perf: %5.2f | CPU: %%%5.1f | Bakim Gun: %4d | Yanit: %d ms%s",
                    isciThreadAdi,
                    sunucu.getSunucuId(),
                    SistemAraclari.metinTemizleVeKisalt(sunucu.getSunucuAdi(), 22),
                    saglikEtiketi,
                    performans,
                    sunucu.getCpuYukYuzdesi(),
                    kalanGun,
                    gecenMs,
                    ekBilgi
            );
        }
    }

    // Havuz boyutu verilmezse varsayilan 3 thread ile denetimi baslatan overloaded metot
    public static List<String> paralelDenetimCalistir(List<Sunucu> sunucular) {
        return paralelDenetimCalistir(sunucular, VARSAYILAN_HAVUZ_BOYUTU);
    }

    // Verilen sayida thread havuzu kurup her sunucu icin gorev gonderir ve Future ile sonuclari toplar
    public static List<String> paralelDenetimCalistir(List<Sunucu> sunucular, int havuzBoyutu) {
        if (havuzBoyutu < 1 || havuzBoyutu > MAKS_HAVUZ_BOYUTU) {
            throw new GecersizSunucuVerisiException(
                    "havuzBoyutu",
                    "Thread havuzu boyutu 1 ile " + MAKS_HAVUZ_BOYUTU + " arasinda olmalidir."
            );
        }

        List<String> raporSatirlari = new ArrayList<>();
        if (sunucular == null || sunucular.isEmpty()) {
            raporSatirlari.add("Denetlenecek kayitli sunucu bulunamadi.");
            return raporSatirlari;
        }

        List<Sunucu> gecerliSunucular = new ArrayList<>();
        long baslangicZamani = System.currentTimeMillis();

        ExecutorService threadHavuzu = Executors.newFixedThreadPool(havuzBoyutu);
        try {
            List<Future<String>> gelecekSonuclar = new ArrayList<>();
            // Her sunucu icin ayri bir Callable gorevi olusturup havuza gonderiyoruz
            for (Sunucu sunucu : sunucular) {
                if (sunucu != null) {
                    gecerliSunucular.add(sunucu);
                    Callable<String> gorev = new SunucuSaglikGorevi(sunucu);
                    gelecekSonuclar.add(threadHavuzu.submit(gorev));
                }
            }

            // Havuzdaki isler tamamlandikca Future.get() ile rapor satirlarini aliyoruz
            for (Future<String> sonucFuture : gelecekSonuclar) {
                try {
                    raporSatirlari.add(sonucFuture.get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    raporSatirlari.add("[KESINTI] Paralel saglik denetimi beklendigi sirada kesildi.");
                    break;
                } catch (ExecutionException e) {
                    Throwable neden = (e.getCause() != null) ? e.getCause() : e;
                    raporSatirlari.add("[HATA] Denetim gorevi sirasinda istisna olustu: " + neden.getMessage());
                }
            }
        } finally {
            // Isimiz bittiginde acik thread kalmamasi icin finally icinde havuzu kapatiyoruz
            threadHavuzu.shutdown();
            try {
                if (!threadHavuzu.awaitTermination(KAPAMA_BEKLEME_SANIYE, TimeUnit.SECONDS)) {
                    threadHavuzu.shutdownNow();
                }
            } catch (InterruptedException e) {
                threadHavuzu.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }

        int kritikSayisi = 0;
        int bakimSayisi = 0;
        for (Sunucu sunucu : gecerliSunucular) {
            if (sunucu.kritikDurumdaMi()) {
                kritikSayisi++;
            }
            if (sunucu.bakimGerekliMi()) {
                bakimSayisi++;
            }
        }

        long toplamSureMs = System.currentTimeMillis() - baslangicZamani;
        int toplamDenetlenen = gecerliSunucular.size();
        int saglikliSayisi = Math.max(0, toplamDenetlenen - kritikSayisi);

        raporSatirlari.add(String.format(
                Locale.US,
                "OZET -> Havuz Boyutu: %d Thread | Denetlenen: %d | Saglikli/Normal: %d | Kritik: %d | Bakimi Gelen: %d | Toplam Sure: %d ms",
                havuzBoyutu,
                toplamDenetlenen,
                saglikliSayisi,
                kritikSayisi,
                bakimSayisi,
                toplamSureMs
        ));

        return raporSatirlari;
    }
}
