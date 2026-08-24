/**
 * PORTFOLIO SNIPPET: License file parser for form pre-population
 *
 * Demonstrates:
 * - Java Properties parsing from both files and strings
 * - Key normalization (backward-compatible renaming: local.* → locale.*)
 * - Dynamic field extraction by prefix (global.*, module.*, feature.*, etc.)
 * - Data cleanup logic (stripping metadata embedded in company names)
 */

@Service
public class FormPrefillService {

    private static final Logger logger = LoggerFactory.getLogger(FormPrefillService.class);

    /**
     * Extracts key-value pairs from a .properties file for form prefill.
     * Handles both legacy (local.*) and current (locale.*) key formats.
     */
    public Map<String, String> extractPrefillFields(File file) throws Exception {
        Properties props = new Properties();
        try (FileReader reader = new FileReader(file)) {
            props.load(reader);
        }

        Map<String, String> extracted = new HashMap<>();
        extracted.put("customer_alias", props.getProperty("customer.alias", ""));
        extracted.put("release", props.getProperty("release", ""));
        extracted.put("metaInfo", props.getProperty("meta-info", ""));

        // Dynamic extraction: pull all fields by known prefixes
        for (String key : props.stringPropertyNames()) {
            String normalizedKey = key;
            if (key.startsWith("local.")) {
                normalizedKey = key.replace("local.", "locale.");
            }

            if (normalizedKey.startsWith("global.") ||
                normalizedKey.startsWith("locale.") ||
                normalizedKey.startsWith("module.") ||
                normalizedKey.startsWith("feature.")) {
                extracted.put(normalizedKey, props.getProperty(key));
            }
        }

        cleanMetaInfo(extracted);
        return extracted;
    }

    /**
     * Overload: parse from raw string content (for DB-stored licenses
     * where the file isn't on disk).
     */
    public Map<String, String> extractPrefillFields(String content) throws IOException {
        Properties props = new Properties();
        try (StringReader reader = new StringReader(content)) {
            props.load(reader);
        }

        Map<String, String> extracted = new HashMap<>();
        for (String key : props.stringPropertyNames()) {
            extracted.put(key, props.getProperty(key));
        }
        cleanMetaInfo(extracted);
        return extracted;
    }

    /** Strip metadata suffix from company names (e.g., "Acme Inc - Trial") */
    private void cleanMetaInfo(Map<String, String> extracted) {
        String companyName = extracted.get("global.company_name");
        if (companyName != null && companyName.contains(" - ")) {
            extracted.put("global.company_name", companyName.split(" - ")[0].trim());
        }
    }
}
