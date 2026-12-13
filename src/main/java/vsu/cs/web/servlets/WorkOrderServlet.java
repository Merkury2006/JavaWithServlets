package vsu.cs.web.servlets;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vsu.cs.domain.WorkOrder;
import vsu.cs.domain.WorkOrderItem;
import vsu.cs.dto.web.DtoMapper;
import vsu.cs.dto.web.request.AddOrderItemRequest;
import vsu.cs.dto.web.request.ChangeStatusRequest;
import vsu.cs.dto.web.request.CreateOrderRequest;
import vsu.cs.dto.web.response.WorkOrderItemResponse;
import vsu.cs.exception.EntityNotFoundException;
import vsu.cs.facade.WorkOrderFacade;
import vsu.cs.utils.ParamParser;
import vsu.cs.utils.PathParser;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/api/orders", "/api/orders/*"})
public class WorkOrderServlet extends BaseJsonServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        WorkOrderFacade facade = super.container().workOrderFacade;
        List<String> segments = PathParser.segments(req.getPathInfo());

        if (segments.isEmpty()) {
            String status = req.getParameter("status");

            List<WorkOrder> orders;
            if (status == null) {
                orders = facade.getAll();
            } else {
                orders = facade.getByStatus(ParamParser.status(status));
            }

            super.writeJson(resp, 200, orders.stream().map(DtoMapper::toResponse).toList());
            return;
        }

        long orderId = PathParser.id(segments.get(0));

        if (segments.size() == 1) {
            super.writeJson(resp, 200, DtoMapper.toResponse(facade.get(orderId)));
            return;
        }

        if (segments.size() == 2 && "items".equals(segments.get(1))) {
            List<WorkOrderItemResponse> items = facade.getItems(orderId).stream()
                    .map(DtoMapper::toResponse)
                    .toList();
            super.writeJson(resp, 200, items);
            return;
        }

        super.writeError(resp, 404, "Неизвестный путь: " + req.getPathInfo());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        WorkOrderFacade facade = super.container().workOrderFacade;
        List<String> segments = PathParser.segments(req.getPathInfo());

        if (segments.isEmpty()) {
            CreateOrderRequest body = super.readBody(req, CreateOrderRequest.class);
            WorkOrder created = facade.create(body.carId());
            resp.setHeader("Location", "/api/orders/" + created.getId());
            super.writeJson(resp, 201, DtoMapper.toResponse(created));
            return;
        }

        if (segments.size() == 2 && "items".equals(segments.get(1))) {
            long orderId = PathParser.id(segments.get(0));
            AddOrderItemRequest body = super.readBody(req, AddOrderItemRequest.class);
            WorkOrderItem item = facade.addItem(orderId, body.description(), body.price(), body.quantity());
            super.writeJson(resp, 201, DtoMapper.toResponse(item));
            return;
        }

        super.writeError(resp, 404, "Неизвестный путь: " + req.getPathInfo());
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        WorkOrderFacade facade = super.container().workOrderFacade;
        List<String> segments = PathParser.segments(req.getPathInfo());

        if (segments.size() == 2 && "status".equals(segments.get(1))) {
            long orderId = PathParser.id(segments.get(0));
            ChangeStatusRequest body = super.readBody(req, ChangeStatusRequest.class);
            WorkOrder updated = facade.changeStatus(orderId, body.status());
            super.writeJson(resp, 200, DtoMapper.toResponse(updated));
            return;
        }

        super.writeError(resp, 404, "Неизвестный путь: " + req.getPathInfo());
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        WorkOrderFacade facade = super.container().workOrderFacade;
        List<String> segments = PathParser.segments(req.getPathInfo());

        if (segments.size() == 1) {
            facade.delete(PathParser.id(segments.get(0)));
            resp.setStatus(204);
            return;
        }

        if (segments.size() == 3 && "items".equals(segments.get(1))) {
            long orderId = PathParser.id(segments.get(0));
            long itemId = PathParser.id(segments.get(2));
            requireItemOfOrder(facade, orderId, itemId);
            facade.removeItem(itemId);
            resp.setStatus(204);
            return;
        }

        super.writeError(resp, 404, "Неизвестный путь: " + req.getPathInfo());
    }

    private static void requireItemOfOrder(WorkOrderFacade facade, long orderId, long itemId) {
        boolean belongs = facade.getItems(orderId).stream()
                .anyMatch(item -> item.getId() != null && item.getId() == itemId);
        if (!belongs) {
            throw new EntityNotFoundException("Item not found: " + itemId);
        }
    }
}
