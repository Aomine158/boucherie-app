import { ChangeDetectorRef, Component, OnDestroy, OnInit } from '@angular/core';
import type { WorkSheet } from 'xlsx';
import {
  ApercuApprovisionnement,
  LigneApprovisionnement,
  ReponseApprovisionnement
} from '../../models/approvisionnement.model';
import { Produit, SEUIL_STOCK_FAIBLE } from '../../models/produit.model';
import { ProduitService } from '../../services/produit.service';
import { StockService } from '../../services/stock.service';

interface Message {
  type: 'success' | 'danger';
  texte: string;
}

@Component({
  selector: 'app-approvisionnement',
  templateUrl: './approvisionnement.component.html',
  styleUrls: ['./approvisionnement.component.scss'],
  standalone: false
})
export class ApprovisionnementComponent implements OnInit, OnDestroy {
  produits: Produit[] = [];
  rechercheProduit = '';
  rechercheModal = '';
  produitSelectionne: Produit | null = null;
  modalOuvert = false;
  modeNouvelArticle = false;
  quantiteManuelle: number | null = null;
  prixManuel: number | null = null;
  fournisseurManuel = '';
  nouvelleDesignation = '';
  nouveauPrixVente: number | null = null;
  nouvelleUnite: Produit['uniteMesure'] = 'KG';
  nouvelleQuantite: number | null = null;
  nouveauPrixAchat: number | null = null;
  nouveauFournisseur = '';
  erreurCreationArticle = '';
  apercuManuel: ApercuApprovisionnement | null = null;
  lignesManuellesApercue: LigneApprovisionnement[] | null = null;

  nomFichier = '';
  lignesExcel: LigneApprovisionnement[] = [];
  erreursLocalesExcel: Record<number, string[]> = {};
  erreurFichier = '';
  apercuExcel: ApercuApprovisionnement | null = null;
  lignesExcelApercue: LigneApprovisionnement[] | null = null;

  page = 1;
  readonly taillePage = 10;
  chargement = false;
  actionEnCours = false;
  message: Message | null = null;
  private messageTimeout: ReturnType<typeof setTimeout> | null = null;
  private creationErreurTimeout: ReturnType<typeof setTimeout> | null = null;

  constructor(
    private readonly produitService: ProduitService,
    private readonly stockService: StockService,
    private readonly changeDetector: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerProduits();
  }

  ngOnDestroy(): void {
    this.annulerMessageTimeout();
    this.annulerCreationErreurTimeout();
  }

  get produitsStockFaible(): Produit[] {
    return this.produits.filter((produit) => this.stockFaible(produit));
  }

  estEpuise(produit: Produit): boolean {
    return (produit.quantiteStock ?? 0) <= 0;
  }

  stockFaible(produit: Produit): boolean {
    return (produit.quantiteStock ?? 0) < SEUIL_STOCK_FAIBLE;
  }

  get produitsFiltres(): Produit[] {
    const recherche = this.normaliser(this.rechercheProduit);
    return recherche
      ? this.produits.filter((produit) => this.normaliser(produit.designation).includes(recherche))
      : this.produits;
  }

  get produitsPage(): Produit[] {
    const debut = (this.page - 1) * this.taillePage;
    return this.produitsFiltres.slice(debut, debut + this.taillePage);
  }

  get nbPages(): number {
    return Math.max(1, Math.ceil(this.produitsFiltres.length / this.taillePage));
  }

  get produitsModal(): Produit[] {
    const recherche = this.normaliser(this.rechercheModal);
    return recherche
      ? this.produits.filter((produit) => this.normaliser(produit.designation).includes(recherche))
      : this.produits;
  }

  get aErreursLocalesExcel(): boolean {
    return Object.values(this.erreursLocalesExcel).some((erreurs) => erreurs.length > 0);
  }

  get peutConfirmerExcel(): boolean {
    return this.apercuExcel?.valide === true
      && !this.aErreursLocalesExcel
      && this.lignesExcelApercue !== null
      && !this.actionEnCours;
  }

  ouvrirApprovisionnement(produit: Produit | null = null): void {
    this.produitSelectionne = produit;
    this.modeNouvelArticle = false;
    this.effacerErreurCreationArticle();
    this.rechercheModal = '';
    this.quantiteManuelle = null;
    this.prixManuel = null;
    this.fournisseurManuel = '';
    this.reinitialiserNouveauProduit();
    this.apercuManuel = null;
    this.lignesManuellesApercue = null;
    this.modalOuvert = true;
    this.effacerMessage();
  }

  fermerApprovisionnement(): void {
    this.modalOuvert = false;
    this.apercuManuel = null;
    this.lignesManuellesApercue = null;
    this.produitSelectionne = null;
    this.effacerErreurCreationArticle();
  }

  fermerMessage(): void {
    this.effacerMessage();
  }

  passerEnModeCreation(): void {
    this.modeNouvelArticle = true;
    this.effacerErreurCreationArticle();
    this.produitSelectionne = null;
    this.quantiteManuelle = null;
    this.prixManuel = null;
    this.fournisseurManuel = '';
    this.invaliderApercuManuel();
  }

  passerEnModeArticleExistant(): void {
    this.modeNouvelArticle = false;
    this.effacerErreurCreationArticle();
    this.reinitialiserNouveauProduit();
  }

  soumettreManuel(): void {
    if (this.modeNouvelArticle) {
      this.creerNouveauProduit();
    } else {
      this.verifierManuel();
    }
  }

  changerProduitManuel(produit: Produit | null): void {
    this.produitSelectionne = produit;
    this.quantiteManuelle = null;
    this.prixManuel = null;
    this.fournisseurManuel = '';
    this.invaliderApercuManuel();
  }

  invaliderApercuManuel(): void {
    this.apercuManuel = null;
    this.lignesManuellesApercue = null;
  }

  verifierManuel(): void {
    if (!this.produitSelectionne?.idProduit) {
      this.afficherMessage({ type: 'danger', texte: 'Sélectionnez d’abord un article existant.' });
      return;
    }
    const lignes = [this.creerLigneManuelle()];
    this.actionEnCours = true;
    this.effacerMessage();
    this.stockService.apercu(lignes).subscribe({
      next: (apercu) => {
        this.apercuManuel = apercu;
        this.lignesManuellesApercue = lignes;
        this.actionEnCours = false;
        this.changeDetector.markForCheck();
      },
      error: (erreur) => this.afficherErreur(erreur)
    });
  }

  creerNouveauProduit(): void {
    if (!this.nouvelleDesignation.trim() || this.nouveauPrixVente === null
        || this.nouvelleQuantite === null) {
      this.afficherErreurCreationArticle('Renseignez la désignation, le prix de vente et la quantité reçue.');
      return;
    }

    this.actionEnCours = true;
    this.effacerErreurCreationArticle();
    this.effacerMessage();
    this.stockService.creerProduitAvecApprovisionnement({
      designation: this.nouvelleDesignation.trim(),
      prix: this.nouveauPrixVente,
      uniteMesure: this.nouvelleUnite,
      quantite: this.nouvelleQuantite,
      nouveauPrixAchat: this.nouveauPrixAchat,
      fournisseur: this.nouveauFournisseur.trim() || null
    }).subscribe({
      next: (reponse) => {
        this.actionEnCours = false;
        this.fermerApprovisionnement();
        this.afficherMessage({ type: 'success', texte: reponse.message });
        this.rechercheProduit = '';
        this.page = 1;
        this.chargerProduits();
        this.changeDetector.markForCheck();
      },
      error: (erreur) => this.afficherErreurCreationArticle(this.texteErreur(erreur))
    });
  }

  confirmerManuel(): void {
    if (!this.apercuManuel?.valide || !this.lignesManuellesApercue) {
      return;
    }
    this.enregistrer(this.lignesManuellesApercue, (reponse) => {
      this.fermerApprovisionnement();
      this.afficherMessage({ type: 'success', texte: reponse.message });
      this.chargerProduits();
    });
  }

  async lireFichier(event: Event): Promise<void> {
    const input = event.target as HTMLInputElement;
    const fichier = input.files?.[0];
    input.value = '';
    this.effacerApercuExcel();
    this.erreurFichier = '';
    this.effacerMessage();
    if (!fichier) {
      return;
    }
    this.nomFichier = fichier.name;
    if (!/\.(xlsx|xls)$/i.test(fichier.name)) {
      this.erreurFichier = 'Choisissez un fichier Excel .xlsx ou .xls.';
      return;
    }
    if (fichier.size > 5 * 1024 * 1024) {
      this.erreurFichier = 'Le fichier ne doit pas dépasser 5 Mo.';
      return;
    }

    this.actionEnCours = true;
    try {
      const contenu = await fichier.arrayBuffer();
      const XLSX = await import('xlsx');
      const classeur = XLSX.read(contenu, { type: 'array' });
      const nomFeuille = classeur.SheetNames[0];
      const feuille = nomFeuille ? classeur.Sheets[nomFeuille] : undefined;
      if (!feuille) {
        this.erreurFichier = 'Le fichier ne contient aucune feuille de calcul.';
        return;
      }
      this.lireFeuilleExcel(feuille, XLSX);
    } catch {
      this.erreurFichier = 'Le fichier Excel est illisible ou endommagé.';
    } finally {
      this.actionEnCours = false;
      this.changeDetector.markForCheck();
    }
  }

  async telechargerModele(): Promise<void> {
    try {
      const XLSX = await import('xlsx');
      const feuille = XLSX.utils.aoa_to_sheet([
        ['Article', 'Quantité', 'Nouveau prix d’achat', 'Fournisseur']
      ]);
      feuille['!cols'] = [{ wch: 28 }, { wch: 14 }, { wch: 24 }, { wch: 26 }];
      const classeur = XLSX.utils.book_new();
      XLSX.utils.book_append_sheet(classeur, feuille, 'Approvisionnements');
      XLSX.writeFile(classeur, 'modele-approvisionnements.xlsx');
    } catch {
      this.erreurFichier = 'Le modèle Excel n’a pas pu être généré.';
      this.changeDetector.markForCheck();
    }
  }

  verifierExcel(): void {
    if (!this.lignesExcel.length) {
      this.erreurFichier = 'Le fichier ne contient aucune ligne d’approvisionnement.';
      return;
    }
    const lignes = this.lignesExcel.map((ligne) => ({ ...ligne }));
    this.actionEnCours = true;
    this.effacerMessage();
    this.stockService.apercu(lignes).subscribe({
      next: (apercu) => {
        this.apercuExcel = apercu;
        this.lignesExcelApercue = lignes;
        this.actionEnCours = false;
        this.changeDetector.markForCheck();
      },
      error: (erreur) => this.afficherErreur(erreur)
    });
  }

  confirmerExcel(): void {
    if (!this.peutConfirmerExcel || !this.lignesExcelApercue) {
      return;
    }
    this.enregistrer(this.lignesExcelApercue, (reponse) => {
      this.afficherMessage({ type: 'success', texte: reponse.message });
      this.effacerApercuExcel();
      this.nomFichier = '';
      this.erreurFichier = '';
      this.chargerProduits();
    });
  }

  erreursLigneExcel(index: number, erreursServeur: string[]): string[] {
    return [...(this.erreursLocalesExcel[index] ?? []), ...erreursServeur];
  }

  formaterQuantite(valeur: number | null | undefined): string {
    return valeur === null || valeur === undefined
      ? '—'
      : Number(valeur).toLocaleString('fr-FR', { maximumFractionDigits: 3 });
  }

  formaterPrix(valeur: number | null | undefined): string {
    return valeur === null || valeur === undefined
      ? 'Non renseigné'
      : Number(valeur).toLocaleString('fr-FR', { minimumFractionDigits: 2, maximumFractionDigits: 2 }) + ' FCFA';
  }

  private lireFeuilleExcel(feuille: WorkSheet, xlsx: typeof import('xlsx')): void {
    const lignes = xlsx.utils.sheet_to_json<unknown[]>(feuille, {
      header: 1,
      raw: true,
      defval: ''
    });
    const entetes = lignes[0] ?? [];
    const colonneArticle = this.trouverColonne(entetes, ['article', 'designation', 'produit']);
    const colonneQuantite = this.trouverColonne(entetes, ['quantite', 'quantity']);
    const colonnePrix = this.trouverColonne(entetes, ['nouveauprixachat', 'prixachat', 'prixdachat']);
    const colonneFournisseur = this.trouverColonne(entetes, ['fournisseur', 'supplier']);
    if (colonneArticle < 0 || colonneQuantite < 0) {
      this.erreurFichier = 'Les colonnes obligatoires sont « Article » et « Quantité ». Téléchargez le modèle pour vérifier le format.';
      return;
    }
    const lignesDonnees = lignes.slice(1).filter(
      (cellules) => !cellules.every((cellule: unknown) => cellule === '' || cellule === null || cellule === undefined)
    );
    if (lignesDonnees.length > 500) {
      this.erreurFichier = 'Le fichier dépasse la limite de 500 lignes d’approvisionnement.';
      return;
    }

    const articles = new Map<string, Produit[]>();
    for (const produit of this.produits) {
      const nom = this.normaliser(produit.designation);
      articles.set(nom, [...(articles.get(nom) ?? []), produit]);
    }

    this.lignesExcel = [];
    this.erreursLocalesExcel = {};
    for (const cellules of lignesDonnees) {
      const designation = String(cellules[colonneArticle] ?? '').trim();
      const correspondances = articles.get(this.normaliser(designation)) ?? [];
      const erreurs: string[] = [];
      if (!designation) {
        erreurs.push('La désignation de l’article est obligatoire.');
      } else if (correspondances.length === 0) {
        erreurs.push('Article inconnu : aucun produit correspondant dans le catalogue.');
      } else if (correspondances.length > 1) {
        erreurs.push('Désignation ambiguë : plusieurs produits correspondent à cet article.');
      }

      const quantite = this.lireNombre(cellules[colonneQuantite]);
      if (quantite === null || quantite <= 0) {
        erreurs.push('La quantité doit être un nombre supérieur à zéro.');
      }
      const cellulePrix = colonnePrix < 0 ? '' : cellules[colonnePrix];
      const prix = cellulePrix === '' || cellulePrix === null || cellulePrix === undefined
        ? null
        : this.lireNombre(cellulePrix);
      if (cellulePrix !== '' && cellulePrix !== null && cellulePrix !== undefined
          && (prix === null || prix < 0)) {
        erreurs.push('Le nouveau prix d’achat doit être un nombre positif ou nul.');
      }

      const fournisseur = colonneFournisseur < 0
        ? null
        : String(cellules[colonneFournisseur] ?? '').trim() || null;
      const produit = correspondances.length === 1 ? correspondances[0] : null;
      const ligne: LigneApprovisionnement = {
        idProduit: produit?.idProduit ?? null,
        designation,
        quantite,
        nouveauPrixAchat: prix,
        fournisseur
      };
      const position = this.lignesExcel.push(ligne) - 1;
      if (erreurs.length) {
        this.erreursLocalesExcel[position] = erreurs;
      }
    }
    if (!this.lignesExcel.length) {
      this.erreurFichier = 'Le fichier ne contient aucune ligne d’approvisionnement.';
    }
  }

  private trouverColonne(entetes: unknown[], noms: string[]): number {
    return entetes.findIndex((entete) => noms.includes(this.normaliser(String(entete ?? '')).replace(/[^a-z0-9]/g, '')));
  }

  private lireNombre(valeur: unknown): number | null {
    if (typeof valeur === 'number') {
      return Number.isFinite(valeur) ? valeur : null;
    }
    const texte = String(valeur ?? '').trim().replace(/\s/g, '').replace(',', '.');
    if (!texte) {
      return null;
    }
    const nombre = Number(texte);
    return Number.isFinite(nombre) ? nombre : null;
  }

  private normaliser(valeur: string): string {
    return valeur.normalize('NFD').replace(/[\u0300-\u036f]/g, '')
      .replace(/[œŒ]/g, 'oe').trim().toLocaleLowerCase('fr');
  }

  private creerLigneManuelle(): LigneApprovisionnement {
    return {
      idProduit: this.produitSelectionne?.idProduit ?? null,
      designation: this.produitSelectionne?.designation ?? '',
      quantite: this.quantiteManuelle,
      nouveauPrixAchat: this.prixManuel,
      fournisseur: this.fournisseurManuel.trim() || null
    };
  }

  private reinitialiserNouveauProduit(): void {
    this.nouvelleDesignation = '';
    this.nouveauPrixVente = null;
    this.nouvelleUnite = 'KG';
    this.nouvelleQuantite = null;
    this.nouveauPrixAchat = null;
    this.nouveauFournisseur = '';
  }

  private enregistrer(
    lignes: LigneApprovisionnement[],
    apresEnregistrement: (reponse: ReponseApprovisionnement) => void
  ): void {
    this.actionEnCours = true;
    this.stockService.enregistrer(lignes).subscribe({
      next: (reponse) => {
        this.actionEnCours = false;
        apresEnregistrement(reponse);
        this.changeDetector.markForCheck();
      },
      error: (erreur) => this.afficherErreur(erreur)
    });
  }

  chargerProduits(): void {
    this.chargement = true;
    this.produitService.lister().subscribe({
      next: (produits) => {
        this.produits = produits;
        this.page = Math.min(this.page, this.nbPages);
        this.chargement = false;
        this.changeDetector.markForCheck();
      },
      error: (erreur) => this.afficherErreur(erreur)
    });
  }

  private effacerApercuExcel(): void {
    this.lignesExcel = [];
    this.erreursLocalesExcel = {};
    this.apercuExcel = null;
    this.lignesExcelApercue = null;
  }

  private afficherErreur(erreur: any): void {
    this.actionEnCours = false;
    this.chargement = false;
    this.afficherMessage({ type: 'danger', texte: this.texteErreur(erreur) });
    this.changeDetector.markForCheck();
  }

  private texteErreur(erreur: any): string {
    const detail = erreur?.error?.detail ?? erreur?.error?.message;
    const texte = erreur?.status === 0
      ? 'Impossible de joindre l’API. Vérifiez que Spring Boot tourne sur le port 8083.'
      : typeof detail === 'string'
        ? detail
        : 'L’opération a échoué. Vérifiez les données puis réessayez.';
    return texte;
  }

  private afficherMessage(message: Message): void {
    this.annulerMessageTimeout();
    this.message = message;
    this.messageTimeout = setTimeout(() => {
      this.message = null;
      this.messageTimeout = null;
      this.changeDetector.markForCheck();
    }, 6000);
  }

  private effacerMessage(): void {
    this.annulerMessageTimeout();
    this.message = null;
  }

  private annulerMessageTimeout(): void {
    if (this.messageTimeout !== null) {
      clearTimeout(this.messageTimeout);
      this.messageTimeout = null;
    }
  }

  private afficherErreurCreationArticle(texte: string): void {
    this.actionEnCours = false;
    this.annulerCreationErreurTimeout();
    this.erreurCreationArticle = texte;
    this.creationErreurTimeout = setTimeout(() => {
      this.erreurCreationArticle = '';
      this.creationErreurTimeout = null;
      this.changeDetector.markForCheck();
    }, 6000);
    this.changeDetector.markForCheck();
  }

  private effacerErreurCreationArticle(): void {
    this.annulerCreationErreurTimeout();
    this.erreurCreationArticle = '';
  }

  private annulerCreationErreurTimeout(): void {
    if (this.creationErreurTimeout !== null) {
      clearTimeout(this.creationErreurTimeout);
      this.creationErreurTimeout = null;
    }
  }
}
