INSERT INTO workplaces (code, name, address, wifi_ssid, is_active, created_at, updated_at)
SELECT 'YAT_1', '야탑1캠프', '경기도 성남시 분당구 야탑동', 'YATAP1_WIFI', true, NOW(), NOW()
WHERE NOT EXISTS (
    SELECT 1 FROM workplaces WHERE code = 'YAT_1'
);
INSERT INTO workplaces (code, name, address, wifi_ssid, is_active, created_at, updated_at)
SELECT 'YAT_2', '야탑2캠프', '경기도 성남시 분당구 야탑동', 'YATAP2_WIFI', true, NOW(), NOW()
WHERE NOT EXISTS (SELECT 1 FROM workplaces WHERE code = 'YAT_2');