package com.busra.petshop.controller;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.entity.Siparis;
import com.busra.petshop.service.KullaniciService;
import com.busra.petshop.service.SiparisService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

@RestController
@RequestMapping("/api/siparisler")
public class SiparisController {

    private final SiparisService siparisService;
    private final KullaniciService kullaniciService;

    public SiparisController(SiparisService siparisService, KullaniciService kullaniciService) {
        this.siparisService = siparisService;
        this.kullaniciService = kullaniciService;
    }

    @PostMapping("/olustur")
    public ResponseEntity<?> siparisOlustur(Principal principal) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            Siparis siparis = siparisService.sepetiSiparisYap(kullanici);
            if (siparis == null) {
                return ResponseEntity.badRequest().body(Map.of("hata", "Sepetiniz boş."));
            }
            return ResponseEntity.status(HttpStatus.CREATED).body(siparis);
        } catch (IllegalStateException e) { // stok yetersiz
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("hata", e.getMessage()));
        }
    }

    /** Giriş yapmış kullanıcının kendi siparişleri. */
    @GetMapping
    public ResponseEntity<?> siparislerim(Principal principal) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(siparisService.kullaniciSiparisleriniGetir(kullanici.getId()));
    }

    private Kullanici aktifKullanici(Principal principal) {
        return principal == null ? null : kullaniciService.epostaIleGetir(principal.getName());
    }
}