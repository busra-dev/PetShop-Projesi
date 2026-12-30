package com.busra.petshop;

import com.busra.petshop.entity.Kullanici;
import com.busra.petshop.entity.Sepet;
import com.busra.petshop.entity.SepetUrun;
import com.busra.petshop.entity.Siparis;
import com.busra.petshop.repository.SiparisRepository;
import com.busra.petshop.service.SepetService;
import com.busra.petshop.service.SiparisService;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class SiparisServicePaymentStateTest {

    @Test
    void fraudOnayiIncelemedekiSiparisiHazirlanmayaAlir() {
        SepetService sepetService = new SepetServiceNoop();
        Kullanici kullanici = new Kullanici();
        Siparis siparis = siparis("Ödeme İncelemede", kullanici);
        SiparisRepository siparisRepository = repository(siparis, null);
        SiparisService siparisService = new SiparisService(siparisRepository, sepetService);

        assertTrue(siparisService.odemeyiOnayla("token-1", "payment-1"));
        assertEquals("Hazırlanıyor", siparis.getSiparisDurumu());
        assertEquals("payment-1", siparis.getIyzicoPaymentId());
    }

    @Test
    void fraudReddedilinceIncelemedekiSiparisBasarisizOlur() {
        Siparis siparis = siparis("Ödeme İncelemede", new Kullanici());
        SiparisRepository siparisRepository = repository(null, siparis);
        SiparisService siparisService = new SiparisService(siparisRepository, new SepetServiceNoop());

        assertTrue(siparisService.fraudIncelemesiReddedildi("payment-1"));
        assertEquals("Ödeme Başarısız", siparis.getSiparisDurumu());
        assertFalse(siparisService.fraudIncelemesiReddedildi("payment-1"));
    }

    private Siparis siparis(String durum, Kullanici kullanici) {
        Siparis siparis = new Siparis();
        siparis.setKullanici(kullanici);
        siparis.setIyzicoToken("token-1");
        siparis.setSiparisDurumu(durum);
        siparis.setSiparisDetaylari(List.of());
        return siparis;
    }

    private SiparisRepository repository(Siparis tokenSiparis, Siparis paymentSiparis) {
        return (SiparisRepository) Proxy.newProxyInstance(SiparisRepository.class.getClassLoader(),
                new Class<?>[]{SiparisRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "findByIyzicoToken" -> Optional.ofNullable(tokenSiparis);
                    case "findByIyzicoPaymentId" -> Optional.ofNullable(paymentSiparis);
                    case "toString" -> "TestSiparisRepository";
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }

    private static class SepetServiceNoop extends SepetService {
        SepetServiceNoop() { super(null, null); }
        @Override public List<SepetUrun> sepetKalemleriniGetir(Kullanici kullanici) { return List.of(); }
        @Override public Sepet urunMiktariniGuncelle(Kullanici kullanici, Long urunId, int miktar) { return null; }
    }
}
