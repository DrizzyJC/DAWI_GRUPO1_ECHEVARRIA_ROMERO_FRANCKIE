USE mercagestion;

UPDATE socio
SET nombres = CASE dni
    WHEN '90001001' THEN 'Carlos Alberto'
    WHEN '90001002' THEN 'Maria Fernanda'
    WHEN '90001003' THEN 'Jose Antonio'
    WHEN '90001004' THEN 'Rosa Elena'
    WHEN '90001005' THEN 'Miguel Angel'
    WHEN '90001006' THEN 'Ana Lucia'
    WHEN '90001007' THEN 'Luis Fernando'
    WHEN '90001008' THEN 'Carmen Isabel'
    WHEN '90001009' THEN 'Jorge Eduardo'
    WHEN '90001010' THEN 'Patricia Alejandra'
END,
apellidos = CASE dni
    WHEN '90001001' THEN 'Ramirez Torres'
    WHEN '90001002' THEN 'Lopez Garcia'
    WHEN '90001003' THEN 'Flores Mendoza'
    WHEN '90001004' THEN 'Castillo Rojas'
    WHEN '90001005' THEN 'Vargas Perez'
    WHEN '90001006' THEN 'Sanchez Morales'
    WHEN '90001007' THEN 'Quispe Huaman'
    WHEN '90001008' THEN 'Gutierrez Diaz'
    WHEN '90001009' THEN 'Mendoza Chavez'
    WHEN '90001010' THEN 'Reyes Fernandez'
END
WHERE dni IN (
    '90001001', '90001002', '90001003', '90001004', '90001005',
    '90001006', '90001007', '90001008', '90001009', '90001010'
);

SELECT dni, nombres, apellidos
FROM socio
WHERE dni BETWEEN '90001001' AND '90001010'
ORDER BY dni;

USE mercagestion;

UPDATE puesto
SET
    sector = CASE codigo
        WHEN 'T-001' THEN 'Sector A'
        WHEN 'T-002' THEN 'Sector A'
        WHEN 'T-003' THEN 'Sector A'
        WHEN 'T-004' THEN 'Sector B'
        WHEN 'T-005' THEN 'Sector B'
        WHEN 'T-006' THEN 'Sector B'
        WHEN 'T-007' THEN 'Sector C'
        WHEN 'T-008' THEN 'Sector C'
        WHEN 'T-009' THEN 'Sector C'
        WHEN 'T-010' THEN 'Sector D'
    END,
    rubro = CASE codigo
        WHEN 'T-001' THEN 'Abarrotes'
        WHEN 'T-002' THEN 'Frutas y verduras'
        WHEN 'T-003' THEN 'Carnes'
        WHEN 'T-004' THEN 'Lacteos'
        WHEN 'T-005' THEN 'Panaderia'
        WHEN 'T-006' THEN 'Bazar'
        WHEN 'T-007' THEN 'Comida preparada'
        WHEN 'T-008' THEN 'Ropa y textiles'
        WHEN 'T-009' THEN 'Articulos de limpieza'
        WHEN 'T-010' THEN 'Jugueria'
    END,
    area_m2 = CASE codigo
        WHEN 'T-001' THEN 8.00
        WHEN 'T-002' THEN 6.50
        WHEN 'T-003' THEN 10.00
        WHEN 'T-004' THEN 7.00
        WHEN 'T-005' THEN 5.50
        WHEN 'T-006' THEN 9.00
        WHEN 'T-007' THEN 12.00
        WHEN 'T-008' THEN 8.50
        WHEN 'T-009' THEN 6.00
        WHEN 'T-010' THEN 7.50
    END
WHERE codigo IN (
    'T-001', 'T-002', 'T-003', 'T-004', 'T-005',
    'T-006', 'T-007', 'T-008', 'T-009', 'T-010'
);

SELECT codigo, sector, rubro, area_m2, tipo_propietario, socio_id
FROM puesto
WHERE codigo LIKE 'T-%'
ORDER BY codigo;

USE mercagestion;

UPDATE motivo_cobro
SET
    nombre = 'Cuota de mantenimiento',
    descripcion = 'Pago mensual por mantenimiento y conservacion de las instalaciones del mercado.'
WHERE nombre = 'Prueba de carga';

-- Verificar los motivos actualizados
SELECT id, nombre, descripcion
FROM motivo_cobro
ORDER BY id;

USE mercagestion;

UPDATE socio
SET telefono = CASE dni
    WHEN '90001001' THEN '987654321'
    WHEN '90001002' THEN '986543210'
    WHEN '90001003' THEN '985432109'
    WHEN '90001004' THEN '984321098'
    WHEN '90001005' THEN '983210987'
    WHEN '90001006' THEN '982109876'
    WHEN '90001007' THEN '981098765'
    WHEN '90001008' THEN '980987654'
    WHEN '90001009' THEN '979876543'
    WHEN '90001010' THEN '978765432'
END
WHERE dni IN (
    '90001001', '90001002', '90001003', '90001004', '90001005',
    '90001006', '90001007', '90001008', '90001009', '90001010'
);

-- Verificar los números registrados
SELECT dni, nombres, apellidos, telefono
FROM socio
WHERE dni BETWEEN '90001001' AND '90001010'
ORDER BY dni;