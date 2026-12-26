export const SEUIL_STOCK_FAIBLE = 5;

export interface Produit {
  idProduit?: number;
  designation: string;
  prix: number;
  prixAchat?: number | null;
  quantiteStock: number;
  uniteMesure: 'KG' | 'PIECE';
}
