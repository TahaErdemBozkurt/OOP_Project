package model;

import java.time.LocalDate;

    // Periyodik veya ariza kaynakli bakim uygulanabilen sunucular icin bakim sozlesmesi.

public interface BakimYapilabilir {

    int VARSAYILAN_BAKIM_PERIYODU_GUN = 90;

    // Sunucuya bakim islemi uygular ve bakim tarihlerini gunceller.

    void bakimYap(String aciklama);

    // Sunucunun bakim tarihinin gelip gelmedigini (veya arizali olup olmadigini) kontrol eder.

    boolean bakimGerekliMi();

    // Sunucunun turune ve mevcut durumuna gore bir sonraki planli bakim tarihini hesaplar.

    LocalDate sonrakiBakimTarihiHesapla();
}
