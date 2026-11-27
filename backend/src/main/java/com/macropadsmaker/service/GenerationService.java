package com.macropadsmaker.service;

import com.macropadsmaker.cad.CadClient;
import com.macropadsmaker.cad.CadClient.CadResponse;
import com.macropadsmaker.dto.Dtos.*;
import com.macropadsmaker.exception.ApiException;
import com.macropadsmaker.export.ExportService;
import com.macropadsmaker.model.*;
import com.macropadsmaker.repository.*;
import com.macropadsmaker.validation.ParamsValidator;
import java.io.IOException;
import java.security.MessageDigest;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import com.macropadsmaker.config.AppProperties;

@Service
public class GenerationService {
    private final CadClient cad;
    private final ParamsValidator validator;
    private final ExportService export;
    private final StorageService storage;
    private final ProjectService projects;
    private final ProjectConfigRepository configs;
    private final GenerationRepository generations;
    private final GeneratedFileRepository files;
    private final AppProperties props;
    private final TransactionTemplate tx;

    public GenerationService(CadClient cad, ParamsValidator validator, ExportService export, StorageService storage,
                             ProjectService projects, ProjectConfigRepository configs, GenerationRepository generations,
                             GeneratedFileRepository files, AppProperties props, PlatformTransactionManager tm) {
        this.tx = new TransactionTemplate(tm);
        this.cad = cad; this.validator = validator; this.export = export; this.storage = storage;
        this.projects = projects; this.configs = configs; this.generations = generations; this.files = files;
        this.props = props;
    }

    public GenerationResponse generate(Long userId, GenerateRequest req) {
        validator.validate(req.params());
        Long projectId = null;
        Long configId = null;
        if (req.projectId() != null) {
            projects.owned(userId, req.projectId());
            projectId = req.projectId();
            configId = configs.findFirstByProjectIdOrderByVersionDesc(projectId).map(ProjectConfig::getId).orElse(null);
        }
        CadResponse res = cad.generate(req.params());
        if (!res.ok()) return new GenerationResponse(null, false, res.checks(), res.meta(), List.of());
        final Long pid = projectId, cid = configId;
        return tx.execute(st -> {   // la llamada CAD (lenta) queda fuera de la transacción
            try {
                return persist(userId, pid, cid, req.params(), res);
            } catch (IOException e) {
                throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudieron guardar los archivos");
            }
        });
    }

    private GenerationResponse persist(Long userId, Long projectId, Long configId, Map<String, Object> params,
                                         CadResponse res) throws IOException {
        UUID id = UUID.randomUUID();
        String dir = storage.dirFor(userId, id.toString(), projectId != null);
        Map<String, byte[]> data = new LinkedHashMap<>();
        for (var e : res.files().entrySet()) data.put(e.getKey(), Base64.getDecoder().decode(e.getValue()));
        data.put("configuracion.json", export.configurationJson(params, res.meta()));
        data.put("macropad.zip", export.zip(data));

        Generation g = new Generation();
        g.setId(id); g.setOwnerId(userId); g.setProjectId(projectId); g.setConfigurationId(configId);
        g.setStatus("ok"); g.setStoragePath(dir); g.setMetadata(res.meta()); g.setChecks(res.checks());
        generations.save(g);

        List<FileInfo> infos = new ArrayList<>();
        for (var e : data.entrySet()) {
            storage.write(dir, e.getKey(), e.getValue());
            String ct = contentType(e.getKey());
            files.save(new GeneratedFile(id, e.getKey(), ct, e.getValue().length, sha256(e.getValue())));
            infos.add(new FileInfo(e.getKey(), ct, e.getValue().length, "/api/generations/" + id + "/files/" + e.getKey()));
        }
        return new GenerationResponse(id, true, res.checks(), res.meta(), infos);
    }

    /** Devuelve bytes + tipo solo si la generación pertenece al usuario. */
    public Map.Entry<String, byte[]> download(Long userId, UUID id, String name) {
        Generation g = generations.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Generación no encontrada"));
        try {
            return Map.entry(contentType(name), storage.read(g.getStoragePath(), name));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Archivo no encontrado");
        }
    }

    /** Gestión de temporales: las generaciones sin proyecto caducan. */
    @Scheduled(fixedDelay = 3_600_000)
    @Transactional
    public void cleanTemporary() {
        var limit = OffsetDateTime.now().minusHours(props.storage().tempRetentionHours());
        for (Generation g : generations.findByProjectIdIsNullAndCreatedAtBefore(limit)) {
            storage.deleteDir(g.getStoragePath());
            generations.delete(g);
        }
    }

    private static String contentType(String n) {
        if (n.endsWith(".stl")) return "model/stl";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".pdf")) return "application/pdf";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".zip")) return "application/zip";
        return "application/octet-stream";
    }

    private static String sha256(byte[] b) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
        } catch (Exception e) { throw new IllegalStateException(e); }
    }
}
