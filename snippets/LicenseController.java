/**
 * PORTFOLIO SNIPPET: Spring Boot REST controller for license management
 *
 * Demonstrates:
 * - RESTful API design with Spring Boot
 * - ETag-based HTTP caching (304 Not Modified)
 * - Structured error responses with custom error codes
 * - OpenAPI/Swagger documentation annotations
 * - Service layer delegation (clean architecture)
 * - Multiple lookup strategies (by ID, by customer alias, active license)
 */

@RestController
@RequestMapping("/api/licenses")
public class LicenseController {

    private final LicenseService licenseService;
    private final FormPrefillService formPrefillService;
    private final FileStorageService fileStorageService;

    public LicenseController(LicenseService licenseService,
                             FormPrefillService formPrefillService,
                             FileStorageService fileStorageService) {
        this.licenseService = licenseService;
        this.formPrefillService = formPrefillService;
        this.fileStorageService = fileStorageService;
    }

    // GET /api/licenses — list all or search
    @Operation(summary = "List or search licenses")
    @GetMapping
    public ResponseEntity<List<LicenseRecord>> getLicenses(
            @RequestParam(value = "search", required = false) String search) {
        return ResponseEntity.ok(licenseService.searchLicenses(search));
    }

    // GET /api/licenses/{id} — fetch single license with ETag caching
    @Operation(summary = "Get license by ID", description = "Supports ETag caching.")
    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getLicenseById(
            @PathVariable String id, WebRequest request) {

        // Return 304 if client already has this version
        if (request.checkNotModified(id)) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).build();
        }

        return licenseService.getLicenseById(id)
            .map(license -> ResponseEntity.ok()
                .cacheControl(CacheControl.noCache())
                .eTag(id)
                .body(Map.of("status", "success", "license", license)))
            .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                    "status", "error",
                    "errorCode", "LICENSE_NOT_FOUND",
                    "message", "License with key " + id + " not found."
                )));
    }

    // GET /api/licenses/{id}/prefill — extract form fields from stored license
    @Operation(summary = "Prefill form from stored license")
    @GetMapping("/{id}/prefill")
    public ResponseEntity<Map<String, String>> prefillFromDb(@PathVariable String id) {
        return licenseService.getLicenseById(id).map(record -> {
            try {
                Map<String, String> fields = formPrefillService.extractPrefillFields(
                    record.getLicenseFile());
                return ResponseEntity.ok(fields);
            } catch (IOException e) {
                return ResponseEntity.status(500)
                    .body(Map.of("error", "Failed to parse license file"));
            }
        }).orElseGet(() -> ResponseEntity.status(404)
            .body(Map.of("error", "License not found")));
    }

    // GET /api/licenses/{id}/download — generate ZIP bundle
    @Operation(summary = "Download license bundle")
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadLicenseBundle(@PathVariable String id) {
        LicenseRecord record = licenseService.getLicenseById(id)
            .orElseThrow(() -> new LicenseNotFoundException("License not found"));

        byte[] zip = licenseService.generateLicenseBundle(record);
        String filename = record.getCustomerAlias() + "_bundle.zip";

        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
            .body(zip);
    }

    // GET /api/licenses/active-license/{customerAlias}
    @Operation(summary = "Get active license for customer")
    @GetMapping("/active-license/{customerAlias}")
    public ResponseEntity<Object> getActiveLicense(
            @PathVariable String customerAlias, WebRequest request) {

        return licenseService.getActiveLicenseIdByCustomerAlias(customerAlias)
            .map(licenseId -> {
                String etag = customerAlias + ":" + licenseId;
                if (request.checkNotModified(etag)) {
                    return ResponseEntity.status(HttpStatus.NOT_MODIFIED).build();
                }
                return ResponseEntity.ok()
                    .eTag(etag)
                    .body(Map.of("status", "success", "licenseId", licenseId));
            })
            .orElseGet(() -> {
                boolean exists = licenseService.customerExists(customerAlias);
                String code = exists ? "NO_ACTIVE_LICENSE" : "CUSTOMER_NOT_FOUND";
                String msg = exists
                    ? "No active license for customer " + customerAlias
                    : "Customer " + customerAlias + " not found.";
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("status", "error", "errorCode", code, "message", msg));
            });
    }
}
