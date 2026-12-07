-- Bases de datos por servicio (schema-per-service).
-- Se ejecuta automáticamente al inicializar el contenedor postgres:15-alpine.
-- Núcleo de identidad.
CREATE DATABASE usuarios_db;
CREATE DATABASE iniciosesion_db;
-- Dominios de tienda.
CREATE DATABASE productos_db;
CREATE DATABASE pedidos_db;
CREATE DATABASE contacto_db;
CREATE DATABASE pagos_db;