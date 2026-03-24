INSERT INTO product_inventory (id, product_code, product_name, available_quantity)
VALUES ('11111111-1111-1111-1111-111111111111', 'SKU-IPHONE-15', 'iPhone 15', 10)
ON CONFLICT (product_code) DO NOTHING;

INSERT INTO product_inventory (id, product_code, product_name, available_quantity)
VALUES ('22222222-2222-2222-2222-222222222222', 'SKU-AIRPODS-PRO', 'AirPods Pro', 20)
ON CONFLICT (product_code) DO NOTHING;

INSERT INTO product_inventory (id, product_code, product_name, available_quantity)
VALUES ('33333333-3333-3333-3333-333333333333', 'SKU-IPAD-AIR', 'iPad Air', 8)
ON CONFLICT (product_code) DO NOTHING;
