package vsu.cs.web;

import jakarta.servlet.http.HttpServletRequest;

import java.io.BufferedReader;
import java.io.StringReader;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public final class TestHttp {

    private TestHttp() {
    }

    public static HttpServletRequest request(String method, String pathInfo, String body) throws Exception {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getMethod()).thenReturn(method);
        when(req.getPathInfo()).thenReturn(pathInfo);
        if (body != null) {
            when(req.getReader()).thenReturn(new BufferedReader(new StringReader(body)));
        }
        return req;
    }
}
