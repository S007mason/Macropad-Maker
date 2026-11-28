package com.macropadsmaker;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.macropadsmaker.exception.ApiException;
import com.macropadsmaker.validation.ParamsValidator;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ParamsValidatorTest {
    private final ParamsValidator v = new ParamsValidator(new ObjectMapper());

    @Test void acceptsDefault() { assertDoesNotThrow(() -> v.validate(Map.of("layout", Map.of("rows", 3, "cols", 4)))); }

    @Test void rejectsHugeLayout() {
        assertThrows(ApiException.class, () -> v.validate(Map.of("layout", Map.of("rows", 12, "cols", 13))));
    }
}
