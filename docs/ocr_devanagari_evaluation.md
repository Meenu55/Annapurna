# Devanagari OCR Evaluation

Annapurna currently bundles `com.google.mlkit:text-recognition:16.0.1` for fully offline Latin script receipt and bill scanning (handling English supermarket and quick commerce bills across all Android devices with zero Play Services dependency).

## Adding Hindi and Marathi Receipt Scanning

Google publishes `com.google.mlkit:text-recognition-devanagari` for on device Devanagari OCR.

### Trade Offs

1. **Pros:** Enables direct camera and gallery scanning of printed Hindi and Marathi grocery bills offline.
2. **Cons:** Adds an extra native model payload per ABI split in the base APK.
3. **Recommended Path:** Introduce an optional `devanagariOcr` product flavor or Play Feature Delivery module if user demand warrants the larger binary footprint, keeping the default APK lean for everyday users.
