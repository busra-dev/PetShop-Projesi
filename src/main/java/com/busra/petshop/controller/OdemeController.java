package com.busra.petshop.controller;

import com.busra.petshop.dto.OdemeBilgisiFormu;
import com.busra.petshop.dto.IyzicoFraudBildirim;
import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.IyzicoOdemeServisi;
import com.busra.petshop.service.KullaniciService;
import com.busra.petshop.service.SepetService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.http.ResponseEntity;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;

@Controller
public class OdemeController {
    private final KullaniciService kullaniciService;
    private final SepetService sepetService;
    private final IyzicoOdemeServisi iyzicoOdemeServisi;

    public OdemeController(KullaniciService kullaniciService, SepetService sepetService,
                           IyzicoOdemeServisi iyzicoOdemeServisi) {
        this.kullaniciService = kullaniciService;
        this.sepetService = sepetService;
        this.iyzicoOdemeServisi = iyzicoOdemeServisi;
    }

    @GetMapping("/odeme")
    public String odemeBilgisi(Principal principal, Model model) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) return "redirect:/login";
        if (sepetService.sepetKalemleriniGetir(kullanici).isEmpty()) return "redirect:/sepet";

        OdemeBilgisiFormu form = new OdemeBilgisiFormu();
        form.setAd(kullanici.getAd());
        form.setSoyad(kullanici.getSoyad());
        form.setEposta(kullanici.getEposta());
        form.setTelefon(kullanici.getTelefon());
        model.addAttribute("odemeBilgisi", form);
        model.addAttribute("kalemler", sepetService.sepetKalemleriniGetir(kullanici));
        model.addAttribute("toplam", sepetService.kullaniciSepetiGetirVeYadaOlustur(kullanici).getToplamTutar());
        return "odeme";
    }

    @PostMapping("/odeme/baslat")
    public String odemeBaslat(@Valid @ModelAttribute("odemeBilgisi") OdemeBilgisiFormu form,
                              BindingResult sonuc, Principal principal, Model model,
                              HttpServletRequest httpRequest) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) return "redirect:/login";
        if (sonuc.hasErrors()) {
            model.addAttribute("kalemler", sepetService.sepetKalemleriniGetir(kullanici));
            model.addAttribute("toplam", sepetService.kullaniciSepetiGetirVeYadaOlustur(kullanici).getToplamTutar());
            return "odeme";
        }
        try {
            IyzicoOdemeServisi.OdemeFormuBaslat baslatma = iyzicoOdemeServisi.odemeFormuBaslat(
                    kullanici, form, httpRequest.getRemoteAddr());
            model.addAttribute("checkoutFormContent", baslatma.formIcerigi());
            model.addAttribute("siparisId", baslatma.siparisId());
            return "odeme";
        } catch (IllegalStateException e) {
            model.addAttribute("hata", e.getMessage());
            model.addAttribute("kalemler", sepetService.sepetKalemleriniGetir(kullanici));
            model.addAttribute("toplam", sepetService.kullaniciSepetiGetirVeYadaOlustur(kullanici).getToplamTutar());
            return "odeme";
        }
    }

    @PostMapping("/odeme/iyzico/callback")
    public String iyzicoCallback(@RequestParam(required = false) String token,
                                 RedirectAttributes yonlendirme) {
        if (token == null || token.isBlank()) {
            yonlendirme.addFlashAttribute("durum", "hata");
            return "redirect:/odeme/sonuc";
        }
        IyzicoOdemeServisi.OdemeSonucu sonuc;
        try {
            sonuc = iyzicoOdemeServisi.callbackIsle(token);
        } catch (RuntimeException e) {
            sonuc = IyzicoOdemeServisi.OdemeSonucu.HATA;
        }
        yonlendirme.addFlashAttribute("durum", sonuc.name().toLowerCase(java.util.Locale.ROOT));
        return "redirect:/odeme/sonuc";
    }

    @PostMapping("/odeme/iyzico/fraud-callback")
    public ResponseEntity<Void> iyzicoFraudCallback(@RequestBody IyzicoFraudBildirim bildirim) {
        try {
            iyzicoOdemeServisi.fraudBildiriminiIsle(bildirim.getPaymentId(), bildirim.getFraudStatus());
            return ResponseEntity.noContent().build();
        } catch (IllegalStateException e) {
            return ResponseEntity.status(503).build();
        }
    }

    @GetMapping("/odeme/sonuc")
    public String odemeSonuc(Model model) {
        // Query-string ile başarı görüntüsü üretilemesin. Durum yalnız callback doğrulamasından gelir.
        if (!model.containsAttribute("durum")) {
            model.addAttribute("durum", "hata");
        }
        return "odeme-sonuc";
    }

    private Kullanici aktifKullanici(Principal principal) {
        return principal == null ? null : kullaniciService.epostaIleGetir(principal.getName());
    }
}
