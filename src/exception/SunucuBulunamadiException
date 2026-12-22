package exception;

/*
 Sistemde aranan sunucu bulunamadiginda firlatilan Checked ozel istisna sinifi.
 metot imzalarinda throws ile bildirilir.
 */
public class SunucuBulunamadiException extends Exception {

    private static final long serialVersionUID = 1L;
    private final String arananAnahtar;

    //  Genel hata mesaji ile istisna olusturur

    public SunucuBulunamadiException(String mesaj) {
        super(mesaj);
        this.arananAnahtar = "BILINMIYOR";
    }
    //    Aranan sunucu anahtari ve islem bilgisi ile detayli istisna olusturur.

    public SunucuBulunamadiException(String arananAnahtar, String islemAdi) {
        super("[" + islemAdi + "] islemi basarisiz: '" + arananAnahtar + "' anahtarli sunucu sistemde bulunamadi.");
        this.arananAnahtar = arananAnahtar;
    }

    // Bulunamayan sunucuya ait aranan anahtar bilgisini dondurur.

    public String getArananAnahtar() {
        return arananAnahtar;
    }
}
