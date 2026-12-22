package exception;

/*
 Model siniflarindaki alan dogrulamalarinda (null, bos metin veya aralik ihlali)
 firlatilan Unchecked ozel istisna sinifi.
 */
public class GecersizSunucuVerisiException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    private final String hataliAlan;

    //  Genel dogrulama hatasi mesaji ile istisna olusturur.

    public GecersizSunucuVerisiException(String mesaj) {
        super(mesaj);
        this.hataliAlan = "GENEL";
    }

    //    Hatanin olustugu alan adi ve kural aciklamasi ile istisna olusturur.

    public GecersizSunucuVerisiException(String hataliAlan, String mesaj) {
        super("Gecersiz veri [" + hataliAlan + "]: " + mesaj);
        this.hataliAlan = hataliAlan;
    }

    // Dogrulama hatasina neden olan alanin adini dondurur.

    public String getHataliAlan() {
        return hataliAlan;
    }
}
