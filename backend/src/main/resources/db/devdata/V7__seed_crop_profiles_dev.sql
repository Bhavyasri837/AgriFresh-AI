-- DEVELOPMENT SEED DATA ONLY.
--
-- This migration lives under db/devdata (not db/migration) and is only applied when the
-- "dev" Spring profile's Flyway `locations` list includes classpath:db/devdata
-- (see application-dev.yml). application-prod.yml does NOT include this location, so this
-- data is never inserted in production. Values below are reasonable placeholders for
-- development/demo purposes, not validated agronomic constants.

INSERT INTO crop_profiles (
    id, crop_key, display_name, category,
    preferred_temp_min_c, preferred_temp_max_c,
    preferred_humidity_min_pct, preferred_humidity_max_pct,
    temperature_sensitivity, humidity_sensitivity, damage_sensitivity,
    quality_life_min_days, quality_life_max_days,
    storage_guidance, transport_guidance,
    risk_threshold_watch, risk_threshold_act_soon, risk_threshold_act_now,
    is_active
) VALUES
    (UNHEX(REPLACE(UUID(), '-', '')), 'TOMATO', 'Tomato', 'VEGETABLE',
     10.00, 21.00, 85.00, 95.00,
     'HIGH', 'MEDIUM', 'HIGH',
     4, 10,
     '[DEV SEED] Store in a cool, shaded, well-ventilated area away from direct sunlight.',
     '[DEV SEED] Avoid long unrefrigerated transport in high heat; pack to minimize bruising.',
     0.300, 0.550, 0.750,
     1),

    (UNHEX(REPLACE(UUID(), '-', '')), 'MANGO', 'Mango', 'FRUIT',
     12.00, 15.00, 85.00, 90.00,
     'HIGH', 'MEDIUM', 'MEDIUM',
     5, 14,
     '[DEV SEED] Store in cool storage; avoid chilling injury below recommended minimum temperature.',
     '[DEV SEED] Handle gently to avoid bruising; ventilate during transport.',
     0.300, 0.550, 0.750,
     1),

    (UNHEX(REPLACE(UUID(), '-', '')), 'BANANA', 'Banana', 'FRUIT',
     13.00, 15.00, 90.00, 95.00,
     'HIGH', 'MEDIUM', 'MEDIUM',
     5, 12,
     '[DEV SEED] Keep away from direct sunlight and away from ripe fruit that emits ethylene.',
     '[DEV SEED] Transport in ventilated crates; avoid stacking that causes crushing.',
     0.300, 0.550, 0.750,
     1),

    (UNHEX(REPLACE(UUID(), '-', '')), 'CHILLI', 'Chilli', 'VEGETABLE',
     8.00, 12.00, 90.00, 95.00,
     'MEDIUM', 'MEDIUM', 'MEDIUM',
     7, 14,
     '[DEV SEED] Store in a cool, well-ventilated area; avoid moisture buildup.',
     '[DEV SEED] Use breathable packaging to reduce fungal risk during transport.',
     0.300, 0.550, 0.750,
     1),

    (UNHEX(REPLACE(UUID(), '-', '')), 'BRINJAL', 'Brinjal', 'VEGETABLE',
     10.00, 12.00, 90.00, 95.00,
     'MEDIUM', 'MEDIUM', 'HIGH',
     4, 9,
     '[DEV SEED] Store in cool conditions; handle carefully as skin bruises easily.',
     '[DEV SEED] Cushion during transport to minimize surface damage.',
     0.300, 0.550, 0.750,
     1),

    (UNHEX(REPLACE(UUID(), '-', '')), 'LEAFY_VEGETABLES', 'Leafy Vegetables', 'VEGETABLE',
     0.00, 4.00, 95.00, 100.00,
     'HIGH', 'HIGH', 'HIGH',
     1, 4,
     '[DEV SEED] Store cold and humid; leafy vegetables deteriorate fastest of all supported crops.',
     '[DEV SEED] Minimize transport duration; use insulated/cold transport where possible.',
     0.250, 0.450, 0.650,
     1);
