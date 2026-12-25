package util;

import exception.GecersizSunucuVerisiException;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import model.ArizaBakimi;
import model.BakimKaydi;
import model.DepolamaSunucusu;
import model.PeriyodikBakim;
import model.Sunucu;
import model.UygulamaSunucusu;
import model.VeritabaniSunucusu;
import model.WebSunucusu;

// Sunucu ve bakim verilerini metin dosyalarindan okuma ve dosyalara kaydetme islerini yapan sinif
public final class DosyaIslemleri {

    // Farkli isletim sistemlerinde sorun cikmamasi icin dosya yollarini File.separator ile birlestirdik
    public static final String VERI_KLASORU = "veri";
    public static final String SUNUCU_DOSYASI = VERI_KLASORU + File.separator + "sunucular.txt";
    public static final String BAKIM_DOSYASI = VERI_KLASORU + File.separator + "bakimlar.txt";

    private static final String SUNUCU_DOSYA_BASLIGI = "# Sunucu Kayit Dosyasi (Ayrac: ;)";
    private static final String BAKIM_DOSYA_BASLIGI = "# Bakim Kayit Dosyasi (Ayrac: ;)";

    // Sadece static metotlar kullanildigi icin yapiciyi private yaptik
    private DosyaIslemleri() {
    }

    // Okunan satirin bos olmadigini ve '#' ile baslayan aciklama satiri olmadigini kontrol eder
    private static boolean satirBicimiGecerliMi(String satir) {
        if (satir == null) {
            return false;
        }
        String temizSatir = satir.trim();
        return !temizSatir.isEmpty() && !temizSatir.startsWith("#") && temizSatir.contains(";");
    }

    // Yazma isleminden once veri klasoru yoksa otomatik olusturur
    private static void veriKlasorunuHazirla() {
        File klasor = new File(VERI_KLASORU);
        if (!klasor.exists()) {
            klasor.mkdirs();
        }
    }

    // Varsayilan sunucular.txt dosyasindan tum sunuculari okur
    public static List<Sunucu> sunuculariDosyadanOku() {
        return sunuculariDosyadanOku(SUNUCU_DOSYASI);
    }

    // Verilen yoldaki dosyayi BufferedReader ile satir satir okuyup turune gore sunucu nesneleri olusturur
    public static List<Sunucu> sunuculariDosyadanOku(String dosyaYolu) {
        List<Sunucu> sunucular = new ArrayList<>();
        if (dosyaYolu == null || dosyaYolu.trim().isEmpty()) {
            return sunucular;
        }
        File dosya = new File(dosyaYolu.trim());
        if (!dosya.exists() || !dosya.isFile()) {
            return sunucular;
        }

        // Dosya islem bitince otomatik kapansin diye try-with-resources kullandik
        try (BufferedReader br = new BufferedReader(new FileReader(dosya))) {
            String satir;
            int satirNo = 0;

            while ((satir = br.readLine()) != null) {
                satirNo++;
                if (!satirBicimiGecerliMi(satir)) {
                    continue;
                }

                // Satiri ';' karakterine gore bolup ortak alanlari sirasiyla okuyoruz
                String[] p = satir.split(";");
                try {
                    String tur = p[0].trim().toUpperCase(Locale.ROOT);
                    String sunucuId = p[1].trim();
                    String sunucuAdi = p[2].trim();
                    String ipAdresi = p[3].trim();
                    int port = Integer.parseInt(p[4].trim());
                    short cpuCekirdekSayisi = Short.parseShort(p[5].trim());
                    int ramGb = Integer.parseInt(p[6].trim());
                    long calismaSuresiSaniye = Long.parseLong(p[7].trim());
                    float cpuYukYuzdesi = Float.parseFloat(p[8].trim());
                    double saatlikEnerjiMaliyeti = Double.parseDouble(p[9].trim());
                    String kabinMetni = p[10].trim();
                    if (kabinMetni.isEmpty()) {
                        throw new GecersizSunucuVerisiException("kabinKodu", "Kabin kodu bos olamaz.");
                    }
                    char kabinKodu = kabinMetni.charAt(0);
                    byte kabinSlotNo = Byte.parseByte(p[11].trim());
                    boolean yedekliGucKaynagi = Boolean.parseBoolean(p[12].trim());
                    String durum = p[13].trim();
                    LocalDate sonBakimTarihi = SistemAraclari.tarihCozumle(p[14].trim());
                    LocalDate sonrakiBakimTarihi = SistemAraclari.tarihCozumle(p[15].trim());

                    Sunucu sunucu;
                    String mimari = Sunucu.VARSAYILAN_MIMARI;

                    // Ilk sutundaki tur etiketine gore hangi alt sinifi olusturacagimizi seciyoruz
                    switch (tur) {
                        case "WEB":
                            String webDomain = p[16].trim();
                            String webProtokol = p[17].trim();
                            int webMaksBaglanti = Integer.parseInt(p[18].trim());
                            boolean webSsl = Boolean.parseBoolean(p[19].trim());
                            if (p.length >= 21 && !p[20].trim().isEmpty()) {
                                mimari = p[20].trim();
                            }
                            sunucu = new WebSunucusu(
                                    sunucuId, sunucuAdi, ipAdresi, port,
                                    cpuCekirdekSayisi, ramGb, calismaSuresiSaniye,
                                    cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                                    kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                                    durum, sonBakimTarihi, sonrakiBakimTarihi,
                                    webDomain, webProtokol, webMaksBaglanti, webSsl
                            );
                            break;

                        case "APP":
                            String appDomain = p[16].trim();
                            String appProtokol = p[17].trim();
                            int appMaksBaglanti = Integer.parseInt(p[18].trim());
                            boolean appSsl = Boolean.parseBoolean(p[19].trim());
                            String calismaOrtami = p[20].trim();
                            String uygulamaSurumu = p[21].trim();
                            int aktifServisSayisi = Integer.parseInt(p[22].trim());
                            boolean otomatikOlcekleme = Boolean.parseBoolean(p[23].trim());
                            if (p.length >= 25 && !p[24].trim().isEmpty()) {
                                mimari = p[24].trim();
                            }
                            sunucu = new UygulamaSunucusu(
                                    sunucuId, sunucuAdi, ipAdresi, port,
                                    cpuCekirdekSayisi, ramGb, calismaSuresiSaniye,
                                    cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                                    kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                                    durum, sonBakimTarihi, sonrakiBakimTarihi,
                                    appDomain, appProtokol, appMaksBaglanti, appSsl,
                                    calismaOrtami, uygulamaSurumu, aktifServisSayisi, otomatikOlcekleme
                            );
                            break;

                        case "DB":
                            String dbMotoru = p[16].trim();
                            int dbHavuz = Integer.parseInt(p[17].trim());
                            int dbAktifSorgu = Integer.parseInt(p[18].trim());
                            boolean dbYedekleme = Boolean.parseBoolean(p[19].trim());
                            if (p.length >= 21 && !p[20].trim().isEmpty()) {
                                mimari = p[20].trim();
                            }
                            sunucu = new VeritabaniSunucusu(
                                    sunucuId, sunucuAdi, ipAdresi, port,
                                    cpuCekirdekSayisi, ramGb, calismaSuresiSaniye,
                                    cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                                    kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                                    durum, sonBakimTarihi, sonrakiBakimTarihi,
                                    dbMotoru, dbHavuz, dbAktifSorgu, dbYedekleme
                            );
                            break;

                        case "DEPOLAMA":
                            String depMotoru = p[16].trim();
                            int depHavuz = Integer.parseInt(p[17].trim());
                            int depAktifSorgu = Integer.parseInt(p[18].trim());
                            boolean depYedekleme = Boolean.parseBoolean(p[19].trim());
                            double toplamAlanTb = Double.parseDouble(p[20].trim());
                            double kullanilanAlanTb = Double.parseDouble(p[21].trim());
                            byte raidSeviyesi = Byte.parseByte(p[22].trim());
                            boolean sifrelemeAktifMi = Boolean.parseBoolean(p[23].trim());
                            if (p.length >= 25 && !p[24].trim().isEmpty()) {
                                mimari = p[24].trim();
                            }
                            sunucu = new DepolamaSunucusu(
                                    sunucuId, sunucuAdi, ipAdresi, port,
                                    cpuCekirdekSayisi, ramGb, calismaSuresiSaniye,
                                    cpuYukYuzdesi, saatlikEnerjiMaliyeti,
                                    kabinKodu, kabinSlotNo, yedekliGucKaynagi,
                                    durum, sonBakimTarihi, sonrakiBakimTarihi,
                                    depMotoru, depHavuz, depAktifSorgu, depYedekleme,
                                    toplamAlanTb, kullanilanAlanTb, raidSeviyesi, sifrelemeAktifMi
                            );
                            break;

                        default:
                            System.err.println("Sunucu dosyasi satir " + satirNo
                                    + " atlandi (bilinmeyen tur): " + tur);
                            continue;
                    }

                    // Ic sinif olan DonanimProfili nesnesini olusturup sunucuya bagliyoruz
                    sunucu.setDonanimProfili(sunucu.new DonanimProfili(mimari));
                    sunucular.add(sunucu);
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    System.err.println("Sunucu dosyasi satir " + satirNo
                            + " okunamadi (format/sutun hatasi): " + e.getMessage());
                } catch (GecersizSunucuVerisiException e) {
                    System.err.println("Sunucu dosyasi satir " + satirNo
                            + " atlandi (gecersiz veri): " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Sunucu dosyasi okunurken I/O hatasi olustu: " + e.getMessage());
        }

        return sunucular;
    }

    // Listedeki tum sunuculari BufferedWriter ile sunucular.txt dosyasina kaydeder
    public static void sunuculariDosyayaYaz(List<Sunucu> sunucular) {
        veriKlasorunuHazirla();
        File dosya = new File(SUNUCU_DOSYASI);

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(dosya))) {
            bw.write(SUNUCU_DOSYA_BASLIGI);
            bw.newLine();
            if (sunucular != null) {
                for (Sunucu sunucu : sunucular) {
                    if (sunucu != null) {
                        bw.write(sunucu.dosyaSatiriUret());
                        bw.newLine();
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Sunucu dosyasi yazilirken I/O hatasi olustu: " + e.getMessage());
        }
    }

    // Varsayilan bakimlar.txt dosyasindan bakim kayitlarini okur
    public static List<BakimKaydi> bakimlariDosyadanOku() {
        return bakimlariDosyadanOku(BAKIM_DOSYASI);
    }

    // Verilen yoldaki bakim dosyasini Scanner ile okuyup PeriyodikBakim veya ArizaBakimi listesi dondurur
    public static List<BakimKaydi> bakimlariDosyadanOku(String dosyaYolu) {
        List<BakimKaydi> kayitlar = new ArrayList<>();
        if (dosyaYolu == null || dosyaYolu.trim().isEmpty()) {
            return kayitlar;
        }
        File dosya = new File(dosyaYolu.trim());
        if (!dosya.exists() || !dosya.isFile()) {
            return kayitlar;
        }

        Scanner dosyaScanner = null;
        try {
            dosyaScanner = new Scanner(dosya);
            int satirNo = 0;

            // Dosyada okunacak satir kalmayana kadar hasNextLine ile ilerliyoruz
            while (dosyaScanner.hasNextLine()) {
                String satir = dosyaScanner.nextLine();
                satirNo++;

                if (!satirBicimiGecerliMi(satir)) {
                    continue;
                }

                String[] p = satir.split(";");
                try {
                    String tur = p[0].trim().toUpperCase(Locale.ROOT);
                    int kayitNo = Integer.parseInt(p[1].trim());
                    String sunucuId = p[2].trim();
                    LocalDateTime islemZamani = SistemAraclari.tarihSaatCozumle(p[3].trim());
                    String teknisyenAdi = p[4].trim();
                    String aciklama = p[5].trim();

                    BakimKaydi kayit;

                    switch (tur) {
                        case "PERIYODIK":
                            int periyotGun = Integer.parseInt(p[6].trim());
                            int kontrolEdilenBilesenSayisi = Integer.parseInt(p[7].trim());
                            boolean yazilimGuncellendiMi = Boolean.parseBoolean(p[8].trim());
                            double sabitServisUcreti = Double.parseDouble(p[9].trim());
                            kayit = new PeriyodikBakim(
                                    kayitNo, sunucuId, islemZamani, teknisyenAdi, aciklama,
                                    periyotGun, kontrolEdilenBilesenSayisi,
                                    yazilimGuncellendiMi, sabitServisUcreti
                            );
                            break;

                        case "ARIZA":
                            String arizaKodu = p[6].trim();
                            int kesintiSuresiDakika = Integer.parseInt(p[7].trim());
                            double parcaDegisimMaliyeti = Double.parseDouble(p[8].trim());
                            String mudahaleDurumu = p[9].trim();
                            kayit = new ArizaBakimi(
                                    kayitNo, sunucuId, islemZamani, teknisyenAdi, aciklama,
                                    arizaKodu, kesintiSuresiDakika,
                                    parcaDegisimMaliyeti, mudahaleDurumu
                            );
                            break;

                        default:
                            System.err.println("Bakim dosyasi satir " + satirNo
                                    + " atlandi (bilinmeyen tur): " + tur);
                            continue;
                    }

                    kayitlar.add(kayit);
                } catch (NumberFormatException | ArrayIndexOutOfBoundsException e) {
                    System.err.println("Bakim dosyasi satir " + satirNo
                            + " okunamadi (format/sutun hatasi): " + e.getMessage());
                } catch (GecersizSunucuVerisiException e) {
                    System.err.println("Bakim dosyasi satir " + satirNo
                            + " atlandi (gecersiz veri): " + e.getMessage());
                }
            }
        } catch (FileNotFoundException e) {
            System.err.println("Bakim dosyasi bulunamadi: " + e.getMessage());
        } finally {
            // Hata olsa da olmasa da acilan Scanner nesnesini finally icinde kapatiyoruz
            if (dosyaScanner != null) {
                dosyaScanner.close();
            }
        }

        return kayitlar;
    }

    // Tum sunucularin bakim gecmisini dolasarak bakimlar.txt dosyasina yazar
    public static void bakimlariDosyayaYaz(Map<String, List<BakimKaydi>> bakimMap) {
        veriKlasorunuHazirla();
        File dosya = new File(BAKIM_DOSYASI);

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(dosya))) {
            bw.write(BAKIM_DOSYA_BASLIGI);
            bw.newLine();
            if (bakimMap != null) {
                for (Map.Entry<String, List<BakimKaydi>> girdi : bakimMap.entrySet()) {
                    List<BakimKaydi> kayitListesi = girdi.getValue();
                    if (kayitListesi != null) {
                        for (BakimKaydi kayit : kayitListesi) {
                            if (kayit != null) {
                                bw.write(kayit.dosyaSatiriUret());
                                bw.newLine();
                            }
                        }
                    }
                }
            }
        } catch (IOException e) {
            System.err.println("Bakim dosyasi yazilirken I/O hatasi olustu: " + e.getMessage());
        }
    }
}
