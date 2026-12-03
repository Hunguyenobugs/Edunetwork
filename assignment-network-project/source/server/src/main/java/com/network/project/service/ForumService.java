package com.network.project.service;

import com.network.project.dto.ForumDto;
import com.network.project.entity.*;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ForbiddenException;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class ForumService {

    private final ForumPostRepository forumPostRepository;
    private final ForumCommentRepository forumCommentRepository;
    private final ClassRoomRepository classRoomRepository;
    private final ClassMemberRepository classMemberRepository;
    private final StoredFileRepository storedFileRepository;
    private final NotificationService notificationService;

    public ForumService(
            ForumPostRepository forumPostRepository,
            ForumCommentRepository forumCommentRepository,
            ClassRoomRepository classRoomRepository,
            ClassMemberRepository classMemberRepository,
            StoredFileRepository storedFileRepository,
            NotificationService notificationService
    ) {
        this.forumPostRepository = forumPostRepository;
        this.forumCommentRepository = forumCommentRepository;
        this.classRoomRepository = classRoomRepository;
        this.classMemberRepository = classMemberRepository;
        this.storedFileRepository = storedFileRepository;
        this.notificationService = notificationService;
    }

    @Transactional
    public ForumDto.PostResponse createPost(User author, ForumDto.CreatePostRequest request) {
        if (request.getClassId() == null) {
            throw new BadRequestException("Vui lòng chọn lớp học cho bài viết");
        }

        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        verifyClassAccess(classRoom, author);

        StoredFile attachment = null;
        if (request.getAttachmentFileId() != null) {
            attachment = storedFileRepository.findById(request.getAttachmentFileId())
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy tệp đính kèm"));
        }

        ForumPost post = new ForumPost(
                classRoom,
                author,
                request.getTitle().trim(),
                request.getContent().trim()
        );
        post.setAttachmentFile(attachment);
        ForumPost saved = forumPostRepository.save(post);

        // Gui thong bao den cac thanh vien lien quan trong lop
        try {
            Set<User> recipients = new HashSet<>();
            if (!classRoom.getTeacher().getId().equals(author.getId())) {
                recipients.add(classRoom.getTeacher());
            }
            List<ClassMember> members = classMemberRepository.findByClassRoom(classRoom);
            for (ClassMember cm : members) {
                if (!cm.getStudent().getId().equals(author.getId())) {
                    recipients.add(cm.getStudent());
                }
            }

            String notifTitle = "Bài đăng mới trên diễn đàn: " + saved.getTitle();
            String notifContent = author.getFullName() + " đã đăng bài viết mới trong lớp " + classRoom.getName();
            String notifLink = "/pages/class-detail.html?id=" + classRoom.getId() + "&tab=forum&postId=" + saved.getId();

            for (User recipient : recipients) {
                notificationService.sendNotification(recipient, notifTitle, notifContent, notifLink);
            }
        } catch (Exception e) {
            // Khong de loi thong bao lam hong giao dich dang bai
        }

        return mapToPostResponse(saved, false);
    }

    @Transactional(readOnly = true)
    public List<ForumDto.PostResponse> getPosts(User user, Long classId) {
        if (classId == null) {
            throw new BadRequestException("Vui lòng cung cấp mã lớp học để xem diễn đàn");
        }

        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lớp học"));
        verifyClassAccess(classRoom, user);
        List<ForumPost> list = forumPostRepository.findByClassRoomOrderByPinnedDescCreatedAtDesc(classRoom);
        return list.stream().map(p -> mapToPostResponse(p, false)).toList();
    }

    @Transactional(readOnly = true)
    public ForumDto.PostResponse getPostDetail(User user, Long id) {
        ForumPost post = forumPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết trên diễn đàn"));

        if (post.getClassRoom() != null) {
            verifyClassAccess(post.getClassRoom(), user);
        }

        return mapToPostResponse(post, true);
    }

    @Transactional
    public ForumDto.CommentResponse addComment(User author, Long postId, ForumDto.CreateCommentRequest request) {
        ForumPost post = forumPostRepository.findById(postId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết"));

        if (post.getClassRoom() != null) {
            verifyClassAccess(post.getClassRoom(), author);
        }

        ForumComment comment = new ForumComment(post, author, request.getContent().trim());
        ForumComment saved = forumCommentRepository.save(comment);

        // Thong bao den tac gia bai viet (neu nguoi binh luan khong phai tac gia)
        if (!post.getAuthor().getId().equals(author.getId())) {
            try {
                String notifLink = post.getClassRoom() != null
                        ? "/pages/class-detail.html?id=" + post.getClassRoom().getId() + "&tab=forum&postId=" + post.getId()
                        : "/pages/classes.html";
                notificationService.sendNotification(
                        post.getAuthor(),
                        "Bình luận mới trên bài viết của bạn",
                        author.getFullName() + " đã bình luận về bài: " + post.getTitle(),
                        notifLink
                );
            } catch (Exception ignored) {}
        }

        return new ForumDto.CommentResponse(
                saved.getId(),
                author.getId(),
                author.getFullName(),
                author.getRole().name(),
                saved.getContent(),
                saved.getCreatedAt()
        );
    }

    @Transactional
    public ForumDto.PostResponse togglePinPost(User user, Long id) {
        ForumPost post = forumPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết"));

        boolean isTeacher = post.getClassRoom() != null && post.getClassRoom().getTeacher().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == Role.ADMIN;
        if (!isTeacher && !isAdmin) {
            throw new ForbiddenException("Chỉ giáo viên phụ trách lớp mới có quyền ghim bài viết");
        }

        post.setPinned(!post.isPinned());
        ForumPost saved = forumPostRepository.save(post);
        return mapToPostResponse(saved, false);
    }

    @Transactional
    public void deletePost(User user, Long id) {
        ForumPost post = forumPostRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy bài viết"));

        boolean isAuthor = post.getAuthor().getId().equals(user.getId());
        boolean isTeacher = post.getClassRoom() != null && post.getClassRoom().getTeacher().getId().equals(user.getId());
        boolean isAdmin = user.getRole() == Role.ADMIN;

        if (!isAuthor && !isTeacher && !isAdmin) {
            throw new ForbiddenException("Bạn không có quyền xóa bài viết này");
        }

        forumPostRepository.delete(post);
    }

    private List<ClassRoom> getClassesForUser(User user) {
        if (user.getRole() == Role.TEACHER) {
            return classRoomRepository.findByTeacherOrderByCreatedAtDesc(user);
        } else {
            return classMemberRepository.findClassRoomsByStudent(user);
        }
    }

    private void verifyClassAccess(ClassRoom classRoom, User user) {
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId());
        boolean isStudent = classMemberRepository.existsByClassRoomAndStudent(classRoom, user);
        if (!isTeacher && !isStudent && user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Bạn không có quyền truy cập diễn đàn của lớp này");
        }
    }

    private ForumDto.PostResponse mapToPostResponse(ForumPost p, boolean includeComments) {
        ForumDto.PostResponse res = new ForumDto.PostResponse();
        res.setId(p.getId());
        if (p.getClassRoom() != null) {
            res.setClassId(p.getClassRoom().getId());
            res.setClassName(p.getClassRoom().getName());
        } else {
            res.setClassName("Thông tin chung");
        }
        res.setAuthorId(p.getAuthor().getId());
        res.setAuthorName(p.getAuthor().getFullName());
        res.setAuthorRole(p.getAuthor().getRole().name());
        res.setTitle(p.getTitle());
        res.setContent(p.getContent());
        res.setPinned(p.isPinned());
        res.setCreatedAt(p.getCreatedAt());
        res.setUpdatedAt(p.getUpdatedAt());

        if (p.getAttachmentFile() != null) {
            res.setAttachmentFileId(p.getAttachmentFile().getId());
            res.setAttachmentFileUuid(p.getAttachmentFile().getFileUuid());
            res.setAttachmentFileName(p.getAttachmentFile().getOriginalName());
            res.setAttachmentMimeType(p.getAttachmentFile().getMimeType());
            res.setAttachmentFileSize(p.getAttachmentFile().getFileSize());
        }

        if (includeComments) {
            List<ForumDto.CommentResponse> commentDtos = p.getComments().stream().map(c ->
                    new ForumDto.CommentResponse(
                            c.getId(),
                            c.getAuthor().getId(),
                            c.getAuthor().getFullName(),
                            c.getAuthor().getRole().name(),
                            c.getContent(),
                            c.getCreatedAt()
                    )
            ).toList();
            res.setComments(commentDtos);
            res.setCommentCount(commentDtos.size());
        } else {
            res.setCommentCount(p.getComments() != null ? p.getComments().size() : 0);
        }

        return res;
    }
}
