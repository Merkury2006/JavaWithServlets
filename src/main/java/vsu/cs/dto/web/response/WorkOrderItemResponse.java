package vsu.cs.dto.web.response;

public record WorkOrderItemResponse(Long id, Long workOrderId, String description,
                                    double price, int quantity, double subtotal) {
}
