package vsu.cs.dto.web.response;

import vsu.cs.domain.OrderStatus;

import java.time.LocalDateTime;

public record WorkOrderResponse(Long id, Long carId, OrderStatus status, LocalDateTime createdAt, double totalPrice) {
}
