USE mercagestion;

CREATE TEMPORARY TABLE pagos_de_prueba AS
SELECT DISTINCT pi.pago_id AS id
FROM pago_item pi
JOIN item_deuda i ON i.id = pi.item_deuda_id
JOIN deuda d ON d.id = i.deuda_id
JOIN puesto p ON p.id = d.puesto_id
WHERE p.codigo LIKE 'T-%';

DELETE pi FROM pago_item pi WHERE pi.pago_id IN (SELECT id FROM pagos_de_prueba);
DELETE FROM pago WHERE id IN (SELECT id FROM pagos_de_prueba);
DROP TEMPORARY TABLE pagos_de_prueba;

DELETE i FROM item_deuda i JOIN deuda d ON d.id = i.deuda_id JOIN puesto p ON p.id = d.puesto_id WHERE p.codigo LIKE 'T-%';
DELETE d FROM deuda d JOIN puesto p ON p.id = d.puesto_id WHERE p.codigo LIKE 'T-%';
DELETE FROM puesto WHERE codigo LIKE 'T-%';
DELETE FROM socio WHERE dni BETWEEN '90001001' AND '90001010';
DELETE FROM motivo_cobro WHERE nombre = 'Prueba de carga';
