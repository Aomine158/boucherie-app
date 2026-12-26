package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;

public record RepartitionPaiementDto(String modePaiement, int nombreVentes, BigDecimal montant) {
}
