package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record PerformanceCaissierDto(String caissier, int nombreVentes, BigDecimal chiffreAffaires) {
}
