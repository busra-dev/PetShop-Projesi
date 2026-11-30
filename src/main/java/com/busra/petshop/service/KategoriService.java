package com.busra.petshop.service;

import com.busra.petshop.entity.Kategori;
import com.busra.petshop.repository.KategoriRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class KategoriService {

    @Autowired
    private KategoriRepository kategoriRepository;

    public List<Kategori> tumKategorileriGetir() {
        return kategoriRepository.findAll();
    }

    public Kategori idIleGetir(Long id) {
        return kategoriRepository.findById(id).orElse(null);
    }

    public Kategori kaydet(Kategori kategori) {
        return kategoriRepository.save(kategori);
    }

    public void sil(Long id) {
        kategoriRepository.deleteById(id);
    }
}