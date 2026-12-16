USE mercagestion;

INSERT INTO usuario (username, password_hash, nombre_completo, activo, rol_id)
SELECT 'cajero', '$2a$10$PMPm2fOXkCaaPjk8sDz.vON0vvP80xye8t2YYsM4hvI7twgMTfkUu', 'Cajero de turno', TRUE, r.id
FROM rol r
WHERE r.nombre = 'CAJERO'
  AND NOT EXISTS (SELECT 1 FROM usuario WHERE username = 'cajero');

INSERT INTO motivo_cobro (nombre, descripcion)
SELECT 'Prueba de carga', 'Datos de la prueba de carga'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM motivo_cobro WHERE nombre = 'Prueba de carga');

DROP TABLE IF EXISTS tmp_numeros;
CREATE TABLE tmp_numeros (i INT PRIMARY KEY);
INSERT INTO tmp_numeros (i) VALUES (0), (1), (2), (3), (4), (5), (6), (7), (8), (9);

INSERT INTO socio (dni, nombres, apellidos)
SELECT CAST(90001000 + d.i + 1 AS CHAR), 'Carga', CONCAT('Usuario ', d.i + 1)
FROM tmp_numeros d
WHERE NOT EXISTS (SELECT 1 FROM socio s WHERE s.dni = CAST(90001000 + d.i + 1 AS CHAR));

INSERT INTO puesto (codigo, sector, rubro, area_m2, tipo_propietario, socio_id)
SELECT CONCAT('T-', LPAD(d.i + 1, 3, '0')), 'Pruebas', 'Prueba de carga', 4, 'SOCIO', s.id
FROM tmp_numeros d
JOIN socio s ON s.dni = CAST(90001000 + d.i + 1 AS CHAR)
WHERE NOT EXISTS (SELECT 1 FROM puesto p WHERE p.codigo = CONCAT('T-', LPAD(d.i + 1, 3, '0')));

INSERT INTO deuda (puesto_id, fecha_emision, observacion, usuario_id)
SELECT p.id, CURDATE(), 'Prueba de carga', (SELECT MIN(id) FROM usuario)
FROM puesto p
WHERE p.codigo LIKE 'T-%'
  AND NOT EXISTS (SELECT 1 FROM deuda d WHERE d.puesto_id = p.id);

INSERT INTO item_deuda (deuda_id, motivo_cobro_id, descripcion, importe)
SELECT d.id, m.id, CONCAT('Cargo de prueba ', a.i * 10 + b.i + 1), 1.00
FROM deuda d
JOIN puesto p ON p.id = d.puesto_id AND p.codigo LIKE 'T-%'
JOIN motivo_cobro m ON m.nombre = 'Prueba de carga'
JOIN tmp_numeros a
JOIN tmp_numeros b
WHERE d.observacion = 'Prueba de carga'
  AND NOT EXISTS (SELECT 1 FROM item_deuda x WHERE x.deuda_id = d.id);

DROP TABLE tmp_numeros;
