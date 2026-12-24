package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDate;

/*
 Mikroservis ve kurumsal uygulama katmanini calistiran 3. seviye alt sinif
 WebSunucusu sinifindan turer (Sunucu -> WebSunucusu -> UygulamaSunucusu)
 */
public class UygulamaSunucusu extends WebSunucusu {

    public static final int UYGULAMA_BAKIM_PERIYODU_GUN = 60;
    private String calismaOrtami;
    private String uygulamaSurumu;
    private int aktifServisSayisi;
    private boolean otomatikOlcekleme;

    // Dosyadan okuma ve tam parametreli nesne olusturma yapicisi
    public UygulamaSunucusu(String sunucuId, String sunucuAdi, String ipAdresi, int port,
                            short cpuCekirdekSayisi, int ramGb, long calismaSuresiSaniye,
                            float cpuYukYuzdesi, double saatlikEnerjiMaliyeti,
                            char kabinKodu, byte kabinSlotNo, boolean yedekliGucKaynagi,
                            String durum, LocalDate sonBakimTarihi, LocalDate sonrakiBakimTarihi,
                            String domainAdi, String protokol, int maksEsZamanliBaglanti,
                            boolean sslAktifMi, String calismaOrtami, String uygulamaSurumu,
                            int aktifServisSayisi, boolean otomatikOlcekleme) {
        super(sunucuId, sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                calismaSuresiSaniye, cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                kabinKodu, kabinSlotNo, yedekliGucKaynagi, durum,
                sonBakimTarihi, sonrakiBakimTarihi, domainAdi, protokol,
                maksEsZamanliBaglanti, sslAktifMi);
        setCalismaOrtami(calismaOrtami);
        setUygulamaSurumu(uygulamaSurumu);
        setAktifServisSayisi(aktifServisSayisi);
        setOtomatikOlcekleme(otomatikOlcekleme);
    }

    //Menuden yeni uygulama sunucusu eklemek icin kullanilan kisa yapici

    public UygulamaSunucusu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                            int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                            byte kabinSlotNo, boolean yedekliGucKaynagi,
                            String domainAdi, String protokol, int maksEsZamanliBaglanti,
                            boolean sslAktifMi, String calismaOrtami, String uygulamaSurumu,
                            int aktifServisSayisi, boolean otomatikOlcekleme) {
        super(sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                domainAdi, protokol, maksEsZamanliBaglanti, sslAktifMi,
                UYGULAMA_BAKIM_PERIYODU_GUN);
        setCalismaOrtami(calismaOrtami);
        setUygulamaSurumu(uygulamaSurumu);
        setAktifServisSayisi(aktifServisSayisi);
        setOtomatikOlcekleme(otomatikOlcekleme);
    }

    /*
      Ust siniftaki web performans puanina aktif servis yogunlugu ve otomatik olcekleme
      etkisini ekleyerek uygulama sunucusu performans puanini hesaplar.
     */
    @Override
    public double performansPuaniHesapla() {
        double temelPuan = super.performansPuaniHesapla();
        double olceklemeBonusu = otomatikOlcekleme ? 8.0 : 0.0;
        double servisYukuCezasi = (aktifServisSayisi > 20) ? Math.min(15.0, (aktifServisSayisi - 20) * 0.5) : 0.0;
        double sonuc = temelPuan + olceklemeBonusu - servisYukuCezasi;
        return Math.max(0.0, Math.min(100.0, sonuc));
    }

    // Uygulama sunuculari icin 60 gunluk polimorfik sonraki bakim tarihini hesaplar.

    @Override
    public LocalDate sonrakiBakimTarihiHesapla() {
        LocalDate bazTarih = (getSonBakimTarihi() != null) ? getSonBakimTarihi() : LocalDate.now();
        return bazTarih.plusDays(UYGULAMA_BAKIM_PERIYODU_GUN);
    }

    //Sunucunun teknik rol bilgisini dondurur.

    @Override
    public String sunucuRoluGetir() {
        return "Uygulama Sunucusu (" + calismaOrtami + ")";
    }

    /*
     Uygulama sunucusunu ust sinifin protected ortakVeWebAlanlariSatiri() metodunu
      kullanarak ';' ayracli dosya satirina donusturur.
     */
    @Override
    public String dosyaSatiriUret() {
        return String.join(";",
                "APP",
                super.ortakVeWebAlanlariSatiri(),
                calismaOrtami.replace(";", ","),
                uygulamaSurumu.replace(";", ","),
                Integer.toString(aktifServisSayisi),
                Boolean.toString(otomatikOlcekleme),
                getDonanimProfili().getMimariTipi()
        );
    }

    // Uygulama sunucusunun tum bilgilerini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format("%s | Ortam: %s | Surum: %s | Aktif Servis: %d | Oto-Olcekleme: %s",
                super.toString(), calismaOrtami, uygulamaSurumu, aktifServisSayisi,
                otomatikOlcekleme ? "Acik" : "Kapali");
    }

    // Calisma zamani ortamini  dondurur.

    public final String getCalismaOrtami() {
        return calismaOrtami;
    }

    // Calisma zamani ortamini bos olmama kuralina gore gunceller.

    public final void setCalismaOrtami(String calismaOrtami) {
        if (calismaOrtami == null || calismaOrtami.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("calismaOrtami", "Calisma ortami bos olamaz.");
        }
        this.calismaOrtami = calismaOrtami.trim();
    }

    //Dagitilan uygulama surumunu dondurur.

    public final String getUygulamaSurumu() {
        return uygulamaSurumu;
    }

    // Dagitilan uygulama surumunu bos olmama kuralina gore gunceller.

    public final void setUygulamaSurumu(String uygulamaSurumu) {
        if (uygulamaSurumu == null || uygulamaSurumu.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("uygulamaSurumu", "Uygulama surumu bos olamaz.");
        }
        this.uygulamaSurumu = uygulamaSurumu.trim();
    }

    // Aktif calisan mikroservis/servis sayisini dondurur.

    public final int getAktifServisSayisi() {
        return aktifServisSayisi;
    }

    //Aktif calisan servis sayisini (>=0) dogrulayarak atar.

    public final void setAktifServisSayisi(int aktifServisSayisi) {
        if (aktifServisSayisi < 0) {
            throw new GecersizSunucuVerisiException("aktifServisSayisi",
                    "Aktif servis sayisi negatif olamaz.");
        }
        this.aktifServisSayisi = aktifServisSayisi;
    }

    // Otomatik olcekleme  durumunu dondurur.

    public final boolean isOtomatikOlcekleme() {
        return otomatikOlcekleme;
    }

    // Otomatik olcekleme durumunu gunceller.

    public final void setOtomatikOlcekleme(boolean otomatikOlcekleme) {
        this.otomatikOlcekleme = otomatikOlcekleme;
    }
}
