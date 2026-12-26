# Requetes Postman - Gestion de stock

Adresse de base : `http://localhost:8083`

Pour les requetes `POST` et `PUT`, dans Postman choisir **Body > raw > JSON** et envoyer le header `Content-Type: application/json`. Les dates sont au format `AAAA-MM-JJ`. Remplacer les IDs `1` par des IDs existants dans ta base.

Les requetes de lecture (`GET`) renvoient les donnees demandees. Les creations renvoient le statut `201 Created`, l'identifiant genere et un champ `message`. Les modifications et suppressions renvoient `200 OK` avec un champ `message` dans le corps JSON. Postman affiche ce corps dans l'onglet **Body**.

## Initialiser les donnees de demonstration

Le script `seed_datademo.sql` insere les donnees fournies dans une base `datademo` deja creee avec ses tables. Execute-le une seule fois sur une base vide : les lignes de commande, ventes et livraisons referencent les identifiants generes dans l'ordre des insertions. Il ne cree ni les tables ni les procedures stockees.

Le script `procedures_datademo.sql` cree ou met a jour les trois procedures de recherche des produits. Les autres procedures CRUD utilisees par l'API doivent deja etre installees dans la base.

Appliquer `migration_rapport_journalier.sql` après les migrations caisse et approvisionnement. Cette migration ajoute les métadonnées de vente et les dépenses sans supprimer les ventes ni leurs lignes. Les coûts d’achat des ventes antérieures restent inconnus et ne sont pas reconstruits.

## Produits

### Lister les produits
`GET http://localhost:8083/api/produits`

### Rechercher par nom ou par prix
Le filtre de nom accepte un seul caractere ou plusieurs et renvoie les produits dont la designation commence par le texte saisi. Les filtres de prix sont optionnels et inclusifs (`prixMin` et `prixMax`). On peut combiner le debut du nom et une fourchette de prix. Pour chercher par debut de nom et prix exact dans un seul parametre, ajoute le prix apres un espace (encode comme `%20` dans l'URL).

`GET http://localhost:8083/api/produits/recherche?prefixe=r`

`GET http://localhost:8083/api/produits/recherche?prefixe=ba`

`GET http://localhost:8083/api/produits/recherche?prefixe=b%20350`

`GET http://localhost:8083/api/produits/recherche?prixMin=500&prixMax=1000`

`GET http://localhost:8083/api/produits/recherche?prefixe=cahier&prixMin=500&prixMax=800`

### Produits commandes (procedure existante)
`GET http://localhost:8083/api/produits/commandes?saisie=cl`

### Produits livres
`GET http://localhost:8083/api/produits/livres`

### Produits non commandes
`GET http://localhost:8083/api/produits/non-commandes`

### Ajouter un produit
`POST http://localhost:8083/api/produits`

```json
{
  "designation": "Clavier",
  "prix": 25.90,
  "quantiteStock": 50
}
```

Reponse `201 Created` :

```json
{
  "message": "Produit ajouté avec succès.",
  "idProduit": 21
}
```

### Modifier le produit 1
`PUT http://localhost:8083/api/produits/1`

```json
{
  "designation": "Clavier mecanique",
  "prix": 39.90,
  "quantiteStock": 45
}
```

### Supprimer le produit 1
`DELETE http://localhost:8083/api/produits/1`

## Commandes

### Lister les commandes
`GET http://localhost:8083/api/commandes`

### Ajouter une commande
`POST http://localhost:8083/api/commandes`

```json
{
  "dateCommande": "2026-10-16"
}
```

### Modifier la commande 1
`PUT http://localhost:8083/api/commandes/1`

```json
{
  "dateCommande": "2026-10-17"
}
```

### Supprimer la commande 1
`DELETE http://localhost:8083/api/commandes/1`

## Ventes

### Lister les ventes
`GET http://localhost:8083/api/ventes`

### Ajouter une vente
`POST http://localhost:8083/api/ventes`

```json
{
  "lignes": [
    { "idProduit": 1, "quantite": 0.25, "uniteMesure": "KG" },
    { "idProduit": 2, "quantite": 2, "uniteMesure": "PIECE" }
  ],
  "caissier": "Nom du caissier",
  "client": "Nom du client",
  "modePaiement": "ESPECES"
}
```

La date, le numéro, les prix et les montants sont enregistrés par l’API à partir du catalogue et des quantités validées. Les modes acceptés sont `ESPECES`, `MOBILE_MONEY`, `CARTE`, `VIREMENT` et `AUTRE`.

### Annuler la vente 1 et remettre les articles en stock
`POST http://localhost:8083/api/ventes/1/annulation`

```json
{ "motif": "Erreur de saisie" }
```

L’annulation est atomique et ne peut être appliquée qu’une fois. La vente et ses lignes sont conservées; elle est exclue des statistiques de ventes validées.

## Rapports journaliers

### Charger tous les jours d’un mois (y compris les jours sans activité)
`GET http://localhost:8083/api/rapports/calendrier?annee=2026&mois=12`

### Lire un rapport journalier
`GET http://localhost:8083/api/rapports/journalier?date=2026-12-26`

Filtres optionnels : `statut=VALIDEE|ANNULEE`, `caissier`, `modePaiement` et `recherche`.
Les anciens clients, caissiers, paiements et coûts d’achat restent non renseignés lorsqu’ils n’étaient pas enregistrés; aucun historique fictif n’est créé. Le bénéfice indique s’il est partiel faute de coût d’achat.

### Enregistrer une dépense
`POST http://localhost:8083/api/rapports/depenses`

```json
{
  "date": "2026-12-26",
  "libelle": "Électricité",
  "categorie": "Charges",
  "montant": 1250.50
}
```

## Stocks

### Lister les stocks
`GET http://localhost:8083/api/stocks`

### Ajouter une entree de stock
`POST http://localhost:8083/api/stocks`

```json
{
  "idProduit": 1,
  "quantite": 20,
  "dateEntree": "2026-10-16"
}
```

### Modifier le stock 1
`PUT http://localhost:8083/api/stocks/1`

```json
{
  "idProduit": 1,
  "quantite": 25,
  "dateEntree": "2026-10-16"
}
```

### Supprimer le stock 1
`DELETE http://localhost:8083/api/stocks/1`

## Livraisons

### Lister les livraisons
`GET http://localhost:8083/api/livraisons`

### Ajouter une livraison
`POST http://localhost:8083/api/livraisons`

```json
{
  "dateLivraison": "2026-10-16",
  "statut": "En cours",
  "idCommande": 1
}
```

### Modifier la livraison 1
`PUT http://localhost:8083/api/livraisons/1`

```json
{
  "dateLivraison": "2026-10-17",
  "statut": "Livree",
  "idCommande": 1
}
```

### Supprimer la livraison 1
`DELETE http://localhost:8083/api/livraisons/1`

## Lignes de commande

### Lister les lignes de commande
`GET http://localhost:8083/api/lignes-commandes`

### Ajouter une ligne de commande
`POST http://localhost:8083/api/lignes-commandes`

```json
{
  "idCommande": 1,
  "idProduit": 1,
  "quantite": 3,
  "prixUnitaire": 19.99
}
```

### Modifier la ligne de commande 1
`PUT http://localhost:8083/api/lignes-commandes/1`

```json
{
  "idCommande": 1,
  "idProduit": 1,
  "quantite": 4,
  "prixUnitaire": 19.99
}
```

### Supprimer la ligne de commande 1
`DELETE http://localhost:8083/api/lignes-commandes/1`

## Lignes de livraison

### Lister les lignes de livraison
`GET http://localhost:8083/api/lignes-livraisons`

### Ajouter une ligne de livraison
`POST http://localhost:8083/api/lignes-livraisons`

```json
{
  "idLigneCommande": 1,
  "idLivraison": 1
}
```

### Modifier la ligne de livraison 1
`PUT http://localhost:8083/api/lignes-livraisons/1`

```json
{
  "idLigneCommande": 1,
  "idLivraison": 1
}
```

### Supprimer la ligne de livraison 1
`DELETE http://localhost:8083/api/lignes-livraisons/1`

## Lignes de vente

### Lister les lignes de vente
`GET http://localhost:8083/api/lignes-ventes`

### Ajouter une ligne de vente
`POST http://localhost:8083/api/lignes-ventes`

```json
{
  "idVente": 1,
  "idProduit": 1,
  "quantite": 3,
  "prixTTC": 23.99
}
```

### Modifier la ligne de vente 1
`PUT http://localhost:8083/api/lignes-ventes/1`

```json
{
  "idVente": 1,
  "idProduit": 1,
  "quantite": 4,
  "prixTTC": 23.99
}
```

### Supprimer la ligne de vente 1
`DELETE http://localhost:8083/api/lignes-ventes/1`

## Ordre conseille pour les tests

1. Creer un produit et une commande.
2. Creer une ligne de commande avec leurs IDs.
3. Creer une livraison avec l'ID de commande, puis sa ligne de livraison.
4. Creer une vente et une ligne de vente.
5. Creer une entree de stock pour un produit existant.
6. Effectuer les suppressions dans l'ordre inverse des dependances. Les procedures peuvent refuser la suppression d'un element encore reference.

Les procedures SQL CRUD utilisees par les repositories doivent exister dans la base avant de tester les routes correspondantes. Le script `procedures_datademo.sql` fournit `sp_Produits_Commandes`, `sp_Produits_Livres` et `sp_Produits_NonCommandes`.
