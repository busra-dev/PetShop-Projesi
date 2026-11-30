package com.busra.petshop.controller;

import com.busra.petshop.entity.Kategori;
import com.busra.petshop.entity.Urun;
import com.busra.petshop.repository.KategoriRepository;
import com.busra.petshop.repository.KullaniciRepository;
import com.busra.petshop.repository.SiparisRepository;
import com.busra.petshop.repository.UrunRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UrunRepository urunRepository;
    private final KategoriRepository kategoriRepository;
    private final SiparisRepository siparisRepository;
    private final KullaniciRepository kullaniciRepository;

    public AdminController(UrunRepository urunRepository,
                           KategoriRepository kategoriRepository,
                           SiparisRepository siparisRepository,
                           KullaniciRepository kullaniciRepository) {
        this.urunRepository = urunRepository;
        this.kategoriRepository = kategoriRepository;
        this.siparisRepository = siparisRepository;
        this.kullaniciRepository = kullaniciRepository;
    }

    // 1. Ana Yönetim Paneli Sayfası
    @GetMapping
    public String adminPaneli(Model model) {
        model.addAttribute("urunler", urunRepository.findAll());
        model.addAttribute("kategoriler", kategoriRepository.findAll());
        model.addAttribute("siparisler", siparisRepository.findAll());
        model.addAttribute("toplamKullanici", kullaniciRepository.count());
        model.addAttribute("yeniUrun", new Urun());
        return "admin-panel";
    }

    // 2. Yeni Ürün Ekleme
    @PostMapping("/urun-ekle")
    public String urunEkle(@ModelAttribute Urun yeniUrun, @RequestParam Long kategoriId) {
        Kategori kategori = kategoriRepository.findById(kategoriId).orElse(null);
        yeniUrun.setKategori(kategori);
        urunRepository.save(yeniUrun);
        return "redirect:/admin?basarili=urunEklendi";
    }

    // 3. Stok ve Fiyat Hızlı Güncelleme
    @PostMapping("/urun-guncelle/{id}")
    public String urunGuncelle(@PathVariable Long id,
                               @RequestParam Double fiyat,
                               @RequestParam Integer stokMiktari) {
        urunRepository.findById(id).ifPresent(urun -> {
            urun.setFiyat(fiyat);
            urun.setStokMiktari(stokMiktari);
            urunRepository.save(urun);
        });
        return "redirect:/admin?basarili=urunGuncellendi";
    }

    // 4. Ürün Silme
    @PostMapping("/urun-sil/{id}")
    public String urunSil(@PathVariable Long id) {
        urunRepository.deleteById(id);
        return "redirect:/admin?basarili=urunSilindi";
    }

    // 5. Sipariş Durumu Güncelleme
    @PostMapping("/siparis-durum/{id}")
    public String siparisDurumGuncelle(@PathVariable Long id, @RequestParam String siparisDurumu) {
        siparisRepository.findById(id).ifPresent(siparis -> {
            siparis.setSiparisDurumu(siparisDurumu); // Siparis entity'sindeki durum alanının setter'ı
            siparisRepository.save(siparis);
        });
        return "redirect:/admin?basarili=siparisGuncellendi";
    }
}