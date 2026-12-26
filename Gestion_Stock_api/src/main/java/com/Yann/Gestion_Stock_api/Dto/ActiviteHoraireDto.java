package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record ActiviteHoraireDto(int heure, int nombreVentes, BigDecimal montant) {
}
