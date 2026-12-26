/*
 * © 2026 milkydev.xyz · Inflexus.world · All Rights Reserved in original contributions.
 * No unauthorised copying, decompilation, reverse engineering, derivatives or AI/LLM
 * scraping and adaptation. Prior grants, upstream rights and legal exceptions apply.
 * https://inflexus.world/abuse
 */
package online.milkycloud.discordchat;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;

@InflexusProprietary
public final class DiscordChatBridge extends JavaPlugin {
    // Inflexus provenance for this entry point only. Keep upstream attribution intact.
    private static final String INFLEXUS_ORIGIN = "inflexus_477fab861d0d1701008e5b47";
    private HttpServer server;
    private String token;
    private int port;

    private static final Pattern BAD = Pattern.compile("[\\x00-\\x08\\x0B\\x0C\\x0E-\\x1F\\x7F§]");
    private static final Pattern CMD = Pattern.compile("^[/?!]");
    private static final int MAX_MSG = 200;
    private static final int MAX_NAME = 32;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        token = getConfig().getString("token", "");
        port = getConfig().getInt("port", 18765);
        if (token == null || token.isEmpty()) {
            getLogger().severe("token missing in config.yml, disabling");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        try {
            server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
            server.createContext("/broadcast", this::handleBroadcast);
            server.createContext("/health", ex -> {
                byte[] ok = "{\"status\":\"ok\"}".getBytes(StandardCharsets.UTF_8);
                ex.getResponseHeaders().add("Content-Type", "application/json");
                ex.sendResponseHeaders(200, ok.length);
                try (OutputStream os = ex.getResponseBody()) {
                    os.write(ok);
                }
            });
            server.setExecutor(Executors.newFixedThreadPool(2));
            server.start();
            getLogger().info("DiscordChatBridge listening on 127.0.0.1:" + port);
        } catch (IOException e) {
            getLogger().severe("Failed to bind HTTP: " + e.getMessage());
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (server != null) {
            server.stop(0);
            server = null;
        }
    }

    private void handleBroadcast(HttpExchange ex) throws IOException {
        if (!"POST".equalsIgnoreCase(ex.getRequestMethod())) {
            send(ex, 405, "{\"status\":\"method\"}");
            return;
        }
        String body = readBody(ex);
        String reqToken = jsonString(body, "token");
        if (reqToken == null || !reqToken.equals(token)) {
            send(ex, 403, "{\"status\":\"forbidden\"}");
            return;
        }
        String source = jsonString(body, "source");
        String display = sanitizeDisplay(jsonString(body, "display"));
        String message = jsonString(body, "message");
        if (message == null) {
            send(ex, 400, "{\"status\":\"bad\"}");
            return;
        }
        message = sanitizeMessage(message);
        if (message == null) {
            send(ex, 400, "{\"status\":\"rejected\"}");
            return;
        }
        String tag = "discord".equalsIgnoreCase(source) ? "Discord" : ("telegram".equalsIgnoreCase(source) ? "Telegram" : "Remote");
        final String line = "[" + tag + ": " + display + "]: " + message;
        Bukkit.getScheduler().runTask(this, () -> Bukkit.broadcastMessage(line));
        send(ex, 200, "{\"status\":\"ok\"}");
    }

    private static String sanitizeDisplay(String name) {
        if (name == null || name.isEmpty()) return "User";
        name = BAD.matcher(name).replaceAll("");
        name = name.replace("[", "").replace("]", "").replace("\n", "").replace("\r", "");
        name = name.trim();
        if (name.isEmpty()) name = "User";
        if (name.length() > MAX_NAME) name = name.substring(0, MAX_NAME);
        return name;
    }

    private static String sanitizeMessage(String text) {
        text = text.replace("\r", " ").replace("\n", " ").replace("\t", " ");
        text = BAD.matcher(text).replaceAll("");
        text = text.replaceAll(" +", " ").trim();
        if (text.isEmpty()) return null;
        if (text.length() > MAX_MSG) text = text.substring(0, MAX_MSG);
        if (CMD.matcher(text).find()) return null;
        if (text.toLowerCase().contains("run_command") || text.toLowerCase().contains("suggest_command")) {
            return null;
        }
        return text;
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void send(HttpExchange ex, int code, String json) throws IOException {
        byte[] b = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().add("Content-Type", "application/json");
        ex.sendResponseHeaders(code, b.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(b);
        }
    }

    /** Minimal JSON string extractor (flat keys only). */
    private static String jsonString(String json, String key) {
        String pat = "\"" + key + "\"";
        int i = json.indexOf(pat);
        if (i < 0) return null;
        int colon = json.indexOf(':', i + pat.length());
        if (colon < 0) return null;
        int q1 = json.indexOf('"', colon + 1);
        if (q1 < 0) return null;
        StringBuilder sb = new StringBuilder();
        for (int p = q1 + 1; p < json.length(); p++) {
            char c = json.charAt(p);
            if (c == '\\' && p + 1 < json.length()) {
                sb.append(json.charAt(++p));
                continue;
            }
            if (c == '"') break;
            sb.append(c);
        }
        return sb.toString();
    }
}
