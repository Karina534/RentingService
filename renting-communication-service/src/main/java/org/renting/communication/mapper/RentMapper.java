package org.renting.communication.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.renting.communication.domain.entity.RentEntity;
import org.renting.communication.dto.rent.RentResponse;

@Mapper(componentModel = "spring")
public interface RentMapper {

    RentResponse toResponse(RentEntity entity);
}
