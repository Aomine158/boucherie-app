USE datademo;
GO

SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;

    IF COL_LENGTH(N'dbo.Produit', N'PrixAchat') IS NULL
        ALTER TABLE dbo.Produit ADD PrixAchat DECIMAL(18, 2) NULL;

    IF COL_LENGTH(N'dbo.Stock', N'UniteMesure') IS NULL
        ALTER TABLE dbo.Stock ADD UniteMesure NVARCHAR(10) NULL;
    IF COL_LENGTH(N'dbo.Stock', N'DesignationProduit') IS NULL
        ALTER TABLE dbo.Stock ADD DesignationProduit NVARCHAR(200) NULL;
    IF COL_LENGTH(N'dbo.Stock', N'Fournisseur') IS NULL
        ALTER TABLE dbo.Stock ADD Fournisseur NVARCHAR(200) NULL;
    IF COL_LENGTH(N'dbo.Stock', N'AncienPrixAchat') IS NULL
        ALTER TABLE dbo.Stock ADD AncienPrixAchat DECIMAL(18, 2) NULL;
    IF COL_LENGTH(N'dbo.Stock', N'NouveauPrixAchat') IS NULL
        ALTER TABLE dbo.Stock ADD NouveauPrixAchat DECIMAL(18, 2) NULL;

    IF EXISTS (
        SELECT 1 FROM dbo.Stock
        WHERE Quantite IS NULL OR Quantite < 0
    )
        THROW 51000, 'Migration approvisionnements interrompue : quantité de stock invalide.', 1;

    IF EXISTS (
        SELECT 1 FROM dbo.Stock s
        LEFT JOIN dbo.Produit p ON p.IdProduit = s.IdProduit
        WHERE p.IdProduit IS NULL
    )
        THROW 51000, 'Migration approvisionnements interrompue : entrée de stock sans produit.', 1;

    IF EXISTS (
        SELECT 1 FROM dbo.Produit
        WHERE UniteMesure IS NULL OR UniteMesure NOT IN (N'KG', N'PIECE')
    )
        THROW 51000, 'Migration approvisionnements interrompue : unité de produit invalide.', 1;

    IF EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Stock')
          AND name = N'CK_Stock_Quantite'
    )
        ALTER TABLE dbo.Stock DROP CONSTRAINT CK_Stock_Quantite;

    EXEC sys.sp_executesql N'
        UPDATE s
        SET UniteMesure = COALESCE(s.UniteMesure, p.UniteMesure),
            DesignationProduit = COALESCE(s.DesignationProduit, p.Designation)
        FROM dbo.Stock AS s
        INNER JOIN dbo.Produit AS p ON p.IdProduit = s.IdProduit;';

    EXEC sys.sp_executesql N'
        IF EXISTS (
            SELECT 1 FROM dbo.Stock
            WHERE UniteMesure IS NULL OR UniteMesure NOT IN (N''KG'', N''PIECE'')
               OR DesignationProduit IS NULL
        )
            THROW 51000, ''Migration approvisionnements interrompue : instantané historique incomplet.'', 1;';

    EXEC sys.sp_executesql N'
        ALTER TABLE dbo.Stock ALTER COLUMN Quantite DECIMAL(18, 3) NOT NULL;
        ALTER TABLE dbo.Stock ALTER COLUMN UniteMesure NVARCHAR(10) NOT NULL;
        ALTER TABLE dbo.Stock ALTER COLUMN DesignationProduit NVARCHAR(200) NOT NULL;';

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Stock')
          AND name = N'CK_Stock_Quantite'
    )
        ALTER TABLE dbo.Stock WITH CHECK
            ADD CONSTRAINT CK_Stock_Quantite CHECK (Quantite >= 0);

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Stock')
          AND name = N'CK_Stock_UniteMesure'
    )
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.Stock WITH CHECK
                ADD CONSTRAINT CK_Stock_UniteMesure
                CHECK (UniteMesure IN (N''KG'', N''PIECE''));';

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Stock')
          AND name = N'CK_Stock_Quantite_Unite'
    )
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.Stock WITH CHECK
                ADD CONSTRAINT CK_Stock_Quantite_Unite
                CHECK (UniteMesure = N''KG'' OR Quantite = FLOOR(Quantite));';

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Stock')
          AND name = N'CK_Stock_PrixAchat'
    )
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.Stock WITH CHECK
                ADD CONSTRAINT CK_Stock_PrixAchat
                CHECK ((AncienPrixAchat IS NULL OR AncienPrixAchat >= 0)
                   AND (NouveauPrixAchat IS NULL OR NouveauPrixAchat >= 0));';

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Produit')
          AND name = N'CK_Produit_PrixAchat'
    )
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.Produit WITH CHECK
                ADD CONSTRAINT CK_Produit_PrixAchat
                CHECK (PrixAchat IS NULL OR PrixAchat >= 0);';

    IF NOT EXISTS (
        SELECT 1
        FROM sys.foreign_key_columns fkc
        WHERE fkc.parent_object_id = OBJECT_ID(N'dbo.Stock')
          AND fkc.parent_column_id = COLUMNPROPERTY(OBJECT_ID(N'dbo.Stock'), N'IdProduit', 'ColumnId')
          AND fkc.referenced_object_id = OBJECT_ID(N'dbo.Produit')
    )
        ALTER TABLE dbo.Stock WITH CHECK
            ADD CONSTRAINT FK_Stock_Produit
            FOREIGN KEY (IdProduit) REFERENCES dbo.Produit(IdProduit);

    IF NOT EXISTS (
        SELECT 1 FROM sys.indexes
        WHERE object_id = OBJECT_ID(N'dbo.Stock')
          AND name = N'IX_Stock_DateEntree_IdStock'
    )
        EXEC sys.sp_executesql N'
            CREATE INDEX IX_Stock_DateEntree_IdStock
                ON dbo.Stock (DateEntree DESC, IdStock DESC)
                INCLUDE (IdProduit, Quantite, UniteMesure, Fournisseur,
                         AncienPrixAchat, NouveauPrixAchat, DesignationProduit);';

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
