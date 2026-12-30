package com.busra.petshop.controller;

import com.busra.petshop.entity.Kullanici;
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
    public ResponseEntity<?> siparisOlustur() {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("hata", "Ödeme doğrulaması olmadan sipariş oluşturulamaz. Web ödeme akışını kullanın."));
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
