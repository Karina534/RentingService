package org.renting.communication.service;

import lombok.RequiredArgsConstructor;
import org.renting.communication.client.ListingClient;
import org.renting.communication.client.ListingSnapshot;
import org.renting.communication.domain.entity.ChatEntity;
import org.renting.communication.domain.entity.MessageEntity;
import org.renting.communication.domain.enums.RentStatus;
import org.renting.communication.dto.chat.ChatResponse;
import org.renting.communication.dto.chat.CreateChatRequest;
import org.renting.communication.dto.chat.MessageResponse;
import org.renting.communication.dto.chat.SendMessageRequest;
import org.renting.communication.mapper.ChatMapper;
import org.renting.communication.repository.ChatRepository;
import org.renting.communication.repository.MessageRepository;
import org.renting.communication.repository.RentRepository;
import org.renting.common.dto.common.PageResponse;
import org.renting.common.exception.BusinessException;
import org.renting.common.exception.ConflictException;
import org.renting.common.exception.ForbiddenException;
import org.renting.common.exception.NotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ChatService {
    private final ChatRepository chatRepository;
    private final MessageRepository messageRepository;
    private final ListingClient listingClient;
    private final RentRepository rentRepository;
    private final ChatMapper chatMapper;

    @Transactional
    public ChatResponse createChat(Long currentUserId, CreateChatRequest request) {
        if (currentUserId.equals(request.getOtherUserId())) throw new ConflictException("Cannot create chat with yourself");
        ListingSnapshot listing = listingClient.getSnapshot(request.getListingId());
        validateChatParticipants(listing, currentUserId, request.getOtherUserId());
        long user1Id = Math.min(currentUserId, request.getOtherUserId());
        long user2Id = Math.max(currentUserId, request.getOtherUserId());
        return chatRepository.findByUser1IdAndUser2IdAndListingId(user1Id, user2Id, listing.id())
                .map(chatMapper::toChatResponse)
                .orElseGet(() -> chatMapper.toChatResponse(chatRepository.save(ChatEntity.builder()
                        .user1Id(user1Id).user2Id(user2Id).listingId(listing.id()).build())));
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatResponse> listChats(Long userId, Pageable pageable) {
        Page<ChatEntity> page = chatRepository.findByParticipant(userId, pageable);
        return PageResponse.from(page, page.map(chatMapper::toChatResponse).getContent());
    }

    @Transactional(readOnly = true)
    public PageResponse<MessageResponse> listMessages(Long chatId, Long userId, Pageable pageable) {
        assertParticipant(chatId, userId);
        Page<MessageEntity> page = messageRepository.findByChatId(chatId, pageable);
        return PageResponse.from(page, page.map(chatMapper::toMessageResponse).getContent());
    }

    @Transactional
    public MessageResponse sendMessage(Long chatId, Long senderId, SendMessageRequest request) {
        ChatEntity chat = findChat(chatId);
        assertParticipant(chat, senderId);
        MessageEntity message = messageRepository.save(MessageEntity.builder()
                .chat(chat).senderId(senderId).content(request.getContent()).build());
        promoteRentOnOwnerReply(chat, senderId);
        return chatMapper.toMessageResponse(message);
    }

    @Transactional
    public void deleteChat(Long chatId, Long userId) {
        ChatEntity chat = findChat(chatId);
        assertParticipant(chat, userId);
        chatRepository.delete(chat);
    }

    @Transactional
    public ChatEntity findOrCreateForListing(Long listingId, Long userA, Long userB) {
        ListingSnapshot listing = listingClient.getSnapshot(listingId);
        validateChatParticipants(listing, userA, userB);
        long user1Id = Math.min(userA, userB);
        long user2Id = Math.max(userA, userB);
        return chatRepository.findByUser1IdAndUser2IdAndListingId(user1Id, user2Id, listingId)
                .orElseGet(() -> chatRepository.save(ChatEntity.builder()
                        .user1Id(user1Id).user2Id(user2Id).listingId(listingId).build()));
    }

    private void validateChatParticipants(ListingSnapshot listing, Long userA, Long userB) {
        if (listing.ownerId() == null) throw new BusinessException("Listing has no owner");
        Set<Long> participants = Set.of(userA, userB);
        if (!participants.contains(listing.ownerId())) throw new BusinessException("Chat must include the listing owner");
        if (participants.size() != 2) throw new BusinessException("Chat must be between the listing owner and another user");
    }

    private void promoteRentOnOwnerReply(ChatEntity chat, Long senderId) {
        ListingSnapshot listing = listingClient.getSnapshot(chat.getListingId());
        if (!senderId.equals(listing.ownerId())) return;
        Long guestId = chat.getUser1Id().equals(senderId) ? chat.getUser2Id() : chat.getUser1Id();
        rentRepository.findFirstByListingIdAndGuestIdOrderByCreatedAtDesc(chat.getListingId(), guestId)
                .filter(rent -> rent.getStatus() == RentStatus.NEW)
                .ifPresent(rent -> { rent.setStatus(RentStatus.IN_PROGRESS); rentRepository.save(rent); });
    }

    private ChatEntity findChat(Long chatId) {
        return chatRepository.findById(chatId).orElseThrow(() -> new NotFoundException("Chat not found"));
    }

    private void assertParticipant(Long chatId, Long userId) {
        if (!chatRepository.isParticipant(chatId, userId)) throw new ForbiddenException("Not a chat participant");
    }

    private void assertParticipant(ChatEntity chat, Long userId) {
        if (!chat.getUser1Id().equals(userId) && !chat.getUser2Id().equals(userId))
            throw new ForbiddenException("Not a chat participant");
    }
}
