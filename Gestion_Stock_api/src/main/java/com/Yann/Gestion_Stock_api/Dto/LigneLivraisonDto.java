package com.Yann.Gestion_Stock_api.Dto;
public class LigneLivraisonDto {
	private Integer idLigneLivraison;

	private Integer idLigneCommande;

	private Integer idLivraison;

	public LigneLivraisonDto() {
	}

	public Integer getIdLigneLivraison() {
		return idLigneLivraison;
	}

	public void setIdLigneLivraison(Integer idLigneLivraison) {
		this.idLigneLivraison = idLigneLivraison;
	}

	public Integer getIdLigneCommande() {
		return idLigneCommande;
	}

	public void setIdLigneCommande(Integer idLigneCommande) {
		this.idLigneCommande = idLigneCommande;
	}

	public Integer getIdLivraison() {
		return idLivraison;
	}

	public void setIdLivraison(Integer idLivraison) {
		this.idLivraison = idLivraison;
	}
}
