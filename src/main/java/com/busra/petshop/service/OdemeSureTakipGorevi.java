package com.busra.petshop.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class OdemeSureTakipGorevi {
    private final SiparisService siparisService;

    public OdemeSureTakipGorevi(SiparisService siparisService) {
        this.siparisService = siparisService;
    }

    @Scheduled(fixedDelay = 300_000)
    public void zamanAsiminaUgramisOdemeleriKapat() {
        siparisService.suresiDolanOdemeleriIptalEt();
    }
}
