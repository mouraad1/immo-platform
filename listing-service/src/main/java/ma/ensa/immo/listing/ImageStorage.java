package ma.ensa.immo.listing;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Stockage des photos d'annonces sur disque (dossier configurable, volume Docker en production). */
@Component
public class ImageStorage {
    private static final Set<String> EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private final Path dir;

    public ImageStorage(@Value("${app.upload-dir:uploads}") String d) throws IOException {
        dir = Paths.get(d).toAbsolutePath().normalize();
        Files.createDirectories(dir);
    }

    public String save(MultipartFile f) {
        String orig = f.getOriginalFilename() == null ? "" : f.getOriginalFilename().toLowerCase();
        String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf('.') + 1) : "";
        String ct = f.getContentType();
        if (ct == null || !ct.startsWith("image/") || !EXT.contains(ext))
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Format non supporté (jpg, png, webp ou gif uniquement)");
        if (ext.equals("jpeg")) ext = "jpg";
        String name = UUID.randomUUID() + "." + ext;
        try { f.transferTo(dir.resolve(name)); }
        catch (IOException e) { throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Échec de l'enregistrement de l'image"); }
        return name;
    }

    public Optional<Path> find(String name) {
        if (name == null || !name.matches("[a-f0-9-]{36}\\.(jpg|png|webp|gif)")) return Optional.empty();
        Path p = dir.resolve(name);
        return Files.exists(p) ? Optional.of(p) : Optional.empty();
    }

    public void delete(String name) {
        find(name).ifPresent(p -> { try { Files.deleteIfExists(p); } catch (IOException ignored) { } });
    }
}
