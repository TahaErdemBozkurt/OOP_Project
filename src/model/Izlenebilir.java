package model;

/*
 * Sistemde durumu takip edilebilen varliklar (Sunucu turleri ve ArizaBakimi kayitlari)
 * icin ortak izleme sozlesmesini tanimlayan arayuz
 */
public interface Izlenebilir {

    String KRITIK_ETIKET = "[KRITIK]";
    String NORMAL_ETIKET = "[NORMAL]";

    // Varligin anlik durum ozetini okunabilir metin olarak dondurur.

    String durumGoster();

    // Varligin calisma veya mudahale durumunu gunceller.

    void durumGuncelle(String yeniDurum);

    // Varligin acil mudahale gerektiren kritik bir durumda olup olmadigini bildirir.

    boolean kritikDurumdaMi();

    // Kritiklik durumuna gore standart izleme etiketi uretir.

    default String izlemeEtiketiOlustur() {
        return (kritikDurumdaMi() ? KRITIK_ETIKET : NORMAL_ETIKET) + " " + durumGoster();
    }

    // Verilen durum metninin bos olup olmadigini denetler.

    static boolean durumMetniGecerliMi(String durum) {
        return durum != null && !durum.trim().isEmpty();
    }
}
