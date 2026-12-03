package com.network.project.service;

import com.network.project.dto.MessageDto;
import com.network.project.entity.*;
import com.network.project.exception.BadRequestException;
import com.network.project.exception.ForbiddenException;
import com.network.project.exception.ResourceNotFoundException;
import com.network.project.repository.*;
import com.network.project.security.WebSocketChannelInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;
import java.util.List;

@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final MessageAttachmentRepository messageAttachmentRepository;
    private final ClassRoomRepository classRoomRepository;
    private final ClassMemberRepository classMemberRepository;
    private final UserRepository userRepository;
    private final StoredFileRepository storedFileRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final AuthService authService;
    private final NotificationService notificationService;

    public ChatService(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            MessageAttachmentRepository messageAttachmentRepository,
            ClassRoomRepository classRoomRepository,
            ClassMemberRepository classMemberRepository,
            UserRepository userRepository,
            StoredFileRepository storedFileRepository,
            SimpMessagingTemplate messagingTemplate,
            AuthService authService,
            NotificationService notificationService
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.messageAttachmentRepository = messageAttachmentRepository;
        this.classRoomRepository = classRoomRepository;
        this.classMemberRepository = classMemberRepository;
        this.userRepository = userRepository;
        this.storedFileRepository = storedFileRepository;
        this.messagingTemplate = messagingTemplate;
        this.authService = authService;
        this.notificationService = notificationService;
    }

    @Transactional
    public MessageDto.ConversationResponse getOrCreateConversation(User currentUser, MessageDto.OpenConversationRequest request) {
        ClassRoom classRoom = classRoomRepository.findById(request.getClassId())
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        User peerUser = userRepository.findById(request.getPeerUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay nguoi dung can tro chuyen"));

        if (currentUser.getId().equals(peerUser.getId())) {
            throw new BadRequestException("Khong the tao cuoc tro chuyen voi chinh minh");
        }

        // Kiem tra ca hai nguoi dung co cung thuoc lop hoc khong
        verifyMembership(classRoom, currentUser);
        verifyMembership(classRoom, peerUser);

        // Quy uoc userOneId < userTwoId de dam bao duy nhat mot phien hoi thoai giua hai nguoi
        User u1 = currentUser.getId() < peerUser.getId() ? currentUser : peerUser;
        User u2 = currentUser.getId() < peerUser.getId() ? peerUser : currentUser;

        Conversation conversation = conversationRepository.findByClassRoomAndUsers(classRoom, u1, u2)
                .orElseGet(() -> {
                    Conversation c = new Conversation(classRoom, u1, u2);
                    return conversationRepository.save(c);
                });

        return mapToConversationResponse(conversation, currentUser);
    }

    @Transactional(readOnly = true)
    public List<MessageDto.ConversationResponse> getMyConversationsInClass(User currentUser, Long classId) {
        ClassRoom classRoom = classRoomRepository.findById(classId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay lop hoc"));

        verifyMembership(classRoom, currentUser);

        List<Conversation> list = conversationRepository.findByClassRoomAndUser(classRoom, currentUser);
        return list.stream().map(c -> mapToConversationResponse(c, currentUser)).toList();
    }

    @Transactional(readOnly = true)
    public List<MessageDto.ChatMessageResponse> getMessages(User currentUser, Long conversationId, int page, int size) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay hoi thoai"));

        verifyConversationAccess(conversation, currentUser);

        Slice<Message> slice = messageRepository.findByConversationOrderByCreatedAtDesc(
                conversation, PageRequest.of(page, size)
        );

        // Sap xep lai theo thu tu thoi gian tang dan de client hien thi cuon tin nhan
        List<Message> messages = new java.util.ArrayList<>(slice.getContent());
        Collections.reverse(messages);

        return messages.stream().map(this::mapToChatMessageResponse).toList();
    }

    @Transactional
    public MessageDto.ChatMessageResponse sendMessage(User sender, MessageDto.SendMessageRequest request) {
        Conversation conversation = conversationRepository.findById(request.getConversationId())
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay hoi thoai"));

        verifyConversationAccess(conversation, sender);

        String content = request.getContent() != null ? request.getContent().trim() : "";
        if (content.isEmpty() && request.getAttachmentFileId() == null) {
            throw new BadRequestException("Tin nhan khong duoc de trong neu khong co file dinh kem");
        }

        Message message = new Message(conversation, sender, content);
        Message savedMessage = messageRepository.save(message);

        if (request.getAttachmentFileId() != null) {
            StoredFile file = storedFileRepository.findById(request.getAttachmentFileId())
                    .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay file dinh kem"));
            MessageAttachment attachment = new MessageAttachment(savedMessage, file);
            messageAttachmentRepository.save(attachment);
            savedMessage.getAttachments().add(attachment);
        }

        conversation.onUpdate();
        conversationRepository.save(conversation);

        MessageDto.ChatMessageResponse response = mapToChatMessageResponse(savedMessage);

        // Day tin nhan qua STOMP WebSocket
        // 1. Kenh hoi thoai chung: /topic/conversation.{conversationId}
        messagingTemplate.convertAndSend("/topic/conversation." + conversation.getId(), response);

        // 2. Kenh ca nhan cua nguoi nhan (de cap nhat danh sach hoi thoai va dem tin chua doc)
        User peer = conversation.getUserOne().getId().equals(sender.getId())
                ? conversation.getUserTwo() : conversation.getUserOne();
        messagingTemplate.convertAndSendToUser(peer.getEmail(), "/queue/messages", response);

        // 3. Gui thong bao he thong den nguoi nhan
        try {
            String previewText = content.isEmpty() ? "[Tệp đính kèm]" : (content.length() > 60 ? content.substring(0, 60) + "..." : content);
            notificationService.sendNotification(
                    peer,
                    "Tin nhắn mới từ " + sender.getFullName(),
                    sender.getFullName() + ": " + previewText,
                    "/pages/chat.html?classId=" + conversation.getClassRoom().getId()
            );
        } catch (Exception e) {
            log.warn("Khong the gui thong bao tin nhan cho {}: {}", peer.getEmail(), e.getMessage());
        }

        return response;
    }

    @Transactional(readOnly = true)
    public long getTotalUnreadCount(User user) {
        return messageRepository.countTotalUnreadMessagesForUser(user);
    }

    @Transactional
    public void markConversationAsRead(User currentUser, Long conversationId) {
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResourceNotFoundException("Khong tim thay hoi thoai"));

        verifyConversationAccess(conversation, currentUser);
        messageRepository.markAllAsRead(conversation, currentUser);
    }

    public void verifyConversationAccess(Conversation conversation, User user) {
        if (!conversation.getUserOne().getId().equals(user.getId()) &&
            !conversation.getUserTwo().getId().equals(user.getId()) &&
            user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Ban khong thuoc cuoc hoi thoai nay");
        }
    }

    private void verifyMembership(ClassRoom classRoom, User user) {
        boolean isTeacher = classRoom.getTeacher().getId().equals(user.getId());
        boolean isStudent = classMemberRepository.existsByClassRoomAndStudent(classRoom, user);
        if (!isTeacher && !isStudent && user.getRole() != Role.ADMIN) {
            throw new ForbiddenException("Nguoi dung khong thuoc lop hoc: " + classRoom.getName());
        }
    }

    private MessageDto.ConversationResponse mapToConversationResponse(Conversation c, User currentUser) {
        User peer = c.getUserOne().getId().equals(currentUser.getId()) ? c.getUserTwo() : c.getUserOne();
        long unreadCount = messageRepository.countUnreadMessages(c, currentUser);

        Slice<Message> lastSlice = messageRepository.findByConversationOrderByCreatedAtDesc(c, PageRequest.of(0, 1));
        String lastMsg = "";
        java.time.Instant lastMsgTime = c.getUpdatedAt();
        if (!lastSlice.isEmpty()) {
            Message m = lastSlice.getContent().get(0);
            lastMsg = m.getContent().isEmpty() && !m.getAttachments().isEmpty() ? "[Tep dinh kem]" : m.getContent();
            lastMsgTime = m.getCreatedAt();
        }

        MessageDto.ConversationResponse res = new MessageDto.ConversationResponse();
        res.setId(c.getId());
        res.setClassId(c.getClassRoom().getId());
        res.setPeerId(peer.getId());
        res.setPeerName(peer.getFullName());
        res.setPeerEmail(peer.getEmail());
        res.setPeerRole(peer.getRole().name());
        res.setLastMessage(lastMsg);
        res.setLastMessageTime(lastMsgTime);
        res.setUnreadCount(unreadCount);
        res.setOnline(authService.isUserOnline(peer.getId()));

        return res;
    }

    private MessageDto.ChatMessageResponse mapToChatMessageResponse(Message m) {
        MessageDto.ChatMessageResponse r = new MessageDto.ChatMessageResponse();
        r.setId(m.getId());
        r.setConversationId(m.getConversation().getId());
        r.setSenderId(m.getSender().getId());
        r.setSenderName(m.getSender().getFullName());
        r.setContent(m.getContent());
        r.setRead(m.isRead());
        r.setCreatedAt(m.getCreatedAt());

        List<MessageDto.AttachmentDto> atts = m.getAttachments().stream().map(a -> {
            StoredFile f = a.getFile();
            return new MessageDto.AttachmentDto(f.getId(), f.getFileUuid(), f.getOriginalName(), f.getMimeType(), f.getFileSize());
        }).toList();
        r.setAttachments(atts);

        return r;
    }
}
