package com.busra.petshop.service;

import com.busra.petshop.entity.DanismanSohbet;
import com.busra.petshop.repository.DanismanSohbetRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class DanismanSohbetService {

    @Autowired
    private DanismanSohbetRepository danismanSohbetRepository;

    public DanismanSohbet sohbetKaydet(DanismanSohbet sohbet) {
        if (sohbet.getSohbetTarihi() == null) {
            sohbet.setSohbetTarihi(LocalDateTime.now());
        }
        return danismanSohbetRepository.save(sohbet);
    }

    public List<DanismanSohbet> kullaniciSohbetGecmisi(Long kullaniciId) {
        return danismanSohbetRepository.findByKullaniciId(kullaniciId);
    }
}