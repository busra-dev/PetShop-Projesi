package com.busra.petshop.dto;

import java.util.ArrayList;
import java.util.List;

/** Başlıktaki kategori menüsünün bir öğesi (ana kategori ya da onun alt kategorisi). */
public class MenuOgesi {

    private final Long id;
    private final String ad;
    private final String ikon;
    private final List<MenuOgesi> altOgeler = new ArrayList<>();
    private String bannerUrl; // yalnızca ana kategoriler için doldurulur (ana sayfa bannerı)

    public MenuOgesi(Long id, String ad, String ikon) {
        this.id = id;
        this.ad = ad;
        this.ikon = ikon;
    }

    public Long getId() {
        return id;
    }

    public String getAd() {
        return ad;
    }

    public String getIkon() {
        return ikon;
    }

    public List<MenuOgesi> getAltOgeler() {
        return altOgeler;
    }

    public String getBannerUrl() {
        return bannerUrl;
    }

    public void setBannerUrl(String bannerUrl) {
        this.bannerUrl = bannerUrl;
    }
}