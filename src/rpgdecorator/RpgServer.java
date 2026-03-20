package rpgdecorator;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

public class RpgServer {

    private final int port;

    public RpgServer(int port) {
        this.port = port;
    }

    public void start() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "text/plain", "Method Not Allowed");
                return;
            }

            if (!"/".equals(exchange.getRequestURI().getPath())) {
                sendResponse(exchange, 404, "text/plain", "Not Found");
                return;
            }

            sendResponse(exchange, 200, "text/html; charset=UTF-8", buildHtmlPage());
        });

        server.createContext("/api/preview", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            Map<String, String> queryParams = parseQuery(exchange.getRequestURI().getQuery());
            List<String> items = parseItems(queryParams.get("items"));
            Hero hero = HeroBuilder.build(items);

            String json = "{"
                    + "\"name\":\"" + escapeJson(hero.getName()) + "\","
                    + "\"description\":\"" + escapeJson(hero.getDescription()) + "\","
                    + "\"health\":" + hero.getHealth() + ","
                    + "\"attack\":" + hero.getAttack() + ","
                    + "\"defense\":" + hero.getDefense() + ","
                    + "\"magic\":" + hero.getMagic() + ","
                    + "\"speed\":" + hero.getSpeed() + ","
                    + "\"powerScore\":" + hero.getPowerScore()
                    + "}";

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json);
        });

        server.createContext("/api/battle", exchange -> {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            Map<String, String> queryParams = parseQuery(exchange.getRequestURI().getQuery());
            List<String> items = parseItems(queryParams.get("items"));
            String enemyKey = queryParams.getOrDefault("enemy", "goblin");

            Hero hero = HeroBuilder.build(items);
            Enemy enemy = Enemy.fromKey(enemyKey);
            BattleResult result = BattleSimulator.simulate(hero, enemy);

            String json = "{"
                    + "\"heroName\":\"" + escapeJson(hero.getName()) + "\","
                    + "\"heroDescription\":\"" + escapeJson(hero.getDescription()) + "\","
                    + "\"heroHealth\":" + hero.getHealth() + ","
                    + "\"heroAttack\":" + hero.getAttack() + ","
                    + "\"heroDefense\":" + hero.getDefense() + ","
                    + "\"heroMagic\":" + hero.getMagic() + ","
                    + "\"heroSpeed\":" + hero.getSpeed() + ","
                    + "\"heroPowerScore\":" + hero.getPowerScore() + ","
                    + "\"enemyName\":\"" + escapeJson(enemy.getName()) + "\","
                    + "\"enemyHealth\":" + enemy.getHealth() + ","
                    + "\"enemyAttack\":" + enemy.getAttack() + ","
                    + "\"enemyDefense\":" + enemy.getDefense() + ","
                    + "\"enemyMagic\":" + enemy.getMagic() + ","
                    + "\"enemySpeed\":" + enemy.getSpeed() + ","
                    + "\"winner\":\"" + escapeJson(result.getWinner()) + "\","
                    + "\"heroRemainingHealth\":" + result.getHeroRemainingHealth() + ","
                    + "\"enemyRemainingHealth\":" + result.getEnemyRemainingHealth() + ","
                    + "\"log\":\"" + escapeJson(result.getLog()) + "\","
                    + "\"events\":" + buildEventsJson(result.getEvents())
                    + "}";

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json);
        });

        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        System.out.println("RPG Decorator Server running on http://localhost:" + port);
    }

    private String buildEventsJson(List<BattleEvent> events) {
        StringBuilder json = new StringBuilder();
        json.append("[");

        for (int i = 0; i < events.size(); i++) {
            BattleEvent event = events.get(i);

            json.append("{")
                    .append("\"attacker\":\"").append(escapeJson(event.getAttacker())).append("\",")
                    .append("\"target\":\"").append(escapeJson(event.getTarget())).append("\",")
                    .append("\"damage\":").append(event.getDamage()).append(",")
                    .append("\"heroHealth\":").append(event.getHeroHealth()).append(",")
                    .append("\"enemyHealth\":").append(event.getEnemyHealth()).append(",")
                    .append("\"actionText\":\"").append(escapeJson(event.getActionText())).append("\"")
                    .append("}");

            if (i < events.size() - 1) {
                json.append(",");
            }
        }

        json.append("]");
        return json.toString();
    }

    private List<String> parseItems(String itemsText) {
        List<String> items = new ArrayList<>();

        if (itemsText == null || itemsText.isBlank()) {
            return items;
        }

        String[] parts = itemsText.split(",");
        for (String part : parts) {
            String clean = part.trim();
            if (!clean.isEmpty()) {
                items.add(clean);
            }
        }

        return items;
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> params = new HashMap<>();

        if (query == null || query.isBlank()) {
            return params;
        }

        String[] pairs = query.split("&");

        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            String key = decode(keyValue[0]);
            String value = keyValue.length > 1 ? decode(keyValue[1]) : "";
            params.put(key, value);
        }

        return params;
    }

    private String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private void sendResponse(HttpExchange exchange, int statusCode, String contentType, String response) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(statusCode, bytes.length);

        try (OutputStream outputStream = exchange.getResponseBody()) {
            outputStream.write(bytes);
        }
    }

    private String buildHtmlPage() {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>RPG Decorator Battle Arena</title>
                    <style>
                        * {
                            box-sizing: border-box;
                        }
                
                        :root {
                            --bg-1: #08111f;
                            --bg-2: #0f172a;
                            --panel: rgba(255, 255, 255, 0.08);
                            --panel-border: rgba(255, 255, 255, 0.12);
                            --text-main: #f8fafc;
                            --text-soft: #cbd5e1;
                            --shadow: 0 16px 45px rgba(0, 0, 0, 0.35);
                        }
                
                        body {
                            margin: 0;
                            font-family: Arial, sans-serif;
                            color: var(--text-main);
                            background:
                                radial-gradient(circle at top left, rgba(56, 189, 248, 0.12), transparent 28%),
                                radial-gradient(circle at top right, rgba(168, 85, 247, 0.12), transparent 24%),
                                linear-gradient(180deg, var(--bg-1), var(--bg-2));
                            min-height: 100vh;
                        }
                
                        .container {
                            max-width: 1360px;
                            margin: 0 auto;
                            padding: 28px;
                        }
                
                        .title {
                            text-align: center;
                            margin-bottom: 22px;
                        }
                
                        .title h1 {
                            margin: 0;
                            font-size: 42px;
                            letter-spacing: 0.5px;
                        }
                
                        .title p {
                            margin: 10px 0 0;
                            color: var(--text-soft);
                            font-size: 16px;
                        }
                
                        .layout {
                            display: grid;
                            grid-template-columns: 360px 1fr;
                            gap: 22px;
                        }
                
                        .panel {
                            background: var(--panel);
                            border: 1px solid var(--panel-border);
                            border-radius: 24px;
                            padding: 22px;
                            box-shadow: var(--shadow);
                            backdrop-filter: blur(10px);
                        }
                
                        .panel h2 {
                            margin: 0 0 14px;
                            color: #93c5fd;
                        }
                
                        .muted {
                            color: var(--text-soft);
                            line-height: 1.5;
                            font-size: 14px;
                        }
                
                        .options {
                            display: grid;
                            gap: 10px;
                            margin-top: 16px;
                        }
                
                        .option {
                            display: flex;
                            align-items: center;
                            gap: 10px;
                            padding: 13px 14px;
                            border-radius: 14px;
                            background: rgba(255, 255, 255, 0.05);
                            border: 1px solid transparent;
                            transition: 0.2s ease;
                            cursor: pointer;
                        }
                
                        .option:hover {
                            border-color: rgba(96, 165, 250, 0.45);
                            transform: translateY(-1px);
                        }
                
                        .option input {
                            transform: scale(1.15);
                        }
                
                        .select-label {
                            margin-top: 18px;
                            display: block;
                            font-size: 14px;
                            color: var(--text-soft);
                        }
                
                        select {
                            width: 100%;
                            margin-top: 8px;
                            padding: 12px 14px;
                            border-radius: 14px;
                            border: 1px solid rgba(255, 255, 255, 0.08);
                            background: rgba(255, 255, 255, 0.08);
                            color: white;
                            font-size: 15px;
                            outline: none;
                        }
                
                        select option {
                            color: black;
                        }
                
                        .btn-grid {
                            display: grid;
                            grid-template-columns: 1fr 1fr;
                            gap: 10px;
                            margin-top: 16px;
                        }
                
                        button {
                            border: none;
                            border-radius: 14px;
                            padding: 13px 14px;
                            font-size: 15px;
                            font-weight: bold;
                            cursor: pointer;
                            transition: 0.2s ease;
                        }
                
                        .btn-primary {
                            background: linear-gradient(90deg, #38bdf8, #60a5fa);
                            color: #082f49;
                        }
                
                        .btn-secondary {
                            background: linear-gradient(90deg, #a78bfa, #c084fc);
                            color: #2e1065;
                        }
                
                        button:hover {
                            transform: translateY(-2px);
                            box-shadow: 0 12px 25px rgba(0, 0, 0, 0.2);
                        }
                
                        button:disabled {
                            opacity: 0.6;
                            cursor: not-allowed;
                            transform: none;
                            box-shadow: none;
                        }
                
                        .hero-stats {
                            display: grid;
                            grid-template-columns: 1fr 1fr;
                            gap: 10px;
                            margin-top: 18px;
                        }
                
                        .stat {
                            background: rgba(255, 255, 255, 0.06);
                            border: 1px solid rgba(255, 255, 255, 0.08);
                            border-radius: 14px;
                            padding: 12px;
                            min-height: 64px;
                        }
                
                        .stat strong {
                            display: block;
                            margin-bottom: 6px;
                            color: #bfdbfe;
                            font-size: 13px;
                        }
                
                        .build-box {
                            grid-column: 1 / -1;
                        }
                
                        .winner-box {
                            margin-top: 16px;
                            padding: 14px 16px;
                            border-radius: 16px;
                            background: rgba(34, 197, 94, 0.15);
                            border: 1px solid rgba(34, 197, 94, 0.35);
                            line-height: 1.6;
                        }
                
                        .arena-panel {
                            padding: 18px;
                        }
                
                        .arena-header {
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                            gap: 12px;
                            margin-bottom: 14px;
                        }
                
                        .arena-header h2 {
                            margin: 0;
                        }
                
                        .status-pill {
                            padding: 8px 12px;
                            border-radius: 999px;
                            background: rgba(255, 255, 255, 0.07);
                            color: var(--text-soft);
                            font-size: 13px;
                            border: 1px solid rgba(255, 255, 255, 0.08);
                        }
                
                        .arena {
                            position: relative;
                            height: 520px;
                            overflow: hidden;
                            border-radius: 28px;
                            border: 1px solid rgba(255, 255, 255, 0.12);
                            box-shadow: inset 0 0 80px rgba(0, 0, 0, 0.25);
                            background:
                                radial-gradient(circle at 20% 15%, rgba(255,255,255,0.15), transparent 18%),
                                radial-gradient(circle at 80% 18%, rgba(255,255,255,0.12), transparent 16%),
                                radial-gradient(circle at 55% 10%, rgba(255,255,255,0.10), transparent 14%),
                                linear-gradient(to bottom, #0f172a 0%, #172554 48%, #0f766e 49%, #14532d 100%);
                        }
                
                        .arena::before {
                            content: "";
                            position: absolute;
                            inset: 0;
                            background:
                                linear-gradient(to top, rgba(0, 0, 0, 0.22), transparent 35%),
                                linear-gradient(to bottom, rgba(255,255,255,0.04), transparent 25%);
                            pointer-events: none;
                        }
                
                        .ground-shadow {
                            position: absolute;
                            bottom: 86px;
                            width: 170px;
                            height: 32px;
                            background: rgba(0, 0, 0, 0.22);
                            border-radius: 50%;
                            filter: blur(4px);
                        }
                
                        .hero-shadow {
                            left: 88px;
                        }
                
                        .enemy-shadow {
                            right: 88px;
                        }
                
                        .health-card {
                            position: absolute;
                            top: 20px;
                            width: 290px;
                            padding: 15px;
                            border-radius: 18px;
                            background: rgba(15, 23, 42, 0.72);
                            border: 1px solid rgba(255, 255, 255, 0.12);
                            box-shadow: 0 10px 28px rgba(0, 0, 0, 0.22);
                        }
                
                        .hero-health-card {
                            left: 20px;
                        }
                
                        .enemy-health-card {
                            right: 20px;
                        }
                
                        .health-top {
                            display: flex;
                            justify-content: space-between;
                            align-items: center;
                            gap: 10px;
                            font-size: 14px;
                        }
                
                        .hp-bar {
                            width: 100%;
                            height: 18px;
                            margin-top: 10px;
                            background: rgba(255, 255, 255, 0.10);
                            border-radius: 999px;
                            overflow: hidden;
                            border: 1px solid rgba(255, 255, 255, 0.06);
                        }
                
                        .hp-fill {
                            height: 100%;
                            width: 100%;
                            border-radius: 999px;
                            transition: width 0.35s ease, background 0.35s ease;
                            background: linear-gradient(90deg, #22c55e, #84cc16);
                        }
                
                        .fighter-name {
                            position: absolute;
                            bottom: 280px;
                            width: 180px;
                            text-align: center;
                            font-weight: bold;
                            font-size: 20px;
                            text-shadow: 0 3px 8px rgba(0, 0, 0, 0.45);
                        }
                
                        .hero-name {
                            left: 84px;
                        }
                
                        .enemy-name {
                            right: 84px;
                        }
                
                        .fighter {
                            position: absolute;
                            bottom: 110px;
                            width: 178px;
                            height: 178px;
                            display: flex;
                            align-items: flex-end;
                            justify-content: center;
                            transition: transform 0.28s ease, filter 0.22s ease;
                            user-select: none;
                        }
                
                        .fighter .sprite {
                            position: relative;
                            width: 120px;
                            height: 150px;
                            filter: drop-shadow(0 12px 10px rgba(0,0,0,0.28));
                        }
                
                        .fighter .head,
                        .fighter .torso,
                        .fighter .arm,
                        .fighter .leg,
                        .fighter .weapon,
                        .fighter .shield,
                        .fighter .cape,
                        .fighter .horn,
                        .fighter .wing,
                        .fighter .tail {
                            position: absolute;
                        }
                
                        .fighter .head {
                            top: 8px;
                            left: 41px;
                            width: 38px;
                            height: 38px;
                            border-radius: 50%;
                            background: #f1c27d;
                            z-index: 5;
                            box-shadow: inset 0 -4px 0 rgba(0,0,0,0.12);
                        }
                
                        .fighter .torso {
                            top: 44px;
                            left: 34px;
                            width: 52px;
                            height: 54px;
                            border-radius: 14px;
                            z-index: 4;
                        }
                
                        .fighter .arm {
                            top: 50px;
                            width: 16px;
                            height: 48px;
                            border-radius: 10px;
                            z-index: 3;
                        }
                
                        .fighter .arm-left {
                            left: 22px;
                        }
                
                        .fighter .arm-right {
                            right: 22px;
                        }
                
                        .fighter .leg {
                            top: 94px;
                            width: 16px;
                            height: 48px;
                            border-radius: 10px;
                            z-index: 2;
                        }
                
                        .fighter .leg-left {
                            left: 40px;
                        }
                
                        .fighter .leg-right {
                            right: 40px;
                        }
                
                        .fighter .weapon {
                            top: 42px;
                            right: 4px;
                            width: 10px;
                            height: 72px;
                            border-radius: 6px;
                            transform: rotate(20deg);
                            z-index: 6;
                        }
                
                        .fighter .weapon::before {
                            content: "";
                            position: absolute;
                            top: 10px;
                            left: -7px;
                            width: 24px;
                            height: 8px;
                            border-radius: 4px;
                            background: #94a3b8;
                        }
                
                        .fighter .weapon::after {
                            content: "";
                            position: absolute;
                            bottom: -6px;
                            left: -1px;
                            width: 12px;
                            height: 14px;
                            border-radius: 6px;
                            background: #475569;
                        }
                
                        .fighter .shield {
                            display: none;
                            top: 56px;
                            left: 8px;
                            width: 26px;
                            height: 34px;
                            border-radius: 12px 12px 16px 16px;
                            z-index: 5;
                        }
                
                        .fighter .cape {
                            display: none;
                            top: 40px;
                            left: 26px;
                            width: 60px;
                            height: 76px;
                            border-radius: 18px 18px 26px 26px;
                            z-index: 1;
                        }
                
                        .fighter .horn {
                            display: none;
                            top: 2px;
                            width: 14px;
                            height: 20px;
                            background: #f8fafc;
                            border-radius: 10px 10px 2px 2px;
                            z-index: 4;
                        }
                
                        .fighter .horn-left {
                            left: 34px;
                            transform: rotate(-30deg);
                        }
                
                        .fighter .horn-right {
                            right: 34px;
                            transform: rotate(30deg);
                        }
                
                        .fighter .wing {
                            display: none;
                            top: 42px;
                            width: 44px;
                            height: 70px;
                            border-radius: 28px;
                            z-index: 1;
                        }
                
                        .fighter .wing-left {
                            left: -8px;
                            transform: rotate(-26deg);
                        }
                
                        .fighter .wing-right {
                            right: -8px;
                            transform: rotate(26deg);
                        }
                
                        .fighter .tail {
                            display: none;
                            top: 88px;
                            right: -10px;
                            width: 44px;
                            height: 12px;
                            border-radius: 12px;
                            transform: rotate(24deg);
                            z-index: 1;
                        }
                
                        .hero {
                            left: 84px;
                        }
                
                        .enemy {
                            right: 84px;
                        }
                
                        .hero-knight .torso,
                        .hero-knight .arm,
                        .hero-knight .leg {
                            background: linear-gradient(180deg, #93c5fd, #2563eb);
                        }
                
                        .hero-knight .weapon {
                            background: linear-gradient(180deg, #e2e8f0, #94a3b8);
                        }
                
                        .hero-knight .shield {
                            display: block;
                            background: linear-gradient(180deg, #60a5fa, #1d4ed8);
                            border: 2px solid #dbeafe;
                        }
                
                        .hero-assassin .head {
                            background: #d6a77a;
                        }
                
                        .hero-assassin .torso,
                        .hero-assassin .arm,
                        .hero-assassin .leg {
                            background: linear-gradient(180deg, #475569, #0f172a);
                        }
                
                        .hero-assassin .weapon {
                            width: 8px;
                            height: 62px;
                            background: linear-gradient(180deg, #cbd5e1, #334155);
                        }
                
                        .hero-assassin .weapon::before {
                            width: 18px;
                            left: -5px;
                            background: #64748b;
                        }
                
                        .hero-assassin .cape {
                            display: block;
                            background: linear-gradient(180deg, rgba(15,23,42,0.9), rgba(51,65,85,0.85));
                        }
                
                        .hero-mage .torso,
                        .hero-mage .arm,
                        .hero-mage .leg {
                            background: linear-gradient(180deg, #a78bfa, #6d28d9);
                        }
                
                        .hero-mage .cape {
                            display: block;
                            background: linear-gradient(180deg, rgba(168,85,247,0.95), rgba(91,33,182,0.85));
                        }
                
                        .hero-mage .weapon {
                            width: 8px;
                            height: 74px;
                            background: linear-gradient(180deg, #92400e, #78350f);
                        }
                
                        .hero-mage .weapon::before {
                            top: -8px;
                            left: -8px;
                            width: 24px;
                            height: 24px;
                            border-radius: 50%;
                            background: radial-gradient(circle, #fde68a, #f97316);
                        }
                
                        .hero-mage .weapon::after {
                            display: none;
                        }
                
                        .hero-guardian .torso,
                        .hero-guardian .arm,
                        .hero-guardian .leg {
                            background: linear-gradient(180deg, #f8fafc, #cbd5e1);
                        }
                
                        .hero-guardian .cape {
                            display: block;
                            background: linear-gradient(180deg, rgba(250,204,21,0.95), rgba(245,158,11,0.82));
                        }
                
                        .hero-guardian .shield {
                            display: block;
                            background: linear-gradient(180deg, #fde68a, #f59e0b);
                            border: 2px solid #fff7cc;
                        }
                
                        .enemy-goblin .head,
                        .enemy-goblin .arm,
                        .enemy-goblin .leg {
                            background: #65a30d;
                        }
                
                        .enemy-goblin .torso {
                            background: linear-gradient(180deg, #4d7c0f, #3f6212);
                        }
                
                        .enemy-goblin .weapon {
                            width: 8px;
                            height: 54px;
                            background: linear-gradient(180deg, #d1d5db, #4b5563);
                        }
                
                        .enemy-goblin .weapon::before {
                            width: 14px;
                            left: -3px;
                            background: #6b7280;
                        }
                
                        .enemy-orc .head {
                            width: 44px;
                            height: 44px;
                            left: 38px;
                            background: #3f6212;
                        }
                
                        .enemy-orc .torso {
                            left: 28px;
                            width: 64px;
                            height: 58px;
                            background: linear-gradient(180deg, #7f1d1d, #450a0a);
                        }
                
                        .enemy-orc .arm,
                        .enemy-orc .leg {
                            width: 18px;
                            background: #4d7c0f;
                        }
                
                        .enemy-orc .weapon {
                            width: 14px;
                            height: 78px;
                            background: linear-gradient(180deg, #d1d5db, #6b7280);
                        }
                
                        .enemy-orc .weapon::before {
                            top: 8px;
                            left: -10px;
                            width: 30px;
                            height: 12px;
                            background: #9ca3af;
                        }
                
                        .enemy-dragon .head {
                            width: 48px;
                            height: 34px;
                            left: 36px;
                            top: 18px;
                            border-radius: 18px;
                            background: #7c3aed;
                        }
                
                        .enemy-dragon .torso {
                            left: 22px;
                            width: 76px;
                            height: 56px;
                            top: 50px;
                            background: linear-gradient(180deg, #8b5cf6, #5b21b6);
                        }
                
                        .enemy-dragon .arm,
                        .enemy-dragon .leg {
                            width: 18px;
                            background: #7c3aed;
                        }
                
                        .enemy-dragon .weapon {
                            display: none;
                        }
                
                        .enemy-dragon .horn,
                        .enemy-dragon .wing,
                        .enemy-dragon .tail {
                            display: block;
                        }
                
                        .enemy-dragon .horn {
                            background: #f5f3ff;
                        }
                
                        .enemy-dragon .wing {
                            background: linear-gradient(180deg, rgba(192,132,252,0.95), rgba(91,33,182,0.88));
                        }
                
                        .enemy-dragon .tail {
                            background: linear-gradient(90deg, #8b5cf6, #4c1d95);
                        }
                
                        .fighter.attack-hero {
                            transform: translateX(92px) scale(1.06);
                        }
                
                        .fighter.attack-enemy {
                            transform: translateX(-92px) scale(1.06);
                        }
                
                        .fighter.hit {
                            filter: brightness(1.8) saturate(1.2);
                        }
                
                        .impact-ring {
                            position: absolute;
                            width: 90px;
                            height: 90px;
                            border-radius: 50%;
                            border: 4px solid rgba(255,255,255,0.85);
                            opacity: 0;
                            transform: scale(0.5);
                            pointer-events: none;
                        }
                
                        .hero-impact {
                            left: 175px;
                            bottom: 170px;
                        }
                
                        .enemy-impact {
                            right: 175px;
                            bottom: 170px;
                        }
                
                        .impact-show {
                            animation: impactPulse 0.45s ease;
                        }
                
                        @keyframes impactPulse {
                            0% {
                                opacity: 0.9;
                                transform: scale(0.45);
                            }
                            100% {
                                opacity: 0;
                                transform: scale(1.35);
                            }
                        }
                
                        .damage-text {
                            position: absolute;
                            font-size: 34px;
                            font-weight: bold;
                            opacity: 0;
                            pointer-events: none;
                            text-shadow: 0 3px 10px rgba(0,0,0,0.55);
                        }
                
                        .hero-damage {
                            left: 175px;
                            bottom: 280px;
                            color: #fecaca;
                        }
                
                        .enemy-damage {
                            right: 175px;
                            bottom: 280px;
                            color: #fecaca;
                        }
                
                        .damage-show {
                            animation: floatDamage 0.85s ease forwards;
                        }
                
                        @keyframes floatDamage {
                            0% {
                                opacity: 0;
                                transform: translateY(10px) scale(0.85);
                            }
                            20% {
                                opacity: 1;
                                transform: translateY(0) scale(1.05);
                            }
                            100% {
                                opacity: 0;
                                transform: translateY(-68px) scale(1);
                            }
                        }
                
                        .battle-log {
                            margin-top: 16px;
                            min-height: 170px;
                            max-height: 170px;
                            overflow-y: auto;
                            white-space: pre-wrap;
                            background: #020617;
                            border-radius: 18px;
                            border: 1px solid rgba(255, 255, 255, 0.10);
                            padding: 15px;
                            color: #e2e8f0;
                            font-size: 14px;
                            line-height: 1.55;
                        }
                
                        .footer-note {
                            margin-top: 10px;
                            color: var(--text-soft);
                            font-size: 13px;
                        }
                
                        @media (max-width: 1120px) {
                            .layout {
                                grid-template-columns: 1fr;
                            }
                
                            .arena {
                                height: 540px;
                            }
                        }
                
                        @media (max-width: 760px) {
                            .container {
                                padding: 16px;
                            }
                
                            .title h1 {
                                font-size: 32px;
                            }
                
                            .btn-grid,
                            .hero-stats {
                                grid-template-columns: 1fr;
                            }
                
                            .health-card {
                                width: calc(50% - 24px);
                            }
                
                            .fighter {
                                width: 130px;
                                height: 130px;
                            }
                
                            .hero {
                                left: 24px;
                            }
                
                            .enemy {
                                right: 24px;
                            }
                
                            .hero-shadow {
                                left: 20px;
                            }
                
                            .enemy-shadow {
                                right: 20px;
                            }
                
                            .fighter-name {
                                bottom: 255px;
                                width: 135px;
                                font-size: 17px;
                            }
                
                            .hero-name {
                                left: 24px;
                            }
                
                            .enemy-name {
                                right: 24px;
                            }
                        }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="title">
                            <h1>RPG Decorator Battle Arena</h1>
                            <p>Build your hero with decorators and watch the fight in a polished 2D battlefield.</p>
                        </div>
                
                        <div class="layout">
                            <div class="panel">
                                <h2>Hero Builder</h2>
                                <div class="muted">
                                    Select equipment, powers, and buffs. Each item wraps the hero and changes the stats dynamically using the Decorator Pattern.
                                </div>
                
                                <div class="options">
                                    <label class="option"><input type="checkbox" name="item" value="steelArmor"> Steel Armor</label>
                                    <label class="option"><input type="checkbox" name="item" value="shadowBlade"> Shadow Blade</label>
                                    <label class="option"><input type="checkbox" name="item" value="firePower"> Fire Power</label>
                                    <label class="option"><input type="checkbox" name="item" value="speedBuff"> Speed Buff</label>
                                    <label class="option"><input type="checkbox" name="item" value="guardianBlessing"> Guardian Blessing</label>
                                </div>
                
                                <label class="select-label" for="enemySelect">Select an enemy</label>
                                <select id="enemySelect">
                                    <option value="goblin">Goblin Scout</option>
                                    <option value="orc">Orc Warrior</option>
                                    <option value="dragon">Ancient Dragon</option>
                                </select>
                
                                <div class="btn-grid">
                                    <button id="previewBtn" class="btn-primary" onclick="previewHero()">Preview Hero</button>
                                    <button id="battleBtn" class="btn-secondary" onclick="startBattle()">Start Battle</button>
                                </div>
                
                                <div id="heroStats" class="hero-stats"></div>
                                <div id="winnerBox"></div>
                            </div>
                
                            <div class="panel arena-panel">
                                <div class="arena-header">
                                    <h2>Battlefield</h2>
                                    <div id="statusPill" class="status-pill">Ready to fight</div>
                                </div>
                
                                <div class="arena">
                                    <div class="health-card hero-health-card">
                                        <div class="health-top">
                                            <strong id="heroLabel">Valen</strong>
                                            <span id="heroPowerText">Power: 0</span>
                                        </div>
                                        <div class="hp-bar">
                                            <div id="heroBar" class="hp-fill"></div>
                                        </div>
                                        <div id="heroHpText">HP: 120 / 120</div>
                                    </div>
                
                                    <div class="health-card enemy-health-card">
                                        <div class="health-top">
                                            <strong id="enemyLabel">Goblin Scout</strong>
                                            <span id="enemyTypeText">Enemy</span>
                                        </div>
                                        <div class="hp-bar">
                                            <div id="enemyBar" class="hp-fill"></div>
                                        </div>
                                        <div id="enemyHpText">HP: 90 / 90</div>
                                    </div>
                
                                    <div class="ground-shadow hero-shadow"></div>
                                    <div class="ground-shadow enemy-shadow"></div>
                
                                    <div id="heroArenaName" class="fighter-name hero-name">Valen</div>
                                    <div id="enemyArenaName" class="fighter-name enemy-name">Goblin Scout</div>
                
                                    <div id="heroFighter" class="fighter hero hero-knight">
                                        <div class="sprite">
                                            <div class="cape"></div>
                                            <div class="horn horn-left"></div>
                                            <div class="horn horn-right"></div>
                                            <div class="wing wing-left"></div>
                                            <div class="wing wing-right"></div>
                                            <div class="tail"></div>
                                            <div class="head"></div>
                                            <div class="torso"></div>
                                            <div class="arm arm-left"></div>
                                            <div class="arm arm-right"></div>
                                            <div class="leg leg-left"></div>
                                            <div class="leg leg-right"></div>
                                            <div class="weapon"></div>
                                            <div class="shield"></div>
                                        </div>
                                    </div>
                
                                    <div id="enemyFighter" class="fighter enemy enemy-goblin">
                                        <div class="sprite">
                                            <div class="cape"></div>
                                            <div class="horn horn-left"></div>
                                            <div class="horn horn-right"></div>
                                            <div class="wing wing-left"></div>
                                            <div class="wing wing-right"></div>
                                            <div class="tail"></div>
                                            <div class="head"></div>
                                            <div class="torso"></div>
                                            <div class="arm arm-left"></div>
                                            <div class="arm arm-right"></div>
                                            <div class="leg leg-left"></div>
                                            <div class="leg leg-right"></div>
                                            <div class="weapon"></div>
                                            <div class="shield"></div>
                                        </div>
                                    </div>
                
                                    <div id="heroDamage" class="damage-text hero-damage">-0</div>
                                    <div id="enemyDamage" class="damage-text enemy-damage">-0</div>
                
                                    <div id="heroImpact" class="impact-ring hero-impact"></div>
                                    <div id="enemyImpact" class="impact-ring enemy-impact"></div>
                                </div>
                
                                <div id="battleLog" class="battle-log">No battle started yet.</div>
                                <div class="footer-note">Tip: combine buffs and powers to create stronger hero builds.</div>
                            </div>
                        </div>
                    </div>
                
                    <script>
                        let battleRunning = false;
                
                        function selectedItems() {
                            return Array.from(document.querySelectorAll('input[name="item"]:checked'))
                                .map(function (item) {
                                    return item.value;
                                });
                        }
                
                        function heroClass(description) {
                            const text = description.toLowerCase();
                
                            if (text.includes("fire power")) {
                                return "hero-mage";
                            }
                            if (text.includes("shadow blade")) {
                                return "hero-assassin";
                            }
                            if (text.includes("guardian blessing")) {
                                return "hero-guardian";
                            }
                            return "hero-knight";
                        }
                
                        function enemyClass(name) {
                            const text = name.toLowerCase();
                
                            if (text.includes("dragon")) {
                                return "enemy-dragon";
                            }
                            if (text.includes("orc")) {
                                return "enemy-orc";
                            }
                            return "enemy-goblin";
                        }
                
                        function enemyLabelType(name) {
                            const text = name.toLowerCase();
                
                            if (text.includes("dragon")) {
                                return "Boss";
                            }
                            if (text.includes("orc")) {
                                return "Warrior";
                            }
                            return "Scout";
                        }
                
                        function setButtonsDisabled(value) {
                            document.getElementById("previewBtn").disabled = value;
                            document.getElementById("battleBtn").disabled = value;
                        }
                
                        function setStatus(text) {
                            document.getElementById("statusPill").textContent = text;
                        }
                
                        function renderHeroStats(data) {
                            document.getElementById("heroStats").innerHTML = `
                                <div class="stat">
                                    <strong>Name</strong>
                                    ${data.name}
                                </div>
                                <div class="stat">
                                    <strong>Power Score</strong>
                                    ${data.powerScore}
                                </div>
                                <div class="stat">
                                    <strong>Health</strong>
                                    ${data.health}
                                </div>
                                <div class="stat">
                                    <strong>Attack</strong>
                                    ${data.attack}
                                </div>
                                <div class="stat">
                                    <strong>Defense</strong>
                                    ${data.defense}
                                </div>
                                <div class="stat">
                                    <strong>Magic</strong>
                                    ${data.magic}
                                </div>
                                <div class="stat">
                                    <strong>Speed</strong>
                                    ${data.speed}
                                </div>
                                <div class="stat build-box">
                                    <strong>Build</strong>
                                    ${data.description}
                                </div>
                            `;
                        }
                
                        function setHealthBar(barId, current, max) {
                            const fill = document.getElementById(barId);
                            const percent = Math.max(0, Math.min(100, (current / max) * 100));
                            fill.style.width = percent + "%";
                
                            if (percent > 60) {
                                fill.style.background = "linear-gradient(90deg, #22c55e, #84cc16)";
                            } else if (percent > 30) {
                                fill.style.background = "linear-gradient(90deg, #f59e0b, #facc15)";
                            } else {
                                fill.style.background = "linear-gradient(90deg, #ef4444, #f87171)";
                            }
                        }
                
                        function setupArena(heroData, enemyData) {
                            document.getElementById("heroLabel").textContent = heroData.name;
                            document.getElementById("heroArenaName").textContent = heroData.name;
                            document.getElementById("heroPowerText").textContent = "Power: " + (heroData.powerScore || 0);
                
                            document.getElementById("enemyLabel").textContent = enemyData.name;
                            document.getElementById("enemyArenaName").textContent = enemyData.name;
                            document.getElementById("enemyTypeText").textContent = enemyLabelType(enemyData.name);
                
                            document.getElementById("heroFighter").className = "fighter hero " + heroClass(heroData.description || "");
                            document.getElementById("enemyFighter").className = "fighter enemy " + enemyClass(enemyData.name);
                
                            setHealthBar("heroBar", heroData.health, heroData.health);
                            setHealthBar("enemyBar", enemyData.health, enemyData.health);
                
                            document.getElementById("heroHpText").textContent = `HP: ${heroData.health} / ${heroData.health}`;
                            document.getElementById("enemyHpText").textContent = `HP: ${enemyData.health} / ${enemyData.health}`;
                        }
                
                        function wait(ms) {
                            return new Promise(resolve => setTimeout(resolve, ms));
                        }
                
                        async function previewHero() {
                            if (battleRunning) {
                                return;
                            }
                
                            const items = selectedItems().join(",");
                            const response = await fetch("/api/preview?items=" + encodeURIComponent(items));
                            const data = await response.json();
                
                            renderHeroStats(data);
                
                            const enemySelect = document.getElementById("enemySelect");
                            const enemyName = enemySelect.options[enemySelect.selectedIndex].text;
                
                            setupArena(
                                {
                                    name: data.name,
                                    description: data.description,
                                    health: data.health,
                                    powerScore: data.powerScore
                                },
                                {
                                    name: enemyName,
                                    health: enemySelect.value === "dragon" ? 220 : enemySelect.value === "orc" ? 140 : 90
                                }
                            );
                
                            document.getElementById("winnerBox").innerHTML = "";
                            document.getElementById("battleLog").textContent = "Hero preview ready.";
                            setStatus("Preview updated");
                        }
                
                        function resetDamageEffects() {
                            document.getElementById("heroDamage").classList.remove("damage-show");
                            document.getElementById("enemyDamage").classList.remove("damage-show");
                            document.getElementById("heroImpact").classList.remove("impact-show");
                            document.getElementById("enemyImpact").classList.remove("impact-show");
                        }
                
                        async function animateAttack(attacker, damage, heroCurrent, heroMax, enemyCurrent, enemyMax, actionText) {
                            const hero = document.getElementById("heroFighter");
                            const enemy = document.getElementById("enemyFighter");
                            const heroDamage = document.getElementById("heroDamage");
                            const enemyDamage = document.getElementById("enemyDamage");
                            const heroImpact = document.getElementById("heroImpact");
                            const enemyImpact = document.getElementById("enemyImpact");
                            const battleLog = document.getElementById("battleLog");
                
                            battleLog.textContent += "\\n" + actionText;
                            battleLog.scrollTop = battleLog.scrollHeight;
                
                            resetDamageEffects();
                
                            if (attacker === "hero") {
                                hero.classList.add("attack-hero");
                                await wait(220);
                                hero.classList.remove("attack-hero");
                
                                enemy.classList.add("hit");
                                enemyDamage.textContent = "-" + damage;
                                enemyDamage.classList.add("damage-show");
                                enemyImpact.classList.add("impact-show");
                
                                setHealthBar("enemyBar", enemyCurrent, enemyMax);
                                document.getElementById("enemyHpText").textContent = `HP: ${enemyCurrent} / ${enemyMax}`;
                
                                await wait(430);
                                enemy.classList.remove("hit");
                                enemyDamage.classList.remove("damage-show");
                                enemyImpact.classList.remove("impact-show");
                            } else {
                                enemy.classList.add("attack-enemy");
                                await wait(220);
                                enemy.classList.remove("attack-enemy");
                
                                hero.classList.add("hit");
                                heroDamage.textContent = "-" + damage;
                                heroDamage.classList.add("damage-show");
                                heroImpact.classList.add("impact-show");
                
                                setHealthBar("heroBar", heroCurrent, heroMax);
                                document.getElementById("heroHpText").textContent = `HP: ${heroCurrent} / ${heroMax}`;
                
                                await wait(430);
                                hero.classList.remove("hit");
                                heroDamage.classList.remove("damage-show");
                                heroImpact.classList.remove("impact-show");
                            }
                
                            await wait(180);
                        }
                
                        async function startBattle() {
                            if (battleRunning) {
                                return;
                            }
                
                            battleRunning = true;
                            setButtonsDisabled(true);
                            setStatus("Battle running");
                
                            document.getElementById("winnerBox").innerHTML = "";
                            document.getElementById("battleLog").textContent = "Battle started...";
                
                            try {
                                const items = selectedItems().join(",");
                                const enemy = document.getElementById("enemySelect").value;
                
                                const response = await fetch("/api/battle?items=" + encodeURIComponent(items) + "&enemy=" + encodeURIComponent(enemy));
                                const data = await response.json();
                
                                renderHeroStats({
                                    name: data.heroName,
                                    description: data.heroDescription,
                                    health: data.heroHealth,
                                    attack: data.heroAttack,
                                    defense: data.heroDefense,
                                    magic: data.heroMagic,
                                    speed: data.heroSpeed,
                                    powerScore: data.heroPowerScore
                                });
                
                                setupArena(
                                    {
                                        name: data.heroName,
                                        description: data.heroDescription,
                                        health: data.heroHealth,
                                        powerScore: data.heroPowerScore
                                    },
                                    {
                                        name: data.enemyName,
                                        health: data.enemyHealth
                                    }
                                );
                
                                document.getElementById("battleLog").textContent = `${data.heroName} vs ${data.enemyName}`;
                
                                for (const event of data.events) {
                                    await animateAttack(
                                        event.attacker,
                                        event.damage,
                                        event.heroHealth,
                                        data.heroHealth,
                                        event.enemyHealth,
                                        data.enemyHealth,
                                        event.actionText
                                    );
                                }
                
                                document.getElementById("winnerBox").innerHTML = `
                                    <div class="winner-box">
                                        <strong>Winner:</strong> ${data.winner}<br>
                                        <strong>Hero Remaining HP:</strong> ${data.heroRemainingHealth}<br>
                                        <strong>Enemy Remaining HP:</strong> ${data.enemyRemainingHealth}
                                    </div>
                                `;
                
                                setStatus("Battle finished");
                            } catch (error) {
                                document.getElementById("battleLog").textContent = "An error occurred while running the battle.";
                                setStatus("Error");
                            } finally {
                                battleRunning = false;
                                setButtonsDisabled(false);
                            }
                        }
                
                        document.getElementById("enemySelect").addEventListener("change", function () {
                            if (!battleRunning) {
                                previewHero();
                            }
                        });
                
                        document.querySelectorAll('input[name="item"]').forEach(function (checkbox) {
                            checkbox.addEventListener("change", function () {
                                if (!battleRunning) {
                                    previewHero();
                                }
                            });
                        });
                
                        previewHero();
                    </script>
                </body>
                </html>
                """;
    }
}