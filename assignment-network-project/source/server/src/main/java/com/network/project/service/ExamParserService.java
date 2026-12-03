package com.network.project.service;

import com.network.project.dto.ExamDto;
import com.network.project.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ExamParserService {

    private static final Logger log = LoggerFactory.getLogger(ExamParserService.class);

    private static final Pattern QUESTION_PATTERN = Pattern.compile("^(Cau|Câu)\\s*(\\d+)\\s*[:.]\\s*(.+)$", Pattern.CASE_INSENSITIVE);
    private static final Pattern OPTION_PATTERN = Pattern.compile("^([A-Z])\\s*[.:)]\\s*(.+)$");
    private static final Pattern ANSWER_PATTERN = Pattern.compile("^(Dap an|Đáp án)\\s*[:.]\\s*([A-Z])$", Pattern.CASE_INSENSITIVE);

    public List<ExamDto.QuestionRequest> parseFile(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        if (fileName == null) {
            throw new BadRequestException("Ten file khong ton tai");
        }

        String extension = fileName.substring(fileName.lastIndexOf(".") + 1).toLowerCase();
        String fullText;

        try {
            if ("docx".equals(extension)) {
                fullText = extractTextFromDocx(file.getBytes());
            } else if ("pdf".equals(extension)) {
                fullText = extractTextFromPdf(file.getBytes());
            } else if ("txt".equals(extension)) {
                fullText = new String(file.getBytes());
            } else {
                throw new BadRequestException("Dinh dang file khong ho tro. Chi ho tro .docx, .pdf, .txt");
            }
        } catch (IOException e) {
            log.error("Loi doc file de thi: {}", e.getMessage());
            throw new BadRequestException("Khong the doc du lieu tu file");
        }

        return parseExamText(fullText);
    }

    public List<ExamDto.QuestionRequest> parseExamText(String text) {
        String[] lines = text.split("\\r?\\n");
        List<ExamDto.QuestionRequest> questions = new ArrayList<>();

        ExamDto.QuestionRequest currentQuestion = null;
        List<ExamDto.OptionRequest> currentOptions = new ArrayList<>();
        String currentCorrectAnswer = null;
        int questionIndex = 1;

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            Matcher questionMatcher = QUESTION_PATTERN.matcher(line);
            if (questionMatcher.find()) {
                // Luu cau hoi truoc neu co
                if (currentQuestion != null) {
                    finalizeQuestion(currentQuestion, currentOptions, currentCorrectAnswer, questions);
                }

                currentQuestion = new ExamDto.QuestionRequest();
                currentQuestion.setQuestionOrder(questionIndex++);
                currentQuestion.setContent(questionMatcher.group(3).trim());
                currentQuestion.setScore(BigDecimal.valueOf(1.00));
                currentOptions = new ArrayList<>();
                currentCorrectAnswer = null;
                continue;
            }

            Matcher optionMatcher = OPTION_PATTERN.matcher(line);
            if (optionMatcher.find() && currentQuestion != null) {
                String label = optionMatcher.group(1).toUpperCase();
                String content = optionMatcher.group(2).trim();
                ExamDto.OptionRequest opt = new ExamDto.OptionRequest();
                opt.setOptionLabel(label);
                opt.setContent(content);
                opt.setCorrect(false);
                currentOptions.add(opt);
                continue;
            }

            Matcher answerMatcher = ANSWER_PATTERN.matcher(line);
            if (answerMatcher.find() && currentQuestion != null) {
                currentCorrectAnswer = answerMatcher.group(2).toUpperCase();
                continue;
            }

            // Neu la dong tiep theo cua cau hoi hien tai
            if (currentQuestion != null && currentOptions.isEmpty()) {
                currentQuestion.setContent(currentQuestion.getContent() + " " + line);
            }
        }

        // Luu cau hoi cuoi cung
        if (currentQuestion != null) {
            finalizeQuestion(currentQuestion, currentOptions, currentCorrectAnswer, questions);
        }

        if (questions.isEmpty()) {
            throw new BadRequestException("Khong tim thay cau hoi nao hop le theo cau truc: 'Cau 1: ... A. ... B. ... Dap an: ...'");
        }

        return questions;
    }

    private void finalizeQuestion(
            ExamDto.QuestionRequest question,
            List<ExamDto.OptionRequest> options,
            String correctAnswer,
            List<ExamDto.QuestionRequest> resultList
    ) {
        if (options.isEmpty()) {
            throw new BadRequestException("Cau hoi " + question.getQuestionOrder() + " khong co dap an lua chon");
        }

        boolean foundCorrect = false;
        if (correctAnswer != null) {
            for (ExamDto.OptionRequest opt : options) {
                if (opt.getOptionLabel().equalsIgnoreCase(correctAnswer)) {
                    opt.setCorrect(true);
                    foundCorrect = true;
                    break;
                }
            }
        }

        if (!foundCorrect) {
            // Mac dinh lua chon dau tien neu khong ro dap an
            options.get(0).setCorrect(true);
        }

        question.setOptions(options);
        resultList.add(question);
    }

    private String extractTextFromDocx(byte[] bytes) throws IOException {
        try (ByteArrayInputStream bais = new ByteArrayInputStream(bytes);
             XWPFDocument doc = new XWPFDocument(bais)) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph p : doc.getParagraphs()) {
                sb.append(p.getText()).append("\n");
            }
            return sb.toString();
        }
    }

    private String extractTextFromPdf(byte[] bytes) throws IOException {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        }
    }
}
