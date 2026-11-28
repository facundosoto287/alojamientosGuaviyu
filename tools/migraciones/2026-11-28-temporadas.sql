-- Períodos de temporada (alta, media, baja) con su precio por noche.
-- alojamiento_id NULL = el período vale para todos los alojamientos.
-- No modifica ningún dato. Hay que ejecutarlo en cada base (pruebas y producción)
-- ANTES de publicar el código que lo usa.
CREATE TABLE temporada (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    tipo           VARCHAR(10)   NOT NULL,
    alojamiento_id INT           NULL,
    desde          DATE          NOT NULL,
    hasta          DATE          NOT NULL,
    precio         DECIMAL(10,2) NOT NULL,
    nota           VARCHAR(100)  NULL,
    INDEX idx_temporada_fechas (desde, hasta)
);
