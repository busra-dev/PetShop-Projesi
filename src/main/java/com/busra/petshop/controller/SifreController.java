package com.busra.petshop.controller;

import com.busra.petshop.service.SifreSifirlamaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class SifreController {

    private final SifreSifirlamaService sifreService;

    public SifreController(SifreSifirlamaService sifreService) {
        this.sifreService = sifreService;
    }

    // 1) "Parolamı Unuttum": e-posta adresi istenir
    @GetMapping("/parolami-unuttum")
    public String talepSayfasi() {
        return "parolami-unuttum";
    }

    @PostMapping("/parolami-unuttum")
    public String talepGonder(@RequestParam String eposta, Model model) {
        sifreService.sifirlamaBaglantisiGonder(eposta);
        // Hesap olsa da olmasa da aynı mesaj gösterilir
        model.addAttribute("gonderildi", true);
        return "parolami-unuttum";
    }

    // 2) E-postadaki bağlantı: yeni şifre formu
    @GetMapping("/sifre-sifirla")
    public String yenilemeSayfasi(@RequestParam(required = false) String token, Model model) {
        if (sifreService.tokenGecerliMi(token)) {
            model.addAttribute("token", token);
        } else {
            model.addAttribute("gecersiz", true);
        }
        return "sifre-sifirla";
    }

    @PostMapping("/sifre-sifirla")
    public String yenile(@RequestParam String token,
                         @RequestParam String sifre,
                         @RequestParam String sifreTekrar,
                         Model model) {
        if (!sifre.equals(sifreTekrar)) {
            model.addAttribute("token", token);
            model.addAttribute("hata", "Şifreler eşleşmiyor.");
            return "sifre-sifirla";
        }
        try {
            sifreService.sifreyiYenile(token, sifre);
        } catch (IllegalArgumentException e) {
            if (sifreService.tokenGecerliMi(token)) {
                model.addAttribute("token", token);   // sadece şifre kuralı hatası: formu tekrar göster
            } else {
                model.addAttribute("gecersiz", true);
            }
            model.addAttribute("hata", e.getMessage());
            return "sifre-sifirla";
        }
        return "redirect:/login?sifreYenilendi";
    }
}