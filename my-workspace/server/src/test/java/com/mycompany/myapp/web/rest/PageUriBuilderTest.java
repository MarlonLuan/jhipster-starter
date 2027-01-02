package com.mycompany.myapp.web.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.util.UriComponentsBuilder;
import tech.jhipster.web.util.PaginationUtil;

/**
 * Test class for the {@link PageUriBuilder} utility class.
 */
class PageUriBuilderTest {

    @AfterEach
    void resetRequest() {
        RequestContextHolder.resetRequestAttributes();
    }

    private static UriComponentsBuilder builderOf(String query) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/samples");
        request.setQueryString(query);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        return PageUriBuilder.fromCurrentRequest();
    }

    private static String nextLinkOf(String query) {
        return nextLinkOf(builderOf(query));
    }

    private static String nextLinkOf(UriComponentsBuilder builder) {
        String links = PaginationUtil.generatePaginationHttpHeaders(builder, new PageImpl<>(List.of(), PageRequest.of(0, 20), 45)).getFirst(
            HttpHeaders.LINK
        );
        assertThat(links).isNotNull();
        return links.substring(links.indexOf('<') + 1, links.indexOf('>'));
    }

    @Test
    void shouldEncodeTheValuesOfTheRequestOnce() {
        assertThat(nextLinkOf("name.contains=a%26b%20%C3%A9%2C%3B%25%2B&sort=id,asc&page=0&size=20")).isEqualTo(
            "http://localhost/api/samples?name.contains=a%26b%20%C3%A9%2C%3B%25%2B&sort=id%2Casc&page=1&size=20"
        );
    }

    @Test
    void shouldKeepTheMeaningOfTheValuesNotEncoded() {
        // A plus sign is a space in a query.
        assertThat(nextLinkOf("query=a+b&filter[0]=c&flag&page=0&size=20")).isEqualTo(
            "http://localhost/api/samples?query=a%20b&filter%5B0%5D=c&flag&page=1&size=20"
        );
    }

    @Test
    void shouldKeepTheValuesOfARepeatedParameter() {
        assertThat(nextLinkOf("sort=name,desc&sort=id,asc&page=0&size=20")).isEqualTo(
            "http://localhost/api/samples?sort=name%2Cdesc&sort=id%2Casc&page=1&size=20"
        );
    }

    @Test
    void shouldAcceptAPercentSignNotEncoded() {
        assertThat(nextLinkOf("query=100%&page=0&size=20")).isEqualTo("http://localhost/api/samples?query=100%25&page=1&size=20");
    }
}
