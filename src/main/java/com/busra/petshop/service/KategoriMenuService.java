package com.busra.petshop.service;

import com.busra.petshop.dto.MenuOgesi;
import com.busra.petshop.entity.Kategori;
import com.busra.petshop.repository.KategoriRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Başlıktaki kategori menüsünü veritabanından kurar:
 *  - ana kategoriler: üst kategorisi olmayanlar (Kedi, Köpek, Kuş...)
 *  - her ana kategorinin altında EN FAZLA 3 alt kategori (menu_sirasi, sonra id sırasıyla)
 * Her sayfa isteğinde veritabanına gitmemek için sonuç kısa süre bellekte tutulur.
 */
@Service
public class KategoriMenuService {

    private static final int ALT_MENU_LIMITI = 3;
    private static final long ONBELLEK_SURESI_MS = 60_000;

    private final KategoriRepository kategoriRepository;

    private volatile List<MenuOgesi> onbellek = List.of();
    private volatile long sonYukleme = 0;

    public KategoriMenuService(KategoriRepository kategoriRepository) {
        this.kategoriRepository = kategoriRepository;
    }

    public List<MenuOgesi> menuyuGetir() {
        long simdi = System.currentTimeMillis();
        if (sonYukleme == 0 || simdi - sonYukleme > ONBELLEK_SURESI_MS) {
            onbellek = yukle();
            sonYukleme = simdi;
        }
        return onbellek;
    }

    private List<MenuOgesi> yukle() {
        List<Kategori> hepsi = kategoriRepository.findAll(Sort.by("menuSirasi", "id"));

        Map<Long, MenuOgesi> anaKategoriler = new LinkedHashMap<>();
        for (Kategori kategori : hepsi) {
            if (kategori.getUstKategori() == null) {
                MenuOgesi oge = new MenuOgesi(kategori.getId(), kategori.getKategoriAdi(), ikonBul(kategori));
                oge.setBannerUrl(kategori.getBannerUrl());
                anaKategoriler.put(kategori.getId(), oge);
            }
        }

        for (Kategori kategori : hepsi) {
            Kategori ust = kategori.getUstKategori();
            if (ust == null) {
                continue;
            }
            MenuOgesi anaOge = anaKategoriler.get(ust.getId());
            if (anaOge != null && anaOge.getAltOgeler().size() < ALT_MENU_LIMITI) {
                anaOge.getAltOgeler().add(new MenuOgesi(kategori.getId(), kategori.getKategoriAdi(), null));
            }
        }
        return List.copyOf(anaKategoriler.values());
    }

    /** Veritabanındaki ikon alanı doluysa onu, boşsa kategori adına göre uygun bir FontAwesome ikonunu kullanır. */
    private String ikonBul(Kategori kategori) {
        String ikon = kategori.getIkon();
        if (ikon != null && ikon.trim().matches("fa-[a-z0-9-]+")) {
            return ikon.trim();
        }
        String ad = kategori.getKategoriAdi() == null ? "" : kategori.getKategoriAdi().toLowerCase(Locale.forLanguageTag("tr-TR"));
        if (ad.contains("kedi")) {
            return "fa-cat";
        }
        if (ad.contains("köpek") || ad.contains("kopek")) {
            return "fa-dog";
        }
        if (ad.contains("kuş") || ad.contains("kus")) {
            return "fa-dove";
        }
        return "fa-paw";
    }
}