package com.busra.petshop.controller;

import com.busra.petshop.entity.Kategori;
import com.busra.petshop.entity.Urun;
import com.busra.petshop.service.UrunFiltre;
import com.busra.petshop.service.UrunService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.KullaniciService;
import com.busra.petshop.service.SepetService;
import java.security.Principal;

import java.util.List;

/** Ana sayfadaki KEDİ / KÖPEK / KUŞ bağlantıları, arama kutusu ve ürün kartları bu sayfalara gider. */
@Controller
public class UrunSayfaController {

    private final UrunService urunService;
    private final SepetService sepetService;
    private final KullaniciService kullaniciService;

    public UrunSayfaController(UrunService urunService,
                               SepetService sepetService,
                               KullaniciService kullaniciService) {
        this.urunService = urunService;
        this.sepetService = sepetService;
        this.kullaniciService = kullaniciService;
    }

    // /urunler                -> tüm ürünler
    // /urunler?kategori=kedi  -> kategori
    // /urunler?kategoriId=3   -> menüdeki kategori (alt kategorileriyle birlikte)
    // /urunler?q=mama         -> arama
    // Her biri ayrıca filtrelenebilir: &minFiyat=100&maxFiyat=500&sadeceStokta=true&siralama=fiyat-artan
    @GetMapping("/urunler")
    public String urunler(@RequestParam(required = false) String kategori,
                          @RequestParam(required = false) Long kategoriId,
                          @RequestParam(required = false) String q,
                          @RequestParam(required = false) Double minFiyat,
                          @RequestParam(required = false) Double maxFiyat,
                          @RequestParam(defaultValue = "false") boolean sadeceStokta,
                          @RequestParam(required = false) String siralama,
                          HttpServletRequest istek,
                          Model model) {
        List<Urun> urunler;
        String baslik;
        String banner = null;
        Kategori secilen = null;
        String kategoriSlug = null;
        String temizleAdresi;

        if (q != null && !q.isBlank()) {
            String aranan = q.trim();
            urunler = urunService.ara(aranan);
            baslik = "“" + aranan + "” için arama sonuçları";
            temizleAdresi = UriComponentsBuilder.fromPath("/urunler").queryParam("q", aranan).build().encode().toUriString();
        } else if (kategoriId != null) {
            secilen = urunService.kategoriGetir(kategoriId);
            if (secilen == null) {
                urunler = List.of();
                baslik = "Kategori bulunamadı";
            } else {
                urunler = urunService.kategoriAgacindanGetir(kategoriId);
                banner = bannerBul(secilen);
                // Ana kategori: "Kedi Ürünleri", alt kategori: "Kedi Mamaları"
                baslik = secilen.getUstKategori() == null
                        ? secilen.getKategoriAdi() + " Ürünleri"
                        : secilen.getKategoriAdi();
            }
            temizleAdresi = UriComponentsBuilder.fromPath("/urunler").queryParam("kategoriId", kategoriId).build().encode().toUriString();
        } else if (kategori != null && !kategori.isBlank()) {
            kategoriSlug = kategori.trim();
            urunler = urunService.kategoriSlugIleGetir(kategoriSlug);
            baslik = kategoriBasligi(kategoriSlug);
            temizleAdresi = UriComponentsBuilder.fromPath("/urunler").queryParam("kategori", kategoriSlug).build().encode().toUriString();
        } else {
            urunler = urunService.tumUrunleriGetir();
            baslik = "Tüm Ürünler";
            temizleAdresi = "/urunler";
        }

        // Filtre ve sıralama (fiyat aralığı, sadece stoktakiler, sıralama)
        String gecerliSiralama = UrunFiltre.siralamaDogrula(siralama);
        urunler = UrunFiltre.uygula(urunler, minFiyat, maxFiyat, sadeceStokta, gecerliSiralama);

        // Kategori sayfasında alt kategori seçimi: seçili kategori bir alt kategoriyse kardeşleri de listelenir
        Kategori kokKategori = null;
        List<Kategori> altKategoriler = List.of();
        if (secilen != null) {
            kokKategori = secilen.getUstKategori() != null ? secilen.getUstKategori() : secilen;
            altKategoriler = urunService.altKategorileriGetir(kokKategori.getId());
        }

        model.addAttribute("urunler", urunler);
        model.addAttribute("baslik", baslik);
        model.addAttribute("banner", banner);
        model.addAttribute("q", q);
        model.addAttribute("kategoriSlug", kategoriSlug);
        model.addAttribute("seciliKategoriId", secilen != null ? secilen.getId() : null);
        model.addAttribute("kokKategori", kokKategori);
        model.addAttribute("altKategoriler", altKategoriler);
        model.addAttribute("siralama", gecerliSiralama);
        model.addAttribute("minFiyat", minFiyat);
        model.addAttribute("maxFiyat", maxFiyat);
        model.addAttribute("sadeceStokta", sadeceStokta);
        model.addAttribute("temizleAdresi", temizleAdresi);
        // "Sepete ekle" sonrası aynı sayfaya (filtreler dahil) dönmek için
        String sorgu = istek.getQueryString();
        model.addAttribute("donus", sorgu == null ? istek.getRequestURI() : istek.getRequestURI() + "?" + sorgu);
        return "urunler";
    }

 // Mevcut detay(@PathVariable Long id...) metodunu bununla değiştir:
    @GetMapping("/urun/{id}")
    public String detay(@PathVariable Long id, Model model, Principal principal, RedirectAttributes yonlendirme) {
        Urun urun = urunService.detayGetir(id);
        if (urun == null) {
            yonlendirme.addFlashAttribute("hata", "Aradığınız ürün bulunamadı.");
            return "redirect:/urunler";
        }
        model.addAttribute("urun", urun);

        // Aynı kategorideki benzer ürünleri getir (mevcut ürünü hariç tutarak ilk 4 ürün)
        if (urun.getKategori() != null) {
            List<Urun> benzerUrunler = urunService.kategoriyeGoreGetir(urun.getKategori().getId()).stream()
                    .filter(u -> !u.getId().equals(id))
                    .limit(4)
                    .toList();
            model.addAttribute("benzerUrunler", benzerUrunler);
        }

        boolean girisYapildi = principal != null;
        model.addAttribute("girisYapildi", girisYapildi);

        int sepetAdet = 0;
        if (girisYapildi) {
            Kullanici kullanici = kullaniciService.epostaIleGetir(principal.getName());
            if (kullanici != null) {
                sepetAdet = sepetService.sepetAdetiGetir(kullanici);
            }
        }
        model.addAttribute("sepetAdet", sepetAdet);
        return "urundetay";
    }

    /** Kategorinin kendi bannerı; yoksa üst kategorisininki (örn. "Kedi Mamaları" -> "Kedi" bannerı); o da yoksa null. */
    private String bannerBul(Kategori kategori) {
        if (kategori.getBannerUrl() != null && !kategori.getBannerUrl().isBlank()) {
            return kategori.getBannerUrl();
        }
        Kategori ust = kategori.getUstKategori();
        if (ust != null && ust.getBannerUrl() != null && !ust.getBannerUrl().isBlank()) {
            return ust.getBannerUrl();
        }
        return null;
    }

    private String kategoriBasligi(String slug) {
        switch (slug.toLowerCase()) {
            case "kedi":  return "Kedi Ürünleri";
            case "kopek": return "Köpek Ürünleri";
            case "kus":   return "Kuş Ürünleri";
            default:      return Character.toUpperCase(slug.charAt(0)) + slug.substring(1) + " Ürünleri";
        }
    }
}