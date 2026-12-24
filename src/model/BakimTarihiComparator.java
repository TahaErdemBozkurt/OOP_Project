package model;

import java.time.LocalDate;
import java.util.Comparator;

/*
 * Sunucu nesnelerini bir sonraki planli bakim tarihine gore en yakin bakim tarihi once gelecek sekilde karsilastiran
 *  Comparator sinifi.
 * Tarihler esitse sunucularin dogal siralama kuralina gore karar verir.
 */
public class BakimTarihiComparator implements Comparator<Sunucu> {

    // iki sunucuyu sonraki bakim tarihine gore karsilastirir.

    @Override
    public int compare(Sunucu s1, Sunucu s2) {
        if (s1 == s2) {
            return 0;
        }
        if (s1 == null) {
            return 1;
        }
        if (s2 == null) {
            return -1;
        }

        LocalDate tarih1 = s1.getSonrakiBakimTarihi();
        LocalDate tarih2 = s2.getSonrakiBakimTarihi();

        if (tarih1 == null && tarih2 == null) {
            return s1.compareTo(s2);
        }
        if (tarih1 == null) {
            return 1;
        }
        if (tarih2 == null) {
            return -1;
        }

        int tarihFarki = tarih1.compareTo(tarih2);
        if (tarihFarki != 0) {
            return tarihFarki;
        }
        return s1.compareTo(s2);
    }
}
