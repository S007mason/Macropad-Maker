package com.macropadsmaker.controller;

import com.macropadsmaker.cad.CadClient;
import com.macropadsmaker.dto.Dtos.*;
import com.macropadsmaker.security.AuthUser;
import com.macropadsmaker.service.GenerationService;
import jakarta.validation.Valid;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class GenerationController {
    private final GenerationService svc;
    private final CadClient cad;
    public GenerationController(GenerationService svc, CadClient cad) { this.svc = svc; this.cad = cad; }

    @PostMapping("/generate")
    public GenerationResponse generate(@AuthenticationPrincipal AuthUser u, @Valid @RequestBody GenerateRequest r) {
        return svc.generate(u.id(), r);
    }

    @GetMapping("/generations/{id}/files/{name}")
    public ResponseEntity<byte[]> file(@AuthenticationPrincipal AuthUser u, @PathVariable UUID id,
                                       @PathVariable String name) {
        Map.Entry<String, byte[]> f = svc.download(u.id(), id, name);
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(f.getKey()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(name).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(f.getValue());
    }

    @GetMapping("/catalog")
    public Map<?, ?> catalog() { return cad.catalog(); }
}
