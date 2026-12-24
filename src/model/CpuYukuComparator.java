package model;

import java.util.Comparator;

/*
 * Sunucu nesnelerini anlik CPU yuk yuzdesine gore en yuksek CPU yukune sahip sunucu once
 * gelecek sekilde karsilastiran Comparator sinifi.
 * CPU yukleri esitse sunucu kimliginegore karar verir.
 */
public class CpuYukuComparator implements Comparator<Sunucu> {

    // Iki sunucuyu CPU yuku yuzdesine gore azalan sirada karsilastirir.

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

        int yukFarki = Float.compare(s2.getCpuYukYuzdesi(), s1.getCpuYukYuzdesi());
        if (yukFarki != 0) {
            return yukFarki;
        }
        return s1.compareTo(s2);
    }
}
