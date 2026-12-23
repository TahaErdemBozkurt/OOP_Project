package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDate;

/*
 * Iliskisel veya NoSQL veritabani yonetim sistemlerini barindiran sunucu alt sinifi.
 * Sunucu soyut sinifindan turer ve DepolamaSunucusu icin ust sinif gorevi gorur.
 */
public class VeritabaniSunucusu extends Sunucu {

    public static final int VERITABANI_BAKIM_PERIYODU_GUN = 45;
    private String veritabaniMotoru;
    private int maksBaglantiHavuzu;
    private int aktifSorguSayisi;
    private boolean otomatikYedekleme;

    // Dosyadan okuma ve tam parametreli nesne olusturma yapicisi
    public VeritabaniSunucusu(String sunucuId, String sunucuAdi, String ipAdresi, int port,
                              short cpuCekirdekSayisi, int ramGb, long calismaSuresiSaniye,
                              float cpuYukYuzdesi, double saatlikEnerjiMaliyeti,
                              char kabinKodu, byte kabinSlotNo, boolean yedekliGucKaynagi,
                              String durum, LocalDate sonBakimTarihi, LocalDate sonrakiBakimTarihi,
                              String veritabaniMotoru, int maksBaglantiHavuzu,
                              int aktifSorguSayisi, boolean otomatikYedekleme) {
        super(sunucuId, sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                calismaSuresiSaniye, cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                kabinKodu, kabinSlotNo, yedekliGucKaynagi, durum,
                sonBakimTarihi, sonrakiBakimTarihi);
        setVeritabaniMotoru(veritabaniMotoru);
        setMaksBaglantiHavuzu(maksBaglantiHavuzu);
        setAktifSorguSayisi(aktifSorguSayisi);
        setOtomatikYedekleme(otomatikYedekleme);
    }

    /*
     * Alt sinif DepolamaSunucusu icin ozel bakim periyodu iletilmesini saglayan
     * protected yapici
     */
    protected VeritabaniSunucusu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                                 int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                                 byte kabinSlotNo, boolean yedekliGucKaynagi,
                                 String veritabaniMotoru, int maksBaglantiHavuzu,
                                 int aktifSorguSayisi, boolean otomatikYedekleme,
                                 int baslangicBakimPeriyoduGun) {
        super(sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                baslangicBakimPeriyoduGun);
        setVeritabaniMotoru(veritabaniMotoru);
        setMaksBaglantiHavuzu(maksBaglantiHavuzu);
        setAktifSorguSayisi(aktifSorguSayisi);
        setOtomatikYedekleme(otomatikYedekleme);
    }

    // Menuden yeni veritabani sunucusu eklemek icin kullanilan kisa yapici

    public VeritabaniSunucusu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                              int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                              byte kabinSlotNo, boolean yedekliGucKaynagi,
                              String veritabaniMotoru, int maksBaglantiHavuzu,
                              int aktifSorguSayisi, boolean otomatikYedekleme) {
        this(sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                veritabaniMotoru, maksBaglantiHavuzu, aktifSorguSayisi, otomatikYedekleme,
                VERITABANI_BAKIM_PERIYODU_GUN);
    }

    /*
     * CPU bosluk orani, RAM kapasitesi, baglanti havuzu kullanim orani ve yedekleme
     * ozelligine gore veritabani performans puanini hesaplar.
     */
    @Override
    public double performansPuaniHesapla() {
        double bosCpuPuani = (100.0 - getCpuYukYuzdesi()) * 0.45;
        double ramPuani = Math.min(25.0, getRamGb() * 0.25);
        double havuzDolulukOrani = Math.min(1.0, (double) aktifSorguSayisi / maksBaglantiHavuzu);
        double havuzPuani = (1.0 - havuzDolulukOrani) * 20.0;
        double yedeklemePuani = otomatikYedekleme ? 10.0 : 0.0;
        double toplam = bosCpuPuani + ramPuani + havuzPuani + yedeklemePuani;
        return Math.max(0.0, Math.min(100.0, toplam));
    }

    // Veritabani sunuculari icin 45 gunluk polimorfik sonraki bakim tarihini hesaplar.

    @Override
    public LocalDate sonrakiBakimTarihiHesapla() {
        LocalDate bazTarih = (getSonBakimTarihi() != null) ? getSonBakimTarihi() : LocalDate.now();
        return bazTarih.plusDays(VERITABANI_BAKIM_PERIYODU_GUN);
    }

    //Sunucunun teknik rol bilgisini dondurur.

    @Override
    public String sunucuRoluGetir() {
        return "Veritabani Sunucusu (" + veritabaniMotoru + ")";
    }

    // Veritabani sunucusuna ozgu 4 alani ';' ayraciyla birlestirir.

    protected String veritabaniAlanlariSatiri() {
        return String.join(";",
                veritabaniMotoru.replace(";", ","),
                Integer.toString(maksBaglantiHavuzu),
                Integer.toString(aktifSorguSayisi),
                Boolean.toString(otomatikYedekleme)
        );
    }

    /*
     * Ust sinifin 15 ortak alani ile bu sinifin 4 veritabani alanini tek satirda birlestirir.
     * Alt sinif DepolamaSunucusu tarafindan tur etiketi olmadan miras alinir.
     */
    protected String ortakVeVeritabaniAlanlariSatiri() {
        return super.dosyaSatiriUret() + ";" + veritabaniAlanlariSatiri();
    }

    // Veritabani sunucusunu ';' ayracli kalici dosya satirina donusturur.

    @Override
    public String dosyaSatiriUret() {
        return "DB;" + ortakVeVeritabaniAlanlariSatiri() + ";" + getDonanimProfili().getMimariTipi();
    }

    // Veritabani sunucusunun tum bilgilerini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format("%s | Motor: %s | Havuz: %d | Aktif Sorgu: %d | Oto-Yedek: %s",
                super.toString(), veritabaniMotoru, maksBaglantiHavuzu,
                aktifSorguSayisi, otomatikYedekleme ? "Aktif" : "Pasif");
    }

    //Veritabani motoru adini dondurur.

    public final String getVeritabaniMotoru() {
        return veritabaniMotoru;
    }

    // Veritabani motoru adini bos olmama kuralina gore gunceller.

    public final void setVeritabaniMotoru(String veritabaniMotoru) {
        if (veritabaniMotoru == null || veritabaniMotoru.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("veritabaniMotoru",
                    "Veritabani motoru adi bos olamaz.");
        }
        this.veritabaniMotoru = veritabaniMotoru.trim();
    }

    // Maksimum baglanti havuzu kapasitesini dondurur.

    public final int getMaksBaglantiHavuzu() {
        return maksBaglantiHavuzu;
    }

    //Maksimum baglanti havuzu kapasitesini (>0) dogrulayarak atar.

    public final void setMaksBaglantiHavuzu(int maksBaglantiHavuzu) {
        if (maksBaglantiHavuzu <= 0) {
            throw new GecersizSunucuVerisiException("maksBaglantiHavuzu",
                    "Maksimum baglanti havuzu 0'dan buyuk olmalidir.");
        }
        this.maksBaglantiHavuzu = maksBaglantiHavuzu;
    }

    // Anlik aktif sorgu sayisini dondurur.

    public final int getAktifSorguSayisi() {
        return aktifSorguSayisi;
    }

    // Anlik aktif sorgu sayisini (>=0) dogrulayarak atar.

    public final void setAktifSorguSayisi(int aktifSorguSayisi) {
        if (aktifSorguSayisi < 0) {
            throw new GecersizSunucuVerisiException("aktifSorguSayisi",
                    "Aktif sorgu sayisi negatif olamaz.");
        }
        this.aktifSorguSayisi = aktifSorguSayisi;
    }

    // Otomatik yedekleme durumunu dondurur.

    public final boolean isOtomatikYedekleme() {
        return otomatikYedekleme;
    }

    // Otomatik yedekleme aktiflik durumunu gunceller.

    public final void setOtomatikYedekleme(boolean otomatikYedekleme) {
        this.otomatikYedekleme = otomatikYedekleme;
    }
}
