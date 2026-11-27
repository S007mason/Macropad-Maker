package com.macropadsmaker.service;

import com.macropadsmaker.dto.Dtos.*;
import com.macropadsmaker.exception.ApiException;
import com.macropadsmaker.model.*;
import com.macropadsmaker.repository.*;
import com.macropadsmaker.validation.ParamsValidator;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProjectService {
    private final ProjectRepository projects;
    private final ProjectConfigRepository configs;
    private final GenerationRepository generations;
    private final StorageService storage;
    private final ParamsValidator validator;

    public ProjectService(ProjectRepository p, ProjectConfigRepository c, GenerationRepository g,
                          StorageService s, ParamsValidator v) {
        projects = p; configs = c; generations = g; storage = s; validator = v;
    }

    public List<ProjectSummary> list(Long userId) {
        return projects.findByOwnerIdOrderByUpdatedAtDesc(userId).stream().map(this::summary).toList();
    }

    @Transactional
    public ProjectDetail create(Long userId, ProjectRequest r) {
        validator.validate(r.params());
        Project p = new Project();
        p.setOwnerId(userId);
        p.setName(r.name().trim());
        p.setDescription(r.description());
        projects.save(p);
        configs.save(newConfig(p.getId(), 1, r.params()));
        return detail(p, r.params());
    }

    @Transactional(readOnly = true)
    public ProjectDetail get(Long userId, Long id) {
        Project p = owned(userId, id);
        Map<String, Object> params = configs.findFirstByProjectIdOrderByVersionDesc(id)
                .map(ProjectConfig::getParams).orElse(Map.of());
        return detail(p, params);
    }

    @Transactional
    public ProjectDetail update(Long userId, Long id, ProjectRequest r) {
        validator.validate(r.params());
        Project p = owned(userId, id);
        p.setName(r.name().trim());
        p.setDescription(r.description());
        p.setVersion(p.getVersion() + 1);
        p.touch();
        configs.save(newConfig(id, p.getVersion(), r.params()));
        return detail(p, r.params());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        owned(userId, id);
        for (Generation g : generations.findByProjectId(id)) {
            storage.deleteDir(g.getStoragePath());
            generations.delete(g);
        }
        projects.deleteById(id);
    }

    public Project owned(Long userId, Long id) {
        // Autorización por propietario: un proyecto ajeno se trata como inexistente
        return projects.findByIdAndOwnerId(id, userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Proyecto no encontrado"));
    }

    @SuppressWarnings("unchecked")
    private ProjectConfig newConfig(Long projectId, int version, Map<String, Object> params) {
        ProjectConfig c = new ProjectConfig();
        c.setProjectId(projectId);
        c.setVersion(version);
        c.setParams(params);
        Map<String, Object> wiring = params.get("wiring") instanceof Map<?, ?> w ? (Map<String, Object>) w : Map.of();
        Map<String, Object> el = params.get("electronics") instanceof Map<?, ?> e ? (Map<String, Object>) e : Map.of();
        c.setWiringSystem(String.valueOf(wiring.getOrDefault("system", "internal")));
        c.setEsp32ModelId(String.valueOf(el.getOrDefault("controller", "esp32_devkit_v1_30")));
        if (params.get("fabrication") instanceof Map<?, ?> f) c.setPrintParams((Map<String, Object>) f);
        c.setKeyCount(countKeys(params));
        return c;
    }

    private static int countKeys(Map<String, Object> params) {
        if (!(params.get("layout") instanceof Map<?, ?> l)) return 12;
        if ("custom".equals(l.get("mode")) && l.get("keys") instanceof List<?> k) return k.size();
        int rows = l.get("rows") instanceof Number r ? r.intValue() : 3;
        int cols = l.get("cols") instanceof Number c ? c.intValue() : 4;
        int off = l.get("disabled") instanceof List<?> d ? d.size() : 0;
        return Math.max(rows * cols - off, 0);
    }

    private ProjectSummary summary(Project p) {
        return new ProjectSummary(p.getId(), p.getName(), p.getDescription(), p.getVersion(), p.getUpdatedAt());
    }

    private ProjectDetail detail(Project p, Map<String, Object> params) {
        return new ProjectDetail(p.getId(), p.getName(), p.getDescription(), p.getVersion(), p.getUpdatedAt(), params);
    }
}
