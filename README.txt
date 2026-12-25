BMT-209 NESNE YONELIMLI PROGRAMLAMA DONEM PROJESI
PROJE ADI : SUNUCU DURUM VE BAKIM TAKIP SISTEMI
1. GRUP UYELERI (Furkan Solak - Taha Erdem Bozkurt)
-------------------------------------------------------------------------
	1. Ogrenci- Taha Erdem Bozkurt: 
  Sorumluluk: model ve exception paketleri, kalitim hiyerarsileri,
              arayuzler, polimorfik bakim periyotlari, Comparable/Comparator,
              SunucuGrubu<T>, StreamAnalizRaporlayici (Stream API & Lambda Bonus),
              SistemAraclari
	2. Ogrenci- Furkan Solak: 
  Sorumluluk: VeriMerkeziDeposu (Singleton, 4x10 Kabin Matrisi & tekil uyari yonetimi),
              BakimUyariThread, YukSimulasyonGorevi (Yuk Simulasyonu & Race Condition Testi),
              ParalelSaglikDenetleyici (ExecutorService Bonus),
              VeriMerkeziSwingPaneli (Swing GUI Bonus),
              DosyaIslemleri, app.Main


2. KULLANILAN JAVA SURUMU VE TEKNIK GEREKSINIMLER
------------------------------------------------------------------------
- Gelistirme ve Test Surumu : OpenJDK 27 (-Xlint:all ile 0 uyari; Java SE 8,
  11, 17, 21 ve uzeri tum standart JDK surumleriyle %100 uyumludur).
- Harici Kutuphane          : Yoktur (Yalnizca standart Java SE API kullanilmistir).
- Karakter Kodlamasi        : UTF-8


3. PROJE KLASOR VE PAKET YAPISI (5 Paket, 24 Java Sinifi/Arayuzu)
------------------------------------------------------------------------
ProjeKokDizini/
├── README.txt
├── veri/
│   ├── sunucular.txt                       (Baslangic sunucu ve donanim mimarisi kayitlari)
│   └── bakimlar.txt                        (Baslangic periyodik ve ariza bakim kayitlari)
└── src/
    ├── app/
    │   ├── Main.java                       (Ana sinif ve 14 secenekli [1-13 ve 0] konsol menusu)
    │   └── VeriMerkeziSwingPaneli.java     (JFrame/JTable/4x10 Kabin Matrisi Swing GUI - Bolum 13 Bonus)
    ├── exception/
    │   ├── SunucuBulunamadiException.java      (Checked ozel istisna)
    │   └── GecersizSunucuVerisiException.java  (Unchecked ozel istisna)
    ├── model/
    │   ├── Izlenebilir.java                    (Interface #1: Durum ve kritiklik izleme sozlesmesi)
    │   ├── BakimYapilabilir.java               (Interface #2: Polimorfik bakim sozlesmesi)
    │   ├── Sunucu.java                         (Abstract ust sinif #1 + DonanimProfili uye ic sinifi)
    │   ├── WebSunucusu.java                    (2. seviye alt sinif - 90 gun bakim periyodu)
    │   ├── UygulamaSunucusu.java               (3. seviye alt sinif - 60 gun bakim periyodu)
    │   ├── VeritabaniSunucusu.java             (2. seviye alt sinif - 45 gun bakim periyodu)
    │   ├── DepolamaSunucusu.java               (3. seviye alt sinif - 30 gun bakim periyodu)
    │   ├── BakimKaydi.java                     (Abstract ust sinif #2)
    │   ├── PeriyodikBakim.java                 (Bakim alt sinifi #1)
    │   ├── ArizaBakimi.java                    (Bakim alt sinifi #2 + implements Izlenebilir)
    │   ├── BakimTarihiComparator.java          (Comparator #1: Sonraki bakim tarihine gore)
    │   └── CpuYukuComparator.java              (Comparator #2: CPU yukune gore azalan)
    ├── service/
    │   ├── SunucuGrubu.java                    (Bounded Generic sinif <T extends Sunucu>)
    │   ├── StreamAnalizRaporlayici.java        (Stream API & Lambda analizi - Bolum 13 Bonus)
    │   ├── VeriMerkeziDeposu.java              (Thread-safe Eager Singleton, Sunucu[4][10] & tekil uyarilar)
    │   ├── BakimUyariThread.java               (Daemon arka plan tarama thread'i - extends Thread)
    │   ├── YukSimulasyonGorevi.java            (Es zamanli yuk simulasyonu & Race Condition testi - Runnable)
    │   └── ParalelSaglikDenetleyici.java       (Salt okunur ExecutorService thread havuzu - Bolum 13 Bonus)
    └── util/
        ├── SistemAraclari.java                 (Utility #1: Tarih, Generic metotlar, Wildcard & instanceof)
        └── DosyaIslemleri.java                 (Utility #2: Baslik korumali BufferedReader/Writer & Scanner I/O)


4. KONSOL ANA MENU OZETI (1-13 VE 0)
-------------------------------------------------------------------------
 1  - Yeni Sunucu Ekle (Tur secimi, polimorfik bakim periyodu ve DonanimProfili mimari secimi)
 2  - Sunuculari Listele ve Sirala (Comparable, 2 ayri Comparator ve Anonim Comparator)
 3  - Sunucu Bilgilerini Goruntule (DonanimProfili ve instanceof downcasting detay incelemesi)
 4  - Sunucu Bilgilerini Guncelle (Ad, IP cakisma kontrolu, Port, RAM ve islemci mimarisi)
 5  - Sunucu Sil (Koleksiyonlardan, bakim gecmisinden ve 4x10 kabin slotundan temizleme)
 6  - Sunucu Durumunu Degistir (Izlenebilir referansiyla AKTIF / PASIF / ARIZALI / BAKIMDA)
 7  - Bakim Kaydi Ekle (PeriyodikBakim veya ArizaBakimi + otomatik sonraki bakim tarihi)
 8  - Bakim Kayitlarini Goruntule ve Ariza Kaydi Mudahale Durumunu Guncelle (ACIK/INCELENIYOR/COZULDU)
 9  - Bakim Gerekenler, Yaklasan Bakimlar, Kritik Izlenebilir Varliklar ve SunucuGrubu<T> Analizi
 10 - 4x10 Kabin Doluluk Plani, 3 Thread Yuk Simulasyonu ve Canli Race Condition Karsilastirma Testi
 11 - Paralel Sunucu Saglik Denetimi (ExecutorService, Callable & Future - Bolum 13 Bonus)
 12 - Gelismis Analiz ve Dinamik Filtreleme (Stream API, Collectors & Predicate.and - Bolum 13 Bonus)
 13 - Grafiksel Izleme ve Yonetim Paneli (Swing JFrame, JTable & 4x10 Gorsel Kabin - Bolum 13 Bonus)
 0  - Kaydet ve Cikis (Dosyalara yazma ve BakimUyariThread icin interrupt() + join() ile temiz kapanis)


5. KOMUT SATIRINDAN DERLEME VE CALISTIRMA TALIMATLARI
-----------------------------------------------------------------------
ONEMLI: Program goreli dosya yolu ("veri" + File.separator + "sunucular.txt")
kullandigi icin komutlar mutlaka PROJE KOK DIZININDE (`src` ve `veri`
klasorlerinin bulundugu klasorde) calistirilmalidir.

A) Windows (CMD veya PowerShell):
   1. Proje kok dizinine gidin (orn. OOP_Project veya zip'ten cikan klasor):
      cd OOP_Project

   2. Kaynak kodlari `out` klasorune derleyin:
      javac -encoding UTF-8 -d out -sourcepath src src\app\Main.java

   3. Uygulamayi baslatin:
      java -cp out app.Main

B) Linux / macOS (Terminal):
   1. Proje kok dizinine gidin (orn. OOP_Project veya zip'ten cikan klasor):
      cd OOP_Project

   2. Kaynak kodlari `out` klasorune derleyin:
      javac -encoding UTF-8 -d out -sourcepath src src/app/Main.java

   3. Uygulamayi baslatin:
      java -cp out app.Main


6. IDE (INTELLIJ IDEA / ECLIPSE / VS CODE) ILE CALISTIRMA
---------------------------------------------------------------------
1. IDE'de `File -> Open` menusuyle dogrudan `src` veya ust klasoru DEGIL,
   proje kok klasorunu (`OOP_Project`) aciniz.
2. `src` klasorunun kaynak dizini (Sources Root) olarak tanimli oldugundan ve
   calisma dizininin (Working Directory) proje kok klasoru oldugundan emin olunuz.
3. `src/app/Main.java` dosyasini acip `Run 'Main.main()'` secenegiyle baslatiniz.
4. Acilista `veri/sunucular.txt` icinden 6 sunucu ve `veri/bakimlar.txt` icinden
   5 bakim kaydi otomatik yuklenecek; arka planda `BakimUyariThread` calismaya
   baslayacaktir. Menuden `0` secildiginde tum degisiklikler dosyalara kaydedilir
   ve arka plan is parcacigi `join()` ile guvenli bicimde kapatilir.