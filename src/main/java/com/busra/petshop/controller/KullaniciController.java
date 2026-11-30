package com.busra.petshop.controller;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.KullaniciService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class KullaniciController {

    private final KullaniciService kullaniciService;

    public KullaniciController(KullaniciService kullaniciService) {
        this.kullaniciService = kullaniciService;
    }

    /** Formdan sadece bu alanlar alınsın: id, rol, aktifMi gibi alanlar dışarıdan set edilemesin. */
    @InitBinder("kullanici")
    public void formAlanlariniSinirla(WebDataBinder binder) {
        binder.setAllowedFields("ad", "soyad", "eposta", "sifre", "telefon", "adres", "ticariIletiOnayi");
    }

    @GetMapping("/uye-ol")
    public String uyeOlSayfasi(Model model) {
        model.addAttribute("kullanici", new Kullanici());
        return "uye-ol";
    }

    @PostMapping("/uye-ol")
    public String uyeKayitIslemi(@ModelAttribute("kullanici") Kullanici kullanici,
                                 @RequestParam(name = "sozlesmeOnayi", required = false) String sozlesmeOnayi,
                                 Model model) {

        // Üyelik sözleşmesi + KVKK onayı zorunlu (tarayıcıdaki "required" tek başına yeterli değil)
        if (sozlesmeOnayi == null) {
            model.addAttribute("hata", "Devam etmek için üyelik sözleşmesini ve KVKK Aydınlatma Metnini kabul etmelisiniz.");
            return "uye-ol";
        }

        if (kullanici.getEposta() != null) {
            kullanici.setEposta(kullanici.getEposta().trim());
        }

        if (kullanici.getEposta() != null && kullaniciService.epostaIleGetir(kullanici.getEposta()) != null) {
            model.addAttribute("hata", "Bu e-posta adresi zaten kullanımda!");
            return "uye-ol";
        }

        try {
            // Şifre BCrypt ile servis içinde şifrelenir; rol MUSTERI olarak atanır
            kullaniciService.kayitOl(kullanici);
        } catch (IllegalArgumentException e) {
            // boş e-posta, kısa şifre vb.
            model.addAttribute("hata", e.getMessage());
            return "uye-ol";
        } catch (DataIntegrityViolationException e) {
            // iki kişi aynı anda aynı e-postayla kayıt olursa (unique kısıtı)
            model.addAttribute("hata", "Bu e-posta adresi zaten kullanımda!");
            return "uye-ol";
        }

        return "redirect:/login?kayitBasarili";
    }
}