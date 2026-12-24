package service;

import java.util.ArrayList;
import java.util.DoubleSummaryStatistics;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import model.BakimKaydi;
import model.Sunucu;

/*
 * Lambda ifadeleri, fonksiyonel arayuzler ve Stream API
 * kullanarak veri merkezi uzerinde gelismis analiz ve filtreleme raporlari ureten
 * yardimci servis sinifidir
 */
public final class StreamAnalizRaporlayici {

    // Yardimci siniftan dogrudan nesne uretilmesini engeller
    private StreamAnalizRaporlayici() {
    }

    /*
     * Stream API ve Lambda ifadeleri ile kabin bazli kaynak dagilimini, performans
     * ozet istatistiklerini, SLA uygunluk kontrollerini ve bakim oncelik maliyetlerini
     * hesaplayarak cok satirli analiz raporu uretir.
     */
    public static List<String> genelStreamRaporuUret(
            List<Sunucu> sunucular,
            Map<String, List<BakimKaydi>> bakimMap) {

        List<String> rapor = new ArrayList<>();
        if (sunucular == null || sunucular.isEmpty()) {
            rapor.add("Stream analizi icin sistemde kayitli sunucu bulunamadi.");
            return rapor;
        }

        DoubleSummaryStatistics perfIstatistik = sunucular.stream()
                .mapToDouble(s -> s.performansPuaniHesapla())
                .summaryStatistics();

        double toplamGunlukEnerji = sunucular.stream()
                .mapToDouble(s -> s.getSaatlikEnerjiMaliyeti() * 24.0)
                .sum();

        rapor.add("[1] STREAM PERFORMANS VE ENERJI ISTATISTIKLERI:");
        rapor.add(String.format(
                Locale.US,
                "  - Sunucu Sayisi: %d | Min Perf: %.2f | Ort Perf: %.2f | Maks Perf: %.2f",
                perfIstatistik.getCount(),
                perfIstatistik.getMin(),
                perfIstatistik.getAverage(),
                perfIstatistik.getMax()
        ));
        rapor.add(String.format(
                Locale.US,
                "  - Tahmini Toplam Gunluk Enerji Maliyeti (24s): %.2f TL",
                toplamGunlukEnerji
        ));

        Optional<Sunucu> enIyiSunucu = sunucular.stream()
                .sorted((s1, s2) -> Double.compare(s2.performansPuaniHesapla(), s1.performansPuaniHesapla()))
                .findFirst();

        enIyiSunucu.ifPresent(s -> rapor.add(String.format(
                Locale.US,
                "  - En Yuksek Performansli Sunucu: %s (%s) -> %.2f Puan",
                s.getSunucuId(),
                s.getSunucuAdi(),
                s.performansPuaniHesapla()
        )));

        Map<Character, List<Sunucu>> kabinGruplari = sunucular.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getKabinKodu(),
                        () -> new TreeMap<>(),
                        Collectors.toList()
                ));

        rapor.add("\n[2] KABIN BAZLI STREAM GRUPLAMA ANALIZI (Collectors.groupingBy):");
        kabinGruplari.forEach((kabin, liste) -> {
            double ortCpu = liste.stream()
                    .mapToDouble(s -> s.getCpuYukYuzdesi())
                    .average()
                    .orElse(0.0);
            int toplamRam = liste.stream()
                    .mapToInt(s -> s.getRamGb())
                    .sum();
            String idListesi = liste.stream()
                    .map(s -> s.getSunucuId())
                    .collect(Collectors.joining(", "));

            rapor.add(String.format(
                    Locale.US,
                    "  - Kabin %c: %d sunucu [%s] | Toplam RAM: %d GB | Ort CPU: %%%.1f",
                    kabin, liste.size(), idListesi, toplamRam, ortCpu
            ));
        });

        boolean asiriCpuVarMi = sunucular.stream()
                .anyMatch(s -> s.getCpuYukYuzdesi() >= 85.0f);
        boolean tamamiYedekliPsuMu = sunucular.stream()
                .allMatch(s -> s.isYedekliGucKaynagi());
        boolean hicPasifYokMu = sunucular.stream()
                .noneMatch(s -> "PASIF".equals(s.getDurum()));

        rapor.add("\n[3] SLA GUVENILIRLIK KONTROLLERI (anyMatch / allMatch / noneMatch):");
        rapor.add("  - %85 Uzeri Yuksek CPU Uyarisi Var mi (anyMatch) : " + (asiriCpuVarMi ? "EVET" : "HAYIR"));
        rapor.add("  - Tum Sunucularda Yedekli PSU Var mi (allMatch)  : " + (tamamiYedekliPsuMu ? "EVET" : "HAYIR"));
        rapor.add("  - Sistemde Pasif Sunucu Bulunmuyor mu (noneMatch): " + (hicPasifYokMu ? "EVET (Tumu Aktif/Islemde)" : "HAYIR (Pasif Var)"));

        if (bakimMap != null && !bakimMap.isEmpty()) {
            List<BakimKaydi> tumBakimlar = bakimMap.values().stream()
                    .flatMap(kayitListesi -> kayitListesi.stream())
                    .collect(Collectors.toList());

            if (!tumBakimlar.isEmpty()) {
                Map<String, Double> oncelikMaliyetleri = tumBakimlar.stream()
                        .collect(Collectors.groupingBy(
                                k -> k.oncelikSeviyesiGetir(),
                                () -> new TreeMap<>(),
                                Collectors.summingDouble(k -> k.toplamMaliyetHesapla())
                        ));

                Map<String, Long> oncelikAdetleri = tumBakimlar.stream()
                        .collect(Collectors.groupingBy(
                                k -> k.oncelikSeviyesiGetir(),
                                Collectors.counting()
                        ));

                rapor.add("\n[4] BAKIM ONCELIK DAGILIMI (flatMap + groupingBy + summingDouble):");
                oncelikMaliyetleri.forEach((oncelik, toplamMaliyet) -> {
                    long adet = oncelikAdetleri.getOrDefault(oncelik, 0L);
                    rapor.add(String.format(
                            Locale.US,
                            "  - Oncelik %-7s : %d kayit | Toplam Maliyet: %.2f TL",
                            oncelik, adet, toplamMaliyet
                    ));
                });
            }
        }

        return rapor;
    }

    /*
     Predicate fonksiyonel arayuzu ve Lambda zincirleme Predicate.and
     * kullanarak sunuculari coklu kritere gore filtreler, performans puanina gore
     * azalan sirada siralar ve okunabilir ozet metinlerine donusturur
     */
    public static List<String> cokKriterliLambdaFiltrele(
            List<Sunucu> sunucular,
            int minRamGb,
            double minPerformans,
            boolean sadeceYedekliPsu) {

        if (sunucular == null || sunucular.isEmpty()) {
            return new ArrayList<>();
        }

        Predicate<Sunucu> ramKosulu = s -> s.getRamGb() >= minRamGb;
        Predicate<Sunucu> performansKosulu = s -> s.performansPuaniHesapla() >= minPerformans;
        Predicate<Sunucu> psuKosulu = s -> !sadeceYedekliPsu || s.isYedekliGucKaynagi();

        Predicate<Sunucu> birlesikFiltre = ramKosulu.and(performansKosulu).and(psuKosulu);

        return sunucular.stream()
                .filter(birlesikFiltre)
                .sorted((s1, s2) -> Double.compare(s2.performansPuaniHesapla(), s1.performansPuaniHesapla()))
                .map(s -> String.format(
                        Locale.US,
                        "%s | %-22s | %-28s | RAM: %3d GB | Perf: %5.2f | PSU: %s",
                        s.getSunucuId(),
                        s.getSunucuAdi(),
                        s.sunucuRoluGetir(),
                        s.getRamGb(),
                        s.performansPuaniHesapla(),
                        s.isYedekliGucKaynagi() ? "Yedekli" : "Tekli"
                ))
                .collect(Collectors.toList());
    }
}
