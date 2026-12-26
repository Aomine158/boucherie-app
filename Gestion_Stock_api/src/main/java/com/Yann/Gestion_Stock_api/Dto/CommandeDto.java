package com.Yann.Gestion_Stock_api.Dto;
import java.time.LocalDate;

public class CommandeDto {
	private Integer idCommande;

	private LocalDate dateCommande;

	public CommandeDto() {
	}

	public Integer getIdCommande() {
		return idCommande;
	}

	public void setIdCommande(Integer idCommande) {
		this.idCommande = idCommande;
	}

	public LocalDate getDateCommande() {
		return dateCommande;
	}

	public void setDateCommande(LocalDate dateCommande) {
		this.dateCommande = dateCommande;
	}
}
