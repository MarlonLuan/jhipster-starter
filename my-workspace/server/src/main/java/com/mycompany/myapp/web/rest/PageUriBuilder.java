package com.mycompany.myapp.web.rest;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponents;
import org.springframework.web.util.UriComponentsBuilder;
import org.springframework.web.util.UriUtils;

/**
 * The address of a request for a page, which the links to the other pages are built from.
 * <p>
 * The values of the query of a request are encoded already, and a {@link UriComponentsBuilder} encodes them again: the link
 * of a request by {@code a%26b} would ask for {@code a%2526b}. This one encodes them once.
 */
public final class PageUriBuilder extends UriComponentsBuilder {

    private PageUriBuilder(UriComponentsBuilder request) {
        super(request);
        UriComponents address = request.build();
        // A proxy gives the scheme and the host as its client sent them, not encoded.
        UriComponents origin = UriComponentsBuilder.newInstance().scheme(address.getScheme()).host(address.getHost()).build().encode();
        scheme(origin.getScheme());
        host(origin.getHost());
        replaceQueryParams(encodeOnce(address.getQueryParams()));
    }

    /**
     * The address of the current request.
     *
     * @return the builder of the links.
     */
    public static UriComponentsBuilder fromCurrentRequest() {
        return new PageUriBuilder(ServletUriComponentsBuilder.fromCurrentRequest());
    }

    /**
     * {@inheritDoc}
     * <p>
     * The values are encoded.
     */
    @Override
    public String toUriString() {
        return build(true).toUriString();
    }

    private static MultiValueMap<String, String> encodeOnce(MultiValueMap<String, String> params) {
        MultiValueMap<String, String> encoded = new LinkedMultiValueMap<>();
        params.forEach((name, values) -> values.forEach(value -> encoded.add(encodeOnce(name), value == null ? null : encodeOnce(value))));
        return encoded;
    }

    private static String encodeOnce(String value) {
        return UriUtils.encode(decode(value), StandardCharsets.UTF_8);
    }

    private static String decode(String value) {
        try {
            return URLDecoder.decode(value, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            // Not encoded, like a lone percent sign.
            return value;
        }
    }
}
