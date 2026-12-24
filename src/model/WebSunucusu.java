package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDate;
import java.util.Locale;

/*
 * HTTP ve HTTPS uzerinden web sitelerini ve istemci isteklerini karsilayan sunucu alt sinifi.
 * Sunucu soyut ust sinifindan turer ve UygulamaSunucusu icin ust sinif gorevi gorur.
 */
public class WebSunucusu extends Sunucu {

    public static final int WEB_BAKIM_PERIYODU_GUN = 90;
    private String domainAdi;
    private String protokol;
    private int maksEsZamanliBaglanti;
    private boolean sslAktifMi;

    // Dosyadan okuma ve tam parametreli nesne olusturma yapicisi
    public WebSunucusu(String sunucuId, String sunucuAdi, String ipAdresi, int port,
                       short cpuCekirdekSayisi, int ramGb, long calismaSuresiSaniye,
                       float cpuYukYuzdesi, double saatlikEnerjiMaliyeti,
                       char kabinKodu, byte kabinSlotNo, boolean yedekliGucKaynagi,
                       String durum, LocalDate sonBakimTarihi, LocalDate sonrakiBakimTarihi,
                       String domainAdi, String protokol, int maksEsZamanliBaglanti,
                       boolean sslAktifMi) {
        super(sunucuId, sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                calismaSuresiSaniye, cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                kabinKodu, kabinSlotNo, yedekliGucKaynagi, durum,
                sonBakimTarihi, sonrakiBakimTarihi);
        setDomainAdi(domainAdi);
        setProtokol(protokol);
        setMaksEsZamanliBaglanti(maksEsZamanliBaglanti);
        setSslAktifMi(sslAktifMi);
    }

    /*
     * Alt sinif UygulamaSunucusu icin ozel bakim periyodu iletilmesini saglayan
     * protected yapici
     */
    protected WebSunucusu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                          int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                          byte kabinSlotNo, boolean yedekliGucKaynagi,
                          String domainAdi, String protokol, int maksEsZamanliBaglanti,
                          boolean sslAktifMi, int baslangicBakimPeriyoduGun) {
        super(sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                baslangicBakimPeriyoduGun);
        setDomainAdi(domainAdi);
        setProtokol(protokol);
        setMaksEsZamanliBaglanti(maksEsZamanliBaglanti);
        setSslAktifMi(sslAktifMi);
    }

    // Menuden yeni web sunucusu eklemek icin kullanilan kisa yapici
    public WebSunucusu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                       int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                       byte kabinSlotNo, boolean yedekliGucKaynagi,
                       String domainAdi, String protokol, int maksEsZamanliBaglanti,
                       boolean sslAktifMi) {
        this(sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                domainAdi, protokol, maksEsZamanliBaglanti, sslAktifMi,
                WEB_BAKIM_PERIYODU_GUN);
    }

    /*
     CPU bosluk orani, RAM kapasitesi, es zamanli baglanti kapasitesi ve SSL/enerji
     verimliligine gore web sunucusu performans puanini hesaplar.
      Ust sinifin protected temelGunlukMaliyetHesapla()
     */
    @Override
    public double performansPuaniHesapla() {
        double bosCpuPuani = (100.0 - getCpuYukYuzdesi()) * 0.50;
        double ramPuani = Math.min(20.0, getRamGb() * 0.50);
        double baglantiPuani = Math.min(20.0, maksEsZamanliBaglanti / 500.0);
        double guvenlikPuani = (sslAktifMi && "HTTPS".equals(protokol)) ? 10.0 : 3.0;
        double yuksekMaliyetKesintisi = (temelGunlukMaliyetHesapla() > 250.0) ? 5.0 : 0.0;
        double toplam = bosCpuPuani + ramPuani + baglantiPuani + guvenlikPuani - yuksekMaliyetKesintisi;
        return Math.max(0.0, Math.min(100.0, toplam));
    }

    //Web sunuculari icin 90 gunluk standart sonraki bakim tarihini hesaplar.

    @Override
    public LocalDate sonrakiBakimTarihiHesapla() {
        LocalDate bazTarih = (getSonBakimTarihi() != null) ? getSonBakimTarihi() : LocalDate.now();
        return bazTarih.plusDays(WEB_BAKIM_PERIYODU_GUN);
    }

    // Sunucunun teknik rol bilgisini dondurur.

    @Override
    public String sunucuRoluGetir() {
        return "Web Sunucusu (" + protokol + ")";
    }

    // Web sunucusuna ozgu 4 alani ';' ayraciyla birlestirir.

    protected String webAlanlariSatiri() {
        return String.join(";",
                domainAdi.replace(";", ","),
                protokol,
                Integer.toString(maksEsZamanliBaglanti),
                Boolean.toString(sslAktifMi)
        );
    }

    /*
     * Ust sinifin 15 ortak alani ile bu sinifin 4 web alanini tek satirda birlestirir.
     * Alt sinif UygulamaSunucusu tarafindan tur etiketi olmadan miras alinir
     */
    protected String ortakVeWebAlanlariSatiri() {
        return super.dosyaSatiriUret() + ";" + webAlanlariSatiri();
    }

    // Web sunucusunu ';' ayracli kalici dosya satirina donusturur.

    @Override
    public String dosyaSatiriUret() {
        return "WEB;" + ortakVeWebAlanlariSatiri() + ";" + getDonanimProfili().getMimariTipi();
    }

    // Web sunucusunun tum bilgilerini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format("%s | Domain: %s | Protokol: %s | Maks Baglanti: %d | SSL: %s",
                super.toString(), domainAdi, protokol, maksEsZamanliBaglanti,
                sslAktifMi ? "Aktif" : "Pasif");
    }

    // Yayin yapilan domain adini dondurur.

    public final String getDomainAdi() {
        return domainAdi;
    }

    // Yayin yapilan domain adini bos olmama kuralina gore gunceller.

    public final void setDomainAdi(String domainAdi) {
        if (domainAdi == null || domainAdi.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("domainAdi", "Domain adi bos olamaz.");
        }
        this.domainAdi = domainAdi.trim().toLowerCase(Locale.ROOT);
    }

    //Kullanilan web protokolunu dondurur.

    public final String getProtokol() {
        return protokol;
    }

    //Web protokolunu HTTP veya HTTPS olma kuralina gore dogrulayarak atar.

    public final void setProtokol(String protokol) {
        if (protokol == null || protokol.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("protokol", "Protokol bos olamaz.");
        }
        String norm = protokol.trim().toUpperCase(Locale.ROOT);
        if (!norm.equals("HTTP") && !norm.equals("HTTPS")) {
            throw new GecersizSunucuVerisiException("protokol",
                    "Gecersiz protokol: " + protokol + " (HTTP veya HTTPS olmalidir).");
        }
        this.protokol = norm;
    }

    // Maksimum es zamanli baglanti kapasitesini dondurur.

    public final int getMaksEsZamanliBaglanti() {
        return maksEsZamanliBaglanti;
    }

    //Maksimum es zamanli baglanti kapasitesini (>0) dogrulayarak atar.

    public final void setMaksEsZamanliBaglanti(int maksEsZamanliBaglanti) {
        if (maksEsZamanliBaglanti <= 0) {
            throw new GecersizSunucuVerisiException("maksEsZamanliBaglanti",
                    "Maksimum es zamanli baglanti sayisi 0'dan buyuk olmalidir.");
        }
        this.maksEsZamanliBaglanti = maksEsZamanliBaglanti;
    }

    // SSL sertifikasinin aktif olup olmadigini dondurur.

    public final boolean isSslAktifMi() {
        return sslAktifMi;
    }

    // SSL sertifikasi aktiflik durumunu gunceller.

    public final void setSslAktifMi(boolean sslAktifMi) {
        this.sslAktifMi = sslAktifMi;
    }
}
