package com.macropadsmaker.export;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.springframework.stereotype.Service;

@Service
public class ExportService {
    private final ObjectMapper mapper;

    public ExportService(ObjectMapper mapper) {
        this.mapper = mapper.copy().enable(SerializationFeature.INDENT_OUTPUT);
    }

    public byte[] configurationJson(Map<String, Object> params, Map<String, Object> meta) throws IOException {
        return mapper.writeValueAsBytes(Map.of("format", "macropads-maker/1", "params", params, "derived", meta));
    }

    /** ZIP con todos los archivos exportables (los internos con prefijo "_" quedan fuera). */
    public byte[] zip(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream z = new ZipOutputStream(bos)) {
            for (var e : files.entrySet()) {
                if (e.getKey().startsWith("_")) continue;
                z.putNextEntry(new ZipEntry(e.getKey()));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
        return bos.toByteArray();
    }
}
