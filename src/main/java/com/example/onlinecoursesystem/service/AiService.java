package com.example.onlinecoursesystem.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Collections;
import java.util.Arrays;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.HashSet;
import java.util.Set;
import java.util.Map;
import java.util.HashMap;
import java.nio.charset.StandardCharsets;

@Service
public class AiService {
    private static final Logger log = LoggerFactory.getLogger(AiService.class);
    private volatile String lastError;
    
    @Value("${ai.enabled:false}")
    private boolean enabled;
    
    @Value("${ai.provider:ollama}")
    private String provider;
    
    @Value("${ai.model:qwen3-vl:4b}")
    private String model;
    
    @Value("${ai.baseUrl:http://localhost:11434}")
    private String baseUrl;

    public String chat(String question) {
        return chat(null, question, 0.7); // 默认对话使用 0.7 温度
    }

    public String chat(String systemPrompt, String question) {
        return chat(systemPrompt, question, 0.0); // 默认为判定任务使用 0.0 温度
    }

    public String chat(String systemPrompt, String question, double temperature) {
        lastError = null;
        log.info("AI chat request: system={}, question={}, temperature={}, enabled={}, provider={}, model={}", 
                systemPrompt, question, temperature, enabled, provider, model);
        
        if (!enabled) {
            log.warn("AI is disabled");
            return null;
        }
        
        try {
            if ("ollama".equalsIgnoreCase(provider)) {
                return ollamaChat(systemPrompt, question, temperature);
            } else {
                return openaiChat(systemPrompt, question, temperature);
            }
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("AI chat error: {}", lastError, e);
            return null;
        }
    }

    private String ollamaChat(String systemPrompt, String question, double temperature) {
        try {
            String url = baseUrl + "/api/chat";
            log.info("Ollama URL: {}", url);
            
            String body = buildOllamaRequest(systemPrompt, question, temperature);
            log.info("Ollama request body: {}", body);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            
            HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            log.info("Ollama response status: {}, body: {}", response.statusCode(), response.body());
            
            if (response.statusCode() >= 400) {
                lastError = "status=" + response.statusCode() + ", body=" + response.body();
                log.warn("Ollama call failed: {}", lastError);
                return null;
            }
            
            return extractOllamaResponse(response.body());
            
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("Ollama chat error: {}", lastError);
            return null;
        }
    }

    private String buildOllamaRequest(String systemPrompt, String question, double temperature) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> request = new HashMap<>();
            request.put("model", model);
            request.put("stream", false);
            
            Map<String, Object> options = new HashMap<>();
            options.put("temperature", temperature);
            request.put("options", options);
            
            List<Map<String, String>> messages = new ArrayList<>();
            if (systemPrompt != null && !systemPrompt.isEmpty()) {
                Map<String, String> systemMsg = new HashMap<>();
                systemMsg.put("role", "system");
                systemMsg.put("content", systemPrompt);
                messages.add(systemMsg);
            }
            
            Map<String, String> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", question);
            messages.add(userMsg);
            
            request.put("messages", messages);
            
            return mapper.writeValueAsString(request);
        } catch (Exception e) {
            log.error("Build Ollama request failed: {}", e.getMessage());
            return "";
        }
    }

    private String extractOllamaResponse(String json) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(json);
            
            if (root.has("error")) {
                String msg = root.get("error").asText();
                log.warn("Ollama returned error: {}", msg);
                lastError = msg;
                return null;
            }
            
            if (root.has("message") && root.get("message").has("content")) {
                return root.get("message").get("content").asText();
            }
            
            return null;
        } catch (Exception e) {
            log.error("Parse Ollama JSON failed: {}", e.getMessage());
            lastError = e.getMessage();
            return null;
        }
    }

    private String openaiChat(String systemPrompt, String question, double temperature) {
        String key = System.getenv("OPENAI_API_KEY");
        if (key == null || key.isEmpty()) {
            log.warn("No OpenAI API key");
            return null;
        }
        
        try {
            String url = baseUrl + "/v1/chat/completions";
            String body = buildOpenAIRequest(systemPrompt, question, temperature);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Authorization", "Bearer " + key)
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            
            HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            
            if (response.statusCode() >= 400) {
                lastError = "status=" + response.statusCode();
                return null;
            }
            
            return extractOpenAIResponse(response.body());
            
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("OpenAI chat error: {}", lastError);
            return null;
        }
    }

    private String buildOpenAIRequest(String systemPrompt, String question, double temperature) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> request = new HashMap<>();
            request.put("model", model);
            request.put("temperature", temperature);
            
            List<Map<String, String>> messages = new ArrayList<>();
            if (systemPrompt != null && !systemPrompt.isEmpty()) {
                Map<String, String> systemMsg = new HashMap<>();
                systemMsg.put("role", "system");
                systemMsg.put("content", systemPrompt);
                messages.add(systemMsg);
            }
            
            Map<String, String> userMsg = new HashMap<>();
            userMsg.put("role", "user");
            userMsg.put("content", question);
            messages.add(userMsg);
            
            request.put("messages", messages);
            
            return mapper.writeValueAsString(request);
        } catch (Exception e) {
            log.error("Build OpenAI request failed: {}", e.getMessage());
            return "";
        }
    }

    private String extractOpenAIResponse(String json) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode root = mapper.readTree(json);
            
            if (root.has("choices") && root.get("choices").isArray() && root.get("choices").size() > 0) {
                JsonNode msg = root.get("choices").get(0).get("message");
                if (msg != null && msg.has("content")) {
                    return msg.get("content").asText();
                }
            }
            return null;
        } catch (Exception e) {
            log.error("Parse OpenAI JSON failed: {}", e.getMessage());
            return null;
        }
    }

    public String getLastError() {
        return lastError;
    }

    public String analyzeContentCategory(String content) {
        lastError = null;
        if (!enabled) {
            return null;
        }
        
        try {
            String prompt = "请分析以下课程内容，返回一个最准确的分类名称，只返回一个词，不要返回任何其他内容。例如：数学、计算机科学、物理学等。\n\n课程内容：\n" + content.substring(0, Math.min(content.length(), 500));
            
            if ("ollama".equalsIgnoreCase(provider)) {
                return ollamaAnalyze(prompt);
            } else {
                return openaiAnalyze(prompt);
            }
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("AI analyze content error: {}", lastError);
            return null;
        }
    }

    private String ollamaAnalyze(String prompt) {
        try {
            String url = baseUrl + "/api/generate";
            
            ObjectMapper mapper = new ObjectMapper();
            Map<String, Object> requestMap = new HashMap<>();
            requestMap.put("model", model);
            requestMap.put("prompt", prompt);
            requestMap.put("stream", false);
            
            Map<String, Object> options = new HashMap<>();
            options.put("temperature", 0.3);
            requestMap.put("options", options);
            
            String body = mapper.writeValueAsString(requestMap);
            
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json; charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            
            HttpResponse<String> response = HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            
            if (response.statusCode() >= 400) {
                lastError = "status=" + response.statusCode();
                return null;
            }
            
            JsonNode root = mapper.readTree(response.body());
            
            if (root.has("response")) {
                return root.get("response").asText().trim();
            }
            
            return null;
            
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("Ollama analyze error: {}", lastError);
            return null;
        }
    }

    private String openaiAnalyze(String prompt) {
        return chat(prompt);
    }

    public List<String> extractKeywords(String content, int limit) {
        lastError = null;
        if (!enabled) {
            log.info("AI is disabled, returning empty list");
            return Collections.emptyList();
        }
        
        try {
            log.info("Starting keyword extraction with limit: {}", limit);
            String prompt = "请从以下课程内容中提取最核心、最相关的" + limit + "个关键词或标签，每个标签不超过8个字，尽量简短，只提取与课程主题直接相关的核心概念，避免提取过于泛化的词（如'水'、'方法'等），用逗号分隔，不要其他内容。\n\n课程内容：\n" + content.substring(0, Math.min(content.length(), 1000));
            
            log.info("Generated prompt: {}", prompt.substring(0, Math.min(prompt.length(), 100)) + "...");
            
            String result;
            if ("ollama".equalsIgnoreCase(provider)) {
                result = ollamaAnalyze(prompt);
            } else {
                result = openaiAnalyze(prompt);
            }
            
            log.info("AI response: '{}'", result);
            
            if (result != null && !result.isEmpty()) {
                List<String> tags = new ArrayList<>();
                log.info("Splitting response by comma");
                // 处理中英文逗号和顿号分割
                Arrays.stream(result.split("[,，、]", -1))
                        .map(String::trim)
                        .filter(s -> !s.isEmpty())
                        .forEach(tag -> {
                            log.info("Processing tag: '{}'", tag);
                            // 处理长标签，将其分割成多个短标签
                            if (tag.length() > 10) {
                                log.info("Tag too long, splitting: '{}'", tag);
                                // 按空格分割长标签
                                String[] parts = tag.split("\\s+");
                                StringBuilder currentTag = new StringBuilder();
                                for (String part : parts) {
                                    log.info("Processing part: '{}'", part);
                                    if (currentTag.length() + part.length() + 1 <= 10) {
                                        if (currentTag.length() > 0) {
                                            currentTag.append(" ");
                                        }
                                        currentTag.append(part);
                                        log.info("Current tag: '{}'", currentTag);
                                    } else {
                                        if (currentTag.length() > 0) {
                                            tags.add(currentTag.toString());
                                            log.info("Added tag: '{}'", currentTag);
                                        }
                                        currentTag = new StringBuilder(part);
                                        log.info("New current tag: '{}'", currentTag);
                                    }
                                }
                                if (currentTag.length() > 0) {
                                    tags.add(currentTag.toString());
                                    log.info("Added final tag: '{}'", currentTag);
                                }
                            } else {
                                tags.add(tag);
                                log.info("Added tag: '{}'", tag);
                            }
                        });
                // 去重并限制数量
                List<String> distinctTags = tags.stream()
                        .distinct()
                        .limit(limit)
                        .collect(Collectors.toList());
                log.info("Final tags: {}", distinctTags);
                return distinctTags;
            } else {
                log.info("AI returned null or empty result");
                return Collections.emptyList();
            }
            
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("AI extract keywords error: {}", lastError);
            return Collections.emptyList();
        }
    }

    public static class QuizQuestion {
        private String questionText;
        private String optionA;
        private String optionB;
        private String optionC;
        private String optionD;
        private String correctOption;

        public String getQuestionText() { return questionText; }
        public void setQuestionText(String questionText) { this.questionText = questionText; }
        public String getOptionA() { return optionA; }
        public void setOptionA(String optionA) { this.optionA = optionA; }
        public String getOptionB() { return optionB; }
        public void setOptionB(String optionB) { this.optionB = optionB; }
        public String getOptionC() { return optionC; }
        public void setOptionC(String optionC) { this.optionC = optionC; }
        public String getOptionD() { return optionD; }
        public void setOptionD(String optionD) { this.optionD = optionD; }
        public String getCorrectOption() { return correctOption; }
        public void setCorrectOption(String correctOption) { this.correctOption = correctOption; }
    }

    public List<QuizQuestion> generateQuizQuestions(String content, int count) {
        lastError = null;
        if (!enabled) {
            log.info("AI is disabled, returning empty list");
            return Collections.emptyList();
        }

        try {
            log.info("Starting quiz question generation with count: {}", count);
            List<QuizQuestion> allQuestions = new ArrayList<>();
            Set<String> questionTexts = new HashSet<>();
            int attempts = 0;
            final int MAX_ATTEMPTS = 3;

            while (allQuestions.size() < count && attempts < MAX_ATTEMPTS) {
                attempts++;
                log.info("Attempt {} to generate questions", attempts);
                
                String prompt = "请根据以下课程内容生成" + (count - allQuestions.size()) + "道四选一的单选题。\n"
                        + "请直接返回纯JSON格式，不要任何其他文字，格式如下：\n"
                        + "[{\"questionText\":\"题干\",\"optionA\":\"选项A\",\"optionB\":\"选项B\",\"optionC\":\"选项C\",\"optionD\":\"选项D\",\"correctOption\":\"A\"}]\n"
                        + "correctOption只能是A、B、C或D。\n"
                        + "请确保生成的题目内容与之前生成的不同，避免重复。\n\n"
                        + "课程内容：\n" + content.substring(0, Math.min(content.length(), 2000));

                log.info("Generated prompt: {}", prompt.substring(0, Math.min(prompt.length(), 200)) + "...");

                String result;
                if ("ollama".equalsIgnoreCase(provider)) {
                    result = ollamaAnalyze(prompt);
                } else {
                    result = openaiAnalyze(prompt);
                }

                log.info("AI response: '{}'", result);

                if (result != null && !result.isEmpty()) {
                    List<QuizQuestion> newQuestions = parseQuizQuestions(result);
                    log.info("Successfully parsed {} new questions", newQuestions.size());

                    // 去重并添加到结果列表
                    for (QuizQuestion q : newQuestions) {
                        if (q.getQuestionText() != null && !q.getQuestionText().isEmpty() && !questionTexts.contains(q.getQuestionText())) {
                            questionTexts.add(q.getQuestionText());
                            allQuestions.add(q);
                            if (allQuestions.size() >= count) {
                                break;
                            }
                        }
                    }
                }
            }

            log.info("Final question count: {}", allQuestions.size());
            return allQuestions;
        } catch (Exception e) {
            lastError = e.getMessage();
            log.error("AI generate quiz questions error: {}", lastError, e);
            return Collections.emptyList();
        }
    }

    private List<QuizQuestion> parseQuizQuestions(String text) {
        List<QuizQuestion> questions = new ArrayList<>();
        
        log.info("Parsing quiz questions, raw text length: {}", text.length());
        log.info("Raw text preview: {}", text.substring(0, Math.min(text.length(), 500)));
        
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode rootNode = mapper.readTree(text);
            
            if (rootNode.isArray()) {
                for (JsonNode node : rootNode) {
                    QuizQuestion q = new QuizQuestion();
                    q.setQuestionText(node.has("questionText") ? node.get("questionText").asText() : "");
                    q.setOptionA(node.has("optionA") ? node.get("optionA").asText() : "");
                    q.setOptionB(node.has("optionB") ? node.get("optionB").asText() : "");
                    q.setOptionC(node.has("optionC") ? node.get("optionC").asText() : "");
                    q.setOptionD(node.has("optionD") ? node.get("optionD").asText() : "");
                    q.setCorrectOption(node.has("correctOption") ? node.get("correctOption").asText().toUpperCase() : "A");
                    
                    if (q.getQuestionText() != null && !q.getQuestionText().isEmpty()) {
                        questions.add(q);
                        log.info("Added parsed question: {}", q.getQuestionText().substring(0, Math.min(q.getQuestionText().length(), 50)));
                    }
                }
            }
            
            log.info("Total questions parsed: {}", questions.size());
            return questions;
        } catch (Exception e) {
            log.error("Failed to parse JSON, trying to extract JSON from text: {}", e.getMessage());
            
            int jsonStart = text.indexOf('[');
            int jsonEnd = text.lastIndexOf(']');
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
                String json = text.substring(jsonStart, jsonEnd + 1);
                log.info("Extracted JSON: {}", json);
                try {
                    ObjectMapper mapper = new ObjectMapper();
                    JsonNode rootNode = mapper.readTree(json);
                    
                    if (rootNode.isArray()) {
                        for (JsonNode node : rootNode) {
                            QuizQuestion q = new QuizQuestion();
                            q.setQuestionText(node.has("questionText") ? node.get("questionText").asText() : "");
                            q.setOptionA(node.has("optionA") ? node.get("optionA").asText() : "");
                            q.setOptionB(node.has("optionB") ? node.get("optionB").asText() : "");
                            q.setOptionC(node.has("optionC") ? node.get("optionC").asText() : "");
                            q.setOptionD(node.has("optionD") ? node.get("optionD").asText() : "");
                            q.setCorrectOption(node.has("correctOption") ? node.get("correctOption").asText().toUpperCase() : "A");
                            
                            if (q.getQuestionText() != null && !q.getQuestionText().isEmpty()) {
                                questions.add(q);
                                log.info("Added parsed question (extracted): {}", q.getQuestionText().substring(0, Math.min(q.getQuestionText().length(), 50)));
                            }
                        }
                    }
                    
                    log.info("Total questions parsed (extracted): {}", questions.size());
                    return questions;
                } catch (Exception e2) {
                    log.error("Failed to parse extracted JSON: {}", e2.getMessage());
                }
            }
            
            return questions;
        }
    }
}

