USE datademo;
GO

SET XACT_ABORT ON;
BEGIN TRY
    BEGIN TRANSACTION;

    IF COL_LENGTH(N'dbo.Produit', N'UniteMesure') IS NULL
    BEGIN
        ALTER TABLE dbo.Produit
            ADD UniteMesure NVARCHAR(10) NOT NULL
                CONSTRAINT DF_Produit_UniteMesure DEFAULT N'PIECE' WITH VALUES;
    END;

    IF EXISTS (
        SELECT 1 FROM dbo.Produit
        WHERE QuantiteStock IS NULL OR QuantiteStock < 0
    )
        THROW 51000, 'Migration caisse interrompue : stock produit NULL ou negatif.', 1;

    IF EXISTS (
        SELECT 1
        FROM sys.check_constraints cc
        JOIN sys.columns c
          ON c.object_id = cc.parent_object_id
         AND CHARINDEX(c.name, cc.definition) > 0
        WHERE cc.parent_object_id = OBJECT_ID(N'dbo.Produit')
          AND cc.name = N'CK_Produit_QuantiteStock'
          AND c.name = N'QuantiteStock'
    )
        ALTER TABLE dbo.Produit DROP CONSTRAINT CK_Produit_QuantiteStock;

    EXEC sys.sp_executesql N'
        IF EXISTS (SELECT 1 FROM dbo.Produit WHERE UniteMesure NOT IN (N''KG'', N''PIECE''))
            THROW 51000, ''Migration caisse interrompue : unite produit inconnue.'', 1;';

    ALTER TABLE dbo.Produit ALTER COLUMN QuantiteStock DECIMAL(18, 3) NOT NULL;

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Produit')
          AND name = N'CK_Produit_UniteMesure'
    )
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.Produit WITH CHECK
                ADD CONSTRAINT CK_Produit_UniteMesure
                CHECK (UniteMesure IN (N''KG'', N''PIECE''));';

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Produit')
          AND name = N'CK_Produit_QuantiteStock'
    )
        ALTER TABLE dbo.Produit WITH CHECK
            ADD CONSTRAINT CK_Produit_QuantiteStock CHECK (QuantiteStock >= 0);

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Produit')
          AND name = N'CK_Produit_StockUnite'
    )
        EXEC sys.sp_executesql N'
            ALTER TABLE dbo.Produit WITH CHECK
                ADD CONSTRAINT CK_Produit_StockUnite
                CHECK (UniteMesure = N''KG'' OR QuantiteStock = FLOOR(QuantiteStock));';

    IF COL_LENGTH(N'dbo.Vente', N'MontantTotal') IS NULL
    BEGIN
        ALTER TABLE dbo.Vente
            ADD MontantTotal DECIMAL(18, 2) NOT NULL
                CONSTRAINT DF_Vente_MontantTotal DEFAULT 0 WITH VALUES;
    END;

    IF COL_LENGTH(N'dbo.Vente', N'MontantRecu') IS NULL
        ALTER TABLE dbo.Vente ADD MontantRecu DECIMAL(18, 2) NULL;
    IF COL_LENGTH(N'dbo.Vente', N'MonnaieRendue') IS NULL
        ALTER TABLE dbo.Vente ADD MonnaieRendue DECIMAL(18, 2) NULL;

    EXEC sys.sp_executesql N'
        IF EXISTS (
            SELECT 1 FROM dbo.Vente
            WHERE (MontantRecu IS NULL AND MonnaieRendue IS NOT NULL)
               OR (MontantRecu IS NOT NULL AND MonnaieRendue IS NULL)
        )
            THROW 51000, ''Migration caisse interrompue : montants de paiement incomplets.'', 1;
        ALTER TABLE dbo.Vente ALTER COLUMN MontantRecu DECIMAL(18, 2) NULL;
        ALTER TABLE dbo.Vente ALTER COLUMN MonnaieRendue DECIMAL(18, 2) NULL;';

    IF EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.Vente')
          AND name = N'CK_Vente_MontantsPaiement'
    )
        ALTER TABLE dbo.Vente DROP CONSTRAINT CK_Vente_MontantsPaiement;

    EXEC sys.sp_executesql N'
        ALTER TABLE dbo.Vente WITH CHECK
            ADD CONSTRAINT CK_Vente_MontantsPaiement
            CHECK (
                (MontantRecu IS NULL AND MonnaieRendue IS NULL)
                OR (MontantRecu IS NOT NULL AND MonnaieRendue IS NOT NULL
                    AND MontantRecu >= MontantTotal
                    AND MonnaieRendue = MontantRecu - MontantTotal)
            );';

    ALTER TABLE dbo.Vente ALTER COLUMN DateVente DATETIME2(0) NULL;

    IF COL_LENGTH(N'dbo.LigneVente', N'PrixUnitaire') IS NULL
        ALTER TABLE dbo.LigneVente ADD PrixUnitaire DECIMAL(18, 2) NULL;
    IF COL_LENGTH(N'dbo.LigneVente', N'MontantLigne') IS NULL
        ALTER TABLE dbo.LigneVente ADD MontantLigne DECIMAL(18, 2) NULL;
    IF COL_LENGTH(N'dbo.LigneVente', N'UniteMesure') IS NULL
        ALTER TABLE dbo.LigneVente ADD UniteMesure NVARCHAR(10) NULL;
    IF COL_LENGTH(N'dbo.LigneVente', N'DesignationProduit') IS NULL
        ALTER TABLE dbo.LigneVente ADD DesignationProduit NVARCHAR(200) NULL;
    IF EXISTS (
        SELECT 1 FROM dbo.LigneVente
        WHERE Quantite IS NULL OR Quantite <= 0 OR PrixTTC IS NULL OR PrixTTC < 0
    )
        THROW 51000, 'Migration caisse interrompue : ligne de vente invalide.', 1;

    IF EXISTS (
        SELECT 1
        FROM sys.check_constraints cc
        JOIN sys.columns c
          ON c.object_id = cc.parent_object_id
         AND CHARINDEX(c.name, cc.definition) > 0
        WHERE cc.parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND cc.name = N'CK_LigneVente_Quantite'
          AND c.name = N'Quantite'
    )
        ALTER TABLE dbo.LigneVente DROP CONSTRAINT CK_LigneVente_Quantite;

    EXEC sys.sp_executesql N'
        UPDATE lv
        SET PrixUnitaire = COALESCE(lv.PrixUnitaire, lv.PrixTTC),
            MontantLigne = COALESCE(lv.MontantLigne, ROUND(CONVERT(DECIMAL(18, 3), lv.Quantite) * lv.PrixTTC, 2)),
            UniteMesure = COALESCE(lv.UniteMesure, p.UniteMesure),
            DesignationProduit = COALESCE(lv.DesignationProduit, p.Designation)
        FROM dbo.LigneVente AS lv
        INNER JOIN dbo.Produit AS p ON p.IdProduit = lv.IdProduit;';

    EXEC sys.sp_executesql N'
        IF EXISTS (
            SELECT 1 FROM dbo.LigneVente
            WHERE PrixUnitaire IS NULL OR MontantLigne IS NULL
               OR UniteMesure NOT IN (N''KG'', N''PIECE'')
               OR DesignationProduit IS NULL
        )
            THROW 51000, ''Migration caisse interrompue : impossible de reconstituer un detail de vente.'', 1;';

    EXEC sys.sp_executesql N'
        ALTER TABLE dbo.LigneVente ALTER COLUMN Quantite DECIMAL(18, 3) NOT NULL;
        ALTER TABLE dbo.LigneVente ALTER COLUMN PrixUnitaire DECIMAL(18, 2) NOT NULL;
        ALTER TABLE dbo.LigneVente ALTER COLUMN MontantLigne DECIMAL(18, 2) NOT NULL;
        ALTER TABLE dbo.LigneVente ALTER COLUMN UniteMesure NVARCHAR(10) NOT NULL;
        ALTER TABLE dbo.LigneVente ALTER COLUMN DesignationProduit NVARCHAR(200) NOT NULL;';

    EXEC sys.sp_executesql N'
        UPDATE v
        SET MontantTotal = totals.MontantTotal
        FROM dbo.Vente AS v
        CROSS APPLY (
            SELECT COALESCE(SUM(lv.MontantLigne), 0) AS MontantTotal
            FROM dbo.LigneVente AS lv
            WHERE lv.IdVente = v.IdVente
        ) AS totals;';

    IF EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND name = N'CK_LigneVente_UniteMesure'
    )
        ALTER TABLE dbo.LigneVente DROP CONSTRAINT CK_LigneVente_UniteMesure;
    EXEC sys.sp_executesql N'
        ALTER TABLE dbo.LigneVente WITH CHECK
            ADD CONSTRAINT CK_LigneVente_UniteMesure
            CHECK (UniteMesure IN (N''KG'', N''PIECE''));';

    IF EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND name = N'CK_LigneVente_Montants'
    )
        ALTER TABLE dbo.LigneVente DROP CONSTRAINT CK_LigneVente_Montants;
    EXEC sys.sp_executesql N'
        ALTER TABLE dbo.LigneVente WITH CHECK
            ADD CONSTRAINT CK_LigneVente_Montants
            CHECK (Quantite > 0 AND PrixUnitaire >= 0 AND MontantLigne >= 0
                AND (UniteMesure = N''KG'' OR Quantite = FLOOR(Quantite)));';

    IF NOT EXISTS (
        SELECT 1 FROM sys.check_constraints
        WHERE parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND name = N'CK_LigneVente_Quantite'
    )
        ALTER TABLE dbo.LigneVente WITH CHECK
            ADD CONSTRAINT CK_LigneVente_Quantite CHECK (Quantite > 0);

    IF NOT EXISTS (
        SELECT 1
        FROM sys.foreign_key_columns fkc
        WHERE fkc.parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND fkc.parent_column_id = COLUMNPROPERTY(OBJECT_ID(N'dbo.LigneVente'), N'IdVente', 'ColumnId')
          AND fkc.referenced_object_id = OBJECT_ID(N'dbo.Vente')
    )
        ALTER TABLE dbo.LigneVente WITH CHECK
            ADD CONSTRAINT FK_LigneVente_Vente
            FOREIGN KEY (IdVente) REFERENCES dbo.Vente(IdVente);

    IF NOT EXISTS (
        SELECT 1
        FROM sys.foreign_key_columns fkc
        WHERE fkc.parent_object_id = OBJECT_ID(N'dbo.LigneVente')
          AND fkc.parent_column_id = COLUMNPROPERTY(OBJECT_ID(N'dbo.LigneVente'), N'IdProduit', 'ColumnId')
          AND fkc.referenced_object_id = OBJECT_ID(N'dbo.Produit')
    )
        ALTER TABLE dbo.LigneVente WITH CHECK
            ADD CONSTRAINT FK_LigneVente_Produit
            FOREIGN KEY (IdProduit) REFERENCES dbo.Produit(IdProduit);

    COMMIT TRANSACTION;
END TRY
BEGIN CATCH
    IF @@TRANCOUNT > 0 ROLLBACK TRANSACTION;
    THROW;
END CATCH;
GO
