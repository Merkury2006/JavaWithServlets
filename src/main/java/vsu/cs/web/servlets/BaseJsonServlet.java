package vsu.cs.web.servlets;

import com.fasterxml.jackson.core.JsonProcessingException;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import vsu.cs.AppContainer;
import vsu.cs.exception.EntityNotFoundException;
import vsu.cs.exception.InvalidStateException;
import vsu.cs.exception.RepositoryException;
import vsu.cs.exception.ValidationException;
import vsu.cs.utils.PathParser;
import vsu.cs.web.AppContextListener;
import vsu.cs.web.json.ApiError;
import vsu.cs.web.json.JsonMapper;

import java.io.IOException;
import java.util.List;

public abstract class BaseJsonServlet extends HttpServlet {

    protected AppContainer container() {
        return AppContextListener.container(super.getServletContext());
    }

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            super.service(req, resp);
        } catch (JsonProcessingException e) {
            this.writeError(resp, 400, e.getOriginalMessage());
        } catch (ValidationException e) {
            this.writeError(resp, 400, e.getMessage());
        } catch (EntityNotFoundException e) {
            this.writeError(resp, 404, e.getMessage());
        } catch (InvalidStateException e) {
            this.writeError(resp, 409, e.getMessage());
        } catch (RepositoryException e) {
            this.writeError(resp, 500, e.getMessage());
        } catch (Exception e) {
            this.writeError(resp, 500, "Внутренняя ошибка сервера");
        }
    }

    protected <T> T readBody(HttpServletRequest req, Class<T> type) throws IOException {
        return JsonMapper.fromJson(req.getReader(), type);
    }

    protected boolean isCollection(String pathInfo) {
        return pathInfo == null || pathInfo.isEmpty() || pathInfo.equals("/");
    }

    protected long parseId(String pathInfo) {
        List<String> segments = PathParser.segments(pathInfo);
        if (segments.size() != 1) {
            throw new ValidationException("Ожидался один идентификатор в пути");
        }
        return PathParser.id(segments.getFirst());
    }

    protected void writeJson(HttpServletResponse resp, int status, Object body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(JsonMapper.toJson(body));
    }

    protected void writeError(HttpServletResponse resp, int status, String message) throws IOException {
        if (resp.isCommitted()) {
            return;
        }
        resp.reset();
        resp.setStatus(status);
        resp.setContentType("application/json;charset=UTF-8");
        resp.getWriter().write(JsonMapper.toJson(new ApiError(message)));
    }
}
