package vsu.cs.dto.web.request;

import vsu.cs.domain.OrderStatus;

public record ChangeStatusRequest(OrderStatus status) {
}
