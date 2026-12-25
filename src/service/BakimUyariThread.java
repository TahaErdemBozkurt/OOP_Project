package service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import model.Sunucu;
import util.SistemAraclari;

// Program acikken arka planda belli araliklarla sunuculari kontrol eden Thread sinifi.
// Kullanici menude yazi yazarken ekrani bozmasin diye uyarilari konsol yerine depodaki listeye kaydeder.
public class BakimUyariThread extends Thread {

    private static final long VARSAYILAN_TARAMA_ARALIGI_MS = 15000L;
    private static final DateTimeFormatter UYARI_ZAMAN_FORMATI =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // Ana thread durdur() dediginde hemen gorulsun diye volatile kullandik
    private volatile boolean calisiyor = true;
    private final long taramaAraligiMs;
    private volatile int taramaSayisi = 0;

    // Kac milisaniyede bir tarama yapacagini ayarlayan yapici metot
    public BakimUyariThread(long taramaAraligiMs) {
        super("BakimUyariThread");
        if (taramaAraligiMs > 0L) {
            this.taramaAraligiMs = taramaAraligiMs;
        } else {
            this.taramaAraligiMs = VARSAYILAN_TARAMA_ARALIGI_MS;
        }
    }

    // Sure verilmezse varsayilan 15 saniyeyle baslatan parametresiz yapici
    public BakimUyariThread() {
        this(VARSAYILAN_TARAMA_ARALIGI_MS);
    }

    // Thread calistigi surece bakimi gelen veya kritik sunuculari tarayip uyarilari gunceller
    @Override
    public void run() {
        VeriMerkeziDeposu depo = VeriMerkeziDeposu.getInstance();

        while (calisiyor) {
            int buTaramaNo = taramaSayisi + 1;
            List<Sunucu> uyarilikSunucular = depo.bakimZamaniGelenSunuculariBul();
            String zamanDamgasi = LocalDateTime.now().format(UYARI_ZAMAN_FORMATI);
            Set<String> aktifUyariIdleri = new HashSet<>();

            for (Sunucu sunucu : uyarilikSunucular) {
                aktifUyariIdleri.add(sunucu.getSunucuId());
                boolean bakimGerekli = sunucu.bakimGerekliMi();
                boolean kritikDurum = sunucu.kritikDurumdaMi();
                String uyariTuru;

                if (bakimGerekli && kritikDurum) {
                    uyariTuru = "BAKIM GECIKMIS VE KRITIK DURUM";
                } else if (bakimGerekli) {
                    uyariTuru = "BAKIM ZAMANI GELDI";
                } else {
                    uyariTuru = "KRITIK DURUM";
                }

                String sonrakiBakimMetni = SistemAraclari.tarihFormatla(sunucu.getSonrakiBakimTarihi());
                String uyariMesaji = "[" + zamanDamgasi + " | Tarama #" + buTaramaNo + "] "
                        + sunucu.getSunucuId() + " (" + sunucu.getSunucuAdi() + ") - "
                        + uyariTuru + " | Durum: " + sunucu.getDurum()
                        + " | Sonraki Bakim: " + sonrakiBakimMetni;

                depo.arkaPlanUyarisiKaydetVeyaGuncelle(sunucu.getSunucuId(), uyariMesaji);
            }

            // Artik sorunu cozulmus sunucu varsa eski uyarisini listeden siliyoruz
            depo.cozulenSunucuUyarilariniTemizle(aktifUyariIdleri);
            taramaSayisi = buTaramaNo;

            // Bir sonraki taramaya kadar bekliyoruz; cikista interrupt gelirse donguden cikiyoruz
            try {
                Thread.sleep(taramaAraligiMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    // Programdan cikilirken arka plan dongusunu durdurmak icin bayragi false yapar
    public void durdur() {
        this.calisiyor = false;
    }

    // Thread basladigindan beri kac kez tarama yaptigini dondurur
    public int getTaramaSayisi() {
        return taramaSayisi;
    }
}
