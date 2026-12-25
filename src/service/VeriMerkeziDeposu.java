package service;

import exception.GecersizSunucuVerisiException;
import exception.SunucuBulunamadiException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import model.ArizaBakimi;
import model.BakimKaydi;
import model.Izlenebilir;
import model.Sunucu;

// Sistemdeki tum sunuculari, 4x10 kabin yerlesimini, bakim kayitlarini ve arka plan uyarilarini
// tek merkezden yoneten Singleton depo sinifi.
public final class VeriMerkeziDeposu {

    public static final int KABIN_SAYISI = 4;
    public static final int SLOT_SAYISI = 10;
    private static final int MAKS_UYARI_SAYISI = 50;

    // Kabin harflerini tutan tek boyutlu dizi ve bolge isimleri haritasi
    private static final char[] KABIN_KODLARI = {'A', 'B', 'C', 'D'};
    private static final Map<Character, String> KABIN_BOLGE_ADLARI = new HashMap<>();

    // Sinif ilk yuklendiginde kabin harflerine karsilik gelen bolge isimlerini dolduran static blok
    static {
        KABIN_BOLGE_ADLARI.put(KABIN_KODLARI[0], "A-Blok Web ve Ag Bolgesi");
        KABIN_BOLGE_ADLARI.put(KABIN_KODLARI[1], "B-Blok Uygulama Bolgesi");
        KABIN_BOLGE_ADLARI.put(KABIN_KODLARI[2], "C-Blok Veritabani Bolgesi");
        KABIN_BOLGE_ADLARI.put(KABIN_KODLARI[3], "D-Blok Depolama ve Yedekleme Bolgesi");
    }

    // Program boyunca tek bir depo nesnesi kullanilsin diye olusturdugumuz Singleton nesnesi
    private static final VeriMerkeziDeposu INSTANCE = new VeriMerkeziDeposu();

    // Sunuculari ve bakimlari farkli amaclarla tuttugumuz koleksiyonlar
    private final List<Sunucu> sunucuListesi = new ArrayList<>();
    private final Set<Sunucu> benzersizSunucuKumesi = new HashSet<>(); // Ayni ID tekrar eklenmesin diye
    private final Map<String, Sunucu> sunucuIndeksHaritasi = new HashMap<>(); // ID ile hizli bulmak icin
    private final Map<String, List<BakimKaydi>> bakimGecmisiMap = new TreeMap<>(); // Sunucu ID -> bakim listesi
    private final List<Izlenebilir> izlenenVarliklar = new ArrayList<>(); // Hem Sunucu hem ArizaBakimi tutar

    // Arka plan thread'inin urettigi uyarilari ve hangi sunucuya ait olduklarini tutan yapilar
    private final List<String> arkaPlanUyarilari = new LinkedList<>();
    private final List<String> uyariAnahtarSirasi = new ArrayList<>();
    private final Map<String, String> aktifUyariHaritasi = new HashMap<>();

    // 4 kabin ve her kabinde 10 raf slotunu gosteren 2 boyutlu dizi
    private final Sunucu[][] kabinMatrisi = new Sunucu[KABIN_SAYISI][SLOT_SAYISI];

    // Disaridan new ile yeni depo olusturulmasin diye yapiciyi private yaptik
    private VeriMerkeziDeposu() {
    }

    // Singleton depo nesnesine ulasmak icin kullanilan static metot
    public static VeriMerkeziDeposu getInstance() {
        return INSTANCE;
    }

    // Kabin harf dizisinin kopyasini dondurur (disaridan dizi degistirilmesin diye clone kullandik)
    public static char[] kabinKodlariniGetir() {
        return KABIN_KODLARI.clone();
    }

    // 'A', 'B', 'C', 'D' harflerini 2 boyutlu dizide kullanmak icin 0, 1, 2, 3 satir indeksine cevirir
    private int kabinSatirIndeksiBul(char kabinKodu) {
        char buyukHarf = Character.toUpperCase(kabinKodu);
        int baslangicKodu = 'A'; // char degeri otomatik int'e donusuyor (implicit)
        int satirIndeksi = (int) buyukHarf - baslangicKodu; // acik tip donusumu (explicit)
        if (satirIndeksi < 0 || satirIndeksi >= KABIN_SAYISI) {
            throw new GecersizSunucuVerisiException(
                    "kabinKodu",
                    "Gecersiz kabin kodu: " + kabinKodu + ". Sadece A, B, C veya D kullanilabilir."
            );
        }
        return satirIndeksi;
    }

    // Slot numarasinin 0-9 arasinda oldugunu kontrol edip sutun indeksi olarak dondurur
    private int slotIndeksiDogrula(byte slotNo) {
        int slotIndeksi = slotNo; // byte -> int otomatik tip donusumu
        if (slotIndeksi < 0 || slotIndeksi >= SLOT_SAYISI) {
            throw new GecersizSunucuVerisiException(
                    "kabinSlotNo",
                    "Gecersiz kabin slot numarasi: " + slotNo + ". 0 ile "
                            + Sunucu.MAKS_SLOT_INDEKSI + " arasinda olmalidir."
            );
        }
        return slotIndeksi;
    }

    // Girilen IP adresi sistemdeki herhangi bir sunucuda kayitli mi diye kontrol eder
    public synchronized boolean ipKullanimdaMi(String ipAdresi) {
        if (ipAdresi == null || ipAdresi.trim().isEmpty()) {
            return false;
        }
        String arananIp = ipAdresi.trim();
        for (Sunucu sunucu : sunucuListesi) {
            if (sunucu.getIpAdresi() != null && sunucu.getIpAdresi().equalsIgnoreCase(arananIp)) {
                return true;
            }
        }
        return false;
    }

    // Guncelleme yaparken kendi IP'si haric baska bir sunucuda ayni IP var mi diye bakar
    public synchronized boolean baskaSunucudaIpVarMi(String ipAdresi, String haricSunucuId) {
        if (ipAdresi == null || ipAdresi.trim().isEmpty()) {
            return false;
        }
        String arananIp = ipAdresi.trim();
        String haricId = (haricSunucuId != null) ? haricSunucuId.trim() : "";
        for (Sunucu sunucu : sunucuListesi) {
            // Kendi sunucumuza denk gelirsek continue ile o adimi atliyoruz
            if (sunucu.getSunucuId().equalsIgnoreCase(haricId)) {
                continue;
            }
            if (sunucu.getIpAdresi() != null && sunucu.getIpAdresi().equalsIgnoreCase(arananIp)) {
                return true;
            }
        }
        return false;
    }

    // Verilen kabin ve slotta baska bir sunucu takili mi kontrol eder
    public synchronized boolean kabinSlotuDoluMu(char kabinKodu, byte slotNo) {
        int satir = kabinSatirIndeksiBul(kabinKodu);
        int slot = slotIndeksiDogrula(slotNo);
        return kabinMatrisi[satir][slot] != null;
    }

    // Belirtilen kabin ve slotta duran sunucuyu getirir (bossa null doner)
    public synchronized Sunucu kabinSlotundakiSunucuyuGetir(char kabinKodu, byte slotNo) {
        int satir = kabinSatirIndeksiBul(kabinKodu);
        int slot = slotIndeksiDogrula(slotNo);
        return kabinMatrisi[satir][slot];
    }

    // ID, IP ve kabin slotu cakismasi yoksa sunucuyu tum listelere ve kabin matrisine ekler
    public synchronized void sunucuEkle(Sunucu sunucu) {
        if (sunucu == null) {
            throw new GecersizSunucuVerisiException("sunucu", "Eklenecek sunucu nesnesi null olamaz.");
        }
        if (benzersizSunucuKumesi.contains(sunucu)
                || sunucuIndeksHaritasi.containsKey(sunucu.getSunucuId())) {
            throw new GecersizSunucuVerisiException(
                    "sunucuId",
                    "Bu ID ile kayitli bir sunucu zaten mevcut: " + sunucu.getSunucuId()
            );
        }
        if (ipKullanimdaMi(sunucu.getIpAdresi())) {
            throw new GecersizSunucuVerisiException(
                    "ipAdresi",
                    "Bu IP adresi baska bir sunucu tarafindan kullaniliyor: " + sunucu.getIpAdresi()
            );
        }

        int satir = kabinSatirIndeksiBul(sunucu.getKabinKodu());
        int slot = slotIndeksiDogrula(sunucu.getKabinSlotNo());
        if (kabinMatrisi[satir][slot] != null) {
            throw new GecersizSunucuVerisiException(
                    "kabinSlotNo",
                    "Secilen kabin slotu zaten dolu: " + sunucu.getTamKabinAdresi()
            );
        }

        // Tum kontroller gectiyse sunucuyu ilgili koleksiyonlara ve matrise yerlestiriyoruz
        sunucuListesi.add(sunucu);
        benzersizSunucuKumesi.add(sunucu);
        sunucuIndeksHaritasi.put(sunucu.getSunucuId(), sunucu);
        izlenenVarliklar.add(sunucu);
        kabinMatrisi[satir][slot] = sunucu;
        bakimGecmisiMap.putIfAbsent(sunucu.getSunucuId(), new ArrayList<>());
    }

    // ID numarasina gore Map uzerinden sunucuyu arar, bulamazsa SunucuBulunamadiException firlatir
    public synchronized Sunucu sunucuBul(String sunucuId) throws SunucuBulunamadiException {
        if (sunucuId == null || sunucuId.trim().isEmpty()) {
            throw new SunucuBulunamadiException(String.valueOf(sunucuId), "Sunucu Arama");
        }
        String arananId = sunucuId.trim().toUpperCase(Locale.ROOT);
        Sunucu bulunan = sunucuIndeksHaritasi.get(arananId);
        if (bulunan == null) {
            throw new SunucuBulunamadiException(arananId, "Sunucu Arama");
        }
        return bulunan;
    }

    // Sunucunun temel bilgilerini gunceller; yeni degerlerden biri hataliysa eski degerleri geri yukler
    public synchronized void sunucuGuncelle(String sunucuId, String yeniAd, String yeniIp,
            int yeniPort, int yeniRamGb) throws SunucuBulunamadiException {
        Sunucu mevcut = sunucuBul(sunucuId);
        if (baskaSunucudaIpVarMi(yeniIp, mevcut.getSunucuId())) {
            throw new GecersizSunucuVerisiException(
                    "ipAdresi",
                    "Yeni IP adresi baska bir sunucu tarafindan kullaniliyor: " + yeniIp
            );
        }

        // Yari yolda hata cikarsa nesne bozuk kalmasin diye eski bilgileri sakliyoruz
        String eskiAd = mevcut.getSunucuAdi();
        String eskiIp = mevcut.getIpAdresi();
        int eskiPort = mevcut.getPort();
        int eskiRamGb = mevcut.getRamGb();

        try {
            mevcut.setSunucuAdi(yeniAd);
            mevcut.setIpAdresi(yeniIp);
            mevcut.setPort(yeniPort);
            mevcut.setRamGb(yeniRamGb);
        } catch (GecersizSunucuVerisiException e) {
            mevcut.setSunucuAdi(eskiAd);
            mevcut.setIpAdresi(eskiIp);
            mevcut.setPort(eskiPort);
            mevcut.setRamGb(eskiRamGb);
            throw e;
        }
    }

    // Sunucuyu tum listelerden, kabin slotundan, bakim gecmisinden ve uyarilardan tamamen siler
    public synchronized void sunucuSil(String sunucuId) throws SunucuBulunamadiException {
        Sunucu silinecek = sunucuBul(sunucuId);
        String silinenId = silinecek.getSunucuId();

        sunucuListesi.remove(silinecek);
        benzersizSunucuKumesi.remove(silinecek);
        sunucuIndeksHaritasi.remove(silinenId);
        izlenenVarliklar.remove(silinecek);

        // Kabin matrisindeki yerini de null yaparak bosaltiyoruz
        int satir = kabinSatirIndeksiBul(silinecek.getKabinKodu());
        int slot = slotIndeksiDogrula(silinecek.getKabinSlotNo());
        kabinMatrisi[satir][slot] = null;

        bakimGecmisiMap.remove(silinenId);
        sunucuUyarisiKaldir(silinenId);

        // Izlenen varliklar listesindeki bu sunucuya ait ariza kayitlarini da Iterator ile temizliyoruz
        Iterator<Izlenebilir> it = izlenenVarliklar.iterator();
        while (it.hasNext()) {
            Izlenebilir varlik = it.next();
            if (varlik instanceof ArizaBakimi) {
                ArizaBakimi ariza = (ArizaBakimi) varlik;
                if (silinenId.equals(ariza.getSunucuId())) {
                    it.remove();
                }
            }
        }
    }

    // Tum sunucularin kopya bir listesini dondurur
    public synchronized List<Sunucu> tumSunuculariGetir() {
        return new ArrayList<>(sunucuListesi);
    }

    // Sunucunun bakim gecmisine yeni kayit ekler; kayit ArizaBakimi ise izlenenler listesine de dahil eder
    public synchronized void bakimKaydiEkle(BakimKaydi kayit) throws SunucuBulunamadiException {
        if (kayit == null) {
            throw new GecersizSunucuVerisiException("bakimKaydi", "Bakim kaydi nesnesi null olamaz.");
        }
        Sunucu hedef = sunucuBul(kayit.getSunucuId());
        String hedefId = hedef.getSunucuId();

        List<BakimKaydi> sunucuBakimlari = bakimGecmisiMap.get(hedefId);
        if (sunucuBakimlari == null) {
            sunucuBakimlari = new ArrayList<>();
            bakimGecmisiMap.put(hedefId, sunucuBakimlari);
        }
        sunucuBakimlari.add(kayit);

        if (kayit instanceof ArizaBakimi) {
            izlenenVarliklar.add((Izlenebilir) kayit);
        }
    }

    // Verilen kayit numarasina sahip ArizaBakimi nesnesini bulup dondurur
    public synchronized ArizaBakimi arizaKaydiBul(int kayitNo) {
        for (Izlenebilir varlik : izlenenVarliklar) {
            if (varlik instanceof ArizaBakimi) {
                ArizaBakimi ariza = (ArizaBakimi) varlik;
                if (ariza.getKayitNo() == kayitNo) {
                    return ariza;
                }
            }
        }
        return null;
    }

    // Sistemdeki tum ArizaBakimi kayitlarini ayri bir liste olarak toplar
    public synchronized List<ArizaBakimi> tumArizaKayitlariniGetir() {
        List<ArizaBakimi> arizalar = new ArrayList<>();
        for (Izlenebilir varlik : izlenenVarliklar) {
            if (varlik instanceof ArizaBakimi) {
                arizalar.add((ArizaBakimi) varlik);
            }
        }
        return arizalar;
    }

    // Tek bir sunucuya ait bakim kayitlarini kopya liste halinde dondurur
    public synchronized List<BakimKaydi> sunucuBakimKayitlariniGetir(String sunucuId)
            throws SunucuBulunamadiException {
        Sunucu mevcut = sunucuBul(sunucuId);
        List<BakimKaydi> kayitlar = bakimGecmisiMap.get(mevcut.getSunucuId());
        if (kayitlar == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(kayitlar);
    }

    // Tum sunucularin bakim gecmisini tutan haritanin kopyasini olusturup dondurur
    public synchronized Map<String, List<BakimKaydi>> tumBakimKayitlariniGetir() {
        Map<String, List<BakimKaydi>> kopyaHarita = new TreeMap<>();
        for (Map.Entry<String, List<BakimKaydi>> girdi : bakimGecmisiMap.entrySet()) {
            kopyaHarita.put(girdi.getKey(), new ArrayList<>(girdi.getValue()));
        }
        return kopyaHarita;
    }

    // Izlenen tum nesnelerin (Sunucu ve ArizaBakimi) kopya listesini verir
    public synchronized List<Izlenebilir> tumIzlenenVarliklariGetir() {
        return new ArrayList<>(izlenenVarliklar);
    }

    // 4x10 kabin matrisini dolasarak konsolda gosterilecek tablo metnini ve doluluk yuzdesini hazirlar
    public synchronized String kabinPlaniMetniOlustur() {
        StringBuilder sb = new StringBuilder();
        int toplamSlot = KABIN_SAYISI * SLOT_SAYISI;
        int doluSlotSayisi = 0;

        sb.append("====================================================================================================\n");
        sb.append("                            VERI MERKEZI KABIN YERLESIM PLANI (4 x 10)                              \n");
        sb.append("====================================================================================================\n");
        sb.append("Kabin  |");
        for (int s = 0; s < SLOT_SAYISI; s++) {
            sb.append(String.format(Locale.US, " Slot %-2d |", s));
        }
        sb.append("\n");
        sb.append("-------+---------+---------+---------+---------+---------+---------+---------+---------+---------+---------+\n");

        // Ic ice dongu ile her kabinin 0'dan 9'a kadar tum slotlarini geziyoruz
        for (int i = 0; i < KABIN_KODLARI.length; i++) {
            char kabinKodu = KABIN_KODLARI[i];
            sb.append(String.format(Locale.US, "  %-4s |", kabinKodu));
            for (int j = 0; j < SLOT_SAYISI; j++) {
                Sunucu sunucu = kabinMatrisi[i][j];
                if (sunucu == null) {
                    sb.append(" [ BOS ] |");
                } else {
                    doluSlotSayisi++;
                    String idMetni = sunucu.getSunucuId();
                    if (idMetni.length() > 7) {
                        idMetni = idMetni.substring(0, 7);
                    }
                    sb.append(String.format(Locale.US, "[%-7s]|", idMetni));
                }
            }
            String bolgeAdi = KABIN_BOLGE_ADLARI.get(kabinKodu);
            sb.append(" ").append(bolgeAdi != null ? bolgeAdi : "Tanimsiz Bolge").append("\n");
        }

        sb.append("-------+---------+---------+---------+---------+---------+---------+---------+---------+---------+---------+\n");
        double dolulukYuzdesi = ((double) doluSlotSayisi * 100.0) / (double) toplamSlot;
        sb.append(String.format(
                Locale.US,
                "Toplam Slot: %d | Dolu Slot: %d | Bos Slot: %d | Doluluk Orani: %%%.2f\n",
                toplamSlot,
                doluSlotSayisi,
                (toplamSlot - doluSlotSayisi),
                dolulukYuzdesi
        ));

        return sb.toString();
    }

    // Bir sunucu icin uyari kaydeder; ayni sunucunun zaten uyarisi varsa alt alta eklemek yerine gunceller
    public synchronized void arkaPlanUyarisiKaydetVeyaGuncelle(String sunucuId, String mesaj) {
        if (sunucuId == null || sunucuId.trim().isEmpty()
                || mesaj == null || mesaj.trim().isEmpty()) {
            return;
        }
        String anahtar = sunucuId.trim().toUpperCase(Locale.ROOT);
        String temizMesaj = mesaj.trim();

        // Zaten bu sunucuya ait aktif bir uyari varsa replace ve set ile icerigini yeniliyoruz
        if (aktifUyariHaritasi.containsKey(anahtar)) {
            aktifUyariHaritasi.replace(anahtar, temizMesaj);
            int indeks = uyariAnahtarSirasi.indexOf(anahtar);
            if (indeks >= 0 && indeks < arkaPlanUyarilari.size()) {
                arkaPlanUyarilari.set(indeks, temizMesaj);
            }
            return;
        }

        // Liste siniri dolduysa en eski uyariyi bastan siliyoruz
        while (arkaPlanUyarilari.size() >= MAKS_UYARI_SAYISI && !uyariAnahtarSirasi.isEmpty()) {
            String enEskiAnahtar = uyariAnahtarSirasi.remove(0);
            arkaPlanUyarilari.remove(0);
            aktifUyariHaritasi.remove(enEskiAnahtar);
        }

        uyariAnahtarSirasi.add(anahtar);
        arkaPlanUyarilari.add(temizMesaj);
        aktifUyariHaritasi.put(anahtar, temizMesaj);
    }

    // Belirli bir sunucuya bagli olmayan genel bir uyari mesajini listeye ekler
    public synchronized void arkaPlanUyarisiEkle(String mesaj) {
        if (mesaj == null || mesaj.trim().isEmpty()) {
            return;
        }
        String genelAnahtar = "GENEL-" + (arkaPlanUyarilari.size() + 1);
        arkaPlanUyarisiKaydetVeyaGuncelle(genelAnahtar, mesaj);
    }

    // Bakimi yapilan veya silinen sunucunun aktif uyarisini listeden cikarir
    public synchronized void sunucuUyarisiKaldir(String sunucuId) {
        if (sunucuId == null || sunucuId.trim().isEmpty()) {
            return;
        }
        String anahtar = sunucuId.trim().toUpperCase(Locale.ROOT);
        if (aktifUyariHaritasi.remove(anahtar) != null) {
            int indeks = uyariAnahtarSirasi.indexOf(anahtar);
            if (indeks >= 0) {
                uyariAnahtarSirasi.remove(indeks);
                if (indeks < arkaPlanUyarilari.size()) {
                    arkaPlanUyarilari.remove(indeks);
                }
            }
        }
    }

    // Son taramada artik sorunlu olmayan sunucularin eski uyarilarini temizler (sadece ayni paketten erisilir)
    synchronized void cozulenSunucuUyarilariniTemizle(Set<String> aktifUyariIdleri) {
        List<String> mevcutAnahtarlar = new ArrayList<>(uyariAnahtarSirasi);
        for (String anahtar : mevcutAnahtarlar) {
            if (!anahtar.startsWith("GENEL-")
                    && (aktifUyariIdleri == null || !aktifUyariIdleri.contains(anahtar))) {
                sunucuUyarisiKaldir(anahtar);
            }
        }
    }

    // Arka planda biriken uyari mesajlarinin kopya listesini dondurur
    public synchronized List<String> arkaPlanUyarilariniGetir() {
        return new ArrayList<>(arkaPlanUyarilari);
    }

    // Su an aktif kac tane arka plan uyarisi oldugunu verir
    public synchronized int okunmamisUyariSayisi() {
        return arkaPlanUyarilari.size();
    }

    // Tum arka plan uyari listesini ve yardimci haritalari sifirlar
    public synchronized void arkaPlanUyarilariniTemizle() {
        arkaPlanUyarilari.clear();
        uyariAnahtarSirasi.clear();
        aktifUyariHaritasi.clear();
    }

    // Sadece ayni paketteki BakimUyariThread kullansin diye paket-ici (default) biraktigimiz metot
    synchronized List<Sunucu> bakimZamaniGelenSunuculariBul() {
        List<Sunucu> uyariListesi = new ArrayList<>();
        for (Sunucu sunucu : sunucuListesi) {
            if (sunucu.bakimGerekliMi() || sunucu.kritikDurumdaMi()) {
                uyariListesi.add(sunucu);
            }
        }
        return uyariListesi;
    }
}
