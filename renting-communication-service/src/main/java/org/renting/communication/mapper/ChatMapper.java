package org.renting.communication.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.renting.communication.domain.entity.ChatEntity;
import org.renting.communication.domain.entity.MessageEntity;
import org.renting.communication.dto.chat.ChatResponse;
import org.renting.communication.dto.chat.MessageResponse;

@Mapper(componentModel = "spring")
public interface ChatMapper {

    ChatResponse toChatResponse(ChatEntity entity);

    @Mapping(target = "chatId", source = "chat.id")
    MessageResponse toMessageResponse(MessageEntity entity);
}
