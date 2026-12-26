USE datademo;
GO

/*
   Catalogue de démonstration pour une boucherie.
   Exécuter migration_caisse.sql avant ce seed.

   Les produits existants sont remappés par IdProduit croissant : leurs IDs
   (et donc leurs relations) sont conservés. Les ventes et leurs reçus ne sont
   pas modifiés; les reçus gardent les désignations copiées dans LigneVente.
   Les commandes et mouvements de stock liés à ces produits pourront afficher
   les nouvelles désignations, car ils utilisent les mêmes IDs produit.
   Prix est exprimé par UniteMesure. Les stocks de démonstration sont
   réinitialisés selon leur unité à chaque exécution. Aucun enregistrement
   n'est supprimé.
*/

SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    IF COL_LENGTH(N'dbo.Produit', N'UniteMesure') IS NULL
       OR COL_LENGTH(N'dbo.Vente', N'MontantTotal') IS NULL
       OR COL_LENGTH(N'dbo.LigneVente', N'DesignationProduit') IS NULL
        THROW 51000, 'Exécutez migration_caisse.sql avant seed_datademo.sql.', 1;

    DECLARE @Catalogue TABLE (
        Rang INT NOT NULL PRIMARY KEY,
        Designation NVARCHAR(100) NOT NULL,
        Prix DECIMAL(18, 2) NOT NULL,
        QuantiteStock DECIMAL(18, 3) NOT NULL,
        UniteMesure NVARCHAR(10) NOT NULL
    );

    INSERT INTO @Catalogue (Rang, Designation, Prix, QuantiteStock, UniteMesure)
    VALUES
        (1,  N'Bœuf - filet',             5500, 32.500, N'KG'),
        (2,  N'Bœuf - côte',              4200, 28.000, N'KG'),
        (3,  N'Bœuf - viande hachée',     4500, 18.750, N'KG'),
        (4,  N'Bœuf - faux-filet',        6000, 15.500, N'KG'),
        (5,  N'Bœuf - foie',              3000, 12.000, N'KG'),
        (6,  N'Bœuf - tripes',            2500, 10.000, N'KG'),
        (7,  N'Bœuf - rognons',           2800,  8.000, N'KG'),
        (8,  N'Bœuf - os à moelle',       1800, 14.000, N'KG'),
        (9,  N'Veau - escalope',          6000, 12.500, N'KG'),
        (10, N'Veau - côte',              4800, 11.000, N'KG'),
        (11, N'Mouton - gigot',           5500, 18.000, N'KG'),
        (12, N'Mouton - côtelettes',      6000, 15.000, N'KG'),
        (13, N'Agneau - épaule',          5200, 13.000, N'KG'),
        (14, N'Porc - filet',             4200, 16.000, N'KG'),
        (15, N'Porc - poitrine',          3500, 20.000, N'KG'),
        (16, N'Porc - côtes',             4000, 15.000, N'KG'),
        (17, N'Poulet entier',            3500, 35.000, N'PIECE'),
        (18, N'Poulet - cuisse',           800, 80.000, N'PIECE'),
        (19, N'Poulet - aile',             400, 90.000, N'PIECE'),
        (20, N'Dinde - escalope',         1200, 40.000, N'PIECE'),
        (21, N'Canard entier',            5000,  8.000, N'PIECE'),
        (22, N'Saucisse fraîche',          500, 60.000, N'PIECE'),
        (23, N'Merguez',                   400, 70.000, N'PIECE'),
        (24, N'Brochette de bœuf',        1000, 60.000, N'PIECE'),
        (25, N'Abats assortis',           2500, 10.000, N'KG');

    DECLARE @NombreProduits INT = (SELECT COUNT(*) FROM dbo.Produit);
    DECLARE @NombreCatalogue INT = (SELECT COUNT(*) FROM @Catalogue);

    IF @NombreProduits > @NombreCatalogue
        THROW 51001, 'Plus de 25 produits existent. Adaptez le catalogue avant de lancer ce seed.', 1;

    ;WITH ProduitsNumerotes AS (
        SELECT IdProduit, ROW_NUMBER() OVER (ORDER BY IdProduit) AS Rang
        FROM dbo.Produit
    )
    UPDATE p
    SET Designation = c.Designation,
        Prix = c.Prix,
        QuantiteStock = c.QuantiteStock,
        UniteMesure = c.UniteMesure
    FROM dbo.Produit AS p
    INNER JOIN ProduitsNumerotes AS pn ON pn.IdProduit = p.IdProduit
    INNER JOIN @Catalogue AS c ON c.Rang = pn.Rang;

    INSERT INTO dbo.Produit (Designation, Prix, QuantiteStock, UniteMesure)
    SELECT c.Designation, c.Prix, c.QuantiteStock, c.UniteMesure
    FROM @Catalogue AS c
    WHERE c.Rang > @NombreProduits;

    COMMIT TRANSACTION;

    SELECT IdProduit, Designation, Prix, QuantiteStock, UniteMesure
    FROM dbo.Produit
    ORDER BY IdProduit;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
