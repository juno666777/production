package com.example.onlinecoursesystem.service;

import org.springframework.stereotype.Service;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class SimpleModerationService {

    private static final List<String> SENSITIVE_WORDS = Arrays.asList(
        "fuck", "shit", "damn", "bitch", "ass", "bastard", "cunt", "dick", "cock", "porn", "sex", "nude",
        "笨蛋", "傻瓜", "智障", "白痴", "蠢货", "贱人", "婊子", "废物", "垃圾", "傻逼", 
        "去你妈", "滚蛋", "王八", "乌龟", "作弊", "抄袭", "骗钱", "诈骗", 
        "黑客", "病毒", "木马", "赌博", "色情", "黄色", "暴力", "杀人", 
        "吸毒", "贩毒", "走私", "贪污", "腐败", "反动", "颠覆"
    );

    private static final Pattern SENSITIVE_PATTERN;

    static {
        StringBuilder pattern = new StringBuilder("(");
        for (int i = 0; i < SENSITIVE_WORDS.size(); i++) {
            pattern.append(Pattern.quote(SENSITIVE_WORDS.get(i)));
            if (i < SENSITIVE_WORDS.size() - 1) {
                pattern.append("|");
            }
        }
        pattern.append(")");
        SENSITIVE_PATTERN = Pattern.compile(pattern.toString(), Pattern.CASE_INSENSITIVE);
    }

    public ModerationResult moderate(String content) {
        if (content == null || content.trim().isEmpty()) {
            return new ModerationResult(false, "内容不能为空");
        }

        if (content.length() > 1000) {
            return new ModerationResult(false, "内容过长，不能超过1000个字符");
        }

        if (SENSITIVE_PATTERN.matcher(content).find()) {
            return new ModerationResult(true, "内容包含敏感词，请修改后重试");
        }

        return new ModerationResult(false, "审核通过");
    }

    public boolean containsSensitiveWords(String content) {
        if (content == null || content.trim().isEmpty()) {
            return false;
        }
        return SENSITIVE_PATTERN.matcher(content).find();
    }

    public static class ModerationResult {
        private final boolean flagged;
        private final String message;

        public ModerationResult(boolean flagged, String message) {
            this.flagged = flagged;
            this.message = message;
        }

        public boolean isFlagged() {
            return flagged;
        }

        public String getMessage() {
            return message;
        }
    }
}
