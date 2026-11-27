package com.macropadsmaker.controller;

import com.macropadsmaker.dto.Dtos.*;
import com.macropadsmaker.security.AuthUser;
import com.macropadsmaker.service.ProjectService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/projects")
public class ProjectController {
    private final ProjectService svc;
    public ProjectController(ProjectService svc) { this.svc = svc; }

    @GetMapping public List<ProjectSummary> list(@AuthenticationPrincipal AuthUser u) { return svc.list(u.id()); }

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public ProjectDetail create(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody ProjectRequest r) {
        return svc.create(u.id(), r);
    }

    @GetMapping("/{id}") public ProjectDetail get(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) {
        return svc.get(u.id(), id);
    }

    @PutMapping("/{id}")
    public ProjectDetail update(@AuthenticationPrincipal AuthUser u, @PathVariable Long id,
                                @Valid @RequestBody ProjectRequest r) { return svc.update(u.id(), id, r); }

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AuthUser u, @PathVariable Long id) { svc.delete(u.id(), id); }
}
