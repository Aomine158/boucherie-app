export interface Vente {
  idVente?: number;
  dateVente: string;
  quantiteVente: number;
  montantTotal?: number;
  client?: string | null;
  caissier?: string | null;
  modePaiement?: string | null;
  statut?: string | null;
}
