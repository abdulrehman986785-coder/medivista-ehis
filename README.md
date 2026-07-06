# Medivista Enterprise Hospital Information System (EHIS)

Production-grade hospital information platform for integrated delivery networks. Release 4.2.x.

## Architecture

```
Presentation (Thymeleaf / REST)
        ↓
Application Layer (services, orchestrators, import)
        ↓
Domain Layer (clinical modules)
        ↓
Parser Library (18 binary clinical formats)
        ↓
Serialization Layer
        ↓
Storage Engine
```

## Clinical binary formats

| Format | Magic | Parser |
|--------|-------|--------|
| Medical Archive Package (.map) | EHMP | `MedicalArchivePackageParser` |
| Imaging Metadata | EIMG | `ImagingMetadataParser` |
| Laboratory Result Package | ELRP | `LaboratoryResultPackageParser` |
| Device Telemetry Stream | ETLM | `DeviceTelemetryStreamParser` |
| Patient Timeline Package | ETML | `PatientTimelinePackageParser` |
| Clinical Notes | ECNT | `ClinicalNotesParser` |
| Binary Prescription Package | ERX0 | `BinaryPrescriptionPackageParser` |
| Insurance Claim Package | ECLM | `InsuranceClaimPackageParser` |
| Medical Resource Manifest | EMNF | `MedicalResourceManifestParser` |
| Database Snapshot | EDBS | `DatabaseSnapshotParser` |
| HL7 v2 Envelope | EHL7 | `Hl7v2BinaryEnvelopeParser` |
| DICOMDIR Index | EDIR | `DicomDirIndexParser` |
| Medication Admin Record | EMAR | `MedicationAdminRecordParser` |
| Surgical Case Log | ESCL | `SurgicalCaseLogParser` |
| FHIR Bundle Binary | EFHR | `FhirBundleBinaryParser` |
| Audit Trail Export | EAUD | `AuditTrailExportParser` |
| Compressed Archive Chain | ECMP | `CompressedArchiveChainParser` |
| Cross-Reference Graph | EXRF | `CrossReferenceGraphParser` |

## Fuzz testing

Eight Jazzer harnesses under `fuzz/` cover all fuzz-surface bugs in `parser/fuzzsurface/`:

| Harness | Surfaces exercised |
|---------|-------------------|
| `PatientSnapshotFeedFuzzer` | Stale catalog lane after snapshot buffer reassign |
| `AuditTrailReplayFuzzer` | Audit JSON replay complexity, locum RFQ import |
| `ClinicalReconciliationFuzzer` | Charge tokenization ReDoS, fixed-width `BigDecimal`, EHIS envelope fallback |
| `ClinicalRateArchiveFuzzer` | Rate-sheet timeout, archive OOM, ETLM/EMFG/EBCH binary ingest |
| `ClinicalPagePackFuzzer` | EPPK page-pack blit OOB, EWRK workbook reassembly OOB |
| `ClinicalSheetDeltaFuzzer` | ESHT sheet-delta blit OOB, EFRM formula stack OOB |
| `ClinicalXmlArchiveFuzzer` | SPKG XML DOM normalize stack overflow |
| `ClinicalNotifyPipelineFuzzer` | Route-table latch, MIME notify hang, EHMP2/EHIS parser facade |

Build fuzz targets (ClusterFuzzLite / OSS-Fuzz compatible):

```bash
SRC=$PWD OUT=/tmp/ehis_out WORK=/tmp/ehis_work bash .clusterfuzzlite/build.sh
ls -l /tmp/ehis_out/*Fuzzer
```

## Build

```bash
mvn package
mvn test
```

**CMake:**
```bash
cmake -B build -DEHIS_OFFLINE=ON
cmake --build build --target ehis-all
```

**Docker:**
```bash
docker compose up --build
```

Demo login: `admin` / `admin`

## OAuth integrations

Configure Google, LinkedIn, X (Twitter), and Instagram credentials in **Integrations** (`/admin/oauth`).

## Modules

Patient Registration, EMR, LIS, RIS, Pharmacy, Billing, Insurance Claims, ICU Monitoring, Scheduling, Doctor Management, Nurse Dashboard, Emergency Department, Blood Bank, Inventory, Medical Device Integration, Audit Logs, Authentication, RBAC, Notification System.
