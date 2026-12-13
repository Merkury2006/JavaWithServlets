package vsu.cs.web.servlets;

import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import vsu.cs.AppContainer;
import vsu.cs.AppFactory;
import vsu.cs.dto.web.response.CarResponse;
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

class CarServletTest {

    private AppContainer container;
    private CarServlet servlet;

    @BeforeEach
    void setUp() throws Exception {
        container = AppFactory.createInMemory();

        ServletContext context = FakeServletContext.create();
        context.setAttribute(AppContextListener.CONTAINER_ATTRIBUTE, container);

        ServletConfig config = mock(ServletConfig.class);
        when(config.getServletContext()).thenReturn(context);

        servlet = new CarServlet();
        servlet.init(config);
    }

    @Test
    @DisplayName("GET /api/cars отдаёт пустой массив")
    void returnsAllCars() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", null, null), resp.response());

        assertEquals(200, resp.status());
        assertEquals(0, JsonMapper.fromJson(resp.body(), CarResponse[].class).length);
    }

    @Test
    @DisplayName("POST /api/cars создаёт машину: 201 и Location")
    void createsCar() throws Exception {
        container.clientFacade.create("Иван", "+79990001122", "ivan@mail.ru");
        String json = "{\"clientId\":1,\"brand\":\"Lada\",\"model\":\"Vesta\","
                + "\"plateNumber\":\"А123ВС77\",\"year\":2020}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, json), resp.response());

        assertEquals(201, resp.status());
        verify(resp.response()).setHeader("Location", "/api/cars/1");
        assertEquals("Lada", JsonMapper.fromJson(resp.body(), CarResponse.class).brand());
    }

    @Test
    @DisplayName("GET /api/cars/{id} отдаёт машину")
    void returnsCarById() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");
        container.carFacade.create(1L, "Lada", "Vesta", "А123ВС77", 2020);

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/1", null), resp.response());

        assertEquals(200, resp.status());
        assertEquals("Vesta", JsonMapper.fromJson(resp.body(), CarResponse.class).model());
    }

    @Test
    @DisplayName("GET /api/cars/{id}/orders отдаёт заказы машины")
    void returnsOrdersOfCar() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");
        container.carFacade.create(1L, "Lada", "Vesta", "А123ВС77", 2020);
        container.workOrderFacade.create(1L);

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/1/orders", null), resp.response());

        assertEquals(200, resp.status());
        assertEquals(1, JsonMapper.fromJson(resp.body(), WorkOrderResponse[].class).length);
    }

    @Test
    @DisplayName("GET /api/cars/{id} для несуществующей — 404")
    void returns404ForMissingCar() throws Exception {
        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("GET", "/999", null), resp.response());

        assertEquals(404, resp.status());
        assertTrue(resp.body().contains("\"error\""), resp.body());
    }

    @Test
    @DisplayName("PUT /api/cars/{id} обновляет машину")
    void updatesCar() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");
        container.carFacade.create(1L, "Lada", "Vesta", "А123ВС77", 2020);
        String json = "{\"brand\":\"Kia\",\"model\":\"Rio\",\"plateNumber\":\"В456ЕК77\",\"year\":2021}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("PUT", "/1", json), resp.response());

        assertEquals(200, resp.status());
        CarResponse car = JsonMapper.fromJson(resp.body(), CarResponse.class);
        assertEquals("Kia", car.brand());
        assertEquals("Rio", car.model());
        assertEquals(2021, car.year());
    }

    @Test
    @DisplayName("PUT /api/cars/{id} для несуществующей — 404")
    void returns404ForUpdateMissingCar() throws Exception {
        String json = "{\"brand\":\"Kia\",\"model\":\"Rio\",\"plateNumber\":\"В456ЕК77\",\"year\":2021}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("PUT", "/999", json), resp.response());

        assertEquals(404, resp.status());
    }

    @Test
    @DisplayName("PUT с недопустимым годом — 400")
    void rejectsInvalidYearOnUpdate() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");
        container.carFacade.create(1L, "Lada", "Vesta", "А123ВС77", 2020);
        String json = "{\"brand\":\"Kia\",\"model\":\"Rio\",\"plateNumber\":\"В456ЕК77\",\"year\":1800}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("PUT", "/1", json), resp.response());

        assertEquals(400, resp.status());
    }

    @Test
    @DisplayName("DELETE /api/cars/{id} отдаёт 204 и удаляет машину")
    void deletesCar() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");
        container.carFacade.create(1L, "Lada", "Vesta", "А123ВС77", 2020);

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("DELETE", "/1", null), resp.response());

        assertEquals(204, resp.status());
        assertThrows(EntityNotFoundException.class, () -> container.carFacade.get(1L));
    }

    @Test
    @DisplayName("POST с несуществующим clientId — 404")
    void rejectsUnknownClient() throws Exception {
        String json = "{\"clientId\":999,\"brand\":\"Lada\",\"model\":\"Vesta\","
                + "\"plateNumber\":\"А123ВС77\",\"year\":2020}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, json), resp.response());

        assertEquals(404, resp.status());
    }

    @Test
    @DisplayName("POST с недопустимым годом — 400")    void rejectsInvalidYear() throws Exception {
        container.clientFacade.create("Иван", "+7", "i@m.ru");
        String json = "{\"clientId\":1,\"brand\":\"Lada\",\"model\":\"Vesta\","
                + "\"plateNumber\":\"А123ВС77\",\"year\":1800}";

        RecordingResponse resp = new RecordingResponse();
        servlet.service(TestHttp.request("POST", null, json), resp.response());

        assertEquals(400, resp.status());
    }
}
