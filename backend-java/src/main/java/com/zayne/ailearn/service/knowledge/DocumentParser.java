package com.zayne.ailearn.service.knowledge;

import com.zayne.ailearn.common.exception.KnowledgeBaseException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Component;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;

/**
 * 文档解析。
 * 支持 PDF（PDFBox）/ Word（POI）/ MD / TXT。
 */
@Component
public class DocumentParser {

    public String parse(File file, String fileType) {
        try {
            return switch (fileType) {
                case "pdf" -> parsePdf(file);
                case "docx", "doc" -> parseDocx(file);
                case "txt", "md" -> Files.readString(file.toPath());
                default -> throw new KnowledgeBaseException("不支持的文件类型: " + fileType);
            };
        } catch (KnowledgeBaseException e) {
            throw e;
        } catch (Exception e) {
            throw new KnowledgeBaseException("文档解析失败: " + e.getMessage());
        }
    }

    private String parsePdf(File file) throws Exception {
        try (PDDocument doc = Loader.loadPDF(file)) {
            return new PDFTextStripper().getText(doc);
        }
    }

    private String parseDocx(File file) throws Exception {
        try (FileInputStream fis = new FileInputStream(file);
             XWPFDocument doc = new XWPFDocument(fis);
             XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
            return extractor.getText();
        }
    }
}
