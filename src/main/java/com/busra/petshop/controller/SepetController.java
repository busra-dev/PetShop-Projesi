package com.busra.petshop.controller;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.service.KullaniciService;
import com.busra.petshop.service.SepetService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.Map;

/**
 * Kullanıcı kimliği artık istekten (kullaniciId) değil, oturumdan (Principal) alınıyor.
 * Böylece bir kullanıcı başkasının sepetini göremez / değiştiremez.
 */
@RestController
@RequestMapping("/api/sepet")
public class SepetController {

    private final SepetService sepetService;
    private final KullaniciService kullaniciService;

    public SepetController(SepetService sepetService, KullaniciService kullaniciService) {
        this.sepetService = sepetService;
        this.kullaniciService = kullaniciService;
    }

    @GetMapping
    public ResponseEntity<?> sepetiGetir(Principal principal) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(sepetService.kullaniciSepetiGetirVeYadaOlustur(kullanici));
    }

    @PostMapping("/ekle")
    public ResponseEntity<?> sepeteEkle(@RequestParam Long urunId,
                                        @RequestParam(defaultValue = "1") int miktar,
                                        Principal principal) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            return ResponseEntity.ok(sepetService.sepeteUrunEkle(kullanici, urunId, miktar));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("hata", e.getMessage()));
        }
    }

    @PutMapping("/urun/{urunId}")
    public ResponseEntity<?> miktariGuncelle(@PathVariable Long urunId,
                                             @Valid @RequestBody MiktarIstek istek,
                                             Principal principal) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            return ResponseEntity.ok(sepetService.urunMiktariniGuncelle(kullanici, urunId, istek.miktar()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("hata", e.getMessage()));
        }
    }

    @DeleteMapping("/urun/{urunId}")
    public ResponseEntity<?> sepettenCikar(@PathVariable Long urunId, Principal principal) {
        Kullanici kullanici = aktifKullanici(principal);
        if (kullanici == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            return ResponseEntity.ok(sepetService.urunuSepettenCikar(kullanici, urunId));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("hata", e.getMessage()));
        }
    }

    public record MiktarIstek(@NotNull @Min(0) Integer miktar) {}

    private Kullanici aktifKullanici(Principal principal) {
        return principal == null ? null : kullaniciService.epostaIleGetir(principal.getName());
    }
}
