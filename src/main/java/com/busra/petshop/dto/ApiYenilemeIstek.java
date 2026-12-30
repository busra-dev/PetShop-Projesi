package com.busra.petshop.dto;

import jakarta.validation.constraints.NotBlank;

public record ApiYenilemeIstek(@NotBlank String refreshToken) {}
