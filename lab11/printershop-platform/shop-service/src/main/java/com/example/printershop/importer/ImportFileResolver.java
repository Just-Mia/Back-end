package com.example.printershop.importer;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

@Component
public class ImportFileResolver {

    private static final Pattern SAFE_NAME = Pattern.compile("[\\p{L}\\p{N}._-]{1,100}\\.csv");

    private final Path baseDirectory;

    public ImportFileResolver(ImportProperties properties) {
        this.baseDirectory = Path.of(properties.directory()).toAbsolutePath().normalize();
    }

    public Path resolve(String fileName) {
        if (fileName == null || !SAFE_NAME.matcher(fileName).matches() || fileName.contains("..")) {
            throw new ImportException(HttpStatus.BAD_REQUEST, "Invalid file name");
        }
        Path candidate = baseDirectory.resolve(fileName).normalize();
        if (!candidate.startsWith(baseDirectory)) {
            throw new ImportException(HttpStatus.BAD_REQUEST, "Invalid file name");
        }
        if (!Files.isRegularFile(candidate, LinkOption.NOFOLLOW_LINKS)) {
            throw new ImportException(HttpStatus.NOT_FOUND, "File not found: " + fileName);
        }
        return candidate;
    }

    public String checksum(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                digest.update(buffer, 0, read);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
