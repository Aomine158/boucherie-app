USE datademo;
GO

SET XACT_ABORT ON;

BEGIN TRY
    BEGIN TRANSACTION;

    IF COL_LENGTH(N'dbo.Produit', N'EstActif') IS NULL
        ALTER TABLE dbo.Produit
            ADD EstActif BIT NOT NULL
                CONSTRAINT DF_Produit_EstActif DEFAULT (1) WITH VALUES;

    EXEC sys.sp_executesql N'
        CREATE OR ALTER PROCEDURE dbo.sp_Produit_Supprimer
            @IdProduit INT
        AS
        BEGIN
            SET NOCOUNT ON;

            IF NOT EXISTS (
                SELECT 1
                FROM dbo.Produit
                WHERE IdProduit = @IdProduit
            )
                THROW 50001, ''Produit introuvable.'', 1;

            UPDATE dbo.Produit
            SET EstActif = 0
            WHERE IdProduit = @IdProduit
              AND EstActif = 1;

            IF @@ROWCOUNT = 0
                THROW 50003, ''Ce produit est déjà retiré du catalogue.'', 1;
        END;';

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0
        ROLLBACK TRANSACTION;

    THROW;
END CATCH;
GO
