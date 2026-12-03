package com.network.project;

import com.network.project.dto.ExamDto;
import com.network.project.service.ExamParserService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

public class ExamParserServiceTest {

    private ExamParserService examParserService;

    @BeforeEach
    public void setUp() {
        examParserService = new ExamParserService();
    }

    @Test
    @DisplayName("Kiem thu phan tich noi dung de thi dung cau truc chuan")
    public void testParseValidExamText() {
        String sampleText = """
                Cau 1: Giao thuc nao dam bao truyen tin tin cay?
                A. TCP
                B. UDP
                C. ICMP
                D. IP
                Dap an: A
                
                Cau 2: Cong mac dinh cua HTTPS la gi?
                A. 80
                B. 443
                C. 8080
                D. 22
                Dap an: B
                """;

        List<ExamDto.QuestionRequest> questions = examParserService.parseExamText(sampleText);

        Assertions.assertNotNull(questions);
        Assertions.assertEquals(2, questions.size());

        // Kiem tra cau 1
        ExamDto.QuestionRequest q1 = questions.get(0);
        Assertions.assertEquals(1, q1.getQuestionOrder());
        Assertions.assertTrue(q1.getContent().contains("truyen tin tin cay"));
        Assertions.assertEquals(4, q1.getOptions().size());
        Assertions.assertTrue(q1.getOptions().get(0).isCorrect());
        Assertions.assertFalse(q1.getOptions().get(1).isCorrect());

        // Kiem tra cau 2
        ExamDto.QuestionRequest q2 = questions.get(1);
        Assertions.assertEquals(2, q2.getQuestionOrder());
        Assertions.assertTrue(q2.getContent().contains("Cong mac dinh"));
        Assertions.assertEquals(4, q2.getOptions().size());
        Assertions.assertFalse(q2.getOptions().get(0).isCorrect());
        Assertions.assertTrue(q2.getOptions().get(1).isCorrect());
    }
}
