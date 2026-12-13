package vsu.cs.web.servlets;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vsu.cs.domain.Car;
import vsu.cs.dto.web.DtoMapper;
import vsu.cs.dto.web.request.CreateCarRequest;
import vsu.cs.dto.web.request.UpdateCarRequest;
import vsu.cs.dto.web.response.CarResponse;
import vsu.cs.facade.CarFacade;
import vsu.cs.utils.PathParser;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/api/cars", "/api/cars/*"})
public class CarServlet extends BaseJsonServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        CarFacade facade = super.container().carFacade;
        List<String> segments = PathParser.segments(req.getPathInfo());

        if (segments.isEmpty()) {
            List<CarResponse> cars = facade.getAll().stream()
                    .map(DtoMapper::toResponse)
                    .toList();
            super.writeJson(resp, 200, cars);
            return;
        }

        long carId = PathParser.id(segments.get(0));

        if (segments.size() == 1) {
            super.writeJson(resp, 200, DtoMapper.toResponse(facade.get(carId)));
            return;
        }

        if (segments.size() == 2 && "orders".equals(segments.get(1))) {
            super.writeJson(resp, 200, super.container().workOrderFacade.getByCar(carId).stream()
                    .map(DtoMapper::toResponse)
                    .toList());
            return;
        }

        super.writeError(resp, 404, "Неизвестный путь: " + req.getPathInfo());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        CreateCarRequest body = super.readBody(req, CreateCarRequest.class);

        Car created = super.container().carFacade.create(
                body.clientId(),
                body.brand(),
                body.model(),
                body.plateNumber(),
                body.year());

        resp.setHeader("Location", "/api/cars/" + created.getId());
        super.writeJson(resp, 201, DtoMapper.toResponse(created));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = super.parseId(req.getPathInfo());
        UpdateCarRequest body = super.readBody(req, UpdateCarRequest.class);

        Car updated = super.container().carFacade.update(
                id,
                body.brand(),
                body.model(),
                body.plateNumber(),
                body.year());

        super.writeJson(resp, 200, DtoMapper.toResponse(updated));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) {
        super.container().carFacade.delete(super.parseId(req.getPathInfo()));
        resp.setStatus(204);
    }
}
