import { ModePaiement, UniteMesure } from './vente-caisse.model';

export interface JourCalendrier {
  date: string;
  ventesValidees: number;
  ventesAnnulees: number;
  chiffreAffaires: number;
  depenses: number;
}

export interface StatistiquesRapport {
  chiffreAffaires: number;
  nombreVentes: number;
  quantiteVendueKg: number;
  quantiteVenduePieces: number;
  depenses: number;
  beneficeEstime: number;
  beneficeComplet: boolean;
  lignesSansCoutAchat: number;
  nombreClients: number;
  ventesAnonymes: number;
  ventesAnnulees: number;
}

export interface LigneVenteRapport {
  idProduit: number | null;
  designation: string;
  quantite: number;
  uniteMesure: UniteMesure | 'NON_RENSEIGNEE' | null;
  prixUnitaire: number | null;
  prixAchatUnitaire: number | null;
  montant: number | null;
}

export interface VenteRapport {
  idVente: number;
  numeroVente: string;
  dateVente: string;
  caissier: string | null;
  client: string | null;
  modePaiement: ModePaiement | null;
  statut: 'VALIDEE' | 'ANNULEE';
  motifAnnulation: string | null;
  annuleeLe: string | null;
  montantTotal: number;
  lignes: LigneVenteRapport[];
}

export interface ArticleVendu {
  idProduit: number | null;
  designation: string | null;
  uniteMesure: string;
  quantite: number;
  montant: number;
}

export interface RepartitionPaiement {
  modePaiement: string;
  nombreVentes: number;
  montant: number;
}

export interface ActiviteHoraire {
  heure: number;
  nombreVentes: number;
  montant: number;
}

export interface PerformanceCaissier {
  caissier: string;
  nombreVentes: number;
  chiffreAffaires: number;
}

export interface Depense {
  idDepense: number;
  date: string;
  libelle: string;
  categorie: string | null;
  montant: number;
  enregistreeLe: string;
}

export interface RapportJournalier {
  date: string;
  statistiques: StatistiquesRapport;
  ventes: VenteRapport[];
  quantitesParArticle: ArticleVendu[];
  modesPaiement: RepartitionPaiement[];
  activiteHoraire: ActiviteHoraire[];
  performancesCaissiers: PerformanceCaissier[];
  depenses: Depense[];
}

export interface DepenseRequest {
  date: string;
  libelle: string;
  categorie?: string;
  montant: number;
}

