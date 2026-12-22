package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDateTime;
import java.util.Locale;

/*
 * Beklenmedik donanim veya yazilim arizalarina yapilan acil mudahaleleri temsil eden sinif.
 * BakimKaydi soyut sinifindan turer ve Izlenebilir arayuzunu uygulayarak
 * farkli kalitim hiyerarsisinden polimorfik izleme yetenegi kazanir.
 */
public class ArizaBakimi extends BakimKaydi implements Izlenebilir {

    private String arizaKodu;
    private int kesintiSuresiDakika;
    private double parcaDegisimMaliyeti;
    private String mudahaleDurumu;

    // Dosyadan okuma ve tam parametreli ariza bakimi olusturma yapicisi

    public ArizaBakimi(int kayitNo, String sunucuId, LocalDateTime islemZamani,
                       String teknisyenAdi, String aciklama,
                       String arizaKodu, int kesintiSuresiDakika,
                       double parcaDegisimMaliyeti, String mudahaleDurumu) {
        super(kayitNo, sunucuId, islemZamani, teknisyenAdi, aciklama);
        setArizaKodu(arizaKodu);
        setKesintiSuresiDakika(kesintiSuresiDakika);
        setParcaDegisimMaliyeti(parcaDegisimMaliyeti);
        setMudahaleDurumu(mudahaleDurumu);
    }

    //Menuden yeni ariza bakimi kaydi eklemek icin kullanilan kisa yapici
    public ArizaBakimi(String sunucuId, String teknisyenAdi, String aciklama,
                       String arizaKodu, int kesintiSuresiDakika,
                       double parcaDegisimMaliyeti, String mudahaleDurumu) {
        super(sunucuId, teknisyenAdi, aciklama);
        setArizaKodu(arizaKodu);
        setKesintiSuresiDakika(kesintiSuresiDakika);
        setParcaDegisimMaliyeti(parcaDegisimMaliyeti);
        setMudahaleDurumu(mudahaleDurumu);
    }

    /*
     * Parca degisim maliyeti, acil mudahale ucreti ve kesinti suresine bagli hizmet kaybi
     * maliyetini toplayarak ariza bakimi maliyetini hesaplar.
     */
    @Override
    public double toplamMaliyetHesapla() {
        double acilMudahaleUcreti = 500.0;
        double kesintiMaliyeti = kesintiSuresiDakika * 15.0;
        return parcaDegisimMaliyeti + acilMudahaleUcreti + kesintiMaliyeti;
    }

    // Mudahale durumu ve kesinti suresine gore ariza oncelik seviyesini belirler.

    @Override
    public String oncelikSeviyesiGetir() {
        if (kritikDurumdaMi()) {
            return "KRITIK";
        }
        if (!"COZULDU".equals(mudahaleDurumu) || kesintiSuresiDakika >= 15) {
            return "YUKSEK";
        }
        return "ORTA";
    }

    // Ariza kaydinin izleme ozetini formatli metin olarak dondurur.

    @Override
    public String durumGoster() {
        return String.format("Ariza #%d [%s] | Sunucu: %s | Mudahale: %s | Kesinti: %d dk | Oncelik: %s",
                getKayitNo(), arizaKodu, getSunucuId(), mudahaleDurumu,
                kesintiSuresiDakika, oncelikSeviyesiGetir());
    }

    // Ariza kaydinin mudahale durumunu dogrulayarak gunceller.

    @Override
    public final void durumGuncelle(String yeniDurum) {
        setMudahaleDurumu(yeniDurum);
    }

    // Ariza henuz cozulmediyse ve kesinti suresi 30 dakika veya uzerindeyse kritik kabul edilir.

    @Override
    public boolean kritikDurumdaMi() {
        return !"COZULDU".equals(mudahaleDurumu) && kesintiSuresiDakika >= 30;
    }

    // Ariza bakimi kaydini 10 sutunlu (ARIZA + 5 ortak + 4 ariza) dosya satirina cevirir.

    @Override
    public String dosyaSatiriUret() {
        return String.join(";",
                "ARIZA",
                super.dosyaSatiriUret(),
                arizaKodu.replace(";", ","),
                Integer.toString(kesintiSuresiDakika),
                Double.toString(parcaDegisimMaliyeti),
                mudahaleDurumu
        );
    }

    // Ariza bakimi kaydinin tum detaylarini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format(Locale.US, "[ARIZA] %s | Kod: %s | Kesinti: %d dk | Parca: %.2f TL | Durum: %s",
                super.toString(), arizaKodu, kesintiSuresiDakika, parcaDegisimMaliyeti, mudahaleDurumu);
    }

    // Standart ariza kodunu dondurur.

    public final String getArizaKodu() {
        return arizaKodu;
    }

    // Standart ariza kodunu bos olmama kuralina gore gunceller.

    public final void setArizaKodu(String arizaKodu) {
        if (arizaKodu == null || arizaKodu.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("arizaKodu", "Ariza kodu bos olamaz.");
        }
        this.arizaKodu = arizaKodu.trim().toUpperCase(Locale.ROOT);
    }

    //Hizmet kesinti suresini dondurur.

    public final int getKesintiSuresiDakika() {
        return kesintiSuresiDakika;
    }

    //Hizmet kesinti suresini (>=0) dogrulayarak atar.

    public final void setKesintiSuresiDakika(int kesintiSuresiDakika) {
        if (kesintiSuresiDakika < 0) {
            throw new GecersizSunucuVerisiException("kesintiSuresiDakika",
                    "Kesinti suresi negatif olamaz.");
        }
        this.kesintiSuresiDakika = kesintiSuresiDakika;
    }

    // Degisen donanim/parca maliyetini dondurur.

    public final double getParcaDegisimMaliyeti() {
        return parcaDegisimMaliyeti;
    }

    // Parca degisim maliyetini dogrulayarak atar.

    public final void setParcaDegisimMaliyeti(double parcaDegisimMaliyeti) {
        if (parcaDegisimMaliyeti < 0.0) {
            throw new GecersizSunucuVerisiException("parcaDegisimMaliyeti",
                    "Parca degisim maliyeti negatif olamaz.");
        }
        this.parcaDegisimMaliyeti = parcaDegisimMaliyeti;
    }

    //Ariza mudahale durumunu dondurur.

    public final String getMudahaleDurumu() {
        return mudahaleDurumu;
    }

    // Ariza mudahale durumunu gecerli deger kuralina gore dogrulayarak atar.

    public final void setMudahaleDurumu(String mudahaleDurumu) {
        if (!Izlenebilir.durumMetniGecerliMi(mudahaleDurumu)) {
            throw new GecersizSunucuVerisiException("mudahaleDurumu", "Mudahale durumu bos olamaz.");
        }
        String norm = mudahaleDurumu.trim().toUpperCase(Locale.ROOT);
        if (!norm.equals("ACIK") && !norm.equals("INCELENIYOR") && !norm.equals("COZULDU")) {
            throw new GecersizSunucuVerisiException("mudahaleDurumu",
                    "Gecersiz mudahale durumu: " + mudahaleDurumu
                            + " (ACIK, INCELENIYOR veya COZULDU olmalidir).");
        }
        this.mudahaleDurumu = norm;
    }
}
