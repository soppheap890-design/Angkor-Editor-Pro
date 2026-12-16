package com.angkor.editor.ai;

import android.os.Handler;
import android.os.Looper;
import com.example.BuildConfig;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class AiGeminiService {

    public interface AiCallback {
        void onResult(String responseText);
        void onError(String errorMessage);
    }

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(25, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .build();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public static boolean isApiKeyConfigured() {
        String key = BuildConfig.GEMINI_API_KEY;
        return key != null && !key.trim().isEmpty() && !"MY_GEMINI_API_KEY".equals(key.trim());
    }

    public void generateEditingPlan(final String prompt, final String style, final String duration, final String aspect, final AiCallback callback) {
        String fullPrompt = "You are a professional mobile video director for Angkor Editor. "
                + "Create a structured video editing plan in both Khmer and English for:\n"
                + "- Prompt: " + prompt + "\n"
                + "- Editing Style: " + style + "\n"
                + "- Duration: " + duration + "\n"
                + "- Aspect Ratio: " + aspect + "\n"
                + "Include: 1) Scene breakdown & pacing, 2) Recommended color filter & transitions, "
                + "3) Music mood, 4) Sample bilingual subtitles.";
        callGemini(fullPrompt, callback);
    }

    public void runSmartTool(final String toolName, final String projectContext, final AiCallback callback) {
        String fullPrompt = "Act as an AI video editing assistant inside Angkor Editor. "
                + "Provide concrete, actionable settings for tool: " + toolName + ".\n"
                + "Project details: " + projectContext + "\n"
                + "Respond concisely with Khmer and English guidance.";
        callGemini(fullPrompt, callback);
    }

    private void callGemini(final String textPrompt, final AiCallback callback) {
        if (!isApiKeyConfigured()) {
            mainHandler.post(new Runnable() {
                @Override
                public void run() {
                    callback.onError("GEMINI_API_KEY is not configured. Please add GEMINI_API_KEY in the AI Studio Secrets panel.");
                }
            });
            return;
        }

        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject part = new JSONObject();
                    part.put("text", textPrompt);
                    JSONArray parts = new JSONArray();
                    parts.put(part);
                    JSONObject content = new JSONObject();
                    content.put("parts", parts);
                    JSONArray contents = new JSONArray();
                    contents.put(content);
                    JSONObject payload = new JSONObject();
                    payload.put("contents", contents);

                    String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key="
                            + BuildConfig.GEMINI_API_KEY;

                    Request request = new Request.Builder()
                            .url(url)
                            .post(RequestBody.create(payload.toString(), MediaType.parse("application/json; charset=utf-8")))
                            .build();

                    Response response = client.newCall(request).execute();
                    String body = response.body() != null ? response.body().string() : "";
                    if (!response.isSuccessful()) {
                        final String err = "HTTP " + response.code() + ": " + body;
                        mainHandler.post(new Runnable() {
                            @Override
                            public void run() {
                                callback.onError(err);
                            }
                        });
                        return;
                    }

                    JSONObject json = new JSONObject(body);
                    JSONArray candidates = json.optJSONArray("candidates");
                    String output = "";
                    if (candidates != null && candidates.length() > 0) {
                        JSONObject c0 = candidates.getJSONObject(0);
                        JSONObject contentObj = c0.optJSONObject("content");
                        if (contentObj != null) {
                            JSONArray outParts = contentObj.optJSONArray("parts");
                            if (outParts != null && outParts.length() > 0) {
                                output = outParts.getJSONObject(0).optString("text", "");
                            }
                        }
                    }
                    final String finalOutput = output.isEmpty() ? "Empty AI response" : output;
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onResult(finalOutput);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override
                        public void run() {
                            callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
                        }
                    });
                }
            }
        });
    }
}
