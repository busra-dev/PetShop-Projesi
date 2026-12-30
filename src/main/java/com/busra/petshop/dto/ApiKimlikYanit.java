package com.busra.petshop.dto;

public record ApiKimlikYanit(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshToken,
        long refreshExpiresIn,
        KullaniciOzet kullanici) {
    public record KullaniciOzet(Long id, String ad, String soyad, String eposta, String rol) {}
}
