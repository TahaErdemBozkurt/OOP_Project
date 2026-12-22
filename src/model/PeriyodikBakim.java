package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDateTime;

/*
 * Sunuculara belirli gun araliklarinda uygulanan planli rutin bakimlari temsil eden sinif.
 * BakimKaydi soyut ust sinifindan turer.
 */
public class PeriyodikBakim extends BakimKaydi {

    private int periyotGun;
    private int kontrolEdilenBilesenSayisi;
    private boolean yazilimGuncellendiMi;
    private double sabitServisUcreti;

    //Dosyadan okuma ve tam parametreli bakim kaydi olusturma yapicisi
    public PeriyodikBakim(int kayitNo, String sunucuId, LocalDateTime islemZamani,
                          String teknisyenAdi, String aciklama,
                          int periyotGun, int kontrolEdilenBilesenSayisi,
                          boolean yazilimGuncellendiMi, double sabitServisUcreti) {
        super(kayitNo, sunucuId, islemZamani, teknisyenAdi, aciklama);
        setPeriyotGun(periyotGun);
        setKontrolEdilenBilesenSayisi(kontrolEdilenBilesenSayisi);
        setYazilimGuncellendiMi(yazilimGuncellendiMi);
        setSabitServisUcreti(sabitServisUcreti);
    }

    // Menuden yeni periyodik bakim kaydi eklemek icin kullanilan kisa yapici
    public PeriyodikBakim(String sunucuId, String teknisyenAdi, String aciklama,
                          int periyotGun, int kontrolEdilenBilesenSayisi,
                          boolean yazilimGuncellendiMi, double sabitServisUcreti) {
        super(sunucuId, teknisyenAdi, aciklama);
        setPeriyotGun(periyotGun);
        setKontrolEdilenBilesenSayisi(kontrolEdilenBilesenSayisi);
        setYazilimGuncellendiMi(yazilimGuncellendiMi);
        setSabitServisUcreti(sabitServisUcreti);
    }

    /*
     * Sabit servis ucreti, kontrol edilen bilesen basina iscilik ve yazilim guncelleme
     * bedelini toplayarak periyodik bakim maliyetini hesaplar.
     */
    @Override
    public double toplamMaliyetHesapla() {
        double bilesenKontrolMaliyeti = kontrolEdilenBilesenSayisi * 50.0;
        double guncellemeMaliyeti = yazilimGuncellendiMi ? 250.0 : 0.0;
        return sabitServisUcreti + bilesenKontrolMaliyeti + guncellemeMaliyeti;
    }

    // Bakim sikligina gore oncelik seviyesini belirler.

    @Override
    public String oncelikSeviyesiGetir() {
        return (periyotGun <= 30) ? "ORTA" : "DUSUK";
    }

    // Periyodik bakim kaydini 10 sutunlu (PERIYODIK + 5 ortak + 4 periyodik) dosya satirina cevirir.

    @Override
    public String dosyaSatiriUret() {
        return String.join(";",
                "PERIYODIK",
                super.dosyaSatiriUret(),
                Integer.toString(periyotGun),
                Integer.toString(kontrolEdilenBilesenSayisi),
                Boolean.toString(yazilimGuncellendiMi),
                Double.toString(sabitServisUcreti)
        );
    }

    // Periyodik bakim kaydinin tum detaylarini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format("[PERIYODIK] %s | Periyot: %d gun | Bilesen: %d | Yazilim Guncelleme: %s",
                super.toString(), periyotGun, kontrolEdilenBilesenSayisi,
                yazilimGuncellendiMi ? "Evet" : "Hayir");
    }

    // Bakim tekrar periyodunu dondurur.

    public final int getPeriyotGun() {
        return periyotGun;
    }

    // Bakim tekrar periyodunu (>0) dogrulayarak atar.

    public final void setPeriyotGun(int periyotGun) {
        if (periyotGun <= 0) {
            throw new GecersizSunucuVerisiException("periyotGun",
                    "Bakim periyodu 0'dan buyuk olmalidir.");
        }
        this.periyotGun = periyotGun;
    }

    // Kontrol edilen donanim/yazilim bilesen sayisini dondurur.

    public final int getKontrolEdilenBilesenSayisi() {
        return kontrolEdilenBilesenSayisi;
    }

    // Kontrol edilen bilesen sayisini (>0) dogrulayarak atar.

    public final void setKontrolEdilenBilesenSayisi(int kontrolEdilenBilesenSayisi) {
        if (kontrolEdilenBilesenSayisi <= 0) {
            throw new GecersizSunucuVerisiException("kontrolEdilenBilesenSayisi",
                    "Kontrol edilen bilesen sayisi 0'dan buyuk olmalidir.");
        }
        this.kontrolEdilenBilesenSayisi = kontrolEdilenBilesenSayisi;
    }

    // Bakimda yazilim guncellemesi yapilip yapilmadigini dondurur.

    public final boolean isYazilimGuncellendiMi() {
        return yazilimGuncellendiMi;
    }

    // Yazilim guncellemesi durumunu atar.

    public final void setYazilimGuncellendiMi(boolean yazilimGuncellendiMi) {
        this.yazilimGuncellendiMi = yazilimGuncellendiMi;
    }

    // Sabit periyodik bakim servis ucretini dondurur.

    public final double getSabitServisUcreti() {
        return sabitServisUcreti;
    }

    // Sabit servis ucretini (>=0.0) dogrulayarak atar.

    public final void setSabitServisUcreti(double sabitServisUcreti) {
        if (sabitServisUcreti < 0.0) {
            throw new GecersizSunucuVerisiException("sabitServisUcreti",
                    "Sabit servis ucreti negatif olamaz.");
        }
        this.sabitServisUcreti = sabitServisUcreti;
    }
}
