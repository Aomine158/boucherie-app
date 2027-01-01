import { ChangeDetectorRef, Component, ElementRef, HostListener, OnInit, ViewChild } from '@angular/core';
import { Produit, SEUIL_STOCK_FAIBLE } from '../../models/produit.model';
import { LigneVenteCaisseRequest, RecuVente, VenteCaisseRequest } from '../../models/vente-caisse.model';
import { ProduitService } from '../../services/produit.service';
import { VenteService } from '../../services/vente.service';

interface LignePanier {
  produit: Produit;
  quantiteSaisie: number;
  uniteSaisie: 'KG' | 'G' | 'PIECE';
}

@Component({
  selector: 'app-caisse',
  templateUrl: './caisse.component.html',
  styleUrls: ['./caisse.component.scss'],
  standalone: false
})
export class CaisseComponent implements OnInit {
  @ViewChild('rechercheProduits') rechercheProduits?: ElementRef<HTMLInputElement>;

  produits: Produit[] = [];
  panier: LignePanier[] = [];
  recherche = '';
  categorieActive = 'Tous';
  ligneActive = 0;
  modePave: 'quantite' | 'paiement' = 'quantite';
  saisiePave = '';
  pleinEcran = false;
  largeurRecu: '58' | '80' = '80';
  montantRecu: number | null = null;
  chargement = false;
  validationEnCours = false;
  erreur = '';
  recu: RecuVente | null = null;

  constructor(
    private produitService: ProduitService,
    private venteService: VenteService,
    private changeDetector: ChangeDetectorRef
  ) {}

  ngOnInit(): void {
    this.chargerProduits();
  }

  get produitsFiltres(): Produit[] {
    const recherche = this.recherche.trim().toLocaleLowerCase('fr');
    return this.produits.filter((produit) => {
      const correspondRecherche = !recherche || produit.designation.toLocaleLowerCase('fr').includes(recherche);
      const correspondCategorie = this.categorieActive === 'Tous'
        || this.categorieProduit(produit) === this.categorieActive;
      return correspondRecherche && correspondCategorie;
    });
  }

  get categories(): string[] {
    const disponibles = new Set(this.produits.map((produit) => this.categorieProduit(produit)));
    return ['Tous', ...['Bœuf', 'Volaille', 'Mouton', 'Poisson', 'Porc', 'Autres']
      .filter((categorie) => disponibles.has(categorie))];
  }

  get nombreArticlesPanier(): number {
    return this.panier.length;
  }

  get total(): number {
    const total = this.panier.reduce((somme, ligne) => somme + this.montantLigne(ligne), 0);
    return Math.round((total + Number.EPSILON) * 100) / 100;
  }

  get paiementSuffisant(): boolean {
    return this.montantRecu !== null
      && Number.isFinite(this.montantRecu)
      && this.montantRecu >= this.total;
  }

  get monnaieRendue(): number {
    return this.paiementSuffisant
      ? Math.round(((this.montantRecu ?? 0) - this.total + Number.EPSILON) * 100) / 100
      : 0;
  }

  get produitsStockFaibles(): Produit[] {
    return this.produits.filter((produit) => this.stockFaible(produit));
  }

  estEpuise(produit: Produit): boolean {
    return (produit.quantiteStock ?? 0) <= 0;
  }

  stockFaible(produit: Produit): boolean {
    return (produit.quantiteStock ?? 0) < SEUIL_STOCK_FAIBLE;
  }

  get stockSuffisant(): boolean {
    return this.panier.every((ligne) => {
      if (!Number.isFinite(ligne.quantiteSaisie) || ligne.quantiteSaisie <= 0) {
        return false;
      }
      if ((ligne.uniteSaisie === 'PIECE' || ligne.uniteSaisie === 'G')
          && !Number.isInteger(ligne.quantiteSaisie)) {
        return false;
      }
      const quantiteProduit = this.panier
        .filter((candidate) => candidate.produit.idProduit === ligne.produit.idProduit)
        .reduce((somme, candidate) => somme + this.quantiteBase(candidate), 0);
      return quantiteProduit <= (ligne.produit.quantiteStock ?? 0);
    });
  }

  ajouter(produit: Produit): void {
    this.erreur = '';
    if (this.estEpuise(produit)) {
      this.erreur = `${produit.designation} est épuisé et ne peut pas être ajouté à la vente.`;
      return;
    }
    const existante = this.panier.find((ligne) => ligne.produit.idProduit === produit.idProduit);
    if (existante) {
      this.ligneActive = this.panier.indexOf(existante);
      existante.quantiteSaisie = this.arrondirQuantiteSaisie(
        existante.quantiteSaisie + this.pasQuantite(existante),
        existante.uniteSaisie
      );
      this.modePave = 'quantite';
      this.saisiePave = '';
      return;
    }
    this.panier.push({
      produit,
      quantiteSaisie: produit.uniteMesure === 'KG' ? 0.1 : 1,
      uniteSaisie: produit.uniteMesure === 'KG' ? 'KG' : 'PIECE'
    });
    this.ligneActive = this.panier.length - 1;
    this.modePave = 'quantite';
    this.saisiePave = '';
  }

  diminuer(produit: Produit): void {
    const index = this.panier.findIndex((ligne) => ligne.produit.idProduit === produit.idProduit);
    if (index === -1) return;
    const ligne = this.panier[index];
    const quantite = this.arrondirQuantiteSaisie(
      ligne.quantiteSaisie - this.pasQuantite(ligne),
      ligne.uniteSaisie
    );
    if (quantite <= 0) {
      this.panier.splice(index, 1);
      return;
    }
    ligne.quantiteSaisie = quantite;
  }

  lignePanier(produit: Produit): LignePanier | undefined {
    return this.panier.find((ligne) => ligne.produit.idProduit === produit.idProduit);
  }

  afficherQuantitePanier(produit: Produit): string {
    const ligne = this.lignePanier(produit);
    return ligne ? this.afficherQuantite(ligne) : '0';
  }

  supprimer(index: number): void {
    this.panier.splice(index, 1);
    this.ligneActive = this.panier.length ? Math.min(index, this.panier.length - 1) : 0;
    this.saisiePave = '';
  }

  activerLigne(index: number): void {
    this.ligneActive = index;
    this.modePave = 'quantite';
    this.saisiePave = '';
  }

  saisirPave(valeur: string): void {
    if (valeur === 'effacer') {
      this.saisiePave = '';
    } else if (valeur === 'retour') {
      this.saisiePave = this.saisiePave.slice(0, -1);
    } else if (valeur === ',') {
      if (!this.saisiePave.includes('.') && !this.saisiePave.includes(',')) {
        this.saisiePave = this.saisiePave ? `${this.saisiePave}.` : '0.';
      }
    } else {
      this.saisiePave += valeur;
    }

    const valeurSaisie = Number(this.saisiePave.replace(',', '.'));
    if (!this.saisiePave || !Number.isFinite(valeurSaisie)) return;
    if (this.modePave === 'paiement') {
      this.montantRecu = valeurSaisie;
      return;
    }
    const ligne = this.panier[this.ligneActive];
    if (ligne && (ligne.uniteSaisie === 'KG' || Number.isInteger(valeurSaisie))) {
      ligne.quantiteSaisie = valeurSaisie;
    }
  }

  choisirModePave(mode: 'quantite' | 'paiement'): void {
    this.modePave = mode;
    this.saisiePave = '';
  }

  imageProduit(produit: Produit): string {
    const categorie = this.categorieProduit(produit);
    switch (categorie) {
      case 'Volaille': return 'assets/img/pos/poulet.jpg';
      case 'Poisson': return 'assets/img/pos/poisson.jpg';
      case 'Mouton': return 'assets/img/pos/mouton.jpg';
      case 'Porc': return 'assets/img/pos/porc.jpg';
      default: return 'assets/img/pos/boeuf.jpg';
    }
  }

  categorieProduit(produit: Produit): string {
    const designation = this.normaliser(produit.designation);
    if (/\b(poulet|volaille|dinde|dindon|didon|pintade|canard)\b/.test(designation)) return 'Volaille';
    if (/\b(poisson|thon|tilapia|carpe|capitaine|sole|maquereau|saumon|silure)\b/.test(designation)) return 'Poisson';
    if (/\b(mouton|agneau|brebis)\b/.test(designation)) return 'Mouton';
    if (/\b(porc|porcin|porcinet|jambon|lard|saucisse)\b/.test(designation)) return 'Porc';
    if (/\b(boeuf|boeufs|veau|vache|bovin)\b/.test(designation)) return 'Bœuf';
    if (this.normaliser(produit.designation).includes('tripe')) return 'Bœuf';
    return 'Autres';
  }

  basculerPleinEcran(): void {
    if (document.fullscreenElement) {
      void document.exitFullscreen().then(() => this.pleinEcran = false).catch(() => {
        this.erreur = 'Impossible de quitter le mode plein écran dans ce navigateur.';
      });
      return;
    }
    void document.documentElement.requestFullscreen().then(() => this.pleinEcran = true).catch(() => {
      this.erreur = 'Le mode plein écran n’est pas autorisé par le navigateur.';
    });
  }

  @HostListener('document:fullscreenchange')
  actualiserEtatPleinEcran(): void {
    this.pleinEcran = Boolean(document.fullscreenElement);
  }

  @HostListener('document:keydown', ['$event'])
  gererRaccourcis(event: KeyboardEvent): void {
    if (event.key === 'F2') {
      event.preventDefault();
      this.rechercheProduits?.nativeElement.focus();
      return;
    }
    if (event.key === 'F4') {
      event.preventDefault();
      this.choisirModePave('paiement');
      return;
    }
    const cible = event.target as HTMLElement | null;
    if (cible && ['INPUT', 'TEXTAREA', 'SELECT'].includes(cible.tagName)) return;
    if (/^\d$/.test(event.key) || event.key === ',' || event.key === '.') {
      event.preventDefault();
      this.saisirPave(event.key === '.' ? ',' : event.key);
    } else if (event.key === 'Backspace' && this.saisiePave) {
      event.preventDefault();
      this.saisirPave('retour');
    }
  }

  quantiteBase(ligne: LignePanier): number {
    if (ligne.uniteSaisie === 'G') return ligne.quantiteSaisie / 1000;
    return ligne.quantiteSaisie;
  }

  changerUnite(ligne: LignePanier, unite: 'KG' | 'G'): void {
    const quantiteKg = this.quantiteBase(ligne);
    ligne.uniteSaisie = unite;
    ligne.quantiteSaisie = this.arrondirQuantiteSaisie(unite === 'G' ? quantiteKg * 1000 : quantiteKg, unite);
  }

  montantLigne(ligne: LignePanier): number {
    const montant = this.quantiteBase(ligne) * ligne.produit.prix;
    return Math.round((montant + Number.EPSILON) * 100) / 100;
  }

  afficherQuantite(ligne: LignePanier): string {
    const unite = ligne.uniteSaisie;
    const decimales = unite === 'KG' ? 3 : 0;
    const quantite = Number(ligne.quantiteSaisie.toFixed(decimales)).toLocaleString('fr-FR');
    if (unite === 'PIECE') return `${quantite} pièce(s)`;
    return `${quantite} ${unite.toLowerCase()}`;
  }

  afficherQuantiteRecu(ligne: RecuVente['lignes'][number]): string {
    const quantite = Number(ligne.quantite).toLocaleString('fr-FR', { maximumFractionDigits: 3 });
    return `${quantite} ${ligne.uniteMesure === 'KG' ? 'kg' : 'pièce(s)'}`;
  }

  validerVente(): void {
    if (!this.panier.length || !this.stockSuffisant || !this.paiementSuffisant || this.validationEnCours) {
      return;
    }
    this.erreur = '';
    this.validationEnCours = true;
    const montantRecu = this.montantRecu;
    if (montantRecu === null) {
      this.validationEnCours = false;
      this.erreur = 'Saisissez le montant remis par le client.';
      return;
    }
    const lignes: LigneVenteCaisseRequest[] = [];
    for (const ligne of this.panier) {
      const idProduit = ligne.produit.idProduit;
      if (idProduit === undefined) {
        this.validationEnCours = false;
        this.erreur = 'Un article du catalogue ne possède pas d’identifiant valide.';
        return;
      }
      lignes.push({
        idProduit,
        quantite: ligne.uniteSaisie === 'G' ? this.quantiteBase(ligne) : ligne.quantiteSaisie,
        uniteMesure: ligne.uniteSaisie === 'G' ? 'KG' : ligne.uniteSaisie
      });
    }
    const vente: VenteCaisseRequest = {
      lignes,
      montantRecu
    };
    this.venteService.validerCaisse(vente).subscribe({
      next: (recu) => {
        this.recu = recu;
        this.panier = [];
        this.montantRecu = null;
        this.validationEnCours = false;
        this.chargerProduits();
        this.changeDetector.markForCheck();
      },
      error: (err) => {
        this.validationEnCours = false;
        this.erreur = err?.error?.detail || err?.error?.message
          || (err?.status === 0
            ? 'Impossible de joindre l’API. Vérifiez que Spring Boot tourne sur le port 8083.'
            : 'La vente n’a pas pu être validée. Vérifiez le stock et réessayez.');
        this.changeDetector.markForCheck();
      }
    });
  }

  fermerRecu(): void {
    this.recu = null;
  }

  imprimerRecu(): void {
    window.print();
  }

  formatMontant(montant: number | null | undefined): string {
    if (montant === null || montant === undefined || !Number.isFinite(montant)) {
      return '—';
    }
    return `${montant.toLocaleString('fr-FR', { minimumFractionDigits: 0, maximumFractionDigits: 2 })} FCFA`;
  }

  formaterDate(date: string): string {
    return new Date(date).toLocaleString('fr-FR');
  }

  private chargerProduits(): void {
    this.chargement = true;
    this.produitService.lister().subscribe({
      next: (produits) => {
        this.produits = produits;
        this.chargement = false;
        this.changeDetector.markForCheck();
      },
      error: () => {
        this.chargement = false;
        this.erreur = 'Impossible de charger le catalogue. Vérifiez la connexion à l’API et appliquez la migration de caisse.';
        this.changeDetector.markForCheck();
      }
    });
  }

  private pasQuantite(ligne: LignePanier): number {
    if (ligne.uniteSaisie === 'G') return 100;
    return ligne.uniteSaisie === 'KG' ? 0.1 : 1;
  }

  private arrondirQuantiteSaisie(quantite: number, unite: LignePanier['uniteSaisie']): number {
    return Number(quantite.toFixed(unite === 'KG' ? 3 : 0));
  }

  private normaliser(texte: string): string {
    return texte.normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/œ/g, 'oe').toLocaleLowerCase('fr');
  }
}
