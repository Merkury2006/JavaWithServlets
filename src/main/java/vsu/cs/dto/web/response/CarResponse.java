package vsu.cs.dto.web.response;

public record CarResponse(Long id, Long clientId, String brand, String model, String plateNumber, int year) {
}
