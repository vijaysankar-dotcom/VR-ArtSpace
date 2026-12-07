package vrartspace.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Validates artwork image uploads and safely copies files into managed application storage.
 */
public final class FileValidation {

    private static final Set<String> ALLOWED_IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "bmp", "webp");
    private static final long MAX_IMAGE_SIZE_BYTES = 20L * 1024L * 1024L; // 20 MB

    private FileValidation() {
    }

    /**
     * Validates that the given path exists, is a readable regular file, has an allowed image extension,
     * and does not exceed the size limit.
     */
    public static ValidationResult validateImageFile(Path file) {
        if (file == null) {
            return ValidationResult.fail("No image file selected.");
        }
        if (!Files.exists(file) || !Files.isRegularFile(file)) {
            return ValidationResult.fail("Selected image file does not exist.");
        }
        if (!Files.isReadable(file)) {
            return ValidationResult.fail("Selected image file is not readable.");
        }
        String ext = getExtension(file.getFileName().toString());
        if (!ALLOWED_IMAGE_EXTENSIONS.contains(ext)) {
            return ValidationResult.fail("Unsupported image format. Allowed: PNG, JPG, JPEG, BMP, WEBP.");
        }
        try {
            long size = Files.size(file);
            if (size <= 0) {
                return ValidationResult.fail("Selected image file is empty.");
            }
            if (size > MAX_IMAGE_SIZE_BYTES) {
                return ValidationResult.fail("Image file exceeds maximum size of 20 MB.");
            }
        } catch (IOException e) {
            return ValidationResult.fail("Unable to read image file size: " + e.getMessage());
        }
        return ValidationResult.ok();
    }

    /**
     * Copies a validated image into the target directory using a sanitized unique filename.
     */
    public static Path copyToManagedStorage(Path sourceFile, Path targetDir, String titleHint) throws IOException {
        Files.createDirectories(targetDir);
        String ext = getExtension(sourceFile.getFileName().toString());
        String safeSlug = sanitizeSlug(titleHint);
        String uniqueName = safeSlug + "_" + UUID.randomUUID().toString().substring(0, 8) + "." + ext;
        Path destination = targetDir.resolve(uniqueName).normalize();
        if (!destination.startsWith(targetDir.toAbsolutePath().normalize())) {
            throw new SecurityException("Invalid target file path.");
        }
        Files.copy(sourceFile, destination, StandardCopyOption.REPLACE_EXISTING);
        return destination;
    }

    public static String getExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase();
    }

    private static String sanitizeSlug(String raw) {
        if (raw == null || raw.isBlank()) {
            return "artwork";
        }
        String cleaned = raw.toLowerCase().replaceAll("[^a-z0-9]+", "_").replaceAll("^_+|_+$", "");
        if (cleaned.isEmpty()) {
            return "artwork";
        }
        return cleaned.length() > 32 ? cleaned.substring(0, 32) : cleaned;
    }

    public record ValidationResult(boolean valid, String message) {
        public static ValidationResult ok() {
            return new ValidationResult(true, "");
        }

        public static ValidationResult fail(String message) {
            return new ValidationResult(false, message);
        }
    }
}
