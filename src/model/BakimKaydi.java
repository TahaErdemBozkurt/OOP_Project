package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/*
 * Sunuculara uygulanan tum bakim islemleri icin ortak veri ve davranislari tutan
 * ikinci bagimsiz soyut ust sinif (2. Kalitim Hiyerarsisi Koku)
 */
public abstract class BakimKaydi {

    public static final DateTimeFormatter ZAMAN_FORMATLAYICI =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static int sonKayitSayaci = 1000;

    private final int kayitNo;
    private String sunucuId;
    private LocalDateTime islemZamani;
    private String teknisyenAdi;
    private String aciklama;

    /*
     * Dosyadan okuma ve tam parametreli olusturma icin ana yapici
     * final kayitNo alani yalnizca bu yapicida atanir
     */
    public BakimKaydi(int kayitNo, String sunucuId, LocalDateTime islemZamani,
                      String teknisyenAdi, String aciklama) {
        if (kayitNo <= 0) {
            throw new GecersizSunucuVerisiException("kayitNo", "Bakim kayit numarasi pozitif olmalidir.");
        }
        this.kayitNo = kayitNo;
        sayaciSenkronizeEt(kayitNo);
        setSunucuId(sunucuId);
        setIslemZamani(islemZamani != null ? islemZamani : LocalDateTime.now());
        setTeknisyenAdi(teknisyenAdi);
        setAciklama(aciklama);
    }

    /*
     * Menuden yeni bakim kaydi eklerken kullanilan overloaded yapici
     * Otomatik kayitNo ve simdiki zaman ile this() uzerinden ana yapiciyi cagirir
     */
    public BakimKaydi(String sunucuId, String teknisyenAdi, String aciklama) {
        this(yeniKayitNoUret(), sunucuId, LocalDateTime.now(), teknisyenAdi, aciklama);
    }

    // Siradaki benzersiz bakim kayit numarasini uretir.

    public static synchronized int yeniKayitNoUret() {
        sonKayitSayaci++;
        return sonKayitSayaci;
    }

    // Dosyadan yukleme sonrasinda sayacin geride kalmamasi icin en buyuk kayit numarasina esitler.

    public static synchronized void sayaciSenkronizeEt(int okunanKayitNo) {
        if (okunanKayitNo > sonKayitSayaci) {
            sonKayitSayaci = okunanKayitNo;
        }
    }

    // En son uretilen veya senkronize edilen bakim kayit numarasi sayacini dondurur.

    public static synchronized int getSonKayitSayaci() {
        return sonKayitSayaci;
    }

    // Bakim turune gore toplam servis ve parca maliyetini hesaplar.

    public abstract double toplamMaliyetHesapla();

    //Bakim kaydinin oncelik seviyesini belirler.

    public abstract String oncelikSeviyesiGetir();

    // Bakim isleminden bu yana gecen tam gun sayisini hesaplar.

    public long bakimdanBeriGecenGun() {
        long fark = ChronoUnit.DAYS.between(this.islemZamani, LocalDateTime.now());
        return Math.max(0L, fark);
    }

    /*
     * Bakim kaydinin 5 ortak alanini ';' ayraciyla birlestirir.
     * Alt siniflar super.dosyaSatiriUret() ile bu satiri genisletir.
     */
    public String dosyaSatiriUret() {
        return String.join(";",
                Integer.toString(kayitNo),
                sunucuId,
                islemZamani.format(ZAMAN_FORMATLAYICI),
                teknisyenAdi.replace(";", ","),
                aciklama.replace(";", ",")
        );
    }

    // Bakim kaydinin ortak bilgilerini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format(Locale.US,
                "Kayit #%d | Sunucu: %s | Tarih: %s (%d gun once) | Teknisyen: %s | Oncelik: %s | Maliyet: %.2f TL | Aciklama: %s",
                kayitNo, sunucuId, islemZamani.format(ZAMAN_FORMATLAYICI), bakimdanBeriGecenGun(),
                teknisyenAdi, oncelikSeviyesiGetir(), toplamMaliyetHesapla(), aciklama);
    }

    // Benzersiz ve degismez bakim kayit numarasini dondurur.

    public final int getKayitNo() {
        return kayitNo;
    }

    // Bakim yapilan sunucunun kimligini dondurur.

    public final String getSunucuId() {
        return sunucuId;
    }

    // Bakim yapilan sunucu kimligini bos olmama kuralina gore gunceller.

    public final void setSunucuId(String sunucuId) {
        if (sunucuId == null || sunucuId.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("sunucuId", "Bakim kaydi icin sunucu ID bos olamaz.");
        }
        this.sunucuId = sunucuId.trim().toUpperCase(Locale.ROOT);
    }

    // Bakim isleminin gerceklestigi tarih ve saati dondurur.

    public final LocalDateTime getIslemZamani() {
        return islemZamani;
    }

    // Bakim islem zamanini null olmama kuralina gore gunceller.

    public final void setIslemZamani(LocalDateTime islemZamani) {
        if (islemZamani == null) {
            throw new GecersizSunucuVerisiException("islemZamani", "Bakim islem zamani null olamaz.");
        }
        this.islemZamani = islemZamani;
    }

    // Bakimi gerceklestiren teknisyenin adini dondurur.

    public final String getTeknisyenAdi() {
        return teknisyenAdi;
    }

    // Teknisyen adini en az 2 karakter kuralina gore dogrulayarak gunceller.

    public final void setTeknisyenAdi(String teknisyenAdi) {
        if (teknisyenAdi == null || teknisyenAdi.trim().length() < 2) {
            throw new GecersizSunucuVerisiException("teknisyenAdi", "Teknisyen adi en az 2 karakter olmalidir.");
        }
        this.teknisyenAdi = teknisyenAdi.trim();
    }

    // Bakim islem aciklamasini dondurur.

    public final String getAciklama() {
        return aciklama;
    }

    // Bakim islem aciklamasini bos olmama kuralina gore gunceller.

    public final void setAciklama(String aciklama) {
        if (aciklama == null || aciklama.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("aciklama", "Bakim aciklamasi bos olamaz.");
        }
        this.aciklama = aciklama.trim();
    }
}
