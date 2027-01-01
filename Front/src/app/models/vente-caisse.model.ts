export type UniteMesure = 'KG' | 'PIECE';
export type ModePaiement = 'ESPECES' | 'MOBILE_MONEY' | 'CARTE' | 'VIREMENT' | 'AUTRE';

export interface VenteCaisseRequest {
  lignes: LigneVenteCaisseRequest[];
  montantRecu: number;
  caissier?: string;
  client?: string;
  modePaiement?: ModePaiement;
}

export interface LigneVenteCaisseRequest {
  idProduit: number;
  quantite: number;
  uniteMesure: 'KG' | 'PIECE';
}

export interface LigneRecu {
  idProduit: number;
  designation: string;
  quantite: number;
  uniteMesure: UniteMesure;
  prixUnitaire: number;
  montant: number;
}

export interface RecuVente {
  idVente: number;
  numeroVente: string;
  dateVente: string;
  montantTotal: number;
  montantRecu: number | null;
  monnaieRendue: number | null;
  caissier: string | null;
  client: string | null;
  modePaiement: ModePaiement | null;
  statut: string;
  lignes: LigneRecu[];
}
