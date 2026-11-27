package com.macropadsmaker.service;

import com.macropadsmaker.config.AppProperties;
import com.macropadsmaker.exception.ApiException;
import java.io.IOException;
import java.nio.file.*;
import java.util.Comparator;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Los archivos viven en disco; la base de datos solo guarda rutas y metadatos. */
@Service
public class StorageService {
    private static final Pattern SAFE = Pattern.compile("^[A-Za-z0-9_][A-Za-z0-9_.]{0,99}$");
    private final Path root;

    public StorageService(AppProperties props) throws IOException {
        this.root = Paths.get(props.storage().path()).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public String dirFor(Long ownerId, String generationId, boolean persistent) {
        return (persistent ? "projects/" : "temporary/") + ownerId + "/" + generationId;
    }

    public void write(String dir, String name, byte[] data) throws IOException {
        Path p = resolve(dir, name);
        Files.createDirectories(p.getParent());
        Files.write(p, data);
    }

    public byte[] read(String dir, String name) throws IOException { return Files.readAllBytes(resolve(dir, name)); }

    public void deleteDir(String dir) {
        Path d = root.resolve(dir).normalize();
        if (!d.startsWith(root) || !Files.exists(d)) return;
        try (Stream<Path> s = Files.walk(d)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        } catch (IOException ignored) { }
    }

    private Path resolve(String dir, String name) {
        if (!SAFE.matcher(name).matches()) throw new ApiException(HttpStatus.BAD_REQUEST, "Nombre de archivo no válido");
        Path p = root.resolve(dir).resolve(name).normalize();
        if (!p.startsWith(root)) throw new ApiException(HttpStatus.BAD_REQUEST, "Ruta no válida");
        return p;
    }
}
