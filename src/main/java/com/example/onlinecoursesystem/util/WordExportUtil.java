package com.example.onlinecoursesystem.util;

import com.example.onlinecoursesystem.domain.CourseMaterial;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 简单的 Word 导出工具，将课程资料的主要文字内容导出为 .docx。
 */
public class WordExportUtil {

    private WordExportUtil() {
        // 工具类不需要实例化
    }

    /**
     * 根据课程资料生成 .docx 文档字节数组。
     *
     * @param material 课程资料实体
     * @return docx 文件内容
     */
    public static byte[] generateCourseMaterialDocx(CourseMaterial material) {
        try (XWPFDocument document = new XWPFDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            // 标题
            if (material.getTitle() != null && !material.getTitle().isBlank()) {
                XWPFParagraph titleParagraph = document.createParagraph();
                titleParagraph.setAlignment(ParagraphAlignment.CENTER);
                XWPFRun titleRun = titleParagraph.createRun();
                titleRun.setText(material.getTitle());
                titleRun.setBold(true);
                titleRun.setFontSize(20);
            }

            // 分类与作者等基础信息
            XWPFParagraph metaParagraph = document.createParagraph();
            metaParagraph.setAlignment(ParagraphAlignment.LEFT);
            XWPFRun metaRun = metaParagraph.createRun();
            StringBuilder metaBuilder = new StringBuilder();
            if (material.getCategory() != null) {
                metaBuilder.append("分类：").append(material.getCategory().getName()).append("  ");
            }
            if (material.getUser() != null) {
                metaBuilder.append("作者：").append(material.getUser().getUsername()).append("  ");
            }
            if (material.getCreatedAt() != null) {
                metaBuilder.append("创建时间：").append(material.getCreatedAt());
            }
            if (metaBuilder.length() > 0) {
                metaRun.setText(metaBuilder.toString());
                metaRun.setFontSize(11);
            }

            // 摘要
            if (material.getSummary() != null && !material.getSummary().isBlank()) {
                XWPFParagraph summaryParagraph = document.createParagraph();
                summaryParagraph.setAlignment(ParagraphAlignment.LEFT);
                XWPFRun summaryTitleRun = summaryParagraph.createRun();
                summaryTitleRun.setText("AI 摘要：");
                summaryTitleRun.setBold(true);
                summaryTitleRun.setFontSize(12);

                XWPFParagraph summaryContentParagraph = document.createParagraph();
                XWPFRun summaryContentRun = summaryContentParagraph.createRun();
                summaryContentRun.setText(material.getSummary());
                summaryContentRun.setFontSize(11);
            }

            // 正文内容（目前为 Markdown 文本，简单按行输出）
            if (material.getContent() != null && !material.getContent().isBlank()) {
                XWPFParagraph contentTitleParagraph = document.createParagraph();
                XWPFRun contentTitleRun = contentTitleParagraph.createRun();
                contentTitleRun.setText("课程内容");
                contentTitleRun.setBold(true);
                contentTitleRun.setFontSize(14);

                String rawContent = material.getContent();
                String[] lines = rawContent.split("\\R");
                for (String line : lines) {
                    XWPFParagraph p = document.createParagraph();
                    XWPFRun r = p.createRun();
                    r.setText(line);
                    r.setFontSize(11);
                }
            }

            document.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            // 基本项目中，直接包装为运行时异常即可；如需可改为自定义业务异常
            throw new RuntimeException("生成课程资料 Word 文档失败", e);
        }
    }

    /**
     * 简单处理文件名中的非法字符，并限制长度，避免在不同系统下出错。
     */
    public static String sanitizeFileName(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "course-material";
        }
        String sanitized = fileName.replaceAll("[\\\\/:*?\"<>|]", "_");
        // 限制长度，避免过长导致问题
        if (sanitized.length() > 100) {
            sanitized = sanitized.substring(0, 100);
        }
        // 避免空字符串
        if (sanitized.isBlank()) {
            sanitized = "course-material";
        }
        return new String(sanitized.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8);
    }
}

