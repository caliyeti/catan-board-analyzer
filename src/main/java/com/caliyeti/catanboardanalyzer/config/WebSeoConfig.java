package com.caliyeti.catanboardanalyzer.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC configuration adding SEO crawlability headers to JSON API endpoints.
 *
 * <p>Attaches {@code X-Robots-Tag: noindex} to all {@code /api/**} responses so raw API payloads
 * are excluded from standalone search-engine indexing while remaining fetchable by search-engine
 * page renderers.
 */
@Configuration
public class WebSeoConfig implements WebMvcConfigurer {

  /** HTTP header name instructing search-engine crawlers on indexing behavior. */
  public static final String ROBOTS_TAG_HEADER = "X-Robots-Tag";

  /** Header directive preventing standalone search-engine indexing of JSON API payloads. */
  public static final String NOINDEX_DIRECTIVE = "noindex";

  /** Creates a new {@code WebSeoConfig} instance. */
  public WebSeoConfig() {}

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry
        .addInterceptor(
            new HandlerInterceptor() {
              @Override
              public boolean preHandle(
                  HttpServletRequest request, HttpServletResponse response, Object handler) {
                response.setHeader(ROBOTS_TAG_HEADER, NOINDEX_DIRECTIVE);
                return true;
              }
            })
        .addPathPatterns("/api/**");
  }
}
