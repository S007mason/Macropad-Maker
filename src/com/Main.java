package com;

import com.service.StlGeneratorService;
import com.service.StlGeneratorService.DisenoMacropad;
import com.service.StlGeneratorService.ModuloCoord;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class Main {

    private static final int PUERTO = 8080;
    private static final Path CARPETA_PUBLIC = resolverCarpetaPublic();

    public static void main(String[] args) throws IOException {
        StlGeneratorService stlService = new StlGeneratorService();

        HttpServer server;
        try {
            server = HttpServer.create(new InetSocketAddress(PUERTO), 0);
        } catch (BindException e) {
            System.err.println("ERROR: El puerto " + PUERTO + " ya está ocupado. Detén la ejecución anterior en VS Code.");
            return;
        }

        server.createContext("/api/macropad/stl", exchange -> {
            agregarCabecerasCors(exchange.getResponseHeaders());

            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(405, -1);
                return;
            }

            String query = exchange.getRequestURI().getQuery();
            boolean esBase = query != null && query.contains("parte=base");

            String payloadJson = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            System.out.println("[API /api/macropad/stl] Parte=" + (esBase ? "BASE" : "SUPERIOR") + " | Diseño: " + payloadJson);

            DisenoMacropad diseno = parsearDisenoJson(payloadJson);
            byte[] stlBytes = esBase
                    ? stlService.generarBaseStl(diseno)
                    : stlService.generarMallaStl(diseno);

            String placaNorm = diseno.tipoPlaca().toLowerCase(Locale.ROOT);
            String prefijoPlaca = switch (placaNorm) {
                case "pcb-cobre-arriba", "pcb-custom" -> "_pcb_cobre_arriba_";
                case "pcb-cobre-abajo"                -> "_pcb_cobre_abajo_";
                default                               -> "_malla_";
            };
            String sufijo = esBase
                    ? "_base.stl"
                    : prefijoPlaca + diseno.mcuModelo() + ".stl";
            String nombreArchivo = "macropad_" + diseno.modulos().size() + "u" + sufijo;

            Headers headers = exchange.getResponseHeaders();
            headers.set("Content-Type", "model/stl");
            headers.set("Content-Disposition", "attachment; filename=\"" + nombreArchivo + "\"");

            exchange.sendResponseHeaders(200, stlBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(stlBytes);
            }
        });

        server.createContext("/", Main::servirArchivoEstatico);

        server.setExecutor(null);
        server.start();
        System.out.println("Servidor MACROCAD 2D activo en: http://localhost:" + PUERTO + "/");
        System.out.println("Carpeta public: " + CARPETA_PUBLIC);
    }

    private static Path resolverCarpetaPublic() {
        Path[] candidatas = new Path[]{
                Paths.get("public"),
                Paths.get("..", "public"),
                Paths.get("..", "..", "public")
        };

        for (Path ruta : candidatas) {
            Path normalizada = ruta.toAbsolutePath().normalize();
            if (Files.isDirectory(normalizada)) {
                return normalizada;
            }
        }
        return Paths.get("public").toAbsolutePath().normalize();
    }

    private static void servirArchivoEstatico(HttpExchange exchange) throws IOException {
        String rutaSolicitada = exchange.getRequestURI().getPath();

        if (rutaSolicitada.startsWith("/public/")) {
            rutaSolicitada = rutaSolicitada.substring("/public".length());
        }
        if ("/".equals(rutaSolicitada) || rutaSolicitada.isEmpty()) {
            rutaSolicitada = "/index.html";
        }

        String relativa = rutaSolicitada.startsWith("/") ? rutaSolicitada.substring(1) : rutaSolicitada;
        Path archivo = CARPETA_PUBLIC.resolve(relativa).normalize();

        if ((!archivo.startsWith(CARPETA_PUBLIC) || !Files.exists(archivo) || Files.isDirectory(archivo))
                && Files.isDirectory(CARPETA_PUBLIC)) {
            String nombreBuscado = Paths.get(relativa).getFileName().toString();
            try (Stream<Path> walk = Files.walk(CARPETA_PUBLIC)) {
                Optional<Path> encontrado = walk
                        .filter(Files::isRegularFile)
                        .filter(p -> p.getFileName().toString().equalsIgnoreCase(nombreBuscado))
                        .findFirst();
                if (encontrado.isPresent()) {
                    archivo = encontrado.get();
                }
            }
        }

        if (!archivo.startsWith(CARPETA_PUBLIC) || !Files.exists(archivo) || Files.isDirectory(archivo)) {
            byte[] notFound = "404 - Recurso no encontrado".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(404, notFound.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(notFound);
            }
            return;
        }

        String contentType = detectarContentType(archivo.toString());
        byte[] contenido = Files.readAllBytes(archivo);

        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, contenido.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(contenido);
        }
    }

    private static DisenoMacropad parsearDisenoJson(String json) {
        int filas = extraerEntero(json, "\"filas\"\\s*:\\s*(\\d+)", 3);
        int columnas = extraerEntero(json, "\"columnas\"\\s*:\\s*(\\d+)", 3);
        String tipoPlaca = extraerTexto(json, "\"tipoPlaca\"\\s*:\\s*\"([^\"]+)\"", "malla");

        int mcuX = 1;
        int mcuY = 0;
        int mcuRotacion = 0;
        String mcuModelo = "xiao-esp32c3";
        String tipoEncaje = "plano";

        Matcher mcuBlock = Pattern.compile("\"mcu\"\\s*:\\s*\\{([^}]*)\\}").matcher(json);
        if (mcuBlock.find()) {
            String mcuStr = mcuBlock.group(1);
            mcuX = extraerEntero(mcuStr, "\"x\"\\s*:\\s*(-?\\d+)", 1);
            mcuY = extraerEntero(mcuStr, "\"y\"\\s*:\\s*(-?\\d+)", 0);
            mcuRotacion = extraerEntero(mcuStr, "\"rotacion\"\\s*:\\s*(\\d+)", 0);
            mcuModelo = extraerTexto(mcuStr, "\"modelo\"\\s*:\\s*\"([^\"]+)\"", "xiao-esp32c3");
            tipoEncaje = extraerTexto(mcuStr, "\"tipoEncaje\"\\s*:\\s*\"([^\"]+)\"", "plano");
        }

        List<ModuloCoord> modulos = new ArrayList<>();
        Matcher modulosArray = Pattern.compile("\"modulos\"\\s*:\\s*\\[(.*?)]", Pattern.DOTALL).matcher(json);
        if (modulosArray.find()) {
            String contenidoArray = modulosArray.group(1);
            Matcher itemMatcher = Pattern.compile("\\{([^}]*)\\}").matcher(contenidoArray);
            while (itemMatcher.find()) {
                String item = itemMatcher.group(1);
                int x = extraerEntero(item, "\"x\"\\s*:\\s*(-?\\d+)", 0);
                int y = extraerEntero(item, "\"y\"\\s*:\\s*(-?\\d+)", 0);
                modulos.add(new ModuloCoord(x, y));
            }
        }

        if (modulos.isEmpty()) {
            for (int y = 0; y < filas; y++) {
                for (int x = 0; x < columnas; x++) {
                    modulos.add(new ModuloCoord(x, y));
                }
            }
        }

        return new DisenoMacropad(filas, columnas, mcuX, mcuY, mcuRotacion, mcuModelo, tipoEncaje, tipoPlaca, modulos);
    }

    private static int extraerEntero(String texto, String regex, int valorPorDefecto) {
        Matcher m = Pattern.compile(regex).matcher(texto);
        return m.find() ? Integer.parseInt(m.group(1)) : valorPorDefecto;
    }

    private static String extraerTexto(String texto, String regex, String valorPorDefecto) {
        Matcher m = Pattern.compile(regex).matcher(texto);
        return m.find() ? m.group(1) : valorPorDefecto;
    }

    private static void agregarCabecerasCors(Headers headers) {
        headers.set("Access-Control-Allow-Origin", "*");
        headers.set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        headers.set("Access-Control-Allow-Headers", "Content-Type");
        headers.set("Access-Control-Expose-Headers", "Content-Disposition");
    }

    private static String detectarContentType(String nombreArchivo) {
        if (nombreArchivo.endsWith(".html")) return "text/html; charset=UTF-8";
        if (nombreArchivo.endsWith(".css")) return "text/css; charset=UTF-8";
        if (nombreArchivo.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (nombreArchivo.endsWith(".json")) return "application/json; charset=UTF-8";
        return "application/octet-stream";
    }
}