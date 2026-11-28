package com.macropadsmaker.validation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.macropadsmaker.exception.ApiException;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Primera barrera (barata) antes de llamar al motor CAD. El esquema completo lo valida Pydantic. */
@Component
public class ParamsValidator {
    private static final int MAX_JSON_BYTES = 64_000;
    private final ObjectMapper mapper;

    public ParamsValidator(ObjectMapper mapper) { this.mapper = mapper; }

    @SuppressWarnings("unchecked")
    public void validate(Map<String, Object> params) {
        try {
            if (mapper.writeValueAsBytes(params).length > MAX_JSON_BYTES) bad("Parámetros demasiado grandes");
        } catch (Exception e) { bad("Parámetros ilegibles"); }
        Object layout = params.get("layout");
        if (layout instanceof Map<?, ?> l) {
            int rows = num(l.get("rows"), 3), cols = num(l.get("cols"), 4);
            if (rows < 1 || cols < 1 || rows * cols > 144) bad("Layout fuera de límites (máx. 144 posiciones)");
            if (l.get("keys") instanceof List<?> k && k.size() > 144) bad("Demasiadas teclas personalizadas");
        }
    }

    private static int num(Object o, int def) { return o instanceof Number n ? n.intValue() : def; }
    private static void bad(String m) { throw new ApiException(HttpStatus.BAD_REQUEST, m); }
}
