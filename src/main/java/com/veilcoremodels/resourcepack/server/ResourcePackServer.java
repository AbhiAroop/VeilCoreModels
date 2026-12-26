package com.veilcoremodels.resourcepack.server;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import com.veilcoremodels.VeilCoreModelsPlugin;

import java.io.File;
import java.io.FileInputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;

public class ResourcePackServer {

    private final VeilCoreModelsPlugin plugin;
    private HttpServer server;

    public ResourcePackServer(VeilCoreModelsPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        int port = plugin.getVeilConfig().getPackServerPort();

        try {
            server = HttpServer.create(new InetSocketAddress("0.0.0.0", port), 0);
            server.createContext("/veilcore/pack.zip", this::handleRequest);
            server.setExecutor(null);
            server.start();
            plugin.getLogger().info("Resource pack server started on port " + port);
        } catch (Exception e) {
            plugin.getLogger().severe("Failed to start resource pack server on port " + port + ": " + e.getMessage());
        }
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
            plugin.getLogger().info("Resource pack server stopped.");
        }
    }

    private void handleRequest(HttpExchange exchange) {
        try {
            File packFile = plugin.getPackGenerator().getPackZipFile();
            if (packFile == null || !packFile.exists()) {
                byte[] msg = "Resource pack not ready".getBytes();
                exchange.sendResponseHeaders(503, msg.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(msg);
                }
                return;
            }

            exchange.getResponseHeaders().set("Content-Type", "application/zip");
            exchange.sendResponseHeaders(200, packFile.length());

            try (FileInputStream fis = new FileInputStream(packFile);
                 OutputStream os = exchange.getResponseBody()) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, read);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Error serving resource pack: " + e.getMessage());
            try {
                exchange.sendResponseHeaders(500, -1);
            } catch (Exception ignored) {}
        } finally {
            exchange.close();
        }
    }
}
