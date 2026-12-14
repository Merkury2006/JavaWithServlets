package vsu.cs.web.servlets;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.AppContainer;
import vsu.cs.AppFactory;
import vsu.cs.domain.Car;
import vsu.cs.domain.Client;
import vsu.cs.domain.OrderStatus;
import vsu.cs.domain.WorkOrder;
import vsu.cs.domain.WorkOrderItem;
import vsu.cs.dto.web.response.WorkOrderItemResponse;
import vsu.cs.dto.web.response.WorkOrderResponse;
import vsu.cs.exception.EntityNotFoundException;
import vsu.cs.web.AppContextListener;
import vsu.cs.web.FakeServletContext;
import vsu.cs.web.RecordingResponse;
import vsu.cs.web.TestHttp;
import vsu.cs.web.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorkOrderServletTest {

    private AppContainer container;
    private WorkOrderServlet servlet;

    @BeforeEach
    void setUp() throws Exception {
        container = AppFactory.createInMemory();

        ServletContext context = FakeServletContext.create();
        context.setAttribute(AppContextListener.CONTAINER_ATTRIBUTE, container);

        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);

        servlet = new WorkOrderServlet();
        servlet.init(config);
    }

    @Test
    @DisplayName("GET /api/orders отдаёт пустой массив")
    void returnsAllOrders() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", null, null), resp.response());

        assertEquals(200, resp.status());
        assertEquals(0, JsonMapper.fromJson(resp.body(), WorkOrderResponse[].class).length);
    }

    @Test
    @DisplayName("GET /api/orders?status=NEW фильтрует по статусу")
    void filtersByStatus() throws Exception {
        createOrder();

        HttpServletRequest req = TestHttp.request("GET", null, null);
        when(req.getParameter("status")).thenReturn("new");

        RecordingResponse resp = new RecordingResponse();
        servlet.service(req, resp.response());

        assertEquals(200, resp.status());
        assertEquals(1, JsonMapper.fromJson(resp.body(), WorkOrderResponse[].class).length);
    }

    @Test
    @DisplayName("GET /api/orders?status=PENDING — 400")
    void rejectsUnknownStatus() throws Exception {
        HttpServletRequest req = TestHttp.request("GET", null, null);
        when(req.getParameter("status")).thenReturn("PENDING");

        RecordingResponse resp = new RecordingResponse();
        servlet.service(req, resp.response());

        assertEquals(400, resp.status());
    }

    @Test
    @DisplayName("POST /api/orders создаёт заказ: 201 и Location")
    void createsOrder() throws Exception {
        long carId = createCar();

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, "{\"carId\":" + carId + "}"), resp.response());

        assertEquals(201, resp.status());
        verify(resp.response()).setHeader("Location", "/api/orders/1");
        assertEquals("NEW", JsonMapper.fromJson(resp.body(), WorkOrderResponse.class).status().name());
    }

    @Test
    @DisplayName("POST /api/orders для несуществующей машины — 404")
    void rejectsOrderForMissingCar() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, "{\"carId\":999}"), resp.response());

        assertEquals(404, resp.status());
    }

    @Test
    @DisplayName("GET /api/orders/{id} отдаёт заказ")
    void returnsOrderById() throws Exception {
        createOrder();

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/1", null), resp.response());

        assertEquals(200, resp.status());
        assertEquals(OrderStatus.NEW, JsonMapper.fromJson(resp.body(), WorkOrderResponse.class).status());
    }

    @Test
    @DisplayName("GET /api/orders/{id} для несуществующего — 404")
    void returns404ForMissingOrder() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/999", null), resp.response());

        assertEquals(404, resp.status());
        assertTrue(resp.body().contains("\"error\""), resp.body());
    }

    @Test
    @DisplayName("GET /api/orders/{id}/items отдаёт пустой список")
    void returnsEmptyItems() throws Exception {
        createOrder();

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/1/items", null), resp.response());

        assertEquals(200, resp.status());
        assertEquals(0, JsonMapper.fromJson(resp.body(), WorkOrderItemResponse[].class).length);
    }

    @Test
    @DisplayName("POST /api/orders/{id}/items добавляет позицию и считает subtotal")
    void addsItem() throws Exception {
        createOrder();
        String json = "{\"description\":\"Замена масла\",\"price\":1000.0,\"quantity\":2}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", "/1/items", json), resp.response());

        assertEquals(201, resp.status());
        WorkOrderItemResponse item = JsonMapper.fromJson(resp.body(), WorkOrderItemResponse.class);
        assertEquals("Замена масла", item.description());
        assertEquals(2000.0, item.subtotal());
        assertEquals(1, container.workOrderFacade.getItems(1L).size());
    }

    @Test
    @DisplayName("PUT /api/orders/{id}/status меняет статус NEW -> IN_PROGRESS")
    void changesStatus() throws Exception {
        createOrder();

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("PUT", "/1/status", "{\"status\":\"IN_PROGRESS\"}"), resp.response());

        assertEquals(200, resp.status());
        assertEquals(OrderStatus.IN_PROGRESS, JsonMapper.fromJson(resp.body(), WorkOrderResponse.class).status());
    }

    @Test
    @DisplayName("PUT недопустимого перехода NEW -> DONE — 409")
    void rejectsIllegalTransition() throws Exception {
        createOrder();

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("PUT", "/1/status", "{\"status\":\"DONE\"}"), resp.response());

        assertEquals(409, resp.status());
        assertTrue(resp.body().contains("\"error\""), resp.body());
    }

    @Test
    @DisplayName("DELETE /api/orders/{id} отдаёт 204 и удаляет заказ")
    void deletesOrder() throws Exception {
        createOrder();

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("DELETE", "/1", null), resp.response());

        assertEquals(204, resp.status());
        assertThrows(EntityNotFoundException.class, () -> container.workOrderFacade.get(1L));
    }

    @Test
    @DisplayName("DELETE /api/orders/{id}/items/{itemId} удаляет позицию")
    void deletesItem() throws Exception {
        createOrder();
        WorkOrderItem item = container.workOrderFacade.addItem(1L, "Работа", 500.0, 1);

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("DELETE", "/1/items/" + item.getId(), null), resp.response());

        assertEquals(204, resp.status());
        assertEquals(0, container.workOrderFacade.getItems(1L).size());
    }

    @Test
    @DisplayName("DELETE чужой позиции — 404")
    void rejectsItemOfAnotherOrder() throws Exception {
        createOrder();
        createOrder();
        WorkOrderItem itemOfSecond = container.workOrderFacade.addItem(2L, "Работа", 500.0, 1);

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("DELETE", "/1/items/" + itemOfSecond.getId(), null), resp.response());

        assertEquals(404, resp.status());
        assertEquals(1, container.workOrderFacade.getItems(2L).size());
    }

    private long createCar() {
        Client client = container.clientFacade.create("Иван", "+79990001122", "ivan@mail.ru");
        Car car = container.carFacade.create(client.getId(), "Lada", "Vesta", "А123ВС77", 2020);
        return car.getId();
    }

    private long createOrder() {
        long carId = createCar();
        WorkOrder order = container.workOrderFacade.create(carId);
        return order.getId();
    }
}
