package model;

import exception.GecersizSunucuVerisiException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Objects;

/*
 * Veri merkezindeki tum sunucu turleri icin ortak alanlari, dogrulamalari ve davranislari
 * barindiran soyut ust sinif (1. Kalitim Hiyerarsisi Koku)
 */
public abstract class Sunucu implements Izlenebilir, BakimYapilabilir, Comparable<Sunucu> {

    // Gecerli minimum ve maximum degerler
    public static final int MIN_PORT = 1;
    public static final int MAKS_PORT = 65535;
    public static final short MIN_CPU_CEKIRDEK = 1;
    public static final short MAKS_CPU_CEKIRDEK = 512;
    public static final int MIN_RAM_GB = 1;
    public static final int MAKS_RAM_GB = 4096;
    public static final double MIN_SAATLIK_MALIYET = 0.01;
    public static final double MAKS_SAATLIK_MALIYET = 10000.0;
    public static final byte MAKS_SLOT_INDEKSI = 9;
    // Yeni eklenen sunucular icin varsayilan calisma durumu.
    public static final String VARSAYILAN_DURUM = "AKTIF";
    // Yeni eklenen sunucular icin varsayilan islemci mimarisi.
    public static final String VARSAYILAN_MIMARI = "x86_64";

    // Otomatik sunucu kimligi uretimi icin ortak sayac
    private static int sonIdSayaci = 100;
    //Tum sunucular uzerinde islenen toplam istek sayaci
    private static long toplamIslenenIstekSayisi = 0L;

    private final String sunucuId;
    private String sunucuAdi;
    private String ipAdresi;
    private int port;
    private short cpuCekirdekSayisi;
    private int ramGb;
    private long calismaSuresiSaniye;
    private float cpuYukYuzdesi;
    private double saatlikEnerjiMaliyeti;
    private char kabinKodu;
    private byte kabinSlotNo;
    private boolean yedekliGucKaynagi;
    private String durum;
    private LocalDate sonBakimTarihi;
    private LocalDate sonrakiBakimTarihi;
    private DonanimProfili donanimProfili;

    /*
     * Sunucunun fiziksel donanim kapasitesini ozetleyen uye ic sinif
     * Dis sinifin private alanlarina dogrudan eriserek donanim ozeti uretir
     */
    public final class DonanimProfili {
        private final String mimariTipi;

        //Belirtilen islemci mimarisi ile donanim profili olusturur.

        public DonanimProfili(String mimariTipi) {
            String temiz = (mimariTipi == null) ? "" : mimariTipi.trim().replace(";", ",");
            this.mimariTipi = temiz.isEmpty() ? VARSAYILAN_MIMARI : temiz;
        }

        // Sunucunun islemci mimarisi tipini dondurur.

        public String getMimariTipi() {
            return mimariTipi;
        }

        // Ust sinifin private alanlarina dogrudan eriserek donanim ozeti uretir.

        public String donanimOzetiGetir() {
            String gucTipi = yedekliGucKaynagi ? "Cift Yedekli PSU" : "Tekli PSU";
            return mimariTipi + " | " + cpuCekirdekSayisi + " Cekirdek | " + ramGb + " GB RAM | " + gucTipi;
        }
    }

    /*
     * Dosyadan okuma ve tam parametreli olusturma icin ana yapici
     * final sunucuId alani yalnizca bu yapicida atanir.
     */
    public Sunucu(String sunucuId, String sunucuAdi, String ipAdresi, int port,
                  short cpuCekirdekSayisi, int ramGb, long calismaSuresiSaniye,
                  float cpuYukYuzdesi, double saatlikEnerjiMaliyeti,
                  char kabinKodu, byte kabinSlotNo, boolean yedekliGucKaynagi,
                  String durum, LocalDate sonBakimTarihi, LocalDate sonrakiBakimTarihi) {
        if (sunucuId == null || sunucuId.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("sunucuId", "Sunucu kimligi bos olamaz.");
        }
        this.sunucuId = sunucuId.trim().toUpperCase(Locale.ROOT);
        sayaciSenkronizeEt(idNumarasiCozumle(this.sunucuId));

        setSunucuAdi(sunucuAdi);
        setIpAdresi(ipAdresi);
        setPort(port);
        setCpuCekirdekSayisi(cpuCekirdekSayisi);
        setRamGb(ramGb);
        setCalismaSuresiSaniye(calismaSuresiSaniye);
        setCpuYukYuzdesi(cpuYukYuzdesi);
        setSaatlikEnerjiMaliyeti(saatlikEnerjiMaliyeti);
        setKabinKodu(kabinKodu);
        setKabinSlotNo(kabinSlotNo);
        setYedekliGucKaynagi(yedekliGucKaynagi);
        durumGuncelle(durum);
        setSonBakimTarihi(sonBakimTarihi != null ? sonBakimTarihi : LocalDate.now());
        setSonrakiBakimTarihi(sonrakiBakimTarihi != null
                ? sonrakiBakimTarihi
                : this.sonBakimTarihi.plusDays(VARSAYILAN_BAKIM_PERIYODU_GUN));
    }

    /*
     * Alt siniflarin kendi standart bakim periyotlarini yapici zincirinde super()
     * dogrudan iletebilmesini saglayan protected overloaded yapici
     */
    protected Sunucu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                     int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                     byte kabinSlotNo, boolean yedekliGucKaynagi, int baslangicBakimPeriyoduGun) {
        this(yeniIdUret(), sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                0L, 10.0f, saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo,
                yedekliGucKaynagi, VARSAYILAN_DURUM, LocalDate.now(),
                LocalDate.now().plusDays(baslangicBakimPeriyoduGun));
    }

    /*
     * Menuden yeni sunucu eklerken kullanilan overloaded yapici
     * Otomatik ID ve varsayilan baslangic degerleri ile this() uzerinden ana yapiciyi cagirir.
     */
    public Sunucu(String sunucuAdi, String ipAdresi, int port, short cpuCekirdekSayisi,
                  int ramGb, double saatlikEnerjiMaliyeti, char kabinKodu,
                  byte kabinSlotNo, boolean yedekliGucKaynagi) {
        this(sunucuAdi, ipAdresi, port, cpuCekirdekSayisi, ramGb,
                saatlikEnerjiMaliyeti, kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                VARSAYILAN_BAKIM_PERIYODU_GUN);
    }

    // Hizli test ve varsayilan kabin atamasi icin 3. overloaded yapici

    public Sunucu(String sunucuAdi, String ipAdresi, int port, int ramGb) {
        this(sunucuAdi, ipAdresi, port, (short) 8, ramGb, 3.50, 'A', (byte) 0, true);
    }

    // Siradaki benzersiz sunucu kimligini uretir

    public static synchronized String yeniIdUret() {
        sonIdSayaci++;
        return "SRV-" + sonIdSayaci;
    }

    // Dosyadan kayit yuklendiginde otomatik ID sayacinin cakismamasi icin sayaci gunceller.

    public static synchronized void sayaciSenkronizeEt(int okunanNo) {
        if (okunanNo > sonIdSayaci) {
            sonIdSayaci = okunanNo;
        }
    }

    //SRV-105 bicimindeki kimlikten sayisal kismi cikarir.

    public static int idNumarasiCozumle(String id) {
        if (id == null) {
            return 0;
        }
        String temiz = id.trim().toUpperCase(Locale.ROOT);
        int tireIndeksi = temiz.indexOf('-');
        String sayiKismi = (tireIndeksi >= 0) ? temiz.substring(tireIndeksi + 1) : temiz;
        try {
            return Integer.parseInt(sayiKismi);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /*
     * Verilen metnin 4 oktetli gecerli bir IPv4 adresi olup olmadigini denetler.
     * Hem model katmanindaki setter icinde hem de kullanici arayuzu on dogrulamasinda ortak kullanilir.
     */
    public static boolean ipAdresiGecerliMi(String ipAdresi) {
        if (ipAdresi == null || ipAdresi.trim().isEmpty()) {
            return false;
        }
        String[] oktetler = ipAdresi.trim().split("\\.", -1);
        if (oktetler.length != 4) {
            return false;
        }
        for (String oktet : oktetler) {
            if (oktet.isEmpty()) {
                return false;
            }
            try {
                int deger = Integer.parseInt(oktet);
                if (deger < 0 || deger > 255) {
                    return false;
                }
            } catch (NumberFormatException e) {
                return false;
            }
        }
        return true;
    }

    /*
     * Kayan nokta aritmetiginde olusan yuvarlama artiklarini onlemek icin
     * CPU yuk degerini iki ondalik basamaga yuvarlar.
     */
    private static float cpuYukuYuvarla(float deger) {
        return Math.round(deger * 100.0f) / 100.0f;
    }

    //En son uretilen veya senkronize edilen sunucu ID sayac degerini dondurur.

    public static synchronized int getSonIdSayaci() {
        return sonIdSayaci;
    }

    // Sistem basladigindan beri tum sunucular uzerinde islenen toplam istek sayisini dondurur.

    public static synchronized long getToplamIslenenIstekSayisi() {
        return toplamIslenenIstekSayisi;
    }

    /*
     * Farkli Sunucu nesneleri paralel thread'lerde ayni anda istek islediginde
     * static sayacin yarisa girmemesi icin sinif kilidi Sunucu.class
     * altinda atomik artis saglar.
     */
    private static synchronized void toplamIstekSayaciniArtir() {
        toplamIslenenIstekSayisi++;
    }

    // Alt sinifin kendi kaynak ve is yuku parametrelerine gore performans puanini hesaplar.

    public abstract double performansPuaniHesapla();

    // Sunucunun sistemdeki teknik rolunu aciklayan kisa metni dondurur.

    public abstract String sunucuRoluGetir();

    // Alt siniflarin maliyet/performans hesaplarinda kullanabildigi temel gunluk enerji maliyeti.

    protected double temelGunlukMaliyetHesapla() {
        double bazMaliyet = saatlikEnerjiMaliyeti * 24.0;
        return yedekliGucKaynagi ? bazMaliyet * 1.15 : bazMaliyet;
    }

    /*
     * Fiziksel veri merkezi kabin ve raf adresini standart formatta dondurur.
     * Alt siniflarin fiziksel adresleme formatini bozmamasi icin final tanimlanmistir
     */
    public final String getTamKabinAdresi() {
        String slotMetni = (kabinSlotNo < 10) ? ("0" + kabinSlotNo) : Byte.toString(kabinSlotNo);
        return kabinKodu + "-" + slotMetni;
    }

    /*
     * Es zamanli yuk simulasyonunda birden fazla thread ayni sunucuya istek gonderdiginde
     * veri tutarliligini koruyarak CPU yukunu ve calisma suresini gunceller
     */
    public synchronized void istekIsle(float ekCpuYuku, long ekSureSaniye) {
        if (ekCpuYuku > 0.0f) {
            float yeniYuk = this.cpuYukYuzdesi + ekCpuYuku;
            float sinirliYuk = (yeniYuk > 100.0f) ? 100.0f : yeniYuk;
            this.cpuYukYuzdesi = cpuYukuYuvarla(sinirliYuk);
        }
        if (ekSureSaniye > 0L) {
            this.calismaSuresiSaniye += ekSureSaniye;
        }
        toplamIstekSayaciniArtir();
    }

    //Varsayilan 1 saniyelik islem suresi ile istek isleyen overloaded metot

    public synchronized void istekIsle(float ekCpuYuku) {
        istekIsle(ekCpuYuku, 1L);
    }

    /*
     * Toplam calisma saniyesini gun, saat, dakika ve saniyeye bolerek okunabilir metin uretir.
     * Aritmetik operatorlerin tamamin ve tip donusumlerini anlamli bicimde kullanir.
     */
    public String calismaSuresiFormatla() {
        long gun = calismaSuresiSaniye / 86400L;
        long kalan = calismaSuresiSaniye % 86400L;
        int saat = (int) (kalan / 3600L);
        int dakika = (int) ((kalan % 3600L) / 60L);
        int saniye = (int) (kalan % 60L);
        return gun + "g " + saat + "s " + dakika + "dk " + saniye + "sn";
    }

    // Sunucunun temel kimlik, ag, durum, CPU ve kabin bilgilerini tek satirda gosterir.

    @Override
    public synchronized String durumGoster() {
        return String.format(Locale.US, "%s (%s) [%s:%d] | Durum: %s | CPU: %%%.1f | Kabin: %s",
                sunucuId, sunucuAdi, ipAdresi, port, durum, cpuYukYuzdesi, getTamKabinAdresi());
    }

    //Sunucunun calisma durumunu dogrulayarak gunceller.

    @Override
    public final synchronized void durumGuncelle(String yeniDurum) {
        if (!Izlenebilir.durumMetniGecerliMi(yeniDurum)) {
            throw new GecersizSunucuVerisiException("durum", "Sunucu durumu bos olamaz.");
        }
        String norm = yeniDurum.trim().toUpperCase(Locale.ROOT);
        if (!norm.equals("AKTIF") && !norm.equals("PASIF")
                && !norm.equals("ARIZALI") && !norm.equals("BAKIMDA")) {
            throw new GecersizSunucuVerisiException("durum",
                    "Gecersiz durum: " + yeniDurum + " (AKTIF, PASIF, ARIZALI veya BAKIMDA olmalidir).");
        }
        this.durum = norm;
    }

    // Sunucunun arizali, yuksek CPU yukunde veya bakim suresi gecmis olup olmadigini denetler.

    @Override
    public synchronized boolean kritikDurumdaMi() {
        return "ARIZALI".equals(this.durum) || this.cpuYukYuzdesi >= 90.0f || bakimGerekliMi();
    }

    /*
     * Sunucuya bakim uygular ve alt sinifin polimorfik sonrakiBakimTarihiHesapla()
     * metodunu kullanarak bir sonraki planli bakim tarihini belirler.
     */
    @Override
    public synchronized void bakimYap(String aciklama) {
        if (aciklama == null || aciklama.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("aciklama", "Bakim aciklamasi bos olamaz.");
        }
        this.sonBakimTarihi = LocalDate.now();
        this.sonrakiBakimTarihi = sonrakiBakimTarihiHesapla();
        bakimSonrasiDurumIyilestir();
    }

    /*
     * Belirtilen ozel periyot gun sayisina gore bakim uygulayan overloaded metot
     * Periyot 0 veya negatif verilirse sunucu turunun polimorfik bakim periyodu kullanilir.
     */
    public synchronized void bakimYap(String aciklama, int periyotGun) {
        if (aciklama == null || aciklama.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("aciklama", "Bakim aciklamasi bos olamaz.");
        }
        this.sonBakimTarihi = LocalDate.now();
        this.sonrakiBakimTarihi = (periyotGun <= 0)
                ? sonrakiBakimTarihiHesapla()
                : this.sonBakimTarihi.plusDays(periyotGun);
        bakimSonrasiDurumIyilestir();
    }

    // Bakim tamamlandiginda sunucuyu tekrar aktif duruma ceker ve birikmis CPU yukunu dengeler.

    private void bakimSonrasiDurumIyilestir() {
        if ("ARIZALI".equals(this.durum) || "BAKIMDA".equals(this.durum)) {
            this.durum = "AKTIF";
        }
        if (this.cpuYukYuzdesi > 25.0f) {
            this.cpuYukYuzdesi = 25.0f;
        }
    }

    // Sunucunun arizali olup olmadigini veya planli bakim tarihinin gelip gelmedigini kontrol eder.

    @Override
    public synchronized boolean bakimGerekliMi() {
        LocalDate bugun = LocalDate.now();
        return "ARIZALI".equals(this.durum)
                || (sonrakiBakimTarihi != null && !sonrakiBakimTarihi.isAfter(bugun));
    }

    /*
     * Sunucunun son bakim tarihine varsayilan bakim periyodunu ekleyerek
     * sonraki planli bakim tarihini hesaplar. Alt siniflar kendi kritikligine gore override eder.
     */
    @Override
    public LocalDate sonrakiBakimTarihiHesapla() {
        LocalDate bazTarih = (sonBakimTarihi != null) ? sonBakimTarihi : LocalDate.now();
        return bazTarih.plusDays(VARSAYILAN_BAKIM_PERIYODU_GUN);
    }

    /*
     * Sunucunun 15 ortak alanini ';' ayraciyla birlestirir.
     * Alt siniflar bu metodu super.dosyaSatiriUret() ile cagirip basina tur etiketini ve
     * sonuna kendi alanlarini ekleyerek polimorfik dosya kaydi uretir
     */
    public String dosyaSatiriUret() {
        return String.join(";",
                sunucuId,
                sunucuAdi.replace(";", ","),
                ipAdresi,
                Integer.toString(port),
                Short.toString(cpuCekirdekSayisi),
                Integer.toString(ramGb),
                Long.toString(calismaSuresiSaniye),
                String.format(Locale.US, "%.1f", cpuYukYuzdesi),
                String.format(Locale.US, "%.2f", saatlikEnerjiMaliyeti),
                Character.toString(kabinKodu),
                Byte.toString(kabinSlotNo),
                Boolean.toString(yedekliGucKaynagi),
                durum,
                sonBakimTarihi.toString(),
                sonrakiBakimTarihi.toString()
        );
    }

    // Sunuculari sayisal ID sirasina gore dogal siralar

    @Override
    public int compareTo(Sunucu diger) {
        if (diger == null) {
            return 1;
        }
        int buNo = idNumarasiCozumle(this.sunucuId);
        int digerNo = idNumarasiCozumle(diger.sunucuId);
        if (buNo != digerNo) {
            return Integer.compare(buNo, digerNo);
        }
        return this.sunucuId.compareTo(diger.sunucuId);
    }

    //Degismez final code sunucuId alanina gore esitlik kontrolu yapar

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Sunucu)) {
            return false;
        }
        Sunucu diger = (Sunucu) o;
        return Objects.equals(this.sunucuId, diger.sunucuId);
    }

    // Degismez finalsunucuId uzerinden karma kodu uretir

    @Override
    public int hashCode() {
        return Objects.hash(this.sunucuId);
    }

    // Sunucunun temel alanlarini okunabilir metin olarak dondurur.

    @Override
    public String toString() {
        return String.format(Locale.US,
                "[%s] %s | Rol: %s | IP: %s:%d | RAM: %dGB | CPU: %%%.1f | Durum: %s | Sonraki Bakim: %s",
                sunucuId, sunucuAdi, sunucuRoluGetir(), ipAdresi, port,
                ramGb, cpuYukYuzdesi, durum, sonrakiBakimTarihi);
    }

    //Benzersiz ve degismez sunucu kimligini dondurur.

    public final String getSunucuId() {
        return sunucuId;
    }

    //Sunucu adini dondurur.

    public final String getSunucuAdi() {
        return sunucuAdi;
    }

    // Sunucu adini en az 2 karakter kuralina gore dogrulayarak gunceller.

    public final void setSunucuAdi(String sunucuAdi) {
        if (sunucuAdi == null || sunucuAdi.trim().length() < 2) {
            throw new GecersizSunucuVerisiException("sunucuAdi", "Sunucu adi en az 2 karakter olmalidir.");
        }
        this.sunucuAdi = sunucuAdi.trim();
    }

    // Sunucunun IPv4 adresini dondurur.

    public final String getIpAdresi() {
        return ipAdresi;
    }

    //Sunucunun IPv4 adresini 4 oktet  kuralina gore dogrulayarak gunceller.

    public final void setIpAdresi(String ipAdresi) {
        if (ipAdresi == null || ipAdresi.trim().isEmpty()) {
            throw new GecersizSunucuVerisiException("ipAdresi", "IP adresi bos olamaz.");
        }
        String temizIp = ipAdresi.trim();
        if (!ipAdresiGecerliMi(temizIp)) {
            throw new GecersizSunucuVerisiException("ipAdresi",
                    "Gecersiz IPv4 adresi (4 oktet, 0-255 araliginda olmalidir): " + temizIp);
        }
        this.ipAdresi = temizIp;
    }

    // Ag port numarasini dondurur.

    public final int getPort() {
        return port;
    }

    //Ag port numarasini gecerli aralikta  dogrulayarak atar.

    public final void setPort(int port) {
        if (port < MIN_PORT || port > MAKS_PORT) {
            throw new GecersizSunucuVerisiException("port",
                    "Port numarasi " + MIN_PORT + "-" + MAKS_PORT + " araliginda olmalidir. Girilen: " + port);
        }
        this.port = port;
    }

    // CPU cekirdek sayisini dondurur.

    public final short getCpuCekirdekSayisi() {
        return cpuCekirdekSayisi;
    }

    //CPU cekirdek sayisini dogrulayarak atar.

    public final void setCpuCekirdekSayisi(short cpuCekirdekSayisi) {
        if (cpuCekirdekSayisi < MIN_CPU_CEKIRDEK || cpuCekirdekSayisi > MAKS_CPU_CEKIRDEK) {
            throw new GecersizSunucuVerisiException("cpuCekirdekSayisi",
                    "CPU cekirdek sayisi " + MIN_CPU_CEKIRDEK + "-" + MAKS_CPU_CEKIRDEK + " araliginda olmalidir.");
        }
        this.cpuCekirdekSayisi = cpuCekirdekSayisi;
    }

    //RAM kapasitesini  dondurur.

    public final int getRamGb() {
        return ramGb;
    }

    // RAM kapasitesini  dogrulayarak atar.

    public final void setRamGb(int ramGb) {
        if (ramGb < MIN_RAM_GB || ramGb > MAKS_RAM_GB) {
            throw new GecersizSunucuVerisiException("ramGb",
                    "RAM kapasitesi " + MIN_RAM_GB + "-" + MAKS_RAM_GB + " GB araliginda olmalidir. Girilen: " + ramGb);
        }
        this.ramGb = ramGb;
    }

    // Toplam calisma suresini  dondurur.

    public final synchronized long getCalismaSuresiSaniye() {
        return calismaSuresiSaniye;
    }

    // Toplam calisma suresini negatif olmama kuralina gore gunceller.

    public final synchronized void setCalismaSuresiSaniye(long calismaSuresiSaniye) {
        if (calismaSuresiSaniye < 0L) {
            throw new GecersizSunucuVerisiException("calismaSuresiSaniye", "Calisma suresi negatif olamaz.");
        }
        this.calismaSuresiSaniye = calismaSuresiSaniye;
    }

    //Anlik CPU yuk yuzdesini dondurur.

    public final synchronized float getCpuYukYuzdesi() {
        return cpuYukYuzdesi;
    }

    //Anlik CPU yuk yuzdesini  dogrulayip yuvarlayarak atar.

    public final synchronized void setCpuYukYuzdesi(float cpuYukYuzdesi) {
        if (cpuYukYuzdesi < 0.0f || cpuYukYuzdesi > 100.0f) {
            throw new GecersizSunucuVerisiException("cpuYukYuzdesi",
                    "CPU yuku 0.0 ile 100.0 arasinda olmalidir. Girilen: " + cpuYukYuzdesi);
        }
        this.cpuYukYuzdesi = cpuYukuYuvarla(cpuYukYuzdesi);
    }

    //Saatlik enerji maliyetini dondurur.

    public final double getSaatlikEnerjiMaliyeti() {
        return saatlikEnerjiMaliyeti;
    }

    // Saatlik enerji maliyetini gecerli aralikta dogrulayarak atar.

    public final void setSaatlikEnerjiMaliyeti(double saatlikEnerjiMaliyeti) {
        if (saatlikEnerjiMaliyeti < 0.0 || saatlikEnerjiMaliyeti > MAKS_SAATLIK_MALIYET) {
            throw new GecersizSunucuVerisiException("saatlikEnerjiMaliyeti",
                    "Enerji maliyeti 0.0-" + MAKS_SAATLIK_MALIYET + " TL araliginda olmalidir.");
        }
        this.saatlikEnerjiMaliyeti = saatlikEnerjiMaliyeti;
    }

    // Fiziksel kabin harf kodunu dondurur.

    public final char getKabinKodu() {
        return kabinKodu;
    }

    // Fiziksel kabin harf kodunu  dogrulayarak atar.

    public final void setKabinKodu(char kabinKodu) {
        char buyukHarf = Character.toUpperCase(kabinKodu);
        if (buyukHarf < 'A' || buyukHarf > 'D') {
            throw new GecersizSunucuVerisiException("kabinKodu",
                    "Kabin kodu A, B, C veya D olmalidir. Girilen: " + kabinKodu);
        }
        this.kabinKodu = buyukHarf;
    }

    // Kabin icindeki raf slot numarasini  dondurur.

    public final byte getKabinSlotNo() {
        return kabinSlotNo;
    }

    // Kabin icindeki raf slot numarasini  dogrulayarak atar.

    public final void setKabinSlotNo(byte kabinSlotNo) {
        if (kabinSlotNo < 0 || kabinSlotNo > MAKS_SLOT_INDEKSI) {
            throw new GecersizSunucuVerisiException("kabinSlotNo",
                    "Kabin slot numarasi 0-" + MAKS_SLOT_INDEKSI + " araliginda olmalidir.");
        }
        this.kabinSlotNo = kabinSlotNo;
    }

    // Yedekli guc kaynagi bulunup bulunmadigini dondurur.

    public final boolean isYedekliGucKaynagi() {
        return yedekliGucKaynagi;
    }

    // Yedekli guc kaynagi durumunu gunceller.

    public final void setYedekliGucKaynagi(boolean yedekliGucKaynagi) {
        this.yedekliGucKaynagi = yedekliGucKaynagi;
    }

    // Sunucunun anlik calisma durumunu dondurur.

    public final synchronized String getDurum() {
        return durum;
    }

    // Sunucunun calisma durumunu durumGuncelle(String) kurallariyla atar.

    public final synchronized void setDurum(String durum) {
        durumGuncelle(durum);
    }

    // En son yapilan bakim tarihini dondurur.

    public final LocalDate getSonBakimTarihi() {
        return sonBakimTarihi;
    }

    // Son bakim tarihini null olmama kuralina gore gunceller.

    public final void setSonBakimTarihi(LocalDate sonBakimTarihi) {
        if (sonBakimTarihi == null) {
            throw new GecersizSunucuVerisiException("sonBakimTarihi", "Son bakim tarihi null olamaz.");
        }
        this.sonBakimTarihi = sonBakimTarihi;
    }

    // Planlanan bir sonraki bakim tarihini dondurur.

    public final LocalDate getSonrakiBakimTarihi() {
        return sonrakiBakimTarihi;
    }

    // Planlanan bir sonraki bakim tarihini null olmama kuralina gore gunceller.

    public final void setSonrakiBakimTarihi(LocalDate sonrakiBakimTarihi) {
        if (sonrakiBakimTarihi == null) {
            throw new GecersizSunucuVerisiException("sonrakiBakimTarihi", "Sonraki bakim tarihi null olamaz.");
        }
        this.sonrakiBakimTarihi = sonrakiBakimTarihi;
    }

    // Sunucunun donanim profilini dondurur; henuz atanmamissa varsayilan mimari ile olusturur.

    public final DonanimProfili getDonanimProfili() {
        if (this.donanimProfili == null) {
            this.donanimProfili = new DonanimProfili(VARSAYILAN_MIMARI);
        }
        return this.donanimProfili;
    }

    //Sunucunun donanim profilini gunceller.

    public final void setDonanimProfili(DonanimProfili donanimProfili) {
        if (donanimProfili == null) {
            throw new GecersizSunucuVerisiException("donanimProfili", "Donanim profili null olamaz.");
        }
        this.donanimProfili = donanimProfili;
    }
}
