package ru.lab2.organization.api;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** UTF-8 и ссылка на XSL в ответах API. */
@Component
public class XmlStylesheetFilter extends OncePerRequestFilter {
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(request.getContextPath() + "/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        var cached = new ContentCachingResponseWrapper(response);
        chain.doFilter(request, cached);
        String contentType = cached.getContentType();
        if (contentType != null && !contentType.contains("charset=")
                && (contentType.startsWith("application/json") || contentType.startsWith("application/xml"))) {
            cached.setContentType(contentType + ";charset=UTF-8");
        }
        if (contentType != null && contentType.startsWith("application/xml")
                && cached.getContentSize() > 0 && !"HEAD".equals(request.getMethod())) {
            String xml = new String(cached.getContentAsByteArray(), StandardCharsets.UTF_8);
            int position = xml.startsWith("<?xml ") ? xml.indexOf("?>") + 2 : 0;
            String instruction = "<?xml-stylesheet type=\"text/xsl\" href=\""
                    + request.getContextPath() + "/xsl/directory.xsl\"?>\n";
            byte[] result = (xml.substring(0, position) + instruction + xml.substring(position))
                    .getBytes(StandardCharsets.UTF_8);
            cached.resetBuffer();
            cached.setContentLength(result.length);
            cached.getOutputStream().write(result);
        }
        cached.copyBodyToResponse();
    }
}
