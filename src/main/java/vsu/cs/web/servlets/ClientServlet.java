package vsu.cs.web.servlets;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vsu.cs.domain.Client;
import vsu.cs.dto.web.DtoMapper;
import vsu.cs.dto.web.request.CreateClientRequest;
import vsu.cs.dto.web.request.UpdateClientRequest;
import vsu.cs.dto.web.response.CarResponse;
import vsu.cs.dto.web.response.ClientResponse;
import vsu.cs.facade.ClientFacade;
import vsu.cs.utils.PathParser;

import java.io.IOException;
import java.util.List;

@WebServlet(urlPatterns = {"/api/clients", "/api/clients/*"})
public class ClientServlet extends BaseJsonServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        ClientFacade facade = super.container().clientFacade;
        List<String> segments = PathParser.segments(req.getPathInfo());

        if (segments.isEmpty()) {
            List<ClientResponse> clients = facade.getAll().stream()
                    .map(DtoMapper::toResponse)
                    .toList();
            super.writeJson(resp, 200, clients);
            return;
        }

        long clientId = PathParser.id(segments.get(0));

        if (segments.size() == 1) {
            super.writeJson(resp, 200, DtoMapper.toResponse(facade.get(clientId)));
            return;
        }

        if (segments.size() == 2 && "cars".equals(segments.get(1))) {
            List<CarResponse> cars = super.container().carFacade.getByClient(clientId).stream()
                    .map(DtoMapper::toResponse)
                    .toList();
            super.writeJson(resp, 200, cars);
            return;
        }

        super.writeError(resp, 404, "Неизвестный путь: " + req.getPathInfo());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        CreateClientRequest body = super.readBody(req, CreateClientRequest.class);

        Client created = super.container().clientFacade.create(body.fullName(), body.phone(), body.email());

        resp.setHeader("Location", "/api/clients/" + created.getId());
        super.writeJson(resp, 201, DtoMapper.toResponse(created));
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        long id = super.parseId(req.getPathInfo());
        UpdateClientRequest body = super.readBody(req, UpdateClientRequest.class);

        Client updated = super.container().clientFacade.update(id, body.fullName(), body.phone(), body.email());

        super.writeJson(resp, 200, DtoMapper.toResponse(updated));
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) {
        super.container().clientFacade.delete(super.parseId(req.getPathInfo()));
        resp.setStatus(204);
    }
}
