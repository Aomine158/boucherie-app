package com.Yann.Gestion_Stock_api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "LigneLivraison")
public class LigneLivraison {
	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "IdLigneLivraison")
	private Integer idLigneLivraison;

	@Column(name = "IdLigneCommande")
	private Integer idLigneCommande;

	@Column(name = "IdLivraison")
	private Integer idLivraison;

	public LigneLivraison() {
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
