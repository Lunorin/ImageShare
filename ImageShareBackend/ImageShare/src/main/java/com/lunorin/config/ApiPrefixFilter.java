package com.lunorin.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

//兼容接口文档中的 /api 前缀，转发时去掉该前缀
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiPrefixFilter extends OncePerRequestFilter {
    private static final String PREFIX = "/api";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getRequestURI();
        if (path.equals(PREFIX) || path.startsWith(PREFIX + "/")) {
            String newPath = path.substring(PREFIX.length());
            if (newPath.isEmpty()) {
                newPath = "/";
            }
            String finalPath = newPath;
            filterChain.doFilter(new HttpServletRequestWrapper(request) {
                @Override
                public String getRequestURI() {
                    return finalPath;
                }

                @Override
                public String getServletPath() {
                    return finalPath;
                }

                @Override
                public StringBuffer getRequestURL() {
                    StringBuffer url = new StringBuffer();
                    url.append(getScheme()).append("://").append(getServerName());
                    int port = getServerPort();
                    if (("http".equals(getScheme()) && port != 80) || ("https".equals(getScheme()) && port != 443)) {
                        url.append(':').append(port);
                    }
                    url.append(finalPath);
                    return url;
                }
            }, response);
            return;
        }
        filterChain.doFilter(request, response);
    }
}