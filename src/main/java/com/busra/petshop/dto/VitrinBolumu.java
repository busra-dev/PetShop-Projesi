package com.busra.petshop.dto;

import com.busra.petshop.entity.Urun;

import java.util.List;

/** Ana sayfadaki "Öne Çıkan Ürünler" bölümünde bir ana kategorinin (Kedi, Köpek, Kuş...) yana kaydırmalı satırı. */
public class VitrinBolumu {

    private final Long kategoriId;
    private final String kategoriAdi;
    private final List<Urun> urunler;

    public VitrinBolumu(Long kategoriId, String kategoriAdi, List<Urun> urunler) {
        this.kategoriId = kategoriId;
        this.kategoriAdi = kategoriAdi;
        this.urunler = urunler;
    }

    public Long getKategoriId() {
        return kategoriId;
    }

    public String getKategoriAdi() {
        return kategoriAdi;
    }

    public List<Urun> getUrunler() {
        return urunler;
    }
}