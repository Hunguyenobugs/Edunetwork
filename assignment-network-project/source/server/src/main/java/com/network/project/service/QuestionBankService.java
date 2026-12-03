package com.network.project.service;

import com.network.project.dto.ExamDto;
import com.network.project.dto.QuestionBankDto;
import com.network.project.entity.*;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ForbiddenException;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.ClassMemberRepository;
import com.network.project.repository.ClassRoomRepository;
import com.network.project.repository.QuestionBankOptionRepository;
import com.network.project.repository.QuestionBankQuestionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class QuestionBankService {

    private final QuestionBankQuestionRepository questionRepository;
    private final QuestionBankOptionRepository optionRepository;
    private final ClassRoomRepository classRoomRepository;
    private final ClassMemberRepository classMemberRepository;
    private final ExamParserService examParserService;

    public QuestionBankService(
            QuestionBankQuestionRepository questionRepository,
            QuestionBankOptionRepository optionRepository,
            ClassRoomRepository classRoomRepository,
            ClassMemberRepository classMemberRepository,
            ExamParserService examParserService
    ) {
        this.questionRepository = questionRepository;
        this.optionRepository = optionRepository;
        this.classRoomRepository = classRoomRepository;
        this.classMemberRepository = classMemberRepository;
        this.examParserService = examParserService;
    }

    private String normalizeBankType(String bankType) {
        if (bankType == null || bankType.isBlank()) return "EXAM";
        String upper = bankType.trim().toUpperCase();
        if (!"EXAM".equals(upper) && !"PRACTICE".equals(upper)) {
            throw new BadRequestException("Loại ngân hàng không hợp lệ (EXAM hoặc PRACTICE)");
        }
        return upper;
    }

    @Transactional(readOnly = true)
    public List<QuestionBankDto.BankQuestionResponse> listQuestions(User user, Long classId, String bankType) {
        ClassRoom classRoom = getClassAndVerifyTeacher(classId, user);
        String type = normalizeBankType(bankType);
        return questionRepository.findByClassRoomAndBankTypeOrderByCreatedAtDesc(classRoom, type)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Transactional
    public QuestionBankDto.BankQuestionResponse addQuestion(User user, Long classId, String bankType, ExamDto.QuestionRequest req) {
        ClassRoom classRoom = getClassAndVerifyTeacher(classId, user);
        String type = normalizeBankType(bankType);
        return mapToResponse(saveSingleQuestion(classRoom, user, type, req));
    }

    @Transactional
    public List<QuestionBankDto.BankQuestionResponse> addQuestionsBatch(User user, Long classId, String bankType, List<ExamDto.QuestionRequest> requests) {
        ClassRoom classRoom = getClassAndVerifyTeacher(classId, user);
        String type = normalizeBankType(bankType);
        if (requests == null || requests.isEmpty()) {
            throw new BadRequestException("Danh sách câu hỏi không được để trống");
        }
        List<QuestionBankDto.BankQuestionResponse> savedList = new ArrayList<>();
        for (ExamDto.QuestionRequest req : requests) {
            savedList.add(mapToResponse(saveSingleQuestion(classRoom, user, type, req)));
        }
        return savedList;
    }

    @Transactional
    public List<QuestionBankDto.BankQuestionResponse> importFromFile(User user, Long classId, String bankType, MultipartFile file) {
        ClassRoom classRoom = getClassAndVerifyTeacher(classId, user);
        String type = normalizeBankType(bankType);
        List<ExamDto.QuestionRequest> parsed = examParserService.parseFile(file);
        if (parsed == null || parsed.isEmpty()) {
            throw new BadRequestException("Không đọc được câu hỏi nào từ tệp tải lên");
        }
        List<QuestionBankDto.BankQuestionResponse> savedList = new ArrayList<>();
        for (ExamDto.QuestionRequest req : parsed) {
            savedList.add(mapToResponse(saveSingleQuestion(classRoom, user, type, req)));
        }
        return savedList;
    }

    @Transactional
    public void deleteQuestion(User user, Long classId, Long questionId) {
        ClassRoom classRoom = getClassAndVerifyTeacher(classId, user);
        QuestionBankQuestion q = questionRepository.findById(questionId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy câu hỏi trong ngân hàng"));
        if (!q.getClassRoom().getId().equals(classRoom.getId())) {
            throw new ForbiddenException("Câu hỏi không thuộc lớp học này");
        }
        questionRepository.delete(q);
    }

    @Transactional(readOnly = true)
    public List<ExamDto.QuestionRequest> getRandomQuestions(User user, Long classId, String bankType, int count) {
        ClassRoom classRoom = getClassAndVerifyTeacher(classId, user);
        String type = normalizeBankType(bankType);
        if (count <= 0) {
            throw new BadRequestException("Số lượng câu hỏi cần lấy phải lớn hơn 0");
        }
        List<QuestionBankQuestion> all = new ArrayList<>(questionRepository.findByClassRoomAndBankTypeOrderByCreatedAtDesc(classRoom, type));
        if (all.isEmpty()) {
            throw new BadRequestException("Ngân hàng câu hỏi của lớp đang trống");
        }
        if (count > all.size()) {
            throw new BadRequestException("Ngân hàng chỉ có " + all.size() + " câu hỏi, không đủ " + count + " câu");
        }

        Collections.shuffle(all);
        List<QuestionBankQuestion> selected = all.subList(0, count);

        List<ExamDto.QuestionRequest> result = new ArrayList<>();
        int order = 1;
        for (QuestionBankQuestion q : selected) {
            ExamDto.QuestionRequest qr = new ExamDto.QuestionRequest();
            qr.setQuestionOrder(order++);
            qr.setContent(q.getContent());
            qr.setScore(q.getScore());
            qr.setExplanation(q.getExplanation());
            List<QuestionBankOption> opts = optionRepository.findByQuestionOrderByOptionLabelAsc(q);
            qr.setOptions(opts.stream().map(o -> {
                ExamDto.OptionRequest or = new ExamDto.OptionRequest();
                or.setOptionLabel(o.getOptionLabel());
                or.setContent(o.getContent());
                or.setCorrect(o.isCorrect());
                return or;
            }).toList());
            result.add(qr);
        }
        return result;
    }

    // Hoc sinh & giao vien xem thong tin ngan hang on tap cua lop
    @Transactional(readOnly = true)
    public Map<String, Object> getPracticeBankInfo(User user, Long classId) {
        ClassRoom classRoom = getClassAndVerifyMember(classId, user);
        long count = questionRepository.countByClassRoomAndBankType(classRoom, "PRACTICE");
        return Map.of("totalQuestions", count);
    }

    // Hoc sinh tu sinh de on tap ngau nhien tu ngan hang on tap (PRACTICE)
    @Transactional(readOnly = true)
    public List<QuestionBankDto.BankQuestionResponse> generatePracticeQuiz(User user, Long classId, int count) {
        ClassRoom classRoom = getClassAndVerifyMember(classId, user);
        if (count <= 0) {
            throw new BadRequestException("Số lượng câu ôn tập phải lớn hơn 0");
        }
        List<QuestionBankQuestion> all = new ArrayList<>(questionRepository.findByClassRoomAndBankTypeOrderByCreatedAtDesc(classRoom, "PRACTICE"));
        if (all.isEmpty()) {
            throw new BadRequestException("Giáo viên chưa tạo câu hỏi nào trong ngân hàng ôn tập của lớp");
        }
        int take = Math.min(count, all.size());
        Collections.shuffle(all);
        return all.subList(0, take).stream().map(this::mapToResponse).toList();
    }

    private QuestionBankQuestion saveSingleQuestion(ClassRoom classRoom, User user, String bankType, ExamDto.QuestionRequest req) {
        if (req == null || req.getContent() == null || req.getContent().isBlank()) {
            throw new BadRequestException("Nội dung câu hỏi không được để trống");
        }
        if (req.getOptions() == null || req.getOptions().size() < 2) {
            throw new BadRequestException("Mỗi câu hỏi phải có ít nhất 2 đáp án");
        }
        boolean hasCorrect = req.getOptions().stream().anyMatch(ExamDto.OptionRequest::isCorrect);
        if (!hasCorrect) {
            throw new BadRequestException("Mỗi câu hỏi phải có ít nhất 1 đáp án đúng");
        }

        QuestionBankQuestion q = new QuestionBankQuestion();
        q.setClassRoom(classRoom);
        q.setCreatedBy(user);
        q.setBankType(bankType);
        q.setContent(req.getContent().trim());
        q.setScore(req.getScore() != null && req.getScore().compareTo(BigDecimal.ZERO) > 0
                ? req.getScore()
                : BigDecimal.valueOf(1.00));
        q.setExplanation(req.getExplanation() != null ? req.getExplanation().trim() : null);

        QuestionBankQuestion saved = questionRepository.save(q);
        for (ExamDto.OptionRequest opr : req.getOptions()) {
            QuestionBankOption opt = new QuestionBankOption(
                    saved,
                    opr.getOptionLabel().trim().toUpperCase(),
                    opr.getContent().trim(),
                    opr.isCorrect()
            );
            optionRepository.save(opt);
        }
        return saved;
    }

    private ClassRoom getClassAndVerifyTeacher(Long classId, User user) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        if (!classRoom.getTeacher().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Chỉ giáo viên phụ trách lớp hoặc quản trị viên mới có quyền thao tác ngân hàng câu hỏi");
        }
        return classRoom;
    }

    private ClassRoom getClassAndVerifyMember(Long classId, User user) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId());
        boolean isStudent = classMemberRepository.existsByClassRoomAndStudent(classRoom, user);
        if (!isTeacher && !isStudent && user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Bạn không thuộc lớp học này");
        }
        return classRoom;
    }

    private QuestionBankDto.BankQuestionResponse mapToResponse(QuestionBankQuestion q) {
        QuestionBankDto.BankQuestionResponse res = new QuestionBankDto.BankQuestionResponse();
        res.setId(q.getId());
        res.setClassId(q.getClassRoom().getId());
        res.setContent(q.getContent());
        res.setScore(q.getScore());
        res.setExplanation(q.getExplanation());
        res.setBankType(q.getBankType());
        res.setCreatedAt(q.getCreatedAt());
        List<QuestionBankOption> opts = optionRepository.findByQuestionOrderByOptionLabelAsc(q);
        res.setOptions(opts.stream().map(o -> new ExamDto.OptionDto(
                o.getId(), o.getOptionLabel(), o.getContent(), o.isCorrect()
        )).toList());
        return res;
    }
}
