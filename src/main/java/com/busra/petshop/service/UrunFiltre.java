package com.busra.petshop.service;

import com.busra.petshop.entity.Urun;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Ürün listesi filtreleme ve sıralama: fiyat aralığı, sadece stoktakiler, sıralama.
 * Saf Java olduğu için (veritabanı gerektirmez) kolayca denenebilir.
 */
public final class UrunFiltre {

    public static final String VARSAYILAN_SIRALAMA = "yeni";
    private static final Set<String> SIRALAMALAR = Set.of("yeni", "fiyat-artan", "fiyat-azalan", "ad");

    private UrunFiltre() {
    }

    /** Bilinmeyen / boş sıralama değerini varsayılana ("yeni") çevirir. */
    public static String siralamaDogrula(String siralama) {
        return siralama != null && SIRALAMALAR.contains(siralama) ? siralama : VARSAYILAN_SIRALAMA;
    }

    /**
     * @param minFiyat      null ise alt sınır yok
     * @param maxFiyat      null ise üst sınır yok (min > max girilirse yer değiştirilir)
     * @param sadeceStokta  true ise stoğu 0 olanlar çıkarılır
     * @param siralama      yeni | fiyat-artan | fiyat-azalan | ad
     */
    public static List<Urun> uygula(List<Urun> urunler, Double minFiyat, Double maxFiyat,
                                    boolean sadeceStokta, String siralama) {
        Double min = minFiyat;
        Double max = maxFiyat;
        if (min != null && max != null && min > max) {
            Double gecici = min;
            min = max;
            max = gecici;
        }
        final Double altSinir = min;
        final Double ustSinir = max;

        Comparator<Urun> sirala = switch (siralamaDogrula(siralama)) {
            case "fiyat-artan" -> Comparator.comparingDouble(Urun::getFiyat).thenComparing(Urun::getId);
            case "fiyat-azalan" -> Comparator.comparingDouble(Urun::getFiyat).reversed().thenComparing(Urun::getId);
            case "ad" -> Comparator.comparing(Urun::getUrunAdi, Collator.getInstance(Locale.forLanguageTag("tr-TR")));
            default -> Comparator.comparing(Urun::getId).reversed();   // en yeni (id'si büyük olan) önce
        };

        return urunler.stream()
                .filter(u -> altSinir == null || u.getFiyat() >= altSinir)
                .filter(u -> ustSinir == null || u.getFiyat() <= ustSinir)
                .filter(u -> !sadeceStokta || u.getStokMiktari() > 0)
                .sorted(sirala)
                .collect(Collectors.toList());
    }
}