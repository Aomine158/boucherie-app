USE datademo;
GO

CREATE OR ALTER PROCEDURE dbo.sp_Produits_Commandes
    @Saisie NVARCHAR(200)
AS
BEGIN
    SET NOCOUNT ON;

    SELECT p.IdProduit, p.Designation, p.Prix, p.QuantiteStock
    FROM dbo.Produit AS p
    WHERE EXISTS (
        SELECT 1
        FROM dbo.LigneCommande AS lc
        WHERE lc.IdProduit = p.IdProduit
    )
      AND p.Designation LIKE N'%' + @Saisie + N'%'
    ORDER BY p.Designation;
END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_Produits_Livres
AS
BEGIN
    SET NOCOUNT ON;

    SELECT p.IdProduit, p.Designation, p.Prix, p.QuantiteStock
    FROM dbo.Produit AS p
    WHERE EXISTS (
        SELECT 1
        FROM dbo.LigneCommande AS lc
        INNER JOIN dbo.LigneLivraison AS ll
            ON ll.IdLigneCommande = lc.IdLigneCommande
        INNER JOIN dbo.Livraison AS l
            ON l.IdLivraison = ll.IdLivraison
        WHERE lc.IdProduit = p.IdProduit
          AND l.Statut = N'Livree'
    )
    ORDER BY p.Designation;
END;
GO

CREATE OR ALTER PROCEDURE dbo.sp_Produits_NonCommandes
AS
BEGIN
    SET NOCOUNT ON;

    SELECT p.IdProduit, p.Designation, p.Prix, p.QuantiteStock
    FROM dbo.Produit AS p
    WHERE NOT EXISTS (
        SELECT 1
        FROM dbo.LigneCommande AS lc
        WHERE lc.IdProduit = p.IdProduit
    )
    ORDER BY p.Designation;
END;
GO
