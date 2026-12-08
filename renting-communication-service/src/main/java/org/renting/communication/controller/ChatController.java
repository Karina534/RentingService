package org.renting.communication.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.media.Content;
import org.renting.common.config.PublicApiDocumentation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.renting.communication.dto.chat.ChatResponse;
import org.renting.communication.dto.chat.CreateChatRequest;
import org.renting.communication.dto.chat.MessageResponse;
import org.renting.communication.dto.chat.SendMessageRequest;
import org.renting.common.dto.common.PageResponse;
import org.renting.common.security.SecurityUtils;
import org.renting.communication.service.ChatService;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
@Tag(name = "Chats", description = "Чаты и сообщения")
public class ChatController {

    private final ChatService chatService;

    @PostMapping("/chats")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Создать чат", description = "Создаёт чат с другим пользователем или возвращает существующий")
    @ApiResponse(responseCode = "201", description = "Возвращён новый или ранее созданный чат.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "400", ref = PublicApiDocumentation.BUSINESS_ERROR)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "409", ref = PublicApiDocumentation.CONFLICT)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public ChatResponse create(@Valid @RequestBody CreateChatRequest request) {
        return chatService.createChat(SecurityUtils.currentUserId(), request);
    }

    @GetMapping("/chats")
    @Operation(summary = "Список чатов", description = "Возвращает чаты текущего пользователя")
    @ApiResponse(responseCode = "200", description = "Страница чатов текущего пользователя.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    public PageResponse<ChatResponse> list(@ParameterObject @PageableDefault(size = 20) Pageable pageable) {
        return chatService.listChats(SecurityUtils.currentUserId(), pageable);
    }

    @GetMapping("/chats/{chatId}/messages")
    @Operation(summary = "Сообщения чата", description = "Возвращает сообщения конкретного чата, отсортированные от новых к старым")
    @ApiResponse(responseCode = "200", description = "Страница сообщений, начиная с самых новых.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public PageResponse<MessageResponse> listMessages(
            @PathVariable Long chatId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return chatService.listMessages(chatId, SecurityUtils.currentUserId(), pageable);
    }

    @PostMapping("/chats/{chatId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Отправить сообщение", description = "Добавляет новое сообщение в чат")
    @ApiResponse(responseCode = "201", description = "Сообщение отправлено.",
            useReturnTypeSchema = true)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    @ApiResponse(responseCode = "422", ref = PublicApiDocumentation.VALIDATION_ERROR)
    public MessageResponse sendMessage(
            @PathVariable Long chatId,
            @Valid @RequestBody SendMessageRequest request) {
        return chatService.sendMessage(chatId, SecurityUtils.currentUserId(), request);
    }

    @DeleteMapping("/chats/{chatId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить чат", description = "Удаляет чат, если текущий пользователь является его участником")
    @ApiResponse(responseCode = "204", description = "Чат удалён.",
            content = @Content)
    @ApiResponse(responseCode = "403", ref = PublicApiDocumentation.FORBIDDEN)
    @ApiResponse(responseCode = "404", ref = PublicApiDocumentation.NOT_FOUND)
    public void delete(@PathVariable Long chatId) {
        chatService.deleteChat(chatId, SecurityUtils.currentUserId());
    }
}
