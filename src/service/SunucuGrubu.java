package service;

import exception.GecersizSunucuVerisiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import model.Sunucu;

/*
 * Belirli bir Sunucu turunu veya alt turunu tip guvenli sekilde
 * gruplayip toplu analiz islemleri yapabilen ustten sinirli generic sinif.
 */
public class SunucuGrubu<T extends Sunucu> {

    private String grupAdi;
    private final List<T> elemanlar = new ArrayList<>();

    //Belirtilen ad ile yeni bir sunucu grubu olusturur.

    public SunucuGrubu(String grupAdi) {
        setGrupAdi(grupAdi);
    }

    // Gruba yeni bir sunucu ekler. Ayni ID'ye sahip sunucu zaten gruptaysa tekrar eklemez.

    public void ekle(T sunucu) {
        if (sunucu == null) {
            throw new GecersizSunucuVerisiException("sunucu", "Gruba null sunucu eklenemez.");
        }
        if (!elemanlar.contains(sunucu)) {
            elemanlar.add(sunucu);
        }
    }

   // Belirtilen sunucuyu gruptan cikarir.

    public boolean cikar(T sunucu) {
        if (sunucu == null) {
            return false;
        }
        return elemanlar.remove(sunucu);
    }

    /*
     * Gruptaki tum sunucularin anlik bir kopyasini dondurur.
     * Disaridan yapilacak liste degisikliklerinin ic listeyi bozmasini engeller
     */
    public List<T> tumunuGetir() {
        return new ArrayList<>(elemanlar);
    }

    //Gruptaki toplam sunucu sayisini dondurur.

    public int boyut() {
        return elemanlar.size();
    }

    /*
     * Gruptaki tum sunucularin polimorfik performansPuaniHesapla()degerlerinin
     * aritmetik ortalamasini hesaplar
     */
    public double ortalamaPerformansHesapla() {
        if (elemanlar.isEmpty()) {
            return 0.0;
        }
        double toplamPuan = 0.0;
        for (T sunucu : elemanlar) {
            toplamPuan += sunucu.performansPuaniHesapla();
        }
        return toplamPuan / elemanlar.size();
    }

    // Gruptaki sunuculardan kritikDurumdaMi() kosulunu saglayanlari filtreler.

    public List<T> kritikOlanlariFiltrele() {
        List<T> kritikler = new ArrayList<>();
        for (T sunucu : elemanlar) {
            if (sunucu.kritikDurumdaMi()) {
                kritikler.add(sunucu);
            }
        }
        return kritikler;
    }

    //Sunucu grubunun adini dondurur.

    public final String getGrupAdi() {
        return grupAdi;
    }

    //Sunucu grubunun adini bos olmama kuralina gore gunceller.

    public final void setGrupAdi(String grupAdi) {
        if (grupAdi == null || grupAdi.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("grupAdi", "Sunucu grubu adi bos olamaz.");
        }
        this.grupAdi = grupAdi.trim();
    }

    // Grubun adini, eleman sayisini ve ortalama performans puanini ozetler.

    @Override
    public String toString() {
        return String.format(Locale.US, "SunucuGrubu[%s | Sunucu Sayisi: %d | Ortalama Performans: %.2f]",
                grupAdi, boyut(), ortalamaPerformansHesapla());
    }
}
