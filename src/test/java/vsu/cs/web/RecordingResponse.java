package vsu.cs.web;

import jakarta.servlet.http.HttpServletResponse;

import java.io.PrintWriter;
import java.io.StringWriter;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public final class RecordingResponse {

    private final HttpServletResponse response = mock(HttpServletResponse.class);
    private final StringWriter body = new StringWriter();
    private int status = 200;

    public RecordingResponse() throws Exception {
        when(response.getWriter()).thenReturn(new PrintWriter(body));
        when(response.isCommitted()).thenReturn(false);
        doAnswer(invocation -> {
            status = invocation.getArgument(0);
            return null;
        }).when(response).setStatus(anyInt());
    }

    public HttpServletResponse response() {
        return this.response;
    }

    public int status() {
        return status;
    }

    public String body() {
        return body.toString();
    }
}
