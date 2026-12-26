package com.Yann.Gestion_Stock_api.Dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class VenteDto {
	private Integer idVente;

	private LocalDateTime dateVente;

	private Integer quantiteVente;

	private BigDecimal montantTotal;

	public VenteDto() {
	}

	public Integer getIdVente() {
		return idVente;
	}

	public void setIdVente(Integer idVente) {
		this.idVente = idVente;
	}

	public LocalDateTime getDateVente() {
		return dateVente;
	}

	public void setDateVente(LocalDateTime dateVente) {
		this.dateVente = dateVente;
	}

	public Integer getQuantiteVente() {
		return quantiteVente;
	}

	public void setQuantiteVente(Integer quantiteVente) {
		this.quantiteVente = quantiteVente;
	}

	public BigDecimal getMontantTotal() {
		return montantTotal;
	}

	public void setMontantTotal(BigDecimal montantTotal) {
		this.montantTotal = montantTotal;
	}
}
