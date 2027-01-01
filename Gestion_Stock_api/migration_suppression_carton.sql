USE datademo;
GO

SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    IF EXISTS (
        SELECT 1
        FROM dbo.LigneVente
        WHERE UniteMesure = N'CARTON'
    )
        THROW 51000, 'Migration annulee : des ventes au carton existent encore.', 1;

    IF COL_LENGTH(N'dbo.LigneVente', N'QuantiteBase') IS NOT NULL
    BEGIN
        EXEC sys.sp_executesql N'
            IF EXISTS (
                SELECT 1
                FROM dbo.LigneVente
                WHERE QuantiteBase IS NULL OR QuantiteBase <> Quantite
            )
                THROW 51001, ''Migration annulee : des quantites de base differentes sont presentes.'', 1;';
    END;

    IF COL_LENGTH(N'dbo.Produit', N'PoidsCartonKg') IS NOT NULL
    BEGIN
        EXEC sys.sp_executesql N'
            IF EXISTS (
                SELECT 1
                FROM dbo.Produit
                WHERE PoidsCartonKg IS NOT NULL
            )
                THROW 51002, ''Migration annulee : des poids de carton sont encore renseignes.'', 1;';
    END;

    IF EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Produit')
          AND name = N'CK_Produit_PoidsCarton'
    )
        ALTER TABLE dbo.Produit DROP CONSTRAINT CK_Produit_PoidsCarton;

    IF EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND name = N'CK_LigneVente_QuantiteBase'
    )
        ALTER TABLE dbo.LigneVente DROP CONSTRAINT CK_LigneVente_QuantiteBase;

    IF EXISTS (
        SELECT 1
        FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND name = N'CK_LigneVente_UniteMesure'
    )
        ALTER TABLE dbo.LigneVente DROP CONSTRAINT CK_LigneVente_UniteMesure;

    IF COL_LENGTH(N'dbo.Produit', N'PoidsCartonKg') IS NOT NULL
        ALTER TABLE dbo.Produit DROP COLUMN PoidsCartonKg;

    IF COL_LENGTH(N'dbo.LigneVente', N'QuantiteBase') IS NOT NULL
        ALTER TABLE dbo.LigneVente DROP COLUMN QuantiteBase;

    ALTER TABLE dbo.LigneVente WITH CHECK
        ADD CONSTRAINT CK_LigneVente_UniteMesure
        CHECK (UniteMesure IN (N'KG', N'PIECE'));

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;
END CATCH;
GO
