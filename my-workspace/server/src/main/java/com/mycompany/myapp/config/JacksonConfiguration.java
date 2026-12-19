package com.mycompany.myapp.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.introspect.DefaultAccessorNamingStrategy;

@Configuration
public class JacksonConfiguration {

    /*
     * Accept a lowercase letter after the get/set/is prefix, as Jackson 2 did.
     * A field like kValue has the accessors getkValue()/setkValue(), which Jackson 3 ignores by default.
     */
    @Bean
    public JsonMapperBuilderCustomizer accessorNamingCustomizer() {
        return builder -> builder.accessorNaming(new DefaultAccessorNamingStrategy.Provider().withFirstCharAcceptance(true, false));
    }
}
