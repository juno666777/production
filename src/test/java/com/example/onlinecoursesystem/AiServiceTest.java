package com.example.onlinecoursesystem;

import com.example.onlinecoursesystem.service.AiService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
public class AiServiceTest {

    @Autowired
    private AiService aiService;

    @Test
    public void testChat() {
        String question = "Java基础";
        System.out.println("Testing AI chat with question: " + question);
        String response = aiService.chat(question);
        System.out.println("AI response: " + response);
        System.out.println("Last error: " + aiService.getLastError());
    }
}
