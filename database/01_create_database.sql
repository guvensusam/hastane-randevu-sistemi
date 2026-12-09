/* =====================================================================
   HASTANE RANDEVU YÖNETİM SİSTEMİ - MICROSOFT SQL SERVER KURULUM BETİĞİ
   ---------------------------------------------------------------------
   Bu betik yalnızca veritabanını oluşturur. Tablolar, uygulama ilk kez
   çalıştığında Hibernate (spring.jpa.hibernate.ddl-auto=update) tarafından
   Entity sınıflarından otomatik oluşturulur ve örnek veriler DataSeeder
   ile eklenir.  (C# EF Core'daki "Update-Database" mantığına benzer.)

   SSMS'te açıp F5 ile çalıştırabilir veya komut satırından:
     sqlcmd -S localhost\SQLEXPRESS -E -i database\01_create_database.sql
   ===================================================================== */

IF DB_ID(N'HastaneRandevuDB') IS NULL
BEGIN
    CREATE DATABASE HastaneRandevuDB COLLATE Turkish_CI_AS;
END
GO

/* ---------------------------------------------------------------------
   (İSTEĞE BAĞLI) SQL Server Authentication kullanacaksanız:
   1) SSMS > Sunucu > Properties > Security > "SQL Server and Windows
      Authentication mode" seçin ve SQL Server servisini yeniden başlatın.
   2) Aşağıdaki kullanıcıyı oluşturup application.properties içindeki
      kullanıcı adı / şifreyi buna göre ayarlayın.
   --------------------------------------------------------------------- */
IF NOT EXISTS (SELECT 1 FROM sys.server_principals WHERE name = N'hastane_app')
BEGIN
    CREATE LOGIN hastane_app WITH PASSWORD = N'Hastane.2026!', CHECK_POLICY = OFF;
END
GO

USE HastaneRandevuDB;
GO

IF NOT EXISTS (SELECT 1 FROM sys.database_principals WHERE name = N'hastane_app')
BEGIN
    CREATE USER hastane_app FOR LOGIN hastane_app;
    ALTER ROLE db_owner ADD MEMBER hastane_app;
END
GO
