package com.busra.petshop.controller;

import com.busra.petshop.dto.VitrinBolumu;
import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.KullaniciService;
import com.busra.petshop.service.SepetService;
import com.busra.petshop.service.UrunService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.busra.petshop.entity.Urun;
import org.springframework.web.bind.annotation.PathVariable;

import java.security.Principal;
import java.util.List;

@Controller
public class AnasayfaController {

    private final UrunService urunService;
    private final int kategoriBasinaUrun;
    private final SepetService sepetService;
    private final KullaniciService kullaniciService;
    private final ObjectProvider<ClientRegistrationRepository> oauthKayitlari;

    public AnasayfaController(UrunService urunService,
                              SepetService sepetService,
                              KullaniciService kullaniciService,
                              ObjectProvider<ClientRegistrationRepository> oauthKayitlari,
                              // application.properties: petshop.anasayfa.kategori-basina-urun=10 (varsayılan 10)
                              @Value("${petshop.anasayfa.kategori-basina-urun:10}") int kategoriBasinaUrun) {
        this.urunService = urunService;
        this.kategoriBasinaUrun = kategoriBasinaUrun;
        this.sepetService = sepetService;
        this.kullaniciService = kullaniciService;
        this.oauthKayitlari = oauthKayitlari;
    }

    @GetMapping("/")
    public String anaSayfa(Model model, Principal principal) {
        // Her ana kategori için yana kaydırmalı bir satır (Kedi, Köpek, Kuş...)
        List<VitrinBolumu> vitrin = urunService.anaSayfaVitrini(kategoriBasinaUrun);
        model.addAttribute("vitrin", vitrin);
        // Eski şablon uyumluluğu: vitrindeki tüm ürünlerin düz listesi
        model.addAttribute("urunler", vitrin.stream().flatMap(b -> b.getUrunler().stream()).toList());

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
        return "index";
    }

    @GetMapping("/login")
    public String girisSayfasi(Model model) {
        // Google/Facebook butonları sadece anahtarları tanımlıysa gerçekten çalışır
        ClientRegistrationRepository kayitlar = oauthKayitlari.getIfAvailable();
        model.addAttribute("googleAktif", kayitlar != null && kayitlar.findByRegistrationId("google") != null);
        model.addAttribute("facebookAktif", kayitlar != null && kayitlar.findByRegistrationId("facebook") != null);
        return "login";
    }

    /** index.html'deki "SEPETE EKLE" formunun hedefi (giriş zorunlu: GuvenlikAyar). */
    @PostMapping("/sepete-ekle")
    public String sepeteEkle(@RequestParam Long urunId,
                             @RequestParam(defaultValue = "1") int miktar,
                             @RequestParam(required = false) String donus,
                             Principal principal, RedirectAttributes yonlendirme) {
        Kullanici kullanici = kullaniciService.epostaIleGetir(principal.getName());
        try {
            sepetService.sepeteUrunEkle(kullanici, urunId, miktar);
            yonlendirme.addFlashAttribute("mesaj", "Ürün sepete eklendi.");
        } catch (IllegalArgumentException e) {
            yonlendirme.addFlashAttribute("hata", e.getMessage());
        }
        return "redirect:" + guvenliDonus(donus);
    }

    /** Sadece sitenin kendi yollarına dön (open redirect engeli): "/" ile başlar, "//" ile başlamaz. */
    private String guvenliDonus(String donus) {
        return donus != null && donus.matches("^/(?!/)[A-Za-z0-9_\\-./?=&%+]*$") ? donus : "/";
    }
}