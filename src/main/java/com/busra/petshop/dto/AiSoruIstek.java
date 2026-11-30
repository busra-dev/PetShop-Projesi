package com.busra.petshop.dto;

public class AiSoruIstek {
    private String mesaj;

    public AiSoruIstek() {}

    public AiSoruIstek(String mesaj) {
        this.mesaj = mesaj;
    }

    public String getMesaj() {
        return mesaj;
    }

    public void setMesaj(String mesaj) {
        this.mesaj = mesaj;
    }
}