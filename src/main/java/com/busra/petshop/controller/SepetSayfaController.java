package com.busra.petshop.controller;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.entity.SepetUrun;
import com.busra.petshop.service.KullaniciService;
import com.busra.petshop.service.SepetService;
import com.busra.petshop.service.SiparisService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;

/** Sepetim sayfası, sepet işlemleri ve siparişlerim (hepsi giriş gerektirir: GuvenlikAyar). */
@Controller
public class SepetSayfaController {

    private final SepetService sepetService;
    private final SiparisService siparisService;
    private final KullaniciService kullaniciService;

    public SepetSayfaController(SepetService sepetService,
                                SiparisService siparisService,
                                KullaniciService kullaniciService) {
        this.sepetService = sepetService;
        this.siparisService = siparisService;
        this.kullaniciService = kullaniciService;
    }

    @GetMapping("/sepet")
    public String sepet(Principal principal, Model model) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return "redirect:/login";
        }
        List<SepetUrun> kalemler = sepetService.sepetKalemleriniGetir(kullanici);
        double toplam = 0.0;
        for (SepetUrun kalem : kalemler) {
            toplam += kalem.getUrun().getFiyat() * kalem.getMiktar();
        }
        model.addAttribute("kalemler", kalemler);
        model.addAttribute("toplam", toplam);
        return "sepet";
    }

    /** + / − butonları: yeni miktarı gönderir (0 veya altı ürünü sepetten çıkarır). */
    @PostMapping("/sepet/guncelle")
    public String guncelle(@RequestParam Long urunId, @RequestParam int miktar,
                           Principal principal, RedirectAttributes yonlendirme) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return "redirect:/login";
        }
        try {
            sepetService.urunMiktariniGuncelle(kullanici, urunId, miktar);
        } catch (IllegalArgumentException e) {
            yonlendirme.addFlashAttribute("hata", e.getMessage());
        }
        return "redirect:/sepet";
    }

    @PostMapping("/sepet/sil")
    public String sil(@RequestParam Long urunId, Principal principal, RedirectAttributes yonlendirme) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return "redirect:/login";
        }
        try {
            sepetService.urunuSepettenCikar(kullanici, urunId);
            yonlendirme.addFlashAttribute("mesaj", "Ürün sepetten çıkarıldı.");
        } catch (IllegalArgumentException e) {
            yonlendirme.addFlashAttribute("hata", e.getMessage());
        }
        return "redirect:/sepet";
    }

    @PostMapping("/siparis-ver")
    public String siparisVer(Principal principal, RedirectAttributes yonlendirme) {
        return aktifKullanici(principal) == null ? "redirect:/login" : "redirect:/odeme";
    }

    @GetMapping("/siparislerim")
    public String siparislerim(Principal principal, Model model) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return "redirect:/login";
        }
        model.addAttribute("siparisler", siparisService.kullaniciSiparisleriniGetir(kullanici.getId()));
        return "Siparislerim";
    }

    private Kullanici aktifKullanici(Principal principal) {
        return principal == null ? null : kullaniciService.epostaIleGetir(principal.getName());
    }
}
