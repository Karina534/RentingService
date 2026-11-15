package org.renting.booking.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.renting.booking.domain.entity.BookingEntity;
import org.renting.booking.dto.booking.BookingResponse;

@Mapper(componentModel = "spring")
public interface BookingMapper {

    BookingResponse toResponse(BookingEntity entity);
}
