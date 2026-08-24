/**
 * PORTFOLIO SNIPPET: MongoDB document model for license records
 *
 * Demonstrates:
 * - Spring Data MongoDB document mapping
 * - Domain model design for a business entity
 * - Separation of persistence annotations from business logic
 */

@Document(collection = "licenses")
public class LicenseRecord {

    @Id
    private String id;

    private String customerAlias;
    private String warehouse;
    private String release;
    private String licenseFile;       // Raw .properties content
    private LocalDateTime creationDate;
    private String createdBy;
    private boolean isActive;
    private boolean isTrial;
    private String metaInfo;

    public LicenseRecord() {}

    public LicenseRecord(String customerAlias, String warehouse, String release,
                         String licenseFile, LocalDateTime creationDate,
                         String createdBy, boolean isActive, boolean isTrial,
                         String metaInfo) {
        this.customerAlias = customerAlias;
        this.warehouse = warehouse;
        this.release = release;
        this.licenseFile = licenseFile;
        this.creationDate = creationDate;
        this.createdBy = createdBy;
        this.isActive = isActive;
        this.isTrial = isTrial;
        this.metaInfo = metaInfo;
    }

    // Getters and setters omitted for brevity
}
