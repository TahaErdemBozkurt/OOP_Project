package app;

import exception.GecersizSunucuVerisiException;
import exception.SunucuBulunamadiException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.InputMismatchException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import model.ArizaBakimi;
import model.BakimKaydi;
import model.BakimTarihiComparator;
import model.BakimYapilabilir;
import model.CpuYukuComparator;
import model.DepolamaSunucusu;
import model.Izlenebilir;
import model.PeriyodikBakim;
import model.Sunucu;
import model.UygulamaSunucusu;
import model.VeritabaniSunucusu;
import model.WebSunucusu;
import service.BakimUyariThread;
import service.ParalelSaglikDenetleyici;
import service.StreamAnalizRaporlayici;
import service.SunucuGrubu;
import service.VeriMerkeziDeposu;
import service.YukSimulasyonGorevi;
import util.DosyaIslemleri;
import util.SistemAraclari;

// Programi baslatan ve konsol menusundeki tum kullanici islemlerini yoneten ana sinif
public class Main {

    // Bakim tarihine 35 gun ve daha az kalan sunuculari yaklasan bakim listesinde gosteriyoruz
    private static final int YAKLASAN_BAKIM_ESIK_GUN = 35;

    // Tum menulerde klavyeden veri okumak icin kullandigimiz ortak Scanner nesnesi
    private static final Scanner KLAVYE = new Scanner(System.in);

    // Sadece static metotlar oldugu icin disaridan nesne uretilmesini kapattik
    private Main() {
    }

    // Program basladiginda verileri dosyadan yukler, arka plan thread'ini calistirir ve ana menuyu acar
    public static void main(String[] args) {
        VeriMerkeziDeposu depo = VeriMerkeziDeposu.getInstance();
        baslangicVerileriniYukle(depo);

        // Arka planda 12 saniyede bir bakim ve kritik durum taramasi yapan thread'i baslatiyoruz
        BakimUyariThread uyariThread = new BakimUyariThread(12000L);
        uyariThread.setDaemon(true);
        uyariThread.start();

        int secim;
        // Kullanici 0 secip cikana kadar menuyu gostermeye devam ediyoruz
        do {
            anaMenuyuYazdir(depo);
            secim = anaMenuSecimiOku();

            switch (secim) {
                case 1:
                    yeniSunucuEkle(depo);
                    break;
                case 2:
                    sunuculariListeleVeSirala(depo);
                    break;
                case 3:
                    sunucuDetayGoruntule(depo);
                    break;
                case 4:
                    sunucuBilgileriniGuncelle(depo);
                    break;
                case 5:
                    sunucuSil(depo);
                    break;
                case 6:
                    sunucuDurumuDegistir(depo);
                    break;
                case 7:
                    bakimKaydiEkle(depo);
                    break;
                case 8:
                    bakimKayitlariniGoruntule(depo);
                    break;
                case 9:
                    bakimKritikVeGrupAnalizi(depo, uyariThread);
                    break;
                case 10:
                    kabinPlaniVeYukSimulasyonu(depo);
                    break;
                case 11:
                    paralelSaglikDenetimiCalistir(depo);
                    break;
                case 12:
                    streamAnalizVeFiltrelemeMenusu(depo);
                    break;
                case 13:
                    VeriMerkeziSwingPaneli.paneliAcVeBekle(depo);
                    break;
                case 0:
                    // Cikarken son degisiklikleri dosyaya yazip arka plan thread'inin kapanmasini bekliyoruz
                    verileriKaydet(depo);
                    uyariThread.durdur();
                    uyariThread.interrupt();
                    try {
                        uyariThread.join(2000L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        System.out.println("Arka plan uyari is parcacigi beklenirken kesinti olustu.");
                    }
                    System.out.println("Tum veriler kaydedildi ve arka plan uyari servisi kapatildi. Hoscakalin!");
                    break;
                default:
                    System.out.println("Gecersiz secim! Lutfen 0 ile 13 arasinda bir deger giriniz.");
                    break;
            }
        } while (secim != 0);
    }

    // Acilista sunucular.txt ve bakimlar.txt dosyalarini okuyup depoya ekler
    private static void baslangicVerileriniYukle(VeriMerkeziDeposu depo) {
        List<Sunucu> okunanSunucular = DosyaIslemleri.sunuculariDosyadanOku();
        int yuklenenSunucu = 0;

        for (Sunucu sunucu : okunanSunucular) {
            try {
                depo.sunucuEkle(sunucu);
                yuklenenSunucu++;
            } catch (GecersizSunucuVerisiException e) {
                System.out.println("[UYARI] Sunucu depoya eklenemedi ve atlandi: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("[UYARI] Beklenmeyen sunucu yukleme hatasi: " + e.getMessage());
            }
        }

        List<BakimKaydi> okunanBakimlar = DosyaIslemleri.bakimlariDosyadanOku();
        int yuklenenBakim = 0;

        for (BakimKaydi kayit : okunanBakimlar) {
            try {
                depo.bakimKaydiEkle(kayit);
                yuklenenBakim++;
            } catch (SunucuBulunamadiException e) {
                System.out.println("[UYARI] Bakim kaydi icin sunucu bulunamadi ("
                        + e.getArananAnahtar() + "), atlandi.");
            } catch (GecersizSunucuVerisiException e) {
                System.out.println("[UYARI] Gecersiz bakim kaydi atlandi: " + e.getMessage());
            } catch (Exception e) {
                System.out.println("[UYARI] Beklenmeyen bakim yukleme hatasi: " + e.getMessage());
            }
        }

        System.out.println("======================================================================");
        System.out.println("Sistem baslatildi. Yuklenen Sunucu: " + yuklenenSunucu
                + " | Yuklenen Bakim Kaydi: " + yuklenenBakim);
        System.out.println("======================================================================");
    }

    // Depodaki guncel sunucu ve bakim listelerini metin dosyalarina kaydeder
    private static void verileriKaydet(VeriMerkeziDeposu depo) {
        DosyaIslemleri.sunuculariDosyayaYaz(depo.tumSunuculariGetir());
        DosyaIslemleri.bakimlariDosyayaYaz(depo.tumBakimKayitlariniGetir());
    }

    // Konsoldaki ana menu seceneklerini ve varsa arka plan uyari sayisini ekrana basar
    private static void anaMenuyuYazdir(VeriMerkeziDeposu depo) {
        int uyariSayisi = depo.okunmamisUyariSayisi();
        String uyariBilgisi = (uyariSayisi > 0)
                ? (" [!] Aktif Arka Plan Bakim/Kritik Uyarisi: " + uyariSayisi + " Sunucu (Menu 9)")
                : " [OK] Aktif Arka Plan Uyarisi Yok";

        System.out.println();
        System.out.println("======================================================================");
        System.out.println("            SUNUCU DURUM VE BAKIM TAKIP SISTEMI (BMT-209)             ");
        System.out.println("----------------------------------------------------------------------");
        System.out.println(uyariBilgisi);
        System.out.println("======================================================================");
        System.out.println(" 1  - Yeni Sunucu Ekle");
        System.out.println(" 2  - Sunuculari Listele ve Sirala");
        System.out.println(" 3  - Sunucu Bilgilerini Goruntule (Detayli Inceleme)");
        System.out.println(" 4  - Sunucu Bilgilerini Guncelle");
        System.out.println(" 5  - Sunucu Sil");
        System.out.println(" 6  - Sunucu Durumunu Degistir");
        System.out.println(" 7  - Bakim Kaydi Ekle");
        System.out.println(" 8  - Bakim Kayitlarini Goruntule ve Ariza Durumu Guncelle");
        System.out.println(" 9  - Bakim Gerekenler, Kritik Izleme ve Grup Analizi");
        System.out.println(" 10 - Kabin Doluluk Plani, Yuk Simulasyonu ve Race Condition Testi");
        System.out.println(" 11 - Paralel Sunucu Saglik Denetimi (Thread Havuzu - ExecutorService)");
        System.out.println(" 12 - Gelismis Analiz ve Dinamik Filtreleme (Stream API & Lambda)");
        System.out.println(" 13 - Grafiksel Izleme ve Yonetim Panelini Ac (Swing GUI)");
        System.out.println(" 0  - Kaydet ve Cikis");
        System.out.println("----------------------------------------------------------------------");
    }

    // Kullanicinin menu secimini okur; harf girilirse program cokmesin diye hatayi yakalar
    private static int anaMenuSecimiOku() {
        System.out.print("Seciminiz (0-13): ");
        try {
            int secim = KLAVYE.nextInt();
            // nextInt satir sonundaki Enter karakterini biraktigi icin nextLine ile temizliyoruz
            KLAVYE.nextLine();
            return secim;
        } catch (InputMismatchException e) {
            if (KLAVYE.hasNextLine()) {
                KLAVYE.nextLine();
            }
            System.out.println("Hatali giris! Lutfen sadece rakam giriniz.");
            return -1;
        } catch (NoSuchElementException e) {
            System.out.println("\nGirdi akisi sonlandi. Guvenli cikis yapiliyor...");
            return 0;
        }
    }

    // Kullanici bos gecemeyecegi bir metin girene kadar tekrar sorar
    private static String bosOlmayanMetinOku(String etiket) {
        while (true) {
            System.out.print(etiket);
            String girdi = KLAVYE.nextLine().trim();
            if (!girdi.isEmpty()) {
                return girdi;
            }
            System.out.println("Bu alan bos birakilamaz. Lutfen tekrar giriniz.");
        }
    }

    // Verilen min ve maks araliginda gecerli bir int tam sayi girilene kadar okuma yapar
    private static int tamSayiOku(String etiket, int min, int maks) {
        while (true) {
            System.out.print(etiket);
            String satir = KLAVYE.nextLine().trim();
            try {
                int deger = Integer.parseInt(satir);
                if (deger < min || deger > maks) {
                    System.out.println("Deger " + min + " ile " + maks + " arasinda olmalidir.");
                    continue;
                }
                return deger;
            } catch (NumberFormatException e) {
                System.out.println("Gecersiz tam sayi formati! Lutfen tekrar giriniz.");
            }
        }
    }

    // CPU cekirdek sayisi gibi alanlar icin min-maks araliginda short deger okur
    private static short kisaTamSayiOku(String etiket, short min, short maks) {
        while (true) {
            System.out.print(etiket);
            String satir = KLAVYE.nextLine().trim();
            try {
                short deger = Short.parseShort(satir);
                if (deger < min || deger > maks) {
                    System.out.println("Deger " + min + " ile " + maks + " arasinda olmalidir.");
                    continue;
                }
                return deger;
            } catch (NumberFormatException e) {
                System.out.println("Gecersiz short sayi formati! Lutfen tekrar giriniz.");
            }
        }
    }

    // Slot numarasi ve RAID seviyesi gibi kucuk sayilar icin byte tipinde deger okur
    private static byte baytOku(String etiket, byte min, byte maks) {
        while (true) {
            System.out.print(etiket);
            String satir = KLAVYE.nextLine().trim();
            try {
                byte deger = Byte.parseByte(satir);
                if (deger < min || deger > maks) {
                    System.out.println("Deger " + min + " ile " + maks + " arasinda olmalidir.");
                    continue;
                }
                return deger;
            } catch (NumberFormatException e) {
                System.out.println("Gecersiz byte sayi formati! Lutfen tekrar giriniz.");
            }
        }
    }

    // Maliyet ve disk boyutu gibi kusuratli degerler icin double okur (virgul girilirse noktaya cevirir)
    private static double ondalikSayiOku(String etiket, double min, double maks) {
        while (true) {
            System.out.print(etiket);
            String satir = KLAVYE.nextLine().trim().replace(',', '.');
            try {
                double deger = Double.parseDouble(satir);
                if (deger < min || deger > maks) {
                    System.out.println("Deger " + min + " ile " + maks + " arasinda olmalidir.");
                    continue;
                }
                return deger;
            } catch (NumberFormatException e) {
                System.out.println("Gecersiz ondalik sayi formati! Ornek: 2.75");
            }
        }
    }

    // Kullanicidan A, B, C veya D kabin harflerinden birini alir
    private static char kabinKoduOku(String etiket) {
        while (true) {
            System.out.print(etiket);
            String girdi = KLAVYE.nextLine().trim().toUpperCase(Locale.ROOT);
            if (girdi.length() == 1) {
                char harf = girdi.charAt(0);
                if (harf == 'A' || harf == 'B' || harf == 'C' || harf == 'D') {
                    return harf;
                }
            }
            System.out.println("Gecersiz kabin kodu! Sadece A, B, C veya D giriniz.");
        }
    }

    // Kullanicidan E veya H cevabi alip boolean (true/false) olarak dondurur
    private static boolean evetHayirOku(String etiket) {
        while (true) {
            System.out.print(etiket);
            String girdi = KLAVYE.nextLine().trim();
            if (girdi.equalsIgnoreCase("E") || girdi.equalsIgnoreCase("EVET")
                    || girdi.equalsIgnoreCase("TRUE")) {
                return true;
            }
            if (girdi.equalsIgnoreCase("H") || girdi.equalsIgnoreCase("HAYIR")
                    || girdi.equalsIgnoreCase("FALSE")) {
                return false;
            }
            System.out.println("Lutfen E (Evet) veya H (Hayir) giriniz.");
        }
    }

    // Web ve uygulama sunuculari icin HTTP veya HTTPS secimini okur
    private static String protokolOku() {
        while (true) {
            String protokol = bosOlmayanMetinOku("Protokol (HTTP / HTTPS): ").toUpperCase(Locale.ROOT);
            if ("HTTP".equals(protokol) || "HTTPS".equals(protokol)) {
                return protokol;
            }
            System.out.println("Protokol sadece HTTP veya HTTPS olabilir.");
        }
    }

    // Depolama sunucusu icin izin verilen RAID seviyelerinden (0, 1, 5, 6, 10) birini okur
    private static byte raidSeviyesiOku() {
        while (true) {
            byte raid = baytOku("RAID Seviyesi (0, 1, 5, 6, 10): ", (byte) 0, (byte) 10);
            if (raid == 0 || raid == 1 || raid == 5 || raid == 6 || raid == 10) {
                return raid;
            }
            System.out.println("Gecersiz RAID seviyesi! Sadece 0, 1, 5, 6 veya 10 giriniz.");
        }
    }

    // Donanim profili icin islemci mimarisi secmeyi saglar; bos Enter basilirsa varsayilani korur
    private static String islemciMimarisiOku(String varsayilanMimari) {
        String varsayilan = (varsayilanMimari == null || varsayilanMimari.trim().isEmpty())
                ? Sunucu.VARSAYILAN_MIMARI
                : varsayilanMimari.trim();
        while (true) {
            System.out.print("Islemci Mimarisi (1-x86_64 | 2-ARM64 | 3-RISC-V | Enter=" + varsayilan + "): ");
            String girdi = KLAVYE.nextLine().trim();
            if (girdi.isEmpty()) {
                return varsayilan;
            }
            if ("1".equals(girdi) || "X86_64".equalsIgnoreCase(girdi)) {
                return "x86_64";
            }
            if ("2".equals(girdi) || "ARM64".equalsIgnoreCase(girdi)) {
                return "ARM64";
            }
            if ("3".equals(girdi) || "RISC-V".equalsIgnoreCase(girdi)) {
                return "RISC-V";
            }
            System.out.println("Lutfen 1, 2, 3 seciniz veya varsayilan icin Enter'a basiniz.");
        }
    }

    // Menu 1: Kullanicidan sunucu turunu ve tum bilgilerini alip yeni sunucu olusturarak depoya kaydeder
    private static void yeniSunucuEkle(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 1. YENI SUNUCU EKLE ---");
        System.out.println("Sunucu Turu Seciniz:");
        System.out.println(" 1 - WebSunucusu        (Standart Bakim Periyodu: 90 gun)");
        System.out.println(" 2 - UygulamaSunucusu   (Standart Bakim Periyodu: 60 gun)");
        System.out.println(" 3 - VeritabaniSunucusu (Standart Bakim Periyodu: 45 gun)");
        System.out.println(" 4 - DepolamaSunucusu   (Standart Bakim Periyodu: 30 gun)");
        int turSecim = tamSayiOku("Tur secimi (1-4): ", 1, 4);

        String sunucuAdi;
        while (true) {
            sunucuAdi = bosOlmayanMetinOku("Sunucu Adi (en az 2 karakter): ");
            if (sunucuAdi.length() >= 2) {
                break;
            }
            System.out.println("Sunucu adi en az 2 karakter olmalidir!");
        }

        // Hem IP formatinin gecerli oldugunu hem de baska sunucuda kullanilmadigini kontrol ediyoruz
        String ipAdresi;
        while (true) {
            ipAdresi = bosOlmayanMetinOku("IP Adresi (orn. 10.10.1.50): ");
            if (!Sunucu.ipAdresiGecerliMi(ipAdresi)) {
                System.out.println("Gecersiz IPv4 adresi! 4 oktet (0-255) biciminde giriniz (orn. 10.10.1.50).");
                continue;
            }
            if (depo.ipKullanimdaMi(ipAdresi)) {
                System.out.println("Bu IP adresi baska bir sunucu tarafindan kullaniliyor! Farkli bir IP giriniz.");
                continue;
            }
            break;
        }

        int port = tamSayiOku("Port (" + Sunucu.MIN_PORT + "-" + Sunucu.MAKS_PORT + "): ",
                Sunucu.MIN_PORT, Sunucu.MAKS_PORT);
        short cpuCekirdek = kisaTamSayiOku(
                "CPU Cekirdek Sayisi (" + Sunucu.MIN_CPU_CEKIRDEK + "-" + Sunucu.MAKS_CPU_CEKIRDEK + "): ",
                Sunucu.MIN_CPU_CEKIRDEK, Sunucu.MAKS_CPU_CEKIRDEK);
        int ramGb = tamSayiOku("RAM Miktari GB (" + Sunucu.MIN_RAM_GB + "-" + Sunucu.MAKS_RAM_GB + "): ",
                Sunucu.MIN_RAM_GB, Sunucu.MAKS_RAM_GB);
        double saatlikMaliyet = ondalikSayiOku(
                "Saatlik Enerji Maliyeti (TL, " + Sunucu.MIN_SAATLIK_MALIYET
                        + "-" + Sunucu.MAKS_SAATLIK_MALIYET + "): ",
                Sunucu.MIN_SAATLIK_MALIYET, Sunucu.MAKS_SAATLIK_MALIYET);

        // Bos bir kabin ve slot konumu secilene kadar kullaniciya soruyoruz
        char kabinKodu;
        byte slotNo;
        while (true) {
            kabinKodu = kabinKoduOku("Kabin Kodu (A/B/C/D): ");
            slotNo = baytOku("Kabin Slot No (0-" + Sunucu.MAKS_SLOT_INDEKSI + "): ",
                    (byte) 0, Sunucu.MAKS_SLOT_INDEKSI);
            if (depo.kabinSlotuDoluMu(kabinKodu, slotNo)) {
                System.out.println("Secilen konum (" + kabinKodu + "-" + slotNo
                        + ") zaten dolu! Lutfen bos bir kabin/slot seciniz.");
                continue;
            }
            break;
        }

        boolean yedekliGuc = evetHayirOku("Yedekli Guc Kaynagi Var mi? (E/H): ");
        String secilenMimari = islemciMimarisiOku(Sunucu.VARSAYILAN_MIMARI);

        try {
            Sunucu yeniSunucu;

            // Secilen sunucu turune gore o alt sinifin ek bilgilerini alip nesneyi olusturuyoruz
            if (turSecim == 1) {
                String domain = bosOlmayanMetinOku("Domain Adi (orn. app.firma.com): ");
                String protokol = protokolOku();
                int maksBaglanti = tamSayiOku("Maksimum Es Zamanli Baglanti (>0): ", 1, 1000000);
                boolean sslAktif = evetHayirOku("SSL Aktif mi? (E/H): ");

                yeniSunucu = new WebSunucusu(
                        sunucuAdi, ipAdresi, port, cpuCekirdek, ramGb,
                        saatlikMaliyet, kabinKodu, slotNo, yedekliGuc,
                        domain, protokol, maksBaglanti, sslAktif
                );
            } else if (turSecim == 2) {
                String domain = bosOlmayanMetinOku("Domain Adi (orn. api.firma.com): ");
                String protokol = protokolOku();
                int maksBaglanti = tamSayiOku("Maksimum Es Zamanli Baglanti (>0): ", 1, 1000000);
                boolean sslAktif = evetHayirOku("SSL Aktif mi? (E/H): ");
                String calismaOrtami = bosOlmayanMetinOku("Calisma Ortami (orn. Java-21, .NET-8): ");
                String surum = bosOlmayanMetinOku("Uygulama Surumu (orn. 1.0.0): ");
                int aktifServis = tamSayiOku("Aktif Servis Sayisi (>=0): ", 0, 10000);
                boolean otoOlcek = evetHayirOku("Otomatik Olcekleme Aktif mi? (E/H): ");

                yeniSunucu = new UygulamaSunucusu(
                        sunucuAdi, ipAdresi, port, cpuCekirdek, ramGb,
                        saatlikMaliyet, kabinKodu, slotNo, yedekliGuc,
                        domain, protokol, maksBaglanti, sslAktif,
                        calismaOrtami, surum, aktifServis, otoOlcek
                );
            } else if (turSecim == 3) {
                String dbMotoru = bosOlmayanMetinOku("Veritabani Motoru (orn. PostgreSQL, MySQL): ");
                int maksHavuz = tamSayiOku("Maksimum Baglanti Havuzu (>0): ", 1, 100000);
                int aktifSorgu = tamSayiOku("Aktif Sorgu Sayisi (>=0): ", 0, 100000);
                boolean otoYedek = evetHayirOku("Otomatik Yedekleme Aktif mi? (E/H): ");

                yeniSunucu = new VeritabaniSunucusu(
                        sunucuAdi, ipAdresi, port, cpuCekirdek, ramGb,
                        saatlikMaliyet, kabinKodu, slotNo, yedekliGuc,
                        dbMotoru, maksHavuz, aktifSorgu, otoYedek
                );
            } else {
                String dbMotoru = bosOlmayanMetinOku("Veritabani/Depolama Motoru (orn. MySQL, ClickHouse): ");
                int maksHavuz = tamSayiOku("Maksimum Baglanti Havuzu (>0): ", 1, 100000);
                int aktifSorgu = tamSayiOku("Aktif Sorgu Sayisi (>=0): ", 0, 100000);
                boolean otoYedek = evetHayirOku("Otomatik Yedekleme Aktif mi? (E/H): ");
                double toplamTb = ondalikSayiOku("Toplam Depolama Alani TB (>0): ", 0.1, 100000.0);
                double kullanilanTb = ondalikSayiOku("Kullanilan Depolama Alani TB (0-" + toplamTb + "): ",
                        0.0, toplamTb);
                byte raid = raidSeviyesiOku();
                boolean sifreleme = evetHayirOku("Disk Sifreleme Aktif mi? (E/H): ");

                yeniSunucu = new DepolamaSunucusu(
                        sunucuAdi, ipAdresi, port, cpuCekirdek, ramGb,
                        saatlikMaliyet, kabinKodu, slotNo, yedekliGuc,
                        dbMotoru, maksHavuz, aktifSorgu, otoYedek,
                        toplamTb, kullanilanTb, raid, sifreleme
                );
            }

            // Sunucu icindeki DonanimProfili ic sinifindan nesne uretip sunucuya atiyoruz
            yeniSunucu.setDonanimProfili(yeniSunucu.new DonanimProfili(secilenMimari));

            depo.sunucuEkle(yeniSunucu);
            verileriKaydet(depo);

            System.out.println("Sunucu basariyla eklendi ve kaydedildi!");
            System.out.println("Atanan ID          : " + yeniSunucu.getSunucuId());
            System.out.println("Tam Kabin Adresi   : " + yeniSunucu.getTamKabinAdresi());
            System.out.println("Sunucu Rolu        : " + yeniSunucu.sunucuRoluGetir());
            System.out.println("Donanim Profili    : " + yeniSunucu.getDonanimProfili().donanimOzetiGetir());
            System.out.println("Sonraki Bakim      : "
                    + SistemAraclari.tarihFormatla(yeniSunucu.getSonrakiBakimTarihi()));
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Veri dogrulama hatasi (" + e.getHataliAlan() + "): " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Sunucu eklenirken beklenmeyen hata olustu: " + e.getMessage());
        }
    }

    // Menu 2: Sunuculari kullanicinin sectigi olcute gore siralayip yazdirir ve genel ortalamalari gosterir
    private static void sunuculariListeleVeSirala(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 2. SUNUCULARI LISTELE VE SIRALA ---");
        List<Sunucu> liste = depo.tumSunuculariGetir();
        if (liste.isEmpty()) {
            System.out.println("Sistemde kayitli sunucu bulunmamaktadir.");
            return;
        }

        System.out.println("Siralama Olcutu Seciniz:");
        System.out.println(" 1 - Sunucu ID Dogal Siralama (Comparable)");
        System.out.println(" 2 - Sonraki Bakim Tarihine Gore (Yakindan Uzaga)");
        System.out.println(" 3 - CPU Yukune Gore Azalan");
        System.out.println(" 4 - Saatlik Enerji Maliyetine Gore Azalan (Anonim Ic Sinif)");
        int siralamaSecimi = tamSayiOku("Siralama secimi (1-4): ", 1, 4);

        String baslik;
        switch (siralamaSecimi) {
            case 1:
                // Sunucu sinifindaki compareTo metoduna gore ID siralamasi yapar
                Collections.sort(liste);
                baslik = "SUNUCU LISTESI (ID DOGAL SIRALAMA)";
                break;
            case 2:
                Collections.sort(liste, new BakimTarihiComparator());
                baslik = "SUNUCU LISTESI (SONRAKI BAKIM TARIHINE GORE)";
                break;
            case 3:
                Collections.sort(liste, new CpuYukuComparator());
                baslik = "SUNUCU LISTESI (CPU YUKUNE GORE AZALAN)";
                break;
            default:
                // Ayri bir sinif acmak yerine enerji maliyetine gore siralamayi anonim sinifla yazdik
                Collections.sort(liste, new Comparator<Sunucu>() {
                    @Override
                    public int compare(Sunucu s1, Sunucu s2) {
                        return Double.compare(s2.getSaatlikEnerjiMaliyeti(), s1.getSaatlikEnerjiMaliyeti());
                    }
                });
                baslik = "SUNUCU LISTESI (SAATLIK ENERJI MALIYETINE GORE AZALAN)";
                break;
        }

        SistemAraclari.listeyiNumaraliYazdir(liste, baslik);

        Sunucu ilkSunucu = SistemAraclari.ilkElemaniGetir(liste);
        List<Double> performansPuanlari = new ArrayList<>();
        List<Float> cpuYukleri = new ArrayList<>();

        for (Sunucu s : liste) {
            performansPuanlari.add(s.performansPuaniHesapla());
            cpuYukleri.add(s.getCpuYukYuzdesi());
        }

        // Hem Double hem Float listesini ayni wildcard metoduna gonderip ortalama aliyoruz
        double ortalamaPerformans = SistemAraclari.sayisalOrtalamaHesapla(performansPuanlari);
        double ortalamaCpu = SistemAraclari.sayisalOrtalamaHesapla(cpuYukleri);

        System.out.println("----------------------------------------------------------------------");
        System.out.println("Toplam Sunucu Sayisi        : " + liste.size());
        if (ilkSunucu != null) {
            System.out.println("Listenin Ilk Sunucusu       : " + ilkSunucu.getSunucuId()
                    + " - " + ilkSunucu.getSunucuAdi());
        }
        System.out.printf(Locale.US, "Ortalama Performans Puani   : %.2f%n", ortalamaPerformans);
        System.out.printf(Locale.US, "Ortalama CPU Yuku           : %%%.2f%n", ortalamaCpu);
        System.out.println("----------------------------------------------------------------------");
    }

    // Menu 3: Girilen ID'ye sahip sunucuyu bulup hem ortak hem de alt sinifa ozel detaylarini yazdirir
    private static void sunucuDetayGoruntule(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 3. SUNUCU BILGILERINI GORUNTULE ---");
        String sunucuId = bosOlmayanMetinOku("Incelenecek Sunucu ID (orn. SRV-101): ").toUpperCase(Locale.ROOT);

        try {
            Sunucu sunucu = depo.sunucuBul(sunucuId);
            long kalanGun = SistemAraclari.kalanBakimGunuHesapla(sunucu.getSonrakiBakimTarihi());
            long standPeriyot = ChronoUnit.DAYS.between(
                    sunucu.getSonBakimTarihi(), sunucu.sonrakiBakimTarihiHesapla());

            System.out.println("======================================================================");
            System.out.println("Sunucu ID               : " + sunucu.getSunucuId());
            System.out.println("Sunucu Adi              : " + sunucu.getSunucuAdi());
            System.out.println("Rol                     : " + sunucu.sunucuRoluGetir());
            System.out.println("IP ve Port              : " + sunucu.getIpAdresi() + ":" + sunucu.getPort());
            System.out.println("Durum                   : " + sunucu.getDurum());
            System.out.println("Kabin Konumu            : " + sunucu.getTamKabinAdresi());
            System.out.println("CPU Cekirdek / RAM      : " + sunucu.getCpuCekirdekSayisi()
                    + " Cekirdek / " + sunucu.getRamGb() + " GB RAM");
            System.out.printf(Locale.US, "CPU Yuku                : %%%.2f%n", sunucu.getCpuYukYuzdesi());
            System.out.printf(Locale.US, "Saatlik Enerji Maliyeti : %.2f TL%n", sunucu.getSaatlikEnerjiMaliyeti());
            System.out.println("Yedekli Guc Kaynagi     : " + (sunucu.isYedekliGucKaynagi() ? "Evet" : "Hayir"));
            System.out.println("Calisma Suresi          : " + sunucu.calismaSuresiFormatla());
            System.out.printf(Locale.US, "Performans Puani        : %.2f%n", sunucu.performansPuaniHesapla());
            System.out.println("Son Bakim Tarihi        : " + SistemAraclari.tarihFormatla(sunucu.getSonBakimTarihi()));
            System.out.println("Sonraki Bakim Tarihi    : " + SistemAraclari.tarihFormatla(sunucu.getSonrakiBakimTarihi())
                    + " (Kalan Gun: " + kalanGun + " | Tur Standart Periyodu: " + standPeriyot + " gun)");
            System.out.println("Donanim Profili         : " + sunucu.getDonanimProfili().donanimOzetiGetir());
            System.out.println("----------------------------------------------------------------------");
            System.out.println(SistemAraclari.altSinifDetayMetniOlustur(sunucu));
            System.out.println("======================================================================");
        } catch (SunucuBulunamadiException e) {
            System.out.println("Arama Hatasi [" + e.getArananAnahtar() + "]: " + e.getMessage());
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Veri Hatasi: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Beklenmeyen hata: " + e.getMessage());
        }
    }

    // Menu 4: Kayitli bir sunucunun adini, IP adresini, portunu, RAM'ini ve islemci mimarisini degistirir
    private static void sunucuBilgileriniGuncelle(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 4. SUNUCU BILGILERINI GUNCELLE ---");
        String sunucuId = bosOlmayanMetinOku("Guncellenecek Sunucu ID: ").toUpperCase(Locale.ROOT);

        try {
            Sunucu mevcut = depo.sunucuBul(sunucuId);
            String mevcutMimari = mevcut.getDonanimProfili().getMimariTipi();
            System.out.println("Mevcut Bilgiler -> Ad: " + mevcut.getSunucuAdi()
                    + " | IP: " + mevcut.getIpAdresi()
                    + " | Port: " + mevcut.getPort()
                    + " | RAM: " + mevcut.getRamGb() + " GB"
                    + " | Mimari: " + mevcutMimari);

            String yeniAd;
            while (true) {
                yeniAd = bosOlmayanMetinOku("Yeni Sunucu Adi (en az 2 karakter): ");
                if (yeniAd.length() >= 2) {
                    break;
                }
                System.out.println("Sunucu adi en az 2 karakter olmalidir!");
            }

            // Sunucu kendi eski IP'sini koruyabilir ama baska bir sunucunun IP'sini alamaz
            String yeniIp;
            while (true) {
                yeniIp = bosOlmayanMetinOku("Yeni IP Adresi: ");
                if (!Sunucu.ipAdresiGecerliMi(yeniIp)) {
                    System.out.println("Gecersiz IPv4 adresi! 4 oktet (0-255) biciminde giriniz (orn. 10.10.1.50).");
                    continue;
                }
                if (depo.baskaSunucudaIpVarMi(yeniIp, mevcut.getSunucuId())) {
                    System.out.println("Bu IP adresi baska bir sunucu tarafindan kullaniliyor! Farkli bir IP giriniz.");
                    continue;
                }
                break;
            }
            int yeniPort = tamSayiOku("Yeni Port (" + Sunucu.MIN_PORT + "-" + Sunucu.MAKS_PORT + "): ",
                    Sunucu.MIN_PORT, Sunucu.MAKS_PORT);
            int yeniRam = tamSayiOku("Yeni RAM GB (" + Sunucu.MIN_RAM_GB + "-" + Sunucu.MAKS_RAM_GB + "): ",
                    Sunucu.MIN_RAM_GB, Sunucu.MAKS_RAM_GB);
            String yeniMimari = islemciMimarisiOku(mevcutMimari);

            depo.sunucuGuncelle(sunucuId, yeniAd, yeniIp, yeniPort, yeniRam);
            mevcut.setDonanimProfili(mevcut.new DonanimProfili(yeniMimari));
            verileriKaydet(depo);
            System.out.println("Sunucu bilgileri ve donanim profili basariyla guncellendi.");
        } catch (SunucuBulunamadiException e) {
            System.out.println("Guncelleme Hatasi [" + e.getArananAnahtar() + "]: " + e.getMessage());
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Guncelleme Hatasi (Gecersiz Veri): " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Guncelleme sirasinda beklenmeyen hata: " + e.getMessage());
        }
    }

    // Menu 5: Kullanicidan E/H onayi alarak sunucuyu ve ona ait bakim gecmisini sistemden siler
    private static void sunucuSil(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 5. SUNUCU SIL ---");
        String sunucuId = bosOlmayanMetinOku("Silinecek Sunucu ID: ").toUpperCase(Locale.ROOT);

        try {
            Sunucu hedef = depo.sunucuBul(sunucuId);
            String kabinAdresi = hedef.getTamKabinAdresi();
            System.out.println("Silinecek Sunucu: " + hedef.getSunucuId() + " - "
                    + hedef.getSunucuAdi() + " (Konum: " + kabinAdresi + ")");
            boolean onay = evetHayirOku("Bu sunucuyu ve bakim gecmisini silmek istiyor musunuz? (E/H): ");

            if (!onay) {
                System.out.println("Silme islemi iptal edildi.");
                return;
            }

            depo.sunucuSil(sunucuId);
            verileriKaydet(depo);
            System.out.println("Sunucu silindi, " + kabinAdresi + " kabin slotu bosaltildi ve degisiklikler kaydedildi.");
        } catch (SunucuBulunamadiException e) {
            System.out.println("Silme Hatasi [" + e.getArananAnahtar() + "]: " + e.getMessage());
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Veri Hatasi: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Silme sirasinda beklenmeyen hata: " + e.getMessage());
        }
    }

    // Menu 6: Sunucunun durumunu (AKTIF, PASIF, ARIZALI, BAKIMDA) Izlenebilir referansi uzerinden degistirir
    private static void sunucuDurumuDegistir(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 6. SUNUCU DURUMUNU DEGISTIR ---");
        String sunucuId = bosOlmayanMetinOku("Durumu Degistirilecek Sunucu ID: ").toUpperCase(Locale.ROOT);

        try {
            Sunucu sunucu = depo.sunucuBul(sunucuId);
            System.out.println("Mevcut Durum: " + sunucu.getDurum());
            System.out.println("Yeni Durum Seciniz: 1-AKTIF | 2-PASIF | 3-ARIZALI | 4-BAKIMDA");
            int durumSecim = tamSayiOku("Secim (1-4): ", 1, 4);

            String yeniDurum;
            switch (durumSecim) {
                case 1:
                    yeniDurum = "AKTIF";
                    break;
                case 2:
                    yeniDurum = "PASIF";
                    break;
                case 3:
                    yeniDurum = "ARIZALI";
                    break;
                default:
                    yeniDurum = "BAKIMDA";
                    break;
            }

            // Sunucuyu Izlenebilir interface referansina atayip durum guncellemesini oradan cagiriyoruz
            Izlenebilir izlenenRef = sunucu;
            izlenenRef.durumGuncelle(yeniDurum);
            if (!sunucu.bakimGerekliMi() && !sunucu.kritikDurumdaMi()) {
                depo.sunucuUyarisiKaldir(sunucu.getSunucuId());
            }
            verileriKaydet(depo);

            System.out.println("Durum basariyla guncellendi.");
            System.out.println("Izleme Etiketi: " + izlenenRef.izlemeEtiketiOlustur());
        } catch (SunucuBulunamadiException e) {
            System.out.println("Durum Guncelleme Hatasi [" + e.getArananAnahtar() + "]: " + e.getMessage());
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Gecersiz Durum Verisi: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Beklenmeyen hata: " + e.getMessage());
        }
    }

    // Menu 7: Secilen sunucuya yeni bir periyodik bakim veya ariza bakimi kaydi ekler ve tarihini gunceller
    private static void bakimKaydiEkle(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 7. BAKIM KAYDI EKLE ---");
        String sunucuId = bosOlmayanMetinOku("Bakim Yapilacak Sunucu ID: ").toUpperCase(Locale.ROOT);

        try {
            Sunucu sunucu = depo.sunucuBul(sunucuId);
            BakimYapilabilir bakimRef = sunucu;
            long turPeriyodu = ChronoUnit.DAYS.between(
                    sunucu.getSonBakimTarihi(), bakimRef.sonrakiBakimTarihiHesapla());

            System.out.println("Secilen Sunucu: " + sunucu.getSunucuId() + " - " + sunucu.getSunucuAdi()
                    + " (" + sunucu.sunucuRoluGetir() + " | Standart Periyot: " + turPeriyodu + " gun)");
            System.out.println("Bakim Turu Seciniz:");
            System.out.println(" 1 - Periyodik Bakim");
            System.out.println(" 2 - Ariza Bakimi");
            int bakimTuru = tamSayiOku("Tur secimi (1-2): ", 1, 2);

            String teknisyenAdi;
            while (true) {
                String hamTeknisyen = bosOlmayanMetinOku("Teknisyen Adi (en az 2 karakter): ");
                teknisyenAdi = SistemAraclari.metinTemizleVeKisalt(hamTeknisyen, 40);
                if (teknisyenAdi.length() >= 2) {
                    break;
                }
                System.out.println("Teknisyen adi en az 2 karakter olmalidir!");
            }
            String hamAciklama = bosOlmayanMetinOku("Bakim Aciklamasi: ");
            String aciklama = SistemAraclari.metinTemizleVeKisalt(hamAciklama, 120);

            BakimKaydi yeniKayit;

            if (bakimTuru == 1) {
                int girilenPeriyot = tamSayiOku(
                        "Bakim Periyodu Gun (0 = Tur Varsayilani [" + turPeriyodu + " gun], 1-365 = Ozel): ",
                        0, 365);
                int bilesenSayisi = tamSayiOku("Kontrol Edilen Bilesen Sayisi (1-200): ", 1, 200);
                boolean yazilimGuncellendi = evetHayirOku("Yazilim Guncellendi mi? (E/H): ");
                double servisUcreti = ondalikSayiOku("Sabit Servis Ucreti (TL, >=0): ", 0.0, 500000.0);

                // 0 girildiyse sunucunun kendi standart periyodunu, farkli bir sayi girildiyse overloaded metodu cagiriyoruz
                if (girilenPeriyot == 0) {
                    bakimRef.bakimYap(aciklama);
                } else {
                    sunucu.bakimYap(aciklama, girilenPeriyot);
                }
                int uygulananPeriyot = (int) ChronoUnit.DAYS.between(
                        sunucu.getSonBakimTarihi(), sunucu.getSonrakiBakimTarihi());

                yeniKayit = new PeriyodikBakim(
                        sunucu.getSunucuId(), teknisyenAdi, aciklama,
                        Math.max(1, uygulananPeriyot), bilesenSayisi, yazilimGuncellendi, servisUcreti
                );
                depo.bakimKaydiEkle(yeniKayit);
            } else {
                String arizaKodu = bosOlmayanMetinOku("Ariza Kodu (orn. ERR-DISK-02): ").toUpperCase(Locale.ROOT);
                int kesintiDakika = tamSayiOku("Kesinti Suresi Dakika (>=0): ", 0, 100000);
                double parcaMaliyeti = ondalikSayiOku("Parca Degisim Maliyeti (TL, >=0): ", 0.0, 1000000.0);
                System.out.println("Mudahale Durumu: 1-ACIK | 2-INCELENIYOR | 3-COZULDU");
                int durumSecimi = tamSayiOku("Mudahale Durumu Secimi (1-3): ", 1, 3);

                String mudahaleDurumu;
                if (durumSecimi == 1) {
                    mudahaleDurumu = "ACIK";
                } else if (durumSecimi == 2) {
                    mudahaleDurumu = "INCELENIYOR";
                } else {
                    mudahaleDurumu = "COZULDU";
                }

                yeniKayit = new ArizaBakimi(
                        sunucu.getSunucuId(), teknisyenAdi, aciklama,
                        arizaKodu, kesintiDakika, parcaMaliyeti, mudahaleDurumu
                );
                depo.bakimKaydiEkle(yeniKayit);

                // Arizanin durumuna gore sunucunun da kendi calisma durumunu uyumlu hale getiriyoruz
                if ("COZULDU".equals(mudahaleDurumu)) {
                    bakimRef.bakimYap(aciklama);
                } else if ("ACIK".equals(mudahaleDurumu)) {
                    sunucu.durumGuncelle("ARIZALI");
                } else {
                    sunucu.durumGuncelle("BAKIMDA");
                }
            }

            if (!sunucu.bakimGerekliMi() && !sunucu.kritikDurumdaMi()) {
                depo.sunucuUyarisiKaldir(sunucu.getSunucuId());
            }
            verileriKaydet(depo);
            System.out.println("Bakim kaydi eklendi (Kayit No: " + yeniKayit.getKayitNo() + ").");
            System.out.printf(Locale.US, "Hesaplanan Toplam Maliyet : %.2f TL | Oncelik: %s%n",
                    yeniKayit.toplamMaliyetHesapla(), yeniKayit.oncelikSeviyesiGetir());
            System.out.println("Guncel Sunucu Durumu      : " + sunucu.getDurum()
                    + " | Sonraki Bakim: " + SistemAraclari.tarihFormatla(sunucu.getSonrakiBakimTarihi()));
        } catch (SunucuBulunamadiException e) {
            System.out.println("Bakim Ekleme Hatasi [" + e.getArananAnahtar() + "]: " + e.getMessage());
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Bakim Verisi Hatasi: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Bakim kaydi eklenirken beklenmeyen hata: " + e.getMessage());
        }
    }

    // Menu 8: Bakim gecmisini listeler, kelimeye gore arama yapar veya ariza kaydi durumunu gunceller
    private static void bakimKayitlariniGoruntule(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 8. BAKIM KAYITLARINI GORUNTULE VE ARIZA DURUMU GUNCELLE ---");
        System.out.println(" 1 - Tum Sunucularin Bakim Gecmisi");
        System.out.println(" 2 - Belirli Bir Sunucunun Bakim Gecmisi (Sunucu ID ile)");
        System.out.println(" 3 - Aciklama veya Teknisyen Adinda Anahtar Kelime Ara");
        System.out.println(" 4 - Ariza Kaydi Mudahale Durumunu Guncelle (ACIK / INCELENIYOR / COZULDU)");
        int altSecim = tamSayiOku("Secim (1-4): ", 1, 4);

        if (altSecim == 1) {
            Map<String, List<BakimKaydi>> bakimMap = depo.tumBakimKayitlariniGetir();
            double genelToplamMaliyet = 0.0;
            int toplamKayit = 0;

            // entrySet ile Map icindeki her sunucunun bakim listesini sirasiyla dolasiyoruz
            for (Map.Entry<String, List<BakimKaydi>> girdi : bakimMap.entrySet()) {
                String sId = girdi.getKey();
                List<BakimKaydi> kayitlar = girdi.getValue();
                System.out.println("\n>>> Sunucu: " + sId + " (Kayit Sayisi: " + kayitlar.size() + ")");
                if (kayitlar.isEmpty()) {
                    System.out.println("    Bu sunucu icin bakim kaydi bulunmuyor.");
                    continue;
                }

                double sunucuToplam = 0.0;
                for (BakimKaydi kayit : kayitlar) {
                    double maliyet = kayit.toplamMaliyetHesapla();
                    sunucuToplam += maliyet;
                    toplamKayit++;
                    bakimSatiriYazdir("    ", kayit);
                }
                genelToplamMaliyet += sunucuToplam;
                System.out.printf(Locale.US, "    Sunucu Toplam Bakim Maliyeti: %.2f TL%n", sunucuToplam);
            }

            System.out.println("----------------------------------------------------------------------");
            System.out.printf(Locale.US, "Genel Toplam Kayit: %d | Genel Toplam Bakim Maliyeti: %.2f TL%n",
                    toplamKayit, genelToplamMaliyet);
        } else if (altSecim == 2) {
            String sunucuId = bosOlmayanMetinOku("Bakim Gecmisi Istenen Sunucu ID: ").toUpperCase(Locale.ROOT);
            try {
                List<BakimKaydi> kayitlar = depo.sunucuBakimKayitlariniGetir(sunucuId);
                System.out.println("\n>>> " + sunucuId + " Bakim Kayitlari (" + kayitlar.size() + " adet):");
                if (kayitlar.isEmpty()) {
                    System.out.println(" Bu sunucu icin kayitli bakim gecmisi bulunmuyor.");
                } else {
                    double toplam = 0.0;
                    for (BakimKaydi kayit : kayitlar) {
                        toplam += kayit.toplamMaliyetHesapla();
                        bakimSatiriYazdir(" ", kayit);
                    }
                    System.out.printf(Locale.US, " Sunucu Toplam Bakim Maliyeti: %.2f TL%n", toplam);
                }
            } catch (SunucuBulunamadiException e) {
                System.out.println("Sorgulama Hatasi [" + e.getArananAnahtar() + "]: " + e.getMessage());
            }
        } else if (altSecim == 3) {
            Map<String, List<BakimKaydi>> bakimMap = depo.tumBakimKayitlariniGetir();
            String anahtar = bosOlmayanMetinOku("Aranacak Sunucu ID, Teknisyen veya Aciklama Kelimesi: ");
            int eslesen = 0;

            for (Map.Entry<String, List<BakimKaydi>> girdi : bakimMap.entrySet()) {
                for (BakimKaydi kayit : girdi.getValue()) {
                    boolean idEslesme = SistemAraclari.metinIceriyorMu(kayit.getSunucuId(), anahtar);
                    boolean aciklamaEslesme = SistemAraclari.metinIceriyorMu(kayit.getAciklama(), anahtar);
                    boolean teknisyenEslesme = SistemAraclari.metinIceriyorMu(kayit.getTeknisyenAdi(), anahtar);

                    if (idEslesme || aciklamaEslesme || teknisyenEslesme) {
                        eslesen++;
                        bakimSatiriYazdir(" ", kayit);
                    }
                }
            }

            if (eslesen == 0) {
                System.out.println("'" + anahtar + "' ifadesiyle eslesen bakim kaydi bulunamadi.");
            } else {
                System.out.println("Toplam " + eslesen + " adet eslesen bakim kaydi listelendi.");
            }
        } else {
            arizaKaydiMudahaleDurumuGuncelle(depo);
        }
    }

    // Tek bir bakim kaydini gecen gun sayisi ve eger ariza kaydiysa ariza koduyla birlikte ekrana basar
    private static void bakimSatiriYazdir(String girinti, BakimKaydi kayit) {
        String ekArizaBilgisi = "";
        if (kayit instanceof ArizaBakimi) {
            ArizaBakimi ariza = (ArizaBakimi) kayit;
            ekArizaBilgisi = " | Kod: " + ariza.getArizaKodu()
                    + " | Mudahale: " + ariza.getMudahaleDurumu();
        }
        System.out.printf(Locale.US,
                "%s#%d [%s] | %s (%d gun once) | Teknisyen: %s | Oncelik: %s | Maliyet: %.2f TL%s | %s%n",
                girinti,
                kayit.getKayitNo(),
                kayit.getSunucuId(),
                kayit.getIslemZamani().format(BakimKaydi.ZAMAN_FORMATLAYICI),
                kayit.bakimdanBeriGecenGun(),
                kayit.getTeknisyenAdi(),
                kayit.oncelikSeviyesiGetir(),
                kayit.toplamMaliyetHesapla(),
                ekArizaBilgisi,
                kayit.getAciklama());
    }

    // Kayitli ariza bakimlarini listeler ve secilen arizanin mudahale durumunu Izlenebilir uzerinden degistirir
    private static void arizaKaydiMudahaleDurumuGuncelle(VeriMerkeziDeposu depo) {
        List<ArizaBakimi> arizalar = depo.tumArizaKayitlariniGetir();
        if (arizalar.isEmpty()) {
            System.out.println("Sistemde guncellenecek ArizaBakimi kaydi bulunmamaktadir.");
            return;
        }

        System.out.println("\nKayitli Ariza Bakim Kayitlari:");
        for (ArizaBakimi ariza : arizalar) {
            Izlenebilir izlenenAriza = ariza;
            System.out.println(" - " + izlenenAriza.izlemeEtiketiOlustur()
                    + " | Aciklama: " + ariza.getAciklama());
        }

        int kayitNo = tamSayiOku("Guncellenecek Ariza Kayit No (orn. 1005): ", 1, 1000000);
        ArizaBakimi hedefAriza = depo.arizaKaydiBul(kayitNo);
        if (hedefAriza == null) {
            System.out.println("Belirtilen numaraya (#" + kayitNo + ") sahip bir ArizaBakimi bulunamadi.");
            return;
        }

        System.out.println("Mevcut Mudahale Durumu: " + hedefAriza.getMudahaleDurumu());
        System.out.println("Yeni Mudahale Durumu: 1-ACIK | 2-INCELENIYOR | 3-COZULDU");
        int durumSecim = tamSayiOku("Secim (1-3): ", 1, 3);
        String yeniDurum = (durumSecim == 1) ? "ACIK" : ((durumSecim == 2) ? "INCELENIYOR" : "COZULDU");

        Izlenebilir izlenenRef = hedefAriza;
        izlenenRef.durumGuncelle(yeniDurum);

        // Ariza cozulduyse bagli oldugu sunucuya da bakim yapilmis sayip durumunu AKTIF'e cekiyoruz
        try {
            Sunucu bagliSunucu = depo.sunucuBul(hedefAriza.getSunucuId());
            if ("COZULDU".equals(yeniDurum)) {
                bagliSunucu.bakimYap("Ariza #" + hedefAriza.getKayitNo() + " giderildi.");
                if (!bagliSunucu.bakimGerekliMi() && !bagliSunucu.kritikDurumdaMi()) {
                    depo.sunucuUyarisiKaldir(bagliSunucu.getSunucuId());
                }
            } else if ("INCELENIYOR".equals(yeniDurum)) {
                bagliSunucu.durumGuncelle("BAKIMDA");
            } else {
                bagliSunucu.durumGuncelle("ARIZALI");
            }
            System.out.println("Bagli sunucu (" + bagliSunucu.getSunucuId()
                    + ") durumu '" + bagliSunucu.getDurum() + "' olarak senkronize edildi.");
        } catch (SunucuBulunamadiException e) {
            System.out.println("Bilgi: Bagli sunucu bulunamadi (" + e.getArananAnahtar() + ").");
        }

        verileriKaydet(depo);
        System.out.println("Ariza kaydi basariyla guncellendi: " + izlenenRef.izlemeEtiketiOlustur());
    }

    // Menu 9: Bakimi gelen/yaklasan sunuculari, SunucuGrubu analizini, kritik varliklari ve thread uyarilarini gosterir
    private static void bakimKritikVeGrupAnalizi(VeriMerkeziDeposu depo, BakimUyariThread uyariThread) {
        System.out.println("\n--- 9. BAKIM GEREKENLER, KRITIK IZLEME VE GRUP ANALIZI ---");

        List<Sunucu> tumSunucular = depo.tumSunuculariGetir();
        // Generic SunucuGrubu sinifini farkli sunucu alt turleriyle olusturup analiz ediyoruz
        SunucuGrubu<Sunucu> genelGrup = new SunucuGrubu<>("Tum Veri Merkezi Sunuculari");
        SunucuGrubu<Sunucu> aktifHizmetGrubu = new SunucuGrubu<>("Aktif Hizmet Veren Sunucular");
        SunucuGrubu<WebSunucusu> webGrubu = new SunucuGrubu<>("Web ve Uygulama Sunucu Grubu");

        System.out.println("\n[A1] Bakim Zamani Gelen veya Arizali Sunucular:");
        int bakimGerekenSayisi = 0;
        List<Sunucu> yaklasanSunucular = new ArrayList<>();

        for (Sunucu s : tumSunucular) {
            genelGrup.ekle(s);
            aktifHizmetGrubu.ekle(s);
            if (!"AKTIF".equals(s.getDurum())) {
                aktifHizmetGrubu.cikar(s);
            }
            if (s instanceof WebSunucusu) {
                webGrubu.ekle((WebSunucusu) s);
            }
            if (s.bakimGerekliMi()) {
                bakimGerekenSayisi++;
                long kalanGun = SistemAraclari.kalanBakimGunuHesapla(s.getSonrakiBakimTarihi());
                System.out.println(" - " + s.getSunucuId() + " (" + s.getSunucuAdi()
                        + ") | Durum: " + s.getDurum()
                        + " | Sonraki Bakim: " + SistemAraclari.tarihFormatla(s.getSonrakiBakimTarihi())
                        + " | Gun Farki: " + kalanGun);
            } else if (SistemAraclari.bakimYaklastiMi(s.getSonrakiBakimTarihi(), YAKLASAN_BAKIM_ESIK_GUN)) {
                yaklasanSunucular.add(s);
            }
        }
        if (bakimGerekenSayisi == 0) {
            System.out.println(" Bakim zamani gecmis sunucu bulunmamaktadir.");
        }

        System.out.println("\n[A2] Bakimi " + YAKLASAN_BAKIM_ESIK_GUN + " Gun Icinde Yaklasan Sunucular:");
        if (yaklasanSunucular.isEmpty()) {
            System.out.println(" Yaklasan planli bakim kaydi bulunmamaktadir.");
        } else {
            for (Sunucu s : yaklasanSunucular) {
                long kalanGun = SistemAraclari.kalanBakimGunuHesapla(s.getSonrakiBakimTarihi());
                System.out.println(" - " + s.getSunucuId() + " (" + s.getSunucuAdi()
                        + ") | Planli Tarih: " + SistemAraclari.tarihFormatla(s.getSonrakiBakimTarihi())
                        + " (" + kalanGun + " gun kaldi)");
            }
        }

        System.out.println("\n[B] Bounded Generic SunucuGrubu Analizi ve Sistem Sayaclari:");
        System.out.printf(Locale.US, " 1) %s (%d sunucu) -> Ort. Performans: %.2f | Kritik: %d%n",
                genelGrup.getGrupAdi(),
                genelGrup.boyut(),
                genelGrup.ortalamaPerformansHesapla(),
                genelGrup.kritikOlanlariFiltrele().size());
        System.out.printf(Locale.US, " 2) %s (%d sunucu) -> Ort. Performans: %.2f%n",
                aktifHizmetGrubu.getGrupAdi(),
                aktifHizmetGrubu.tumunuGetir().size(),
                aktifHizmetGrubu.ortalamaPerformansHesapla());
        System.out.printf(Locale.US, " 3) %s (%d sunucu) -> Ort. Performans: %.2f | Kritik: %d%n",
                webGrubu.getGrupAdi(),
                webGrubu.boyut(),
                webGrubu.ortalamaPerformansHesapla(),
                webGrubu.kritikOlanlariFiltrele().size());
        System.out.println(" 4) Otomatik Kimlik Sayaclari -> Son Sunucu ID: SRV-" + Sunucu.getSonIdSayaci()
                + " | Son Bakim Kayit No: #" + BakimKaydi.getSonKayitSayaci());

        // Hem Sunucu hem ArizaBakimi nesnelerini ayni Izlenebilir listesinde dolasip kritik olanlari yazdiriyoruz
        System.out.println("\n[C] Polimorfik Kritik Izlenebilir Varliklar (Sunucu + ArizaBakimi):");
        List<Izlenebilir> izlenenler = depo.tumIzlenenVarliklariGetir();
        int kritikVarlikSayisi = 0;
        for (Izlenebilir varlik : izlenenler) {
            if (varlik.kritikDurumdaMi()) {
                kritikVarlikSayisi++;
                System.out.println(" * " + varlik.izlemeEtiketiOlustur());
            }
        }
        if (kritikVarlikSayisi == 0) {
            System.out.println(" Kritik durumda izlenen varlik bulunmamaktadir.");
        }

        System.out.println("\n[D] Arka Plan BakimUyariThread Raporu (Tamamlanan Tarama: "
                + uyariThread.getTaramaSayisi() + "):");
        List<String> uyarilar = depo.arkaPlanUyarilariniGetir();
        if (uyarilar.isEmpty()) {
            System.out.println(" Henuz aktif arka plan uyarisi bulunmuyor.");
        } else {
            for (int i = 0; i < uyarilar.size(); i++) {
                System.out.println(" " + (i + 1) + ". " + uyarilar.get(i));
            }
            boolean temizle = evetHayirOku("Goruntulenen arka plan uyarilarini temizlemek ister misiniz? (E/H): ");
            if (temizle) {
                depo.arkaPlanUyarilariniTemizle();
                System.out.println("Arka plan uyari listesi temizlendi.");
            }
        }
    }

    // Menu 10: 4x10 kabin tablosunu gosterir, ardindan 3 thread'li yuk simulasyonu veya race condition testi calistirir
    private static void kabinPlaniVeYukSimulasyonu(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 10. KABIN DOLULUK PLANI, YUK SIMULASYONU VE RACE CONDITION TESTI ---");
        System.out.println(depo.kabinPlaniMetniOlustur());

        System.out.println("Alt Islem Seciniz:");
        System.out.println(" 1 - Hedef Sunucu Es Zamanli Yuk Simulasyonu (3 Thread - synchronized)");
        System.out.println(" 2 - Senkronizasyon Karsilastirma Testi (Race Condition: Kilitsiz vs synchronized)");
        System.out.println(" 0 - Ana Menuye Don");
        int altSecim = tamSayiOku("Alt seciminiz (0-2): ", 0, 2);

        if (altSecim == 0) {
            return;
        }
        if (altSecim == 2) {
            System.out.println("\n--- RACE CONDITION (KAYIP GUNCELLEME) KARSILASTIRMA TESTI ---");
            List<String> testRaporu = YukSimulasyonGorevi.raceConditionKarsilastirmaTestiCalistir(4, 5000);
            System.out.println("----------------------------------------------------------------------");
            for (String satir : testRaporu) {
                System.out.println(" " + satir);
            }
            System.out.println(" Aciklama: synchronized kullanilmadiginda birden fazla thread ayni anda");
            System.out.println(" sayaci okuyup uzerine yazdigi icin binlerce guncelleme kaybolur (Lost Update).");
            System.out.println("----------------------------------------------------------------------");
            return;
        }

        List<Sunucu> tumSunucular = depo.tumSunuculariGetir();
        if (tumSunucular.isEmpty()) {
            System.out.println("Yuk simulasyonu icin sistemde kayitli sunucu bulunmuyor.");
            return;
        }

        System.out.print("Yuk simulasyonu yapilacak Sunucu ID (Bos gecerseniz ilk aktif sunucu secilir): ");
        String girilenId = KLAVYE.nextLine().trim().toUpperCase(Locale.ROOT);

        try {
            Sunucu hedefSunucu = null;
            if (girilenId.isEmpty()) {
                // Kullanici ID yazmadan Enter'a bastiysa ilk buldugumuz AKTIF sunucuyu break ile seciyoruz
                for (Sunucu s : tumSunucular) {
                    if ("AKTIF".equalsIgnoreCase(s.getDurum())) {
                        hedefSunucu = s;
                        break;
                    }
                }
                if (hedefSunucu == null) {
                    hedefSunucu = tumSunucular.get(0);
                }
            } else {
                hedefSunucu = depo.sunucuBul(girilenId);
            }

            float baslangicCpu = hedefSunucu.getCpuYukYuzdesi();
            long baslangicSure = hedefSunucu.getCalismaSuresiSaniye();
            long baslangicToplamIstek = Sunucu.getToplamIslenenIstekSayisi();

            System.out.println("\nHedef Sunucu: " + hedefSunucu.getSunucuId() + " (" + hedefSunucu.getSunucuAdi() + ")");
            System.out.printf(Locale.US, "Baslangic -> CPU: %%%.2f | Calisma Suresi: %d sn | Genel Toplam Istek: %d%n",
                    baslangicCpu, baslangicSure, baslangicToplamIstek);
            System.out.println("3 es zamanli istemci is parcacigi baslatiliyor...");

            // Ayni sunucuya es zamanli istek gonderecek 3 ayri Runnable gorevi ve Thread olusturuyoruz
            YukSimulasyonGorevi gorev1 = new YukSimulasyonGorevi("Istemci-WebTrafik", hedefSunucu, 10, 0.8f);
            YukSimulasyonGorevi gorev2 = new YukSimulasyonGorevi("Istemci-ApiSorgu", hedefSunucu, 10, 0.6f);
            YukSimulasyonGorevi gorev3 = new YukSimulasyonGorevi(hedefSunucu, 10, 0.5f);

            Thread t1 = new Thread(gorev1, "YukThread-1");
            Thread t2 = new Thread(gorev2, "YukThread-2");
            Thread t3 = new Thread(gorev3, "YukThread-3");

            t1.start();
            t2.start();
            t3.start();

            // Sonuclari ekrana basmadan once 3 thread'in de bitmesini join ile beklet
            try {
                t1.join();
                t2.join();
                t3.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Yuk simulasyonu beklenirken kesinti olustu.");
            }

            float sonCpu = hedefSunucu.getCpuYukYuzdesi();
            long sonSure = hedefSunucu.getCalismaSuresiSaniye();
            long sonToplamIstek = Sunucu.getToplamIslenenIstekSayisi();

            System.out.println("Simulasyon tamamlandi:");
            System.out.println(" - " + gorev1.getIstemciAdi() + ": " + gorev1.getTamamlananIstekSayisi() + " istek islendi.");
            System.out.println(" - " + gorev2.getIstemciAdi() + ": " + gorev2.getTamamlananIstekSayisi() + " istek islendi.");
            System.out.println(" - " + gorev3.getIstemciAdi() + ": " + gorev3.getTamamlananIstekSayisi() + " istek islendi.");
            System.out.println("----------------------------------------------------------------------");
            System.out.printf(Locale.US, "CPU Yuku Degisimi     : %%%.2f -> %%%.2f (Fark: %+.2f%%)%n",
                    baslangicCpu, sonCpu, (sonCpu - baslangicCpu));
            System.out.printf(Locale.US, "Calisma Suresi        : %d sn -> %d sn (+%d sn)%n",
                    baslangicSure, sonSure, (sonSure - baslangicSure));
            System.out.printf(Locale.US, "Toplam Islenen Istek  : %d -> %d (+%d istek)%n",
                    baslangicToplamIstek, sonToplamIstek, (sonToplamIstek - baslangicToplamIstek));
            System.out.println("----------------------------------------------------------------------");

            boolean kaliciKaydet = evetHayirOku(
                    "Simulasyon sonrasi olusan yeni CPU yuku kalici olarak kaydedilsin mi? (E/H): ");
            if (kaliciKaydet) {
                verileriKaydet(depo);
                System.out.println("Yeni yuk degerleri diske kaydedildi.");
            } else {
                hedefSunucu.setCpuYukYuzdesi(baslangicCpu);
                hedefSunucu.setCalismaSuresiSaniye(baslangicSure);
                System.out.printf(Locale.US,
                        "Test tamamlandi; %s baslangic CPU yukune (%%%.2f) geri donduruldu.%n",
                        hedefSunucu.getSunucuId(), baslangicCpu);
            }
        } catch (SunucuBulunamadiException e) {
            System.out.println("Simulasyon Hatasi [" + e.getArananAnahtar() + "]: " + e.getMessage());
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Simulasyon Hatasi (Gecersiz Veri): " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Simulasyon sirasinda beklenmeyen hata: " + e.getMessage());
        }
    }

    // Menu 11: ExecutorService thread havuzu ile tum sunuculari paralel olarak kontrol edip raporu yazdirir
    private static void paralelSaglikDenetimiCalistir(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 11. PARALEL SUNUCU SAGLIK DENETIMI (EXECUTORSERVICE THREAD HAVUZU) ---");
        List<Sunucu> sunucular = depo.tumSunuculariGetir();
        if (sunucular.isEmpty()) {
            System.out.println("Sistemde denetlenecek kayitli sunucu bulunmamaktadir.");
            return;
        }

        System.out.print("Thread havuzu isci sayisi (1-" + ParalelSaglikDenetleyici.MAKS_HAVUZ_BOYUTU
                + ", Varsayilan " + ParalelSaglikDenetleyici.VARSAYILAN_HAVUZ_BOYUTU
                + " icin Enter'a basiniz): ");
        String giris = KLAVYE.nextLine().trim();

        try {
            List<String> raporSatirlari;
            if (giris.isEmpty()) {
                raporSatirlari = ParalelSaglikDenetleyici.paralelDenetimCalistir(sunucular);
            } else {
                int havuzBoyutu = Integer.parseInt(giris);
                raporSatirlari = ParalelSaglikDenetleyici.paralelDenetimCalistir(sunucular, havuzBoyutu);
            }

            System.out.println("----------------------------------------------------------------------");
            for (int i = 0; i < raporSatirlari.size(); i++) {
                if (i == raporSatirlari.size() - 1 && raporSatirlari.size() > 1) {
                    System.out.println("----------------------------------------------------------------------");
                }
                System.out.println(raporSatirlari.get(i));
            }
            System.out.println("----------------------------------------------------------------------");
        } catch (NumberFormatException e) {
            System.out.println("Gecersiz sayi formati! Havuz boyutu tam sayi olmalidir.");
        } catch (GecersizSunucuVerisiException e) {
            System.out.println("Havuz Parametre Hatasi: " + e.getMessage());
        } catch (Exception e) {
            System.out.println("Paralel saglik denetimi sirasinda hata olustu: " + e.getMessage());
        }
    }

    // Menu 12: Stream API ile genel istatistik raporu veya Lambda (Predicate.and) ile coklu filtreleme yapar
    private static void streamAnalizVeFiltrelemeMenusu(VeriMerkeziDeposu depo) {
        System.out.println("\n--- 12. GELISMIS ANALIZ VE DINAMIK FILTRELEME (STREAM API & LAMBDA) ---");
        List<Sunucu> sunucular = depo.tumSunuculariGetir();
        if (sunucular.isEmpty()) {
            System.out.println("Sistemde analiz edilecek kayitli sunucu bulunmamaktadir.");
            return;
        }

        System.out.println(" 1 - Genel Stream Istatistik, Kabin Gruplama ve SLA Raporu");
        System.out.println(" 2 - Cok Kriterli Dinamik Lambda Filtreleme (Predicate.and)");
        int altSecim = tamSayiOku("Alt islem secimi (1-2): ", 1, 2);

        if (altSecim == 1) {
            List<String> rapor = StreamAnalizRaporlayici.genelStreamRaporuUret(
                    sunucular,
                    depo.tumBakimKayitlariniGetir()
            );
            System.out.println("----------------------------------------------------------------------");
            rapor.forEach(satir -> System.out.println(satir));
            System.out.println("----------------------------------------------------------------------");
        } else {
            int minRam = tamSayiOku("Minimum RAM Miktari GB (0-" + Sunucu.MAKS_RAM_GB + "): ",
                    0, Sunucu.MAKS_RAM_GB);
            double minPerformans = ondalikSayiOku("Minimum Performans Puani (0.0-100.0): ", 0.0, 100.0);
            boolean sadeceYedekli = evetHayirOku("Yalnizca Yedekli PSU Olanlar Listelensin mi? (E/H): ");

            List<String> eslesenler = StreamAnalizRaporlayici.cokKriterliLambdaFiltrele(
                    sunucular,
                    minRam,
                    minPerformans,
                    sadeceYedekli
            );

            System.out.println("----------------------------------------------------------------------");
            if (eslesenler.isEmpty()) {
                System.out.println("Belirtilen Lambda filtre kosullarina uyan sunucu bulunamadi.");
            } else {
                System.out.println("Eslesen Sunucu Sayisi: " + eslesenler.size()
                        + " (Performans Puanina Gore Azalan):");
                eslesenler.forEach(satir -> System.out.println("  -> " + satir));
            }
            System.out.println("----------------------------------------------------------------------");
        }
    }
}
