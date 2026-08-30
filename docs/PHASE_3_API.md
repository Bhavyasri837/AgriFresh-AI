# AgriFresh AI — Phase 3 API Reference

Crop Profile, Farm, Crop Batch, Batch Image, and Environmental Reading APIs.

All endpoints below require the same JWT bearer auth introduced in Phase 2
(`Authorization: Bearer <accessToken>`), obtained from `POST /api/auth/login` or
`POST /api/auth/register`. There are no new public/unauthenticated endpoints in
Phase 3.

## Ownership model (read this first)

Every Farm, CropBatch, BatchImage, and EnvironmentalReading belongs — directly or
transitively — to the `User` who owns the farm:

```
User (owner) → Farm → CropBatch → BatchImage
                            └────→ EnvironmentalReading
```

**Enforcement rule:** a request may only read or modify a resource if the
authenticated caller is the owning farmer, or holds `ROLE_ADMIN`. This is checked
in the service layer for every single read/write method (see
`com.agrifresh.security.OwnershipGuard`), not just at creation time — so Farmer B
cannot access Farmer A's data by guessing/copy-pasting a UUID into any endpoint
below, including nested resources (an image or reading is protected via its
batch's farm owner, even though the URL never mentions a farm).

- Resource exists but caller doesn't own it → **403 Forbidden**
- Resource doesn't exist at all → **404 Not Found**

`CropProfile` is the one exception: it's shared, seeded reference data (crop
guidance/thresholds), not owned by any individual user, so any authenticated user
may read it.

## Common error shape

All errors (validation, not-found, forbidden, duplicate, etc.) use the same
envelope, unchanged from Phase 2:

```json
{
  "timestamp": "2026-08-30T10:15:00Z",
  "status": 404,
  "error": "Not Found",
  "message": "Farm not found",
  "path": "/api/farms/3f2c...",
  "details": null
}
```

| Status | Meaning |
|---|---|
| 400 | Request body failed validation (see `details` for per-field messages) |
| 401 | Missing/invalid/expired JWT |
| 403 | Authenticated, but not the resource owner (or admin) |
| 404 | Resource does not exist |
| 409 | Duplicate value (e.g. a `batchCode` you supplied is already taken) |

---

## Crop Profiles — `/api/crop-profiles` (read-only)

Shared reference data seeded via Flyway (`TOMATO`, `MANGO`, `BANANA`, `CHILLI`,
`BRINJAL`, `LEAFY_VEGETABLES` in the dev seed). No ownership restriction — any
authenticated user can read these.

| Method | Path | Description |
|---|---|---|
| GET | `/api/crop-profiles` | List all **active** crop profiles |
| GET | `/api/crop-profiles/{id}` | Get one profile by its UUID |
| GET | `/api/crop-profiles/by-key/{cropKey}` | Get one profile by its stable key, e.g. `TOMATO` |

**Response — `CropProfileResponse`:**
```json
{
  "id": "uuid",
  "cropKey": "TOMATO",
  "displayName": "Tomato",
  "category": "VEGETABLE",
  "preferredTempMinC": 10.00,
  "preferredTempMaxC": 21.00,
  "preferredHumidityMinPct": 85.00,
  "preferredHumidityMaxPct": 95.00,
  "temperatureSensitivity": "HIGH",
  "humiditySensitivity": "MEDIUM",
  "damageSensitivity": "HIGH",
  "qualityLifeMinDays": 4,
  "qualityLifeMaxDays": 10,
  "storageGuidance": "...",
  "transportGuidance": "...",
  "riskThresholdWatch": 0.300,
  "riskThresholdActSoon": 0.550,
  "riskThresholdActNow": 0.750,
  "active": true
}
```

---

## Farms — `/api/farms`

| Method | Path | Description | Ownership check |
|---|---|---|---|
| POST | `/api/farms` | Create a farm (caller becomes the owner) | — |
| GET | `/api/farms` | List **my** farms | implicit (own user id) |
| GET | `/api/farms/{farmId}` | Get one farm | owner or admin |
| PUT | `/api/farms/{farmId}` | Update a farm (full replace of editable fields) | owner or admin |
| DELETE | `/api/farms/{farmId}` | Delete a farm | owner or admin |

**Request — `FarmRequest`:**
```json
{
  "name": "Green Valley Farm",
  "village": "Kondapur",
  "district": "Rangareddy",
  "state": "Telangana",
  "pincode": "500084",
  "latitude": 17.454300,
  "longitude": 78.371800
}
```
`name` is required (max 150 chars); all other fields are optional. `latitude`
must be between -90 and 90, `longitude` between -180 and 180.

**Response — `FarmResponse`:** same fields plus `id`, `ownerId`, `ownerFullName`,
`createdAt`, `updatedAt`.

---

## Crop Batches — `/api/crop-batches`

| Method | Path | Description | Ownership check |
|---|---|---|---|
| POST | `/api/crop-batches` | Create a batch on one of your farms | on `farmId` |
| GET | `/api/crop-batches` | List **my** batches, across all my farms | implicit |
| GET | `/api/crop-batches/farm/{farmId}` | List batches for one specific farm | on that farm |
| GET | `/api/crop-batches/{cropBatchId}` | Get one batch | via batch's farm owner |
| PUT | `/api/crop-batches/{cropBatchId}` | Update a batch | via batch's farm owner |
| DELETE | `/api/crop-batches/{cropBatchId}` | Delete a batch | via batch's farm owner |

**Request — `CropBatchRequest`:**
```json
{
  "farmId": "uuid",
  "cropProfileId": "uuid",
  "batchCode": "AF-TOM-2026-4F91A2",
  "variety": "Roma",
  "quantity": 250.50,
  "unit": "CRATE",
  "harvestDate": "2026-08-28",
  "harvestTime": "06:30:00",
  "maturityStage": "RIPE",
  "storageLocation": "Cold room A",
  "storageType": "COLD_STORAGE",
  "packagingType": "PLASTIC_CRATE",
  "visibleDamage": false,
  "damageNotes": null,
  "transportDurationHours": 4.5,
  "destination": "Bowenpally Market",
  "notes": "First harvest of the season",
  "status": "ACTIVE"
}
```

Notes:
- `farmId`, `cropProfileId`, `quantity`, `unit`, `harvestDate` are required.
  `quantity` must be `> 0`; `harvestDate` cannot be in the future.
- `unit` ∈ `KG, QUINTAL, TON, CRATE, BAG`.
  `status` ∈ `ACTIVE, MONITORING, IN_TRANSIT, SOLD, PROCESSED, DISPOSED` (defaults
  to `ACTIVE` on create if omitted).
  `maturityStage` ∈ `RAW, PARTIALLY_RIPE, RIPE, OVERRIPE`.
  `storageType` ∈ `AMBIENT, SHADED, COLD_STORAGE, CONTROLLED_ATMOSPHERE, OTHER`.
  `packagingType` ∈ `LOOSE, SACK, CRATE, PLASTIC_CRATE, CARTON, OTHER`.
- **`batchCode` is optional.** If omitted, the server generates a unique
  human-friendly code like `AF-TOM-2026-4F91A2` (crop prefix + year + random
  suffix). If you do supply one, it must be unique (409 if already taken).
- **Update rules:** you may change `farmId` to move the batch to a *different
  farm you own* — the server verifies you own the destination farm too, so you
  cannot move a batch into (or take a batch away from) another farmer's farm.
  `cropProfileId` can be changed freely (crop profiles aren't ownership-scoped).

**Response — `CropBatchResponse`:** all request fields plus `id`, `batchCode`,
`farmName`, `cropKey`, `cropDisplayName`, `createdById`, `createdByName`,
`createdAt`, `updatedAt`.

---

## Batch Images (metadata only) — `/api/batch-images`

Records **where a photo lives** (path/URL) and when it was taken — not the file
bytes themselves. Actual upload/storage is a later phase; this is purely
metadata tracking so the rest of the system (and later, Phase 9's
computer-vision pipeline) has something to point at.

| Method | Path | Description | Ownership check |
|---|---|---|---|
| POST | `/api/batch-images` | Attach an image record to a batch | via batch's farm owner |
| GET | `/api/batch-images/batch/{cropBatchId}` | List images for a batch | via batch's farm owner |
| GET | `/api/batch-images/{imageId}` | Get one image record | via batch's farm owner |
| DELETE | `/api/batch-images/{imageId}` | Delete an image record | via batch's farm owner |

**Request — `BatchImageRequest`:**
```json
{
  "cropBatchId": "uuid",
  "imagePath": "/uploads/batches/sample-tomato-1.jpg",
  "capturedAt": "2026-08-28T06:35:00Z"
}
```
`cropBatchId` and `imagePath` (max 500 chars) are required. `capturedAt` is
optional and cannot be in the future.

**Response — `BatchImageResponse`:** `id`, `cropBatchId`, `imagePath`,
`uploadedById`, `uploadedByName`, `capturedAt`, `createdAt`.

---

## Environmental Readings — `/api/environmental-readings`

Temperature/humidity data points for a batch — entered manually today; a future
phase may also populate these from a weather API. `source: "SENSOR"` is a
reserved value for a possible future integration; no physical sensor is
required by the system.

| Method | Path | Description | Ownership check |
|---|---|---|---|
| POST | `/api/environmental-readings` | Add a reading to a batch | via batch's farm owner |
| GET | `/api/environmental-readings/batch/{cropBatchId}` | List readings for a batch (newest first) | via batch's farm owner |
| GET | `/api/environmental-readings/{readingId}` | Get one reading | via batch's farm owner |
| DELETE | `/api/environmental-readings/{readingId}` | Delete a reading | via batch's farm owner |

**Request — `EnvironmentalReadingRequest`:**
```json
{
  "cropBatchId": "uuid",
  "temperatureC": 18.5,
  "humidityPct": 88.0,
  "source": "MANUAL",
  "recordedAt": "2026-08-28T09:00:00Z"
}
```
`cropBatchId` and `source` are required (`source` ∈ `MANUAL, WEATHER_API,
SENSOR`). `temperatureC` must be between -50 and 80; `humidityPct` between 0
and 100. `recordedAt` is optional — defaults to the submission time if
omitted, and cannot be in the future if supplied.

**Response — `EnvironmentalReadingResponse`:** `id`, `cropBatchId`,
`temperatureC`, `humidityPct`, `source`, `recordedAt`, `createdAt`.

---

## Quick end-to-end example (curl)

```bash
# 1. Register / log in (Phase 2) to get a token
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"phoneNumber":"9876500001","password":"password123"}' | jq -r .accessToken)

# 2. Create a farm
FARM_ID=$(curl -s -X POST http://localhost:8080/api/farms \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d '{"name":"Green Valley Farm","state":"Telangana"}' | jq -r .id)

# 3. Look up a crop profile
CROP_PROFILE_ID=$(curl -s http://localhost:8080/api/crop-profiles/by-key/TOMATO \
  -H "Authorization: Bearer $TOKEN" | jq -r .id)

# 4. Create a crop batch on that farm
BATCH_ID=$(curl -s -X POST http://localhost:8080/api/crop-batches \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d "{\"farmId\":\"$FARM_ID\",\"cropProfileId\":\"$CROP_PROFILE_ID\",\"quantity\":100,\"unit\":\"KG\",\"harvestDate\":\"2026-08-28\"}" \
  | jq -r .id)

# 5. Attach an image record and a reading
curl -s -X POST http://localhost:8080/api/batch-images \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d "{\"cropBatchId\":\"$BATCH_ID\",\"imagePath\":\"/uploads/tomato1.jpg\"}"

curl -s -X POST http://localhost:8080/api/environmental-readings \
  -H "Authorization: Bearer $TOKEN" -H "Content-Type: application/json" \
  -d "{\"cropBatchId\":\"$BATCH_ID\",\"temperatureC\":18.5,\"humidityPct\":88,\"source\":\"MANUAL\"}"
```

## Explicitly out of scope for Phase 3

Per the phase brief, none of the following are implemented yet:
- Phase 4 prediction/ML (spoilage risk scoring, `Prediction`/`QualityScore` population)
- React frontend
- IoT/hardware sensor integration
- Actual image file upload/storage (only path/URL metadata is tracked)
