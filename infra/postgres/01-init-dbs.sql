-- Create dedicated internal database for Keycloak IAM (isolated from movie_platform core DB)
SELECT 'CREATE DATABASE keycloak'
WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = 'keycloak')\gexec
