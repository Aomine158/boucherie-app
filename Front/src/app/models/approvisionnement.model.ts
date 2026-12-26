export interface LigneApprovisionnement {
  idProduit: number | null;
  designation: string;
  quantite: number | null;
  nouveauPrixAchat: number | null;
  fournisseur: string | null;
}

export interface ApercuApprovisionnement {
  lignes: LigneApercuApprovisionnement[];
  valide: boolean;
}

export interface LigneApercuApprovisionnement {
  numeroLigne: number;
  idProduit: number | null;
  designation: string | null;
  uniteMesure: string | null;
  quantite: number | null;
  stockActuel: number | null;
  stockApres: number | null;
  ancienPrixAchat: number | null;
  nouveauPrixAchat: number | null;
  fournisseur: string | null;
  erreurs: string[];
}

export interface ReponseApprovisionnement {
  message: string;
  nombreLignes: number;
}

export interface NouveauProduitApprovisionnement {
  designation: string;
  prix: number;
  uniteMesure: 'KG' | 'PIECE';
  quantite: number;
  nouveauPrixAchat: number | null;
  fournisseur: string | null;
}

export interface ReponseNouveauProduitApprovisionnement {
  message: string;
  idProduit: number;
}
