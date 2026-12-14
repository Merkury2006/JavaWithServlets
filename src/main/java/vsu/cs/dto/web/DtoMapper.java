package vsu.cs.dto.web;

import vsu.cs.domain.Car;
import vsu.cs.domain.Client;
import vsu.cs.domain.WorkOrder;
import vsu.cs.domain.WorkOrderItem;
import vsu.cs.dto.web.response.CarResponse;
import vsu.cs.dto.web.response.ClientResponse;
import vsu.cs.dto.web.response.WorkOrderItemResponse;
import vsu.cs.dto.web.response.WorkOrderResponse;

public final class DtoMapper {

    private DtoMapper() {
    }

    public static ClientResponse toResponse(Client client) {
        return new ClientResponse(
                client.getId(),
                client.getFullName(),
                client.getPhone(),
                client.getEmail());
    }

    public static CarResponse toResponse(Car car) {
        return new CarResponse(
                car.getId(),
                car.getClientId(),
                car.getBrand(),
                car.getModel(),
                car.getPlateNumber(),
                car.getYear());
    }

    public static WorkOrderResponse toResponse(WorkOrder order) {
        return new WorkOrderResponse(
                order.getId(),
                order.getCarId(),
                order.getStatus(),
                order.getCreatedAt(),
                order.getTotalPrice());
    }

    public static WorkOrderItemResponse toResponse(WorkOrderItem item) {
        return new WorkOrderItemResponse(
                item.getId(),
                item.getWorkOrderId(),
                item.getDescription(),
                item.getPrice(),
                item.getQuantity(),
                item.getSubtotal());
    }
}
