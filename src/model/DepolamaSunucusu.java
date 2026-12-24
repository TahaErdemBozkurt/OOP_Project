package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDate;
import java.util.Locale;

/*
 * Veritabani motoru uzerinde indeksli arsiv, veri ambari ve yuksek kapasiteli RAID disk
 * dizileri sunan 3. seviye alt sinif
  (Sunucu -> VeritabaniSunucusu -> DepolamaSunucusu).
 */

public class DepolamaSunucusu extends VeritabaniSunucusu {

    public static final int DEPOLAMA_BAKIM_PERIYODU_GUN = 30;
    private double toplamAlanTb;
    private double kullanilanAlanTb;
    private byte raidSeviyesi;
    private boolean sifrelemeAktifMi;

    // Dosyadan okuma ve tam parametreli nesne olusturma yapicisi
    public DepolamaSunucusu(String sunucuId, String sunucuAdi, String ipAdresi, int port,
                            short cpuCekirdekSayisi, int ramGb, long calismaSuresiSaniye,
                            float cpuYukYuzdesi, double saatlikEnerjiMaliyeti,
                            char kabinKodu, byte kabinSlotNo, boolean yedekliGucKaynagi,
                            String durum, LocalDate sonBakimTarihi, LocalDate sonrakiBakimTarihi,
                            String veritabaniMotoru, int maksBaglantiHavuzu,
                            int aktifSorguSayisi, boolean otomatikYedekleme,
                            double toplamAlanTb, double kullanilanAlanTb,
                            byte raidSeviyesi, boolean sifrelemeAktifMi) {
        super(sunucuId, sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                calismaSuresiSaniye, cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                kabinKodu, kabinSlotNo, yedekliGucKaynagi, durum,
                sonBakimTarihi, sonrakiBakimTarihi, veritabaniMotoru,
                maksBaglantiHavuzu, aktifSorguSayisi, otomatikYedekleme);
        setToplamAlanTb(toplamAlanTb);
        setKullanilanAlanTb(kullanilanAlanTb);
        setRaidSeviyesi(raidSeviyesi);
        setSifrelemeAktifMi(sifrelemeAktifMi);
    }

    // Menuden yeni depolama sunucusu eklemek icin kullanilan kisa yapici
    public DepolamaSunucusu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                            int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                            byte kabinSlotNo, boolean yedekliGucKaynagi,
                            String veritabaniMotoru, int maksBaglantiHavuzu,
                            int aktifSorguSayisi, boolean otomatikYedekleme,
                            double toplamAlanTb, double kullanilanAlanTb,
                            byte raidSeviyesi, boolean sifrelemeAktifMi) {
        super(sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                veritabaniMotoru, maksBaglantiHavuzu, aktifSorguSayisi, otomatikYedekleme,
                DEPOLAMA_BAKIM_PERIYODU_GUN);
        setToplamAlanTb(toplamAlanTb);
        setKullanilanAlanTb(kullanilanAlanTb);
        setRaidSeviyesi(raidSeviyesi);
        setSifrelemeAktifMi(sifrelemeAktifMi);
    }

    /*
     * Depolama sunucusunun yuzdelik disk doluluk oranini hesaplar.
     * Polimorfik listelerde instanceof ve downcasting kullanimi icin ozgun metottur.
     */
    public double dolulukOraniHesapla() {
        return (kullanilanAlanTb / toplamAlanTb) * 100.0;
    }

    /*
     * Ust sinif performans puanini disk doluluk orani, RAID guvenilirligi ve sifreleme
     * kriterleriyle yeniden hesaplar.
     */
    @Override
    public double performansPuaniHesapla() {
        double temelPuan = super.performansPuaniHesapla();
        double bosAlanBonusu = ((100.0 - dolulukOraniHesapla()) / 100.0) * 10.0;
        double raidBonusu = (raidSeviyesi == 10 || raidSeviyesi == 6) ? 6.0
                : (raidSeviyesi == 5 || raidSeviyesi == 1) ? 3.0 : 0.0;
        double sifrelemeCezasi = sifrelemeAktifMi ? 2.0 : 0.0;
        double dolulukCezasi = (dolulukOraniHesapla() >= 85.0) ? 15.0 : 0.0;
        double sonuc = (temelPuan * 0.85) + bosAlanBonusu + raidBonusu - sifrelemeCezasi - dolulukCezasi;
        return Math.max(0.0, Math.min(100.0, sonuc));
    }

    // Depolama sunuculari icin RAID disk sagligini koruyan 30 gunluk sonraki bakim tarihini hesaplar.

    @Override
    public LocalDate sonrakiBakimTarihiHesapla() {
        LocalDate bazTarih = (getSonBakimTarihi() != null) ? getSonBakimTarihi() : LocalDate.now();
        return bazTarih.plusDays(DEPOLAMA_BAKIM_PERIYODU_GUN);
    }

    /*
     * Ust sinifin kritik durum kosullarina ek olarak disk doluluk oraninin %90 ve uzerinde
     * olmasini da kritik durum olarak degerlendirir.
     */
    @Override
    public synchronized boolean kritikDurumdaMi() {
        return super.kritikDurumdaMi() || dolulukOraniHesapla() >= 90.0;
    }

    // Sunucunun teknik rol bilgisini dondurur.

    @Override
    public String sunucuRoluGetir() {
        return "Depolama Sunucusu (RAID-" + raidSeviyesi + ")";
    }

    /*
     * Depolama sunucusunu ust sinifin protected ortakVeVeritabaniAlanlariSatiri()
     * metodunu kullanarak ';' ayracli dosya satirina donusturur.
     */
    @Override
    public String dosyaSatiriUret() {
        return String.join(";",
                "DEPOLAMA",
                super.ortakVeVeritabaniAlanlariSatiri(),
                Double.toString(toplamAlanTb),
                Double.toString(kullanilanAlanTb),
                Byte.toString(raidSeviyesi),
                Boolean.toString(sifrelemeAktifMi),
                getDonanimProfili().getMimariTipi()
        );
    }

    // Depolama sunucusunun tum bilgilerini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format(Locale.US, "%s | Alan: %.2f/%.2f TB (%%%.1f) | RAID-%d | Sifreleme: %s",
                super.toString(), kullanilanAlanTb, toplamAlanTb, dolulukOraniHesapla(),
                raidSeviyesi, sifrelemeAktifMi ? "Aktif" : "Pasif");
    }

    // Toplam depolama kapasitesini  dondurur.

    public final double getToplamAlanTb() {
        return toplamAlanTb;
    }

    // Toplam depolama kapasitesini dogrulayarak atar.

    public final void setToplamAlanTb(double toplamAlanTb) {
        if (toplamAlanTb <= 0.0) {
            throw new GecersizSunucuVerisiException("toplamAlanTb",
                    "Toplam depolama alani 0'dan buyuk olmalidir.");
        }
        if (toplamAlanTb < this.kullanilanAlanTb) {
            throw new GecersizSunucuVerisiException("toplamAlanTb",
                    "Toplam alan, mevcut kullanilan alandan (" + this.kullanilanAlanTb + " TB) kucuk olamaz.");
        }
        this.toplamAlanTb = toplamAlanTb;
    }

    // Kullanilan depolama alanini dondurur.

    public final double getKullanilanAlanTb() {
        return kullanilanAlanTb;
    }

    // Kullanilan depolama alanini dogrulayarak atar.

    public final void setKullanilanAlanTb(double kullanilanAlanTb) {
        if (kullanilanAlanTb < 0.0 || kullanilanAlanTb > this.toplamAlanTb) {
            throw new GecersizSunucuVerisiException("kullanilanAlanTb",
                    "Kullanilan alan 0.0 ile toplam alan (" + this.toplamAlanTb + " TB) arasinda olmalidir.");
        }
        this.kullanilanAlanTb = kullanilanAlanTb;
    }

    // RAID dizisi seviyesini dondurur.

    public final byte getRaidSeviyesi() {
        return raidSeviyesi;
    }

    // RAID dizisi seviyesini dogrulayarak atar.

    public final void setRaidSeviyesi(byte raidSeviyesi) {
        if (raidSeviyesi != 0 && raidSeviyesi != 1 && raidSeviyesi != 5
                && raidSeviyesi != 6 && raidSeviyesi != 10) {
            throw new GecersizSunucuVerisiException("raidSeviyesi",
                    "Gecersiz RAID seviyesi: " + raidSeviyesi + " (0, 1, 5, 6 veya 10 olmalidir).");
        }
        this.raidSeviyesi = raidSeviyesi;
    }

    // Disk sifreleme ozelliginin aktif olup olmadigini dondurur.

    public final boolean isSifrelemeAktifMi() {
        return sifrelemeAktifMi;
    }

    // Disk sifreleme aktiflik durumunu gunceller.

    public final void setSifrelemeAktifMi(boolean sifrelemeAktifMi) {
        this.sifrelemeAktifMi = sifrelemeAktifMi;
    }
}
