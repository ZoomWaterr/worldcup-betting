package com.ldy.match.controller;

import com.ldy.common.Result;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

/**
 * AI-powered score prediction endpoint.
 *
 * Supports Gemini (native API) and any OpenAI-compatible provider.
 * Features per-IP sliding-window rate limiting and in-memory TTL cache.
 *
 * Configuration via environment variables (same names as the reference frontend):
 *   AI_PROVIDER              = gemini | openai  (default: gemini)
 *   GEMINI_API_KEY           = ...
 *   GEMINI_API_BASE_URL      = https://generativelanguage.googleapis.com  (optional)
 *   GEMINI_MODEL             = gemini-3-flash-preview  (optional)
 *   OPENAI_API_KEY           = ...
 *   OPENAI_API_BASE_URL      = https://api.openai.com/v1  (optional)
 *   OPENAI_MODEL             = gpt-4.1-mini  (optional)
 *   AI_SCORE_ENABLED         = true  (set to false to disable)
 *   AI_SCORE_RPM             = 8     (requests per minute per IP)
 *   AI_SCORE_CACHE_TTL_MIN   = 720   (cache TTL in minutes, default 12h)
 */
@RestController
public class AiScoreController {

    /* ---- config ---- */
    private static final String PROVIDER = env("AI_PROVIDER", "gemini").toLowerCase();
    private static final boolean ENABLED = !"false".equalsIgnoreCase(env("AI_SCORE_ENABLED", "true"));

    private static final String GEMINI_KEY = env("GEMINI_API_KEY", "");
    private static final String GEMINI_BASE = env("GEMINI_API_BASE_URL", "https://generativelanguage.googleapis.com");
    private static final String GEMINI_MODEL = env("GEMINI_MODEL", "gemini-3-flash-preview");

    private static final String OPENAI_KEY = env("OPENAI_API_KEY", "");
    private static final String OPENAI_BASE = env("OPENAI_API_BASE_URL", "https://api.openai.com/v1");
    private static final String OPENAI_MODEL = env("OPENAI_MODEL", "gpt-4.1-mini");

    private static final int REQUEST_LIMIT = Math.max(1, parseInt(env("AI_SCORE_RPM", "8"), 8));
    private static final long CACHE_TTL_MS = Math.max(60_000,
            parseInt(env("AI_SCORE_CACHE_TTL_MIN", "720"), 720) * 60_000L);

    /* ---- state ---- */
    private static final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();
    private static final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final com.fasterxml.jackson.databind.ObjectMapper json = new com.fasterxml.jackson.databind.ObjectMapper();

    /* ---- API ---- */

    @PostMapping("/match/ai-score")
    public CompletableFuture<Result<?>> aiScore(@RequestBody Map<String, Object> body,
                                                 @RequestHeader(value = "X-Real-IP", required = false) String realIp,
                                                 @RequestHeader(value = "X-Forwarded-For", required = false) String fwd,
                                                 javax.servlet.http.HttpServletRequest req) {
        if (!ENABLED)
            return CompletableFuture.completedFuture(Result.error("AI 服务已停用"));

        String matchId = body != null ? String.valueOf(body.getOrDefault("matchId", "")) : "";
        String teamA = body != null ? (String) body.getOrDefault("teamA", "") : "";
        String teamB = body != null ? (String) body.getOrDefault("teamB", "") : "";

        if (matchId.isEmpty() && (teamA.isEmpty() || teamB.isEmpty()))
            return CompletableFuture.completedFuture(Result.error("请提供 matchId 或 teamA+teamB"));

        // rate limit
        String ip = realIp != null ? realIp : (fwd != null ? fwd.split(",")[0].trim() : req.getRemoteAddr());
        if (!allow(ip))
            return CompletableFuture.completedFuture(Result.error("请求过于频繁，请稍后再试"));

        // cache key
        String cacheKey = PROVIDER + ":" + (matchId.isEmpty() ? teamA + "::" + teamB : matchId);
        CacheEntry cached = cache.get(cacheKey);
        if (cached != null && cached.expiresAt > System.currentTimeMillis()) {
            return CompletableFuture.completedFuture(Result.success(cached.data));
        }

        // resolve team names: if matchId provided, we'd look up via MatchService —
        // but AiScoreController runs in same JVM so caller is expected to pass teamA/teamB.
        // For simplicity, we require teamA/teamB.
        if (teamA.isEmpty() || teamB.isEmpty())
            return CompletableFuture.completedFuture(Result.error("请提供 teamA 和 teamB"));

        String apiKey = "openai".equals(PROVIDER) ? OPENAI_KEY : GEMINI_KEY;
        if (apiKey.isEmpty())
            return CompletableFuture.completedFuture(Result.error("AI 服务尚未配置 API Key"));

        // build rich prompt
        com.ldy.match.predict.PredictionResult stat =
                com.ldy.match.predict.EloPredictor.predict(teamA, teamB);
        com.ldy.match.predict.TeamProfile pa =
                com.ldy.match.predict.TeamProfileRepository.getOrDefault(teamA);
        com.ldy.match.predict.TeamProfile pb =
                com.ldy.match.predict.TeamProfileRepository.getOrDefault(teamB);
        com.ldy.match.predict.HeadToHead h2h =
                com.ldy.match.predict.TeamProfileRepository.getHeadToHead(pa, pb);

        String prompt = buildPrompt(teamA, teamB, pa, pb, stat, h2h);

        return CompletableFuture.supplyAsync(() -> {
            try {
                Map<String, Object> aiResult = "openai".equals(PROVIDER)
                        ? callOpenAi(prompt, apiKey)
                        : callGemini(prompt, apiKey);

                // wrap with statistical context
                Map<String, Object> wrapped = new LinkedHashMap<>(aiResult);
                wrapped.put("statisticalPrediction", stat);
                wrapped.put("model", "openai".equals(PROVIDER) ? OPENAI_MODEL : GEMINI_MODEL);

                cache.put(cacheKey, new CacheEntry(wrapped, System.currentTimeMillis() + CACHE_TTL_MS));
                return Result.success(wrapped);
            } catch (Exception e) {
                return Result.error("AI 暂时无法完成预测：" + e.getMessage());
            }
        });
    }

    /* ---- rate limiter (sliding window) ---- */

    private boolean allow(String ip) {
        long now = System.currentTimeMillis();
        TokenBucket b = buckets.computeIfAbsent(ip, k -> new TokenBucket(now));
        synchronized (b) {
            // reset window if >60s
            if (now - b.windowStart > 60_000) {
                b.windowStart = now;
                b.count = 1;
                return true;
            }
            b.count++;
            return b.count <= REQUEST_LIMIT;
        }
    }

    /* ---- prompt builder ---- */

    private String buildPrompt(

          String teamA, String teamB, com.ldy.match.predict.TeamProfile pa,
                               com.ldy.match.predict.TeamProfile pb,
                               com.ldy.match.predict.PredictionResult stat,
                               com.ldy.match.predict.HeadToHead h2h) {
        return "你是一名谨慎的国际足球赛前分析师。请只依据下方提供的数据，预测一场 2026 世界杯小组赛的比分。\n"
            + "不要假设未提供的伤病、阵容、天气或新闻。比分预测必须与胜平负概率大体一致，并明确不确定性。\n"
            + "\n"
            + "比赛：" + teamA + " vs " + teamB + "\n"
            + "\n"
            + "长期实力：\n"
            + "- " + pa.getName() + ": Elo " + Math.round(pa.getEloRating()) + "\n"
            + "- " + pb.getName() + ": Elo " + Math.round(pb.getEloRating()) + "\n"
            + "\n"
            + "近期与攻防特征：\n"
            + "- " + pa.getName() + ": 状态 " + round2(pa.getRecentForm())
                + ", 进攻指数 " + round2(pa.getAttackIndex())
                + ", 防守指数 " + round2(pa.getDefenseIndex()) + "\n"
            + "- " + pb.getName() + ": 状态 " + round2(pb.getRecentForm())
                + ", 进攻指数 " + round2(pb.getAttackIndex())
                + ", 防守指数 " + round2(pb.getDefenseIndex()) + "\n"
            + "\n"
            + "本地统计模型：\n"
            + "- 胜平负：" + teamA + " " + Math.round(stat.getWinA() * 100) + "%"
                + " / 平局 " + Math.round(stat.getDraw() * 100) + "%"
                + " / " + teamB + " " + Math.round(stat.getWinB() * 100) + "%\n"
            + "- 可信度：" + stat.getConfidence() + "%\n"
            + "- 预期进球：" + teamA + " " + round2(stat.getExpectedHomeGoals())
                + " / " + teamB + " " + round2(stat.getExpectedAwayGoals()) + "\n"
            + "\n"
            + "历史交锋：\n"
            + "- " + (h2h != null ? h2h.description : "暂无直接交锋记录") + "\n"
            + "\n"
            + "返回简洁中文 JSON。给出一个最推荐比分，并分别提供主胜、平局、客胜三个比分剧本。\n"
            + "confidence 为 0-100 的整数。";
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    /* ---- Gemini ---- */

    @SuppressWarnings("unchecked")
    private Map<String, Object> callGemini(String prompt, String apiKey) throws IOException, InterruptedException {
        String url = GEMINI_BASE.replaceAll("/+$", "") + "/v1beta/models/" + GEMINI_MODEL + ":generateContent";

        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("temperature", 0.35);
        generationConfig.put("responseMimeType", "application/json");

        Map<String, Object> reqBody = new LinkedHashMap<>();
        reqBody.put("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))));
        reqBody.put("generationConfig", generationConfig);

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("x-goog-api-key", apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(reqBody)))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        Map<String, Object> data = json.readValue(resp.body(), Map.class);

        if (resp.statusCode() != 200) {
            Map<String, Object> err = (Map<String, Object>) data.getOrDefault("error", Map.of());
            throw new IOException("Gemini 请求失败: " + err.getOrDefault("message", "status=" + resp.statusCode()));
        }

        List<Map<String, Object>> candidates = (List<Map<String, Object>>) data.getOrDefault("candidates", List.of());
        if (candidates.isEmpty()) throw new IOException("Gemini 未返回预测");
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).getOrDefault("content", Map.of());
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.getOrDefault("parts", List.of());
        if (parts.isEmpty()) throw new IOException("Gemini 未返回预测文本");
        String text = (String) parts.get(0).getOrDefault("text", "");
        if (text.isEmpty()) throw new IOException("Gemini 返回空预测");

        return json.readValue(text.trim(), Map.class);
    }

    /* ---- OpenAI-compatible ---- */

    @SuppressWarnings("unchecked")
    private Map<String, Object> callOpenAi(String prompt, String apiKey) throws IOException, InterruptedException {
        String url = OPENAI_BASE.replaceAll("/+$", "") + "/chat/completions";

        Map<String, Object> sysMsg = new LinkedHashMap<>();
        sysMsg.put("role", "system");
        sysMsg.put("content", "你是谨慎的国际足球赛前分析师。必须只返回合法 JSON，不要使用 Markdown。");

        Map<String, Object> userMsg = new LinkedHashMap<>();
        userMsg.put("role", "user");
        userMsg.put("content", prompt);

        Map<String, Object> reqBody = new LinkedHashMap<>();
        reqBody.put("model", OPENAI_MODEL);
        reqBody.put("temperature", 0.35);
        reqBody.put("response_format", Map.of("type", "json_object"));
        reqBody.put("messages", List.of(sysMsg, userMsg));

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(reqBody)))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
        Map<String, Object> data = json.readValue(resp.body(), Map.class);

        if (resp.statusCode() != 200) {
            Map<String, Object> err = (Map<String, Object>) data.getOrDefault("error", Map.of());
            throw new IOException("OpenAI 请求失败: " + err.getOrDefault("message", "status=" + resp.statusCode()));
        }

        List<Map<String, Object>> choices = (List<Map<String, Object>>) data.getOrDefault("choices", List.of());
        if (choices.isEmpty()) throw new IOException("OpenAI 未返回预测");
        Map<String, Object> message = (Map<String, Object>) choices.get(0).getOrDefault("message", Map.of());
        String text = (String) message.getOrDefault("content", "");
        if (text == null || text.isEmpty()) throw new IOException("OpenAI 返回空预测");

        return json.readValue(text.trim().replaceFirst("^```json\\s*", "").replaceFirst("\\s*```$", ""), Map.class);
    }

    /* ---- helpers ---- */

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return v != null ? v : def;
    }

    private static int parseInt(String s, int def) {
        try { return Integer.parseInt(s); } catch (NumberFormatException e) { return def; }
    }

    static class TokenBucket { long windowStart; int count; TokenBucket(long ws) { this.windowStart = ws; this.count = 1; } }
    static class CacheEntry { Map<String, Object> data; long expiresAt; CacheEntry(Map<String, Object> d, long e) { this.data = d; this.expiresAt = e; } }
}
