package vsu.cs.dto.web.request;

public record AddOrderItemRequest(String description, double price, int quantity) {
}
