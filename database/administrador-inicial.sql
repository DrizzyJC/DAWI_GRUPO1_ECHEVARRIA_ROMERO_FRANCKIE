USE mercagestion;

INSERT INTO usuario (username, password_hash, nombre_completo, activo, rol_id)
SELECT 'admin', '$2a$10$2Dy2RyQUsWpp/fmlB5/vXOGaIJtVx5JwsVDnyew7W/CiAczXOJAy2', 'Administrador del sistema', TRUE, id
FROM rol
WHERE nombre = 'ADMINISTRADOR'
  AND NOT EXISTS (SELECT 1 FROM usuario WHERE username = 'admin');
