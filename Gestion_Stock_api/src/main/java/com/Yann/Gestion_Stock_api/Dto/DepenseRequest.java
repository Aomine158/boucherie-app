package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DepenseRequest(LocalDate date, String libelle, String categorie, BigDecimal montant) {
}
