package com.busra.petshop.dto;

import com.busra.petshop.entity.Urun;

public class AiDanismanYanit {
    private String tag;
    private String cevap;
    private String urunEtiketi;
    private Double confidence;
    private Urun onerilenUrun; // Veritabanından eşleşen gerçek ürün

    public AiDanismanYanit() {}

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String getCevap() {
        return cevap;
    }

    public void setCevap(String cevap) {
        this.cevap = cevap;
    }

    public String getUrunEtiketi() {
        return urunEtiketi;
    }

    public void setUrunEtiketi(String urunEtiketi) {
        this.urunEtiketi = urunEtiketi;
    }

    public Double getConfidence() {
        return confidence;
    }

    public void setConfidence(Double confidence) {
        this.confidence = confidence;
    }

    public Urun getOnerilenUrun() {
        return onerilenUrun;
    }

    public void setOnerilenUrun(Urun onerilenUrun) {
        this.onerilenUrun = onerilenUrun;
    }
}