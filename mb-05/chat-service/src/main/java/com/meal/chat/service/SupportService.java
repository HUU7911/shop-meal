package com.meal.chat.service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.corundumstudio.socketio.SocketIOServer;

import com.meal.chat.dto.request.ChatMessageRequest;
import com.meal.chat.entity.ChatMessage;
import com.meal.chat.entity.Conversation;
import com.meal.chat.entity.ConversationStatus;

import com.meal.chat.exception.AppException;
import com.meal.chat.exception.ErrorCode;

import com.meal.chat.repository.ChatMessageRepository;
import com.meal.chat.repository.ConversationRepository;
import com.meal.chat.repository.httpclient.ProfileClient;

import com.meal.contract.dto.ProfileResponse;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import tools.jackson.databind.ObjectMapper;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class SupportService {

    ConversationRepository conversations;
    ChatMessageRepository messages;
    ProfileClient profileClient;
    MongoTemplate mongoTemplate;
    SocketIOServer socketServer;
    ObjectMapper objectMapper;

    public Conversation openMine() {

        String userId = currentUserId();

        if (isStaff()) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        return conversations.findFirstByCustomerIdAndActiveTrue(userId)
                .orElseGet(() -> createConversation(userId));
    }

    private Conversation createConversation(String userId) {

        ProfileResponse profile =
                profileClient.getMyProfile().getResults();

        if (profile == null) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        Instant now = Instant.now();

        Conversation conversation = Conversation.builder()
                .customerId(userId)
                .customerName(fullName(profile))
                .customerAvatar(profile.avatar())
                .status(ConversationStatus.WAITING)
                .active(true)
                .createdDate(now)
                .modifiedDate(now)
                .build();

        try {

            Conversation saved = conversations.save(conversation);

            publishConversation(saved);

            return saved;

        } catch (DuplicateKeyException e) {

            // Một request khác đã tạo conversation trước.
            return conversations
                    .findFirstByCustomerIdAndActiveTrue(userId)
                    .orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_ALREADY_CLAIMED));
        }
    }

    public List<Conversation> waiting() {

        requireStaff();

        return conversations.findByStatusOrderByModifiedDateDesc(ConversationStatus.WAITING);
    }

    public List<Conversation> assignedToMe() {

        requireStaff();

        return conversations.findByStaffIdAndStatusOrderByModifiedDateDesc(currentUserId(), ConversationStatus.ASSIGNED);
    }

    public List<Conversation> allConversations() {

        requireAdmin();

        return conversations.findAllByOrderByModifiedDateDesc();
    }

    public Conversation claim(String id) {

        requireStaff();

        String staffId = currentUserId();

        ProfileResponse profile = profileClient.getMyProfile().getResults();

        Instant now = Instant.now();

        Conversation claimed = mongoTemplate.findAndModify(
                Query.query(Criteria.where("_id").is(id).and("status")
                        .is(ConversationStatus.WAITING).and("active").is(true)),
                new Update().set("status", ConversationStatus.ASSIGNED).set("staffId", staffId).set("staffName", fullName(profile)).set("modifiedDate", now),

                FindAndModifyOptions.options().returnNew(true),

                Conversation.class
        );

        if (claimed == null) {
            throw new AppException(ErrorCode.CONVERSATION_ALREADY_CLAIMED);
        }

        publishConversation(claimed);

        return claimed;
    }

    public Conversation takeover(String id) {

        requireAdmin();

        String adminId = currentUserId();

        ProfileResponse profile = profileClient.getMyProfile().getResults();

        Conversation taken = mongoTemplate.findAndModify(

                Query.query(Criteria.where("_id").is(id).and("status")
                        .is(ConversationStatus.ASSIGNED).and("active").is(true)),
                new Update().set("staffId", adminId).set("staffName", fullName(profile)).set("modifiedDate", Instant.now()),

                FindAndModifyOptions.options().returnNew(true),

                Conversation.class
        );

        if (taken == null) {
            throw new AppException(ErrorCode.CONVERSATION_NOT_FOUND);
        }

        publishConversation(taken);

        return taken;
    }

    public Conversation close(String id) {
        String userId = currentUserId();
        boolean admin = isAdmin();

        if (!isStaff()) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        Criteria criteria = Criteria.where("_id").is(id).and("active")
                .is(true).and("status").in(ConversationStatus.WAITING, ConversationStatus.ASSIGNED);

        // STAFF chỉ được đóng phiên mình phụ trách.
        // ADMIN được đóng mọi phiên đang hoạt động.
        if (!admin) {
            criteria = new Criteria().andOperator(Criteria.where("_id").is(id), Criteria.where("active")
                    .is(true), Criteria.where("status")
                    .is(ConversationStatus.ASSIGNED), Criteria.where("staffId").is(userId));
        }

        Conversation closed = mongoTemplate.findAndModify(
                Query.query(criteria),
                new Update().set("status", ConversationStatus.CLOSED).set("active", false).set("modifiedDate", Instant.now()),
                FindAndModifyOptions.options().returnNew(true),
                Conversation.class
        );

        if (closed == null) {
            throw new AppException(ErrorCode.CONVERSATION_CLOSED);
        }

        publishConversation(closed);

        return closed;
    }

    // =====================================================
    // MESSAGE HISTORY
    // =====================================================

    public List<ChatMessage> history(String conversationId) {

        Conversation conversation = find(conversationId);

        String userId = currentUserId();

        boolean customer = userId.equals(conversation.getCustomerId());
        boolean assignedStaff = isStaff() && userId.equals(conversation.getStaffId());

        boolean admin = isAdmin();

        boolean staffCanReadWaiting = isStaff() && conversation.getStatus() == ConversationStatus.WAITING;

        if (!customer && !assignedStaff && !admin && !staffCanReadWaiting) {

            throw new AppException(ErrorCode.FORBIDDEN);
        }

        return messages.findByConversationIdOrderByCreatedDateAsc(conversationId);
    }

    public ChatMessage send(ChatMessageRequest request) {

        String content = request.message() == null
                ? ""
                : request.message().trim();

        if (!StringUtils.hasText(content)) {
            throw new AppException(ErrorCode.MESSAGE_EMPTY);
        }

        if (content.length() > 2000) {
            throw new AppException(ErrorCode.MESSAGE_EMPTY);
        }

        String userId = currentUserId();

        boolean admin = isAdmin();

        Conversation conversation = find(request.conversationId());

        boolean customer = userId.equals(conversation.getCustomerId());

        boolean assignedStaff = isStaff() && userId.equals(conversation.getStaffId());

        if (!customer && !assignedStaff) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }

        if (!conversation.isActive() || conversation.getStatus() == ConversationStatus.CLOSED) {
            throw new AppException(ErrorCode.CONVERSATION_CLOSED);
        }

        // CUSTOMER chỉ gửi khi phiên WAITING hoặc ASSIGNED.
        // STAFF/ADMIN chỉ gửi khi đã được phân công.
        if (!customer && conversation.getStatus() != ConversationStatus.ASSIGNED) {

            throw new AppException(ErrorCode.FORBIDDEN);
        }

        String senderRole = customer
                ? "CUSTOMER"
                : admin ? "ADMIN" : "STAFF";

        String senderName = customer
                ? conversation.getCustomerName()
                : conversation.getStaffName();

        Instant now = Instant.now();

        ChatMessage message = ChatMessage.builder()
                .conversationId(conversation.getId())
                .senderId(userId)
                .senderName(senderName)
                .senderRole(senderRole)
                .message(content)
                .createdDate(now)
                .build();

        // Chỉ cập nhật lastMessage nếu conversation còn active.
        var updated = mongoTemplate.updateFirst(
                Query.query(Criteria.where("_id").is(conversation.getId()).and("active")
                        .is(true).and("status").in(ConversationStatus.WAITING, ConversationStatus.ASSIGNED)),
                new Update().set("lastMessage", content).set("modifiedDate", now), Conversation.class
        );

        if (updated.getModifiedCount() == 0) {
            throw new AppException(ErrorCode.CONVERSATION_CLOSED);
        }

        ChatMessage saved = messages.save(message);

        publishMessage(conversation, saved);

        return saved;
    }

    private void publishConversation(Conversation conversation) {

        Map<?, ?> payload = objectMapper.convertValue(conversation, Map.class);
        // Customer
        socketServer.getRoomOperations("user:" + conversation.getCustomerId())
                .sendEvent("support:conversation", payload);

        // Nhân viên đang phụ trách
        if (conversation.getStaffId() != null) {

            socketServer.getRoomOperations("user:" + conversation.getStaffId())
                    .sendEvent("support:conversation", payload);
        }

        // Tất cả STAFF và ADMIN cập nhật hàng đợi
        socketServer.getRoomOperations("staff").sendEvent("support:queue");
    }

    private void publishMessage(Conversation conversation, ChatMessage message) {

        Map<?, ?> payload = objectMapper.convertValue(message, Map.class);

        socketServer.getRoomOperations("user:" + conversation.getCustomerId()).sendEvent("support:message", payload);

        if (conversation.getStaffId() != null) {

            socketServer.getRoomOperations("user:" + conversation.getStaffId()).sendEvent("support:message", payload);
        }
    }

    private Conversation find(String id) {

        return conversations.findById(id).orElseThrow(() -> new AppException(ErrorCode.CONVERSATION_NOT_FOUND));
    }

    private String currentUserId() {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null ||
                !authentication.isAuthenticated()) {

            throw new AppException(ErrorCode.FORBIDDEN);
        }

        return authentication.getName();
    }

    private boolean hasAuthority(String authority) {

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null) {
            return false;
        }

        return authentication.getAuthorities()
                .stream()
                .anyMatch(a ->
                        authority.equals(a.getAuthority())
                );
    }

    private boolean isAdmin() {
        return hasAuthority("ROLE_ADMIN");
    }

    private boolean isStaff() {
        return isAdmin() || hasAuthority("ROLE_STAFF");
    }

    private void requireStaff() {

        if (!isStaff()) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
    }

    private void requireAdmin() {

        if (!isAdmin()) {
            throw new AppException(ErrorCode.FORBIDDEN);
        }
    }

    private String fullName(ProfileResponse profile) {

        String firstName = profile.firstName() == null ? "" : profile.firstName();

        String lastName = profile.lastName() == null ? "" : profile.lastName();

        String name = (firstName + " " + lastName).trim();

        return name.isEmpty() ? "Người dùng" : name;
    }
}
