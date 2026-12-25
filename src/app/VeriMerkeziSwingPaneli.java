package app;

import exception.GecersizSunucuVerisiException;
import exception.SunucuBulunamadiException;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import model.BakimKaydi;
import model.Izlenebilir;
import model.PeriyodikBakim;
import model.Sunucu;
import service.ParalelSaglikDenetleyici;
import service.StreamAnalizRaporlayici;
import service.VeriMerkeziDeposu;
import util.DosyaIslemleri;
import util.SistemAraclari;

// Sunuculari tablo halinde, 4x10 gorsel kabin izgarasinda ve rapor ekraninda gosteren Swing penceresi.
// Konsol menusuyle ayni VeriMerkeziDeposu nesnesini kullandigi icin yapilan degisiklikler ikisine de yansir.
public final class VeriMerkeziSwingPaneli extends JFrame {

    private static final long serialVersionUID = 1L;

    // Sunucu durumlarina gore tablo ve kabin butonlarinda kullandigimiz arka plan renkleri
    private static final Color RENK_AKTIF = new Color(212, 237, 218);
    private static final Color RENK_BAKIMDA = new Color(255, 243, 205);
    private static final Color RENK_ARIZALI = new Color(248, 215, 218);
    private static final Color RENK_PASIF = new Color(226, 227, 229);
    private static final Color RENK_BOS_SLOT = new Color(245, 246, 248);

    private final transient VeriMerkeziDeposu depo;

    // Ust kisimdaki ozet bilgi kutularinin etiketleri
    private final JLabel lblToplamSunucu = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblKritikVarlik = new JLabel("0", SwingConstants.CENTER);
    private final JLabel lblOrtalamaPerformans = new JLabel("0.00", SwingConstants.CENTER);
    private final JLabel lblToplamIstek = new JLabel("0", SwingConstants.CENTER);

    // 1. sekmedeki arama, tablo ve hizli bakim formu bilesenleri
    private final JTextField txtArama = new JTextField(16);
    private final JComboBox<String> cmbDurum = new JComboBox<>(
            new String[]{"AKTIF", "PASIF", "ARIZALI", "BAKIMDA"}
    );
    private final DefaultTableModel tabloModeli;
    private final JTable sunucuTablosu;

    private final JTextField txtTeknisyen = new JTextField("Sistem Uzmani", 11);
    private final JTextField txtBakimAciklama = new JTextField("Rutin GUI kontrolu ve temizlik", 18);
    private final JTextField txtPeriyotGun = new JTextField("90", 4);
    private final JTextField txtServisUcreti = new JTextField("1200.0", 6);

    // 2. sekmedeki 4x10 kabin gorunumu paneli
    private final JPanel kabinIzgaraPaneli = new JPanel(new GridLayout(4, 11, 6, 6));

    // 3. sekmedeki rapor metin alani
    private final JTextArea txtRaporAlani = new JTextArea();

    // En alttaki bilgi satiri
    private final JLabel lblDurumCubugu = new JLabel("Hazir.");

    // Sunucunun durum metnine gore uygun rengi secip dondurur
    private static Color durumRengiGetir(String durumMetni) {
        if ("ARIZALI".equals(durumMetni)) {
            return RENK_ARIZALI;
        }
        if ("BAKIMDA".equals(durumMetni)) {
            return RENK_BAKIMDA;
        }
        if ("PASIF".equals(durumMetni)) {
            return RENK_PASIF;
        }
        if ("AKTIF".equals(durumMetni)) {
            return RENK_AKTIF;
        }
        return Color.WHITE;
    }

    // Tablodaki Durum sutununun arka planini sunucu durumuna gore boyayan yardimci ic sinif
    private static final class DurumHucresiBoyayici extends DefaultTableCellRenderer {

        private static final long serialVersionUID = 1L;

        // Satir secili degilse hucrenin arka plan rengini duruma gore degistirir
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {
            Component hucre = super.getTableCellRendererComponent(
                    table, value, isSelected, hasFocus, row, column);
            if (!isSelected) {
                String durumMetni = (value != null) ? value.toString() : "";
                hucre.setBackground(durumRengiGetir(durumMetni));
            }
            return hucre;
        }
    }

    // Pencere ayarlarini, tablo modelini ve sekmeleri hazirlayan yapici metot
    public VeriMerkeziSwingPaneli(VeriMerkeziDeposu depo) {
        super("BMT-209 Sunucu Durum ve Bakim Takip Sistemi - Swing Yonetim Paneli");
        this.depo = (depo != null) ? depo : VeriMerkeziDeposu.getInstance();

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(1120, 700);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        String[] sutunlar = {
            "ID", "Sunucu Adi", "Rol", "IP:Port", "Kabin",
            "RAM (GB)", "CPU (%)", "Performans", "Durum", "Sonraki Bakim"
        };
        // Tablo hucrelerinin cift tiklanarak elle degistirilmesini kapatiyoruz
        this.tabloModeli = new DefaultTableModel(sutunlar, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        this.sunucuTablosu = new JTable(this.tabloModeli);
        this.sunucuTablosu.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.sunucuTablosu.setRowHeight(24);
        this.sunucuTablosu.getColumnModel().getColumn(8).setCellRenderer(new DurumHucresiBoyayici());

        add(ustOzetPaneliOlustur(), BorderLayout.NORTH);
        add(ortaSekmeliPaneliOlustur(), BorderLayout.CENTER);
        add(altDurumCubuguOlustur(), BorderLayout.SOUTH);

        tumGorunumleriYenile("");
        bakimGecmisiniRaporaYukle();
    }

    // Konsoldan 13 secildiginde pencereyi acar ve pencere kapanana kadar konsol menusunu bekletir
    public static void paneliAcVeBekle(final VeriMerkeziDeposu depo) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("[UYARI] Bu sistemde grafik ekrani (GUI) desteklenmiyor (Headless ortam).");
            return;
        }

        final CountDownLatch kapanisKilidi = new CountDownLatch(1);
        System.out.println("Swing grafiksel yonetim paneli aciliyor...");
        System.out.println("(Konsol menusune donmek icin Swing penceresini kapatabilirsiniz.)");

        // Swing bilesenlerini arayuz thread'i (EDT) uzerinde baslatiyoruz
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                final VeriMerkeziSwingPaneli pencere = new VeriMerkeziSwingPaneli(depo);
                pencere.addWindowListener(new WindowAdapter() {
                    @Override
                    public void windowClosed(WindowEvent e) {
                        kapanisKilidi.countDown();
                    }
                });
                pencere.setVisible(true);
                pencere.setAlwaysOnTop(true);
                pencere.toFront();
                pencere.requestFocus();
                pencere.setAlwaysOnTop(false);
            }
        });

        // Kullanici pencereyi kapatana kadar konsolun hemen menuyu basmamasini sagliyoruz
        try {
            kapanisKilidi.await();
            System.out.println("Swing paneli kapatildi. Konsol menusune donuldu.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println("Swing paneli beklemesi kesildi.");
        }
    }

    // Ust kisimdaki 4 adet ozet bilgi kutusunu yan yana yerlestiren paneli olusturur
    private JPanel ustOzetPaneliOlustur() {
        JPanel disPanel = new JPanel(new GridLayout(1, 4, 10, 0));
        disPanel.setBorder(BorderFactory.createEmptyBorder(8, 10, 4, 10));

        disPanel.add(kpiKartiOlustur("Kayitli Sunucu / Kapasite", lblToplamSunucu, new Color(232, 244, 253)));
        disPanel.add(kpiKartiOlustur("Kritik Varliklar (Izlenebilir)", lblKritikVarlik, RENK_ARIZALI));
        disPanel.add(kpiKartiOlustur("Ortalama Performans Puani", lblOrtalamaPerformans, RENK_AKTIF));
        disPanel.add(kpiKartiOlustur("Toplam Islenen Istek", lblToplamIstek, RENK_BAKIMDA));
        return disPanel;
    }

    // Ust kisimdaki tek bir bilgi kutusunun baslik, sayi ve cercevesini hazirlar
    private JPanel kpiKartiOlustur(String baslik, JLabel degerEtiketi, Color arkaPlan) {
        JPanel kart = new JPanel(new BorderLayout(4, 4));
        kart.setBackground(arkaPlan);
        kart.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(190, 195, 205)),
                BorderFactory.createEmptyBorder(6, 8, 6, 8)
        ));

        JLabel lblBaslik = new JLabel(baslik, SwingConstants.CENTER);
        lblBaslik.setFont(new Font("SansSerif", Font.PLAIN, 12));
        degerEtiketi.setFont(new Font("SansSerif", Font.BOLD, 18));

        kart.add(lblBaslik, BorderLayout.NORTH);
        kart.add(degerEtiketi, BorderLayout.CENTER);
        return kart;
    }

    // Ortadaki 3 sekmeli ana alani olusturur
    private JTabbedPane ortaSekmeliPaneliOlustur() {
        JTabbedPane sekmeler = new JTabbedPane();
        sekmeler.setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));

        sekmeler.addTab("1. Sunucu Tablosu ve Hizli Yonetim", sunucuTabloSekmesiOlustur());
        sekmeler.addTab("2. Gorsel 4x10 Kabin Matrisi", kabinMatrisiSekmesiOlustur());
        sekmeler.addTab("3. Bakim Gecmisi, ExecutorService & Stream Raporu", raporSekmesiOlustur());
        return sekmeler;
    }

    // Arama cubugu, sunucu tablosu ve hizli periyodik bakim formunun oldugu 1. sekmeyi kurar
    private JPanel sunucuTabloSekmesiOlustur() {
        JPanel sekmePaneli = new JPanel(new BorderLayout(6, 6));
        sekmePaneli.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));

        JPanel ustAracCubugu = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        ustAracCubugu.add(new JLabel("Ara (ID/Ad/IP/Rol):"));
        ustAracCubugu.add(txtArama);

        JButton btnAra = new JButton("Filtrele");
        JButton btnTumu = new JButton("Tumunu Goster");
        JButton btnDetay = new JButton("Detay Incele (instanceof)");
        JButton btnDurumDegistir = new JButton("Durum Guncelle");
        JButton btnSil = new JButton("Sunucu Sil");

        ustAracCubugu.add(btnAra);
        ustAracCubugu.add(btnTumu);
        ustAracCubugu.add(new JLabel(" | Yeni Durum:"));
        ustAracCubugu.add(cmbDurum);
        ustAracCubugu.add(btnDurumDegistir);
        ustAracCubugu.add(btnDetay);
        ustAracCubugu.add(btnSil);

        // Ustteki butonlara tiklandiginda calisacak olay dinleyicileri
        btnAra.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tumGorunumleriYenile(txtArama.getText());
            }
        });

        txtArama.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tumGorunumleriYenile(txtArama.getText());
            }
        });

        btnTumu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                txtArama.setText("");
                tumGorunumleriYenile("");
            }
        });

        btnDurumDegistir.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliSunucuDurumunuDegistir();
            }
        });

        btnDetay.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliSunucuDetayiniGoster();
            }
        });

        btnSil.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliSunucuyuSil();
            }
        });

        JPanel hizliBakimPaneli = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        hizliBakimPaneli.setBorder(BorderFactory.createTitledBorder(
                "Secili Sunucuya Hizli Periyodik Bakim Uygula"
        ));
        hizliBakimPaneli.add(new JLabel("Teknisyen:"));
        hizliBakimPaneli.add(txtTeknisyen);
        hizliBakimPaneli.add(new JLabel("Aciklama:"));
        hizliBakimPaneli.add(txtBakimAciklama);
        hizliBakimPaneli.add(new JLabel("Periyot (Gun):"));
        hizliBakimPaneli.add(txtPeriyotGun);
        hizliBakimPaneli.add(new JLabel("Ucret (TL):"));
        hizliBakimPaneli.add(txtServisUcreti);

        JButton btnBakimKaydet = new JButton("Periyodik Bakim Kaydet");
        btnBakimKaydet.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliSunucuyaHizliBakimEkle();
            }
        });
        hizliBakimPaneli.add(btnBakimKaydet);

        sekmePaneli.add(ustAracCubugu, BorderLayout.NORTH);
        sekmePaneli.add(new JScrollPane(sunucuTablosu), BorderLayout.CENTER);
        sekmePaneli.add(hizliBakimPaneli, BorderLayout.SOUTH);
        return sekmePaneli;
    }

    // 4x10 kabin izgarasini ve altindaki renk aciklamalarini gosteren 2. sekmeyi olusturur
    private JPanel kabinMatrisiSekmesiOlustur() {
        JPanel disPanel = new JPanel(new BorderLayout(8, 8));
        disPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JLabel lblAciklama = new JLabel(
                "4 Kabin (A-D) x 10 Slot (0-9) Fiziksel Yerlesim Plani "
                + "(Detay gormek icin dolu sunucu hucrelerine tiklayiniz):",
                SwingConstants.LEFT
        );
        lblAciklama.setFont(new Font("SansSerif", Font.BOLD, 13));

        JPanel renkLejandi = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        renkLejandi.add(lejandEtiketiOlustur("AKTIF", RENK_AKTIF));
        renkLejandi.add(lejandEtiketiOlustur("BAKIMDA", RENK_BAKIMDA));
        renkLejandi.add(lejandEtiketiOlustur("ARIZALI", RENK_ARIZALI));
        renkLejandi.add(lejandEtiketiOlustur("PASIF", RENK_PASIF));
        renkLejandi.add(lejandEtiketiOlustur("BOS SLOT", RENK_BOS_SLOT));

        disPanel.add(lblAciklama, BorderLayout.NORTH);
        disPanel.add(kabinIzgaraPaneli, BorderLayout.CENTER);
        disPanel.add(renkLejandi, BorderLayout.SOUTH);
        return disPanel;
    }

    // Kabin sekmesinin altindaki renk kutucuklarindan birini hazirlar
    private JLabel lejandEtiketiOlustur(String metin, Color renk) {
        JLabel etiket = new JLabel("  " + metin + "  ");
        etiket.setOpaque(true);
        etiket.setBackground(renk);
        etiket.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        return etiket;
    }

    // Bakim gecmisi, paralel saglik denetimi ve Stream analiz raporlarinin yazdirildigi 3. sekmeyi kurar
    private JPanel raporSekmesiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel butonCubugu = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        JButton btnBakimlar = new JButton("Bakim Gecmisini Goster");
        JButton btnExecutor = new JButton("Paralel Saglik Denetimi Calistir (ExecutorService)");
        JButton btnStream = new JButton("Stream API & Lambda Analiz Raporu");

        butonCubugu.add(btnBakimlar);
        butonCubugu.add(btnExecutor);
        butonCubugu.add(btnStream);

        txtRaporAlani.setEditable(false);
        txtRaporAlani.setFont(new Font("Monospaced", Font.PLAIN, 12));

        btnBakimlar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                bakimGecmisiniRaporaYukle();
            }
        });

        btnExecutor.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                arkaPlandaParalelDenetimCalistir(btnExecutor);
            }
        });

        btnStream.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                List<String> satirlar = StreamAnalizRaporlayici.genelStreamRaporuUret(
                        depo.tumSunuculariGetir(),
                        depo.tumBakimKayitlariniGetir()
                );
                txtRaporAlani.setText(String.join("\n", satirlar));
                txtRaporAlani.setCaretPosition(0);
                lblDurumCubugu.setText("Stream API & Lambda analiz raporu guncellendi.");
            }
        });

        panel.add(butonCubugu, BorderLayout.NORTH);
        panel.add(new JScrollPane(txtRaporAlani), BorderLayout.CENTER);
        return panel;
    }

    // Pencerenin en altindaki durum mesajini ve yenile/kapat butonlarini olusturur
    private JPanel altDurumCubuguOlustur() {
        JPanel altPanel = new JPanel(new BorderLayout(8, 4));
        altPanel.setBorder(BorderFactory.createEmptyBorder(4, 12, 8, 12));

        JPanel sagButonlar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        JButton btnYenile = new JButton("Tum Verileri Yenile");
        JButton btnKapat = new JButton("Kaydet ve Konsol Menusune Don");

        btnYenile.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tumGorunumleriYenile(txtArama.getText());
                lblDurumCubugu.setText("Tablo ve kabin yerlesim plani yenilendi.");
            }
        });

        btnKapat.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                diskeKaydet();
                dispose();
            }
        });

        sagButonlar.add(btnYenile);
        sagButonlar.add(btnKapat);

        altPanel.add(lblDurumCubugu, BorderLayout.WEST);
        altPanel.add(sagButonlar, BorderLayout.EAST);
        return altPanel;
    }

    // Ustteki ozet kartlarini, sunucu tablosunu ve kabin gorunumunu arama metnine gore bastan doldurur
    public void tumGorunumleriYenile(String aramaFiltresi) {
        List<Sunucu> tumSunucular = depo.tumSunuculariGetir();
        String filtre = (aramaFiltresi != null) ? aramaFiltresi.trim() : "";

        int toplamKapasite = VeriMerkeziDeposu.KABIN_SAYISI * VeriMerkeziDeposu.SLOT_SAYISI;
        lblToplamSunucu.setText(tumSunucular.size() + " / " + toplamKapasite + " Slot");

        int kritikSayisi = 0;
        for (Izlenebilir varlik : depo.tumIzlenenVarliklariGetir()) {
            if (varlik.kritikDurumdaMi()) {
                kritikSayisi++;
            }
        }
        lblKritikVarlik.setText(Integer.toString(kritikSayisi));

        double toplamPerf = 0.0;
        for (Sunucu s : tumSunucular) {
            toplamPerf += s.performansPuaniHesapla();
        }
        double ortPerf = tumSunucular.isEmpty() ? 0.0 : (toplamPerf / tumSunucular.size());
        lblOrtalamaPerformans.setText(String.format(Locale.US, "%.2f / 100", ortPerf));
        lblToplamIstek.setText(Long.toString(Sunucu.getToplamIslenenIstekSayisi()));

        // Tabloyu temizleyip arama kelimesine uyan sunuculari satir satir ekliyoruz
        tabloModeli.setRowCount(0);
        int gosterilen = 0;
        for (Sunucu s : tumSunucular) {
            if (!filtre.isEmpty()
                    && !SistemAraclari.metinIceriyorMu(s.getSunucuId(), filtre)
                    && !SistemAraclari.metinIceriyorMu(s.getSunucuAdi(), filtre)
                    && !SistemAraclari.metinIceriyorMu(s.getIpAdresi(), filtre)
                    && !SistemAraclari.metinIceriyorMu(s.sunucuRoluGetir(), filtre)) {
                continue;
            }
            gosterilen++;
            tabloModeli.addRow(new Object[]{
                s.getSunucuId(),
                s.getSunucuAdi(),
                s.sunucuRoluGetir(),
                s.getIpAdresi() + ":" + s.getPort(),
                s.getTamKabinAdresi(),
                s.getRamGb(),
                String.format(Locale.US, "%.1f", s.getCpuYukYuzdesi()),
                String.format(Locale.US, "%.2f", s.performansPuaniHesapla()),
                s.getDurum(),
                SistemAraclari.tarihFormatla(s.getSonrakiBakimTarihi())
            });
        }

        kabinIzgarasiniCiz();
        lblDurumCubugu.setText("Listelenen sunucu: " + gosterilen + " / " + tumSunucular.size());
    }

    //Depodaki 2 boyutlu kabin matrisini okuyarak 4x10 slot butonlarini ekrana yeniden yerlestirir
    private void kabinIzgarasiniCiz() {
        kabinIzgaraPaneli.removeAll();
        char[] kabinKodlari = VeriMerkeziDeposu.kabinKodlariniGetir();

        for (int i = 0; i < kabinKodlari.length; i++) {
            final char kabin = kabinKodlari[i];
            JLabel satirBaslik = new JLabel("Kabin " + kabin, SwingConstants.CENTER);
            satirBaslik.setFont(new Font("SansSerif", Font.BOLD, 13));
            satirBaslik.setOpaque(true);
            satirBaslik.setBackground(new Color(220, 226, 235));
            satirBaslik.setBorder(BorderFactory.createLineBorder(Color.GRAY));
            kabinIzgaraPaneli.add(satirBaslik);

            for (byte slot = 0; slot < VeriMerkeziDeposu.SLOT_SAYISI; slot++) {
                final Sunucu hucreSunucu = depo.kabinSlotundakiSunucuyuGetir(kabin, slot);
                String adres = kabin + "-0" + slot;
                JButton slotButonu = new JButton();
                slotButonu.setFont(new Font("SansSerif", Font.PLAIN, 11));
                slotButonu.setFocusPainted(false);

                // Slotta sunucu yoksa pasif gri buton, varsa tiklanabilir renkli buton yapiyoruz
                if (hucreSunucu == null) {
                    slotButonu.setText("<html><center>" + adres + "<br>[ BOS ]</center></html>");
                    slotButonu.setBackground(RENK_BOS_SLOT);
                    slotButonu.setEnabled(false);
                } else {
                    slotButonu.setText("<html><center><b>" + hucreSunucu.getSunucuId()
                            + "</b><br>" + adres + "</center></html>");
                    slotButonu.setBackground(durumRengiGetir(hucreSunucu.getDurum()));
                    slotButonu.setToolTipText(hucreSunucu.durumGoster());
                    slotButonu.addActionListener(new ActionListener() {
                        @Override
                        public void actionPerformed(ActionEvent e) {
                            sunucuDetayPenceresiGoster(hucreSunucu);
                        }
                    });
                }
                kabinIzgaraPaneli.add(slotButonu);
            }
        }

        kabinIzgaraPaneli.revalidate();
        kabinIzgaraPaneli.repaint();
    }

    // Tablodan secilen satirdaki sunucunun ID'sini alir, hic satir secilmediyse uyari gosterir
    private String seciliSunucuIdAl() {
        int seciliSatir = sunucuTablosu.getSelectedRow();
        if (seciliSatir < 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Lutfen once tablodan bir sunucu satiri seciniz.",
                    "Sunucu Secilmedi",
                    JOptionPane.WARNING_MESSAGE
            );
            return null;
        }
        Object deger = tabloModeli.getValueAt(seciliSatir, 0);
        return (deger != null) ? deger.toString() : null;
    }

    // Tabloda secili olan sunucunun durumunu acilir kutudaki (ComboBox) degere gore degistirir
    private void seciliSunucuDurumunuDegistir() {
        String id = seciliSunucuIdAl();
        if (id == null) {
            return;
        }
        try {
            Sunucu sunucu = depo.sunucuBul(id);
            String yeniDurum = String.valueOf(cmbDurum.getSelectedItem());
            Izlenebilir izlenenRef = sunucu;
            izlenenRef.durumGuncelle(yeniDurum);
            if (!sunucu.bakimGerekliMi() && !sunucu.kritikDurumdaMi()) {
                depo.sunucuUyarisiKaldir(sunucu.getSunucuId());
            }
            diskeKaydet();
            tumGorunumleriYenile(txtArama.getText());
            lblDurumCubugu.setText(id + " durumu '" + yeniDurum + "' olarak guncellendi ve kaydedildi.");
        } catch (SunucuBulunamadiException | GecersizSunucuVerisiException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Hata", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Tabloda secili olan sunucuyu bulup detay penceresini acar
    private void seciliSunucuDetayiniGoster() {
        String id = seciliSunucuIdAl();
        if (id == null) {
            return;
        }
        try {
            Sunucu sunucu = depo.sunucuBul(id);
            sunucuDetayPenceresiGoster(sunucu);
        } catch (SunucuBulunamadiException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Bulunamadi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Sunucunun genel bilgilerini, donanim profilini ve alt sinif detaylarini acilir pencerede gosterir
    private void sunucuDetayPenceresiGoster(Sunucu sunucu) {
        StringBuilder sb = new StringBuilder();
        sb.append("Sunucu ID        : ").append(sunucu.getSunucuId()).append("\n");
        sb.append("Sunucu Adi       : ").append(sunucu.getSunucuAdi()).append("\n");
        sb.append("Rol              : ").append(sunucu.sunucuRoluGetir()).append("\n");
        sb.append("IP ve Port       : ").append(sunucu.getIpAdresi()).append(":").append(sunucu.getPort()).append("\n");
        sb.append("Kabin Adresi     : ").append(sunucu.getTamKabinAdresi()).append("\n");
        sb.append("Durum / Izleme   : ").append(sunucu.izlemeEtiketiOlustur()).append("\n");
        sb.append("Donanim Profili  : ").append(sunucu.getDonanimProfili().donanimOzetiGetir()).append("\n");
        sb.append("Calisma Suresi   : ").append(sunucu.calismaSuresiFormatla()).append("\n");
        sb.append(String.format(Locale.US, "Performans Puani : %.2f / 100%n", sunucu.performansPuaniHesapla()));
        sb.append("Sonraki Bakim    : ").append(SistemAraclari.tarihFormatla(sunucu.getSonrakiBakimTarihi())).append("\n");
        sb.append("--------------------------------------------------\n");
        sb.append(SistemAraclari.altSinifDetayMetniOlustur(sunucu));

        JOptionPane.showMessageDialog(
                this,
                sb.toString(),
                "Sunucu Detay Karti - " + sunucu.getSunucuId(),
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    // Kullanicidan onay aldiktan sonra tabloda secili olan sunucuyu siler ve dosyalari gunceller
    private void seciliSunucuyuSil() {
        String id = seciliSunucuIdAl();
        if (id == null) {
            return;
        }
        int onay = JOptionPane.showConfirmDialog(
                this,
                id + " kimlikli sunucuyu ve bakim gecmisini silmek istediginize emin misiniz?",
                "Silme Onayi",
                JOptionPane.YES_NO_OPTION
        );
        if (onay != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            depo.sunucuSil(id);
            diskeKaydet();
            tumGorunumleriYenile(txtArama.getText());
            bakimGecmisiniRaporaYukle();
            lblDurumCubugu.setText(id + " silindi ve kabin slotu bosaltildi.");
        } catch (SunucuBulunamadiException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Silme Hatasi", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Alttaki kutulara girilen bilgilerle secili sunucuya hizlica periyodik bakim ekler
    private void seciliSunucuyaHizliBakimEkle() {
        String id = seciliSunucuIdAl();
        if (id == null) {
            return;
        }
        try {
            String teknisyen = SistemAraclari.metinTemizleVeKisalt(txtTeknisyen.getText(), 40);
            String aciklama = SistemAraclari.metinTemizleVeKisalt(txtBakimAciklama.getText(), 120);
            int periyot = Integer.parseInt(txtPeriyotGun.getText().trim());
            double ucret = Double.parseDouble(txtServisUcreti.getText().trim().replace(',', '.'));

            Sunucu sunucu = depo.sunucuBul(id);
            PeriyodikBakim yeniKayit = new PeriyodikBakim(
                    sunucu.getSunucuId(), teknisyen, aciklama, periyot, 10, true, ucret
            );
            depo.bakimKaydiEkle(yeniKayit);
            sunucu.bakimYap(aciklama, periyot);
            if (!sunucu.bakimGerekliMi() && !sunucu.kritikDurumdaMi()) {
                depo.sunucuUyarisiKaldir(sunucu.getSunucuId());
            }
            diskeKaydet();

            tumGorunumleriYenile(txtArama.getText());
            bakimGecmisiniRaporaYukle();
            lblDurumCubugu.setText(id + " icin Periyodik Bakim #" + yeniKayit.getKayitNo() + " kaydedildi.");
            JOptionPane.showMessageDialog(
                    this,
                    "Periyodik bakim kaydi (#" + yeniKayit.getKayitNo() + ") eklendi.\n"
                    + "Yeni Sonraki Bakim Tarihi: " + SistemAraclari.tarihFormatla(sunucu.getSonrakiBakimTarihi()),
                    "Bakim Kaydedildi",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Periyot gun tam sayi, servis ucreti sayisal olmalidir!",
                    "Sayisal Format Hatasi",
                    JOptionPane.ERROR_MESSAGE
            );
        } catch (SunucuBulunamadiException | GecersizSunucuVerisiException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Dogrulama Hatasi", JOptionPane.ERROR_MESSAGE);
        }
    }

    //Tum bakim kayitlarini toplayip 3. sekmedeki rapor ekranina yazdirir
    private void bakimGecmisiniRaporaYukle() {
        StringBuilder sb = new StringBuilder();
        sb.append("=== VERI MERKEZI BAKIM GECMISI KAYITLARI ===\n\n");
        Map<String, List<BakimKaydi>> bakimMap = depo.tumBakimKayitlariniGetir();
        int toplamAdet = 0;
        double genelMaliyet = 0.0;

        for (Map.Entry<String, List<BakimKaydi>> girdi : bakimMap.entrySet()) {
            List<BakimKaydi> liste = girdi.getValue();
            if (liste.isEmpty()) {
                continue;
            }
            sb.append(">>> Sunucu: ").append(girdi.getKey())
                    .append(" (").append(liste.size()).append(" kayit)\n");
            for (BakimKaydi k : liste) {
                toplamAdet++;
                genelMaliyet += k.toplamMaliyetHesapla();
                sb.append("  ").append(k.toString()).append("\n");
            }
            sb.append("\n");
        }
        sb.append("----------------------------------------------------------------------\n");
        sb.append(String.format(Locale.US,
                "Toplam Bakim Kaydi: %d | Genel Toplam Maliyet: %.2f TL%n",
                toplamAdet, genelMaliyet));

        txtRaporAlani.setText(sb.toString());
        txtRaporAlani.setCaretPosition(0);
    }

    // Denetim calisirken pencere donmasin diye paralel saglik kontrolunu SwingWorker ile arka planda yapar
    private void arkaPlandaParalelDenetimCalistir(final JButton kaynakButon) {
        kaynakButon.setEnabled(false);
        lblDurumCubugu.setText("ExecutorService paralel saglik denetimi calisiyor...");

        SwingWorker<List<String>, Void> isci = new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() {
                return ParalelSaglikDenetleyici.paralelDenetimCalistir(depo.tumSunuculariGetir());
            }

            @Override
            protected void done() {
                try {
                    List<String> sonuc = get();
                    txtRaporAlani.setText("=== EXECUTORSERVICE PARALEL SAGLIK DENETIMI SONUCLARI ===\n\n"
                            + String.join("\n", sonuc));
                    txtRaporAlani.setCaretPosition(0);
                    tumGorunumleriYenile(txtArama.getText());
                    lblDurumCubugu.setText("Paralel saglik denetimi tamamlandi (salt okunur).");
                } catch (Exception ex) {
                    lblDurumCubugu.setText("Denetim hatasi: " + ex.getMessage());
                } finally {
                    kaynakButon.setEnabled(true);
                }
            }
        };
        isci.execute();
    }

    // Yapilan degisiklikleri sunucular.txt ve bakimlar.txt dosyalarina kaydeder
    private void diskeKaydet() {
        DosyaIslemleri.sunuculariDosyayaYaz(depo.tumSunuculariGetir());
        DosyaIslemleri.bakimlariDosyayaYaz(depo.tumBakimKayitlariniGetir());
    }
}
