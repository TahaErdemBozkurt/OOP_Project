package util;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import model.DepolamaSunucusu;
import model.Sunucu;
import model.UygulamaSunucusu;
import model.VeritabaniSunucusu;
import model.WebSunucusu;

/*
  tarih/saat donusumleri, generic koleksiyon yardimcilari,
  sayisal istatistikler, polimorfik alt sinif detay metni ve metin temizleme
  islemlerini sunan arac sinifi.
 */
public final class SistemAraclari {

    public static final DateTimeFormatter TARIH_FORMATI =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");


    public static final DateTimeFormatter TARIH_SAAT_FORMATI =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // Yardimci siniftan nesne olusturulmasini engellemek icin private yapici.
    private SistemAraclari() {
    }

    //  Tarih ve Zaman Yardimci Metotlari

    public static String tarihFormatla(LocalDate tarih) {
        if (tarih == null) {
            return "BELIRTILMEDI";
        }
        return tarih.format(TARIH_FORMATI);
    }

    // "yyyy-MM-dd" bicimindeki tarih metnini link LocalDate nesnesine donusturur.

    public static LocalDate tarihCozumle(String metin) {
        if (metin == null || metin.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("tarih", "Tarih metni bos olamaz.");
        }
        try {
            return LocalDate.parse(metin.trim(), TARIH_FORMATI);
        } catch (DateTimeParseException e) {
            throw new GecersizSunucuVerisiException("tarih",
                    "Gecersiz tarih bicimi (beklenen yyyy-MM-dd): " + metin);
        }
    }

    // "yyyy-MM-dd HH:mm" bicimindeki tarih-saat metnini LocalDateTime nesnesine cevirir.

    public static LocalDateTime tarihSaatCozumle(String metin) {
        if (metin == null || metin.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("tarihSaat", "Tarih-saat metni bos olamaz.");
        }
        try {
            return LocalDateTime.parse(metin.trim(), TARIH_SAAT_FORMATI);
        } catch (DateTimeParseException e) {
            throw new GecersizSunucuVerisiException("tarihSaat",
                    "Gecersiz tarih-saat bicimi (beklenen yyyy-MM-dd HH:mm): " + metin);
        }
    }

    /*
     * Planlanan sonraki bakim tarihine kac gun kaldigini hesaplar.
     * Tarih gecmisse negatif deger, bugun ise 0, gelecekte ise pozitif gun sayisi dondurur.
     * isBefore ve isAfter tarih karsilastirma metotlarini kullanir.
     */
    public static long kalanBakimGunuHesapla(LocalDate sonrakiBakim) {
        if (sonrakiBakim == null) {
            throw new GecersizSunucuVerisiException("sonrakiBakim", "Sonraki bakim tarihi null olamaz.");
        }
        LocalDate bugun = LocalDate.now();
        if (sonrakiBakim.isBefore(bugun)) {
            return -ChronoUnit.DAYS.between(sonrakiBakim, bugun);
        }
        if (sonrakiBakim.isAfter(bugun)) {
            return ChronoUnit.DAYS.between(bugun, sonrakiBakim);
        }
        return 0L;
    }

    /*
      Planlanan bakim tarihinin belirtilen uyari esigi icinde olup olmadigini denetler.
      plusDays ile ileri tarih hesaplamasi yapar
     */
    public static boolean bakimYaklastiMi(LocalDate sonrakiBakim, int uyariGunEsigi) {
        if (sonrakiBakim == null) {
            return true;
        }
        int esik = Math.max(0, uyariGunEsigi);
        LocalDate esikTarihi = LocalDate.now().plusDays(esik);
        return !sonrakiBakim.isAfter(esikTarihi);
    }

    /*
     * Verilen sunucunun calisma zamani alt turunu instanceof ile denetleyip
     * guvenli tur donusumu uygulayarak alt sinifa ozgu detay satirlarini uretir.
     * Hem konsol inceleme ekraninda hem de Swing detay penceresinde ortak kullanilir.
     */
    public static String altSinifDetayMetniOlustur(Sunucu sunucu) {
        if (sunucu == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        if (sunucu instanceof UygulamaSunucusu) {
            UygulamaSunucusu app = (UygulamaSunucusu) sunucu;
            sb.append("[Alt Sinif: UygulamaSunucusu -> WebSunucusu]\n");
            sb.append("Domain Adi              : ").append(app.getDomainAdi()).append("\n");
            sb.append("Protokol                : ").append(app.getProtokol()).append("\n");
            sb.append("Maks Es Zamanli Baglanti: ").append(app.getMaksEsZamanliBaglanti()).append("\n");
            sb.append("SSL Aktif mi            : ").append(app.isSslAktifMi() ? "Evet" : "Hayir").append("\n");
            sb.append("Calisma Ortami          : ").append(app.getCalismaOrtami()).append("\n");
            sb.append("Uygulama Surumu         : ").append(app.getUygulamaSurumu()).append("\n");
            sb.append("Aktif Servis Sayisi     : ").append(app.getAktifServisSayisi()).append("\n");
            sb.append("Otomatik Olcekleme      : ").append(app.isOtomatikOlcekleme() ? "Acik" : "Kapali");
        } else if (sunucu instanceof WebSunucusu) {
            WebSunucusu web = (WebSunucusu) sunucu;
            sb.append("[Alt Sinif: WebSunucusu]\n");
            sb.append("Domain Adi              : ").append(web.getDomainAdi()).append("\n");
            sb.append("Protokol                : ").append(web.getProtokol()).append("\n");
            sb.append("Maks Es Zamanli Baglanti: ").append(web.getMaksEsZamanliBaglanti()).append("\n");
            sb.append("SSL Aktif mi            : ").append(web.isSslAktifMi() ? "Evet" : "Hayir");
        } else if (sunucu instanceof DepolamaSunucusu) {
            DepolamaSunucusu dep = (DepolamaSunucusu) sunucu;
            sb.append("[Alt Sinif: DepolamaSunucusu -> VeritabaniSunucusu]\n");
            sb.append("Veritabani Motoru       : ").append(dep.getVeritabaniMotoru()).append("\n");
            sb.append("Maks Baglanti Havuzu    : ").append(dep.getMaksBaglantiHavuzu()).append("\n");
            sb.append("Aktif Sorgu Sayisi      : ").append(dep.getAktifSorguSayisi()).append("\n");
            sb.append("Otomatik Yedekleme      : ").append(dep.isOtomatikYedekleme() ? "Acik" : "Kapali").append("\n");
            sb.append(String.format(Locale.US, "Toplam / Kullanilan Alan: %.2f TB / %.2f TB%n",
                    dep.getToplamAlanTb(), dep.getKullanilanAlanTb()));
            sb.append(String.format(Locale.US, "Depolama Doluluk Orani  : %%%.2f%n", dep.dolulukOraniHesapla()));
            sb.append("RAID Seviyesi           : RAID-").append(dep.getRaidSeviyesi()).append("\n");
            sb.append("Disk Sifreleme          : ").append(dep.isSifrelemeAktifMi() ? "Aktif" : "Pasif");
        } else if (sunucu instanceof VeritabaniSunucusu) {
            VeritabaniSunucusu db = (VeritabaniSunucusu) sunucu;
            sb.append("[Alt Sinif: VeritabaniSunucusu]\n");
            sb.append("Veritabani Motoru       : ").append(db.getVeritabaniMotoru()).append("\n");
            sb.append("Maks Baglanti Havuzu    : ").append(db.getMaksBaglantiHavuzu()).append("\n");
            sb.append("Aktif Sorgu Sayisi      : ").append(db.getAktifSorguSayisi()).append("\n");
            sb.append("Otomatik Yedekleme      : ").append(db.isOtomatikYedekleme() ? "Acik" : "Kapali");
        }
        return sb.toString();
    }

    // Herhangi bir turdeki listeyi baslik ile birlikte 1'den baslayarak numarali bicimde yazdirir.

    public static <E> void listeyiNumaraliYazdir(List<E> liste, String baslik) {
        String temizBaslik = (baslik == null || baslik.trim().isEmpty())
                ? "KAYIT LISTESI"
                : baslik.trim().toUpperCase(Locale.ROOT);
        System.out.println("=== " + temizBaslik + " ===");
        if (liste == null || liste.isEmpty()) {
            System.out.println("  (Listelenecek kayit bulunamadi.)");
            return;
        }
        for (int i = 0; i < liste.size(); i++) {
            System.out.println((i + 1) + ". " + liste.get(i));
        }
    }

    //Verilen listenin ilk elemanini tip guvenli sekilde dondurur.

    public static <E> E ilkElemaniGetir(List<E> liste) {
        if (liste == null || liste.isEmpty()) {
            return null;
        }
        return liste.get(0);
    }

    /*
     * Number ust sinifindan tureyen herhangi bir sayisal listeyi
     * ustten sinirli wildcard (? extends Number) kullanarak alir ve ortalamasini hesaplar
     */
    public static double sayisalOrtalamaHesapla(List<? extends Number> degerler) {
        if (degerler == null || degerler.isEmpty()) {
            return 0.0;
        }
        double toplam = 0.0;
        int gecerliAdet = 0;
        for (Number deger : degerler) {
            if (deger != null) {
                toplam += deger.doubleValue();
                gecerliAdet++;
            }
        }
        return (gecerliAdet == 0) ? 0.0 : (toplam / gecerliAdet);
    }

    /*
     * Kullanici veya dosya girdisindeki fazla bosluklari ve ';' ayraclarini temizler,
     * belirtilen maksimum uzunlugu asiyorsa sonuna "" ekleyerek kisaltir.
     * Icinde en az 7 farkli String metodu kullanir
     */
    public static String metinTemizleVeKisalt(String girdi, int maksUzunluk) {
        if (girdi == null) {
            return "";
        }
        String temiz = girdi.trim();
        if (temiz.isEmpty()) {
            return "";
        }
        if (temiz.contains(";")) {
            temiz = temiz.replace(";", ",");
        }
        temiz = temiz.replaceAll("\\s+", " ");

        if (maksUzunluk <= 0) {
            return temiz;
        }
        if (temiz.length() <= maksUzunluk) {
            return temiz;
        }
        if (maksUzunluk <= 3) {
            return temiz.substring(0, maksUzunluk);
        }

        String kesilmis = temiz.substring(0, maksUzunluk - 3).trim();
        if (kesilmis.endsWith(".")) {
            kesilmis = kesilmis.substring(0, kesilmis.length() - 1);
        }
        return kesilmis.concat("...");
    }

    // Anahtar kelime aramalarinda buyuk/kucuk harf duyarsiz eslesme kontrolu yapar.

    public static boolean metinIceriyorMu(String kaynak, String aranan) {
        if (kaynak == null || aranan == null) {
            return false;
        }
        String normKaynak = kaynak.trim().toLowerCase(Locale.ROOT);
        String normAranan = aranan.trim().toLowerCase(Locale.ROOT);
        return !normAranan.isEmpty() && normKaynak.contains(normAranan);
    }
}
