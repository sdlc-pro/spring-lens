package com.sdlcpro.springlens.insight.http.endpoint;

import com.sdlcpro.springlens.model.http.HttpRequestMethod;
import com.sdlcpro.springlens.model.http.endpoint.HandlerType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HttpHttpHttpEndpointInfoCollectorSettingsTest {

    @Test
    @DisplayName("should default excludeUriPatterns to empty set when null")
    void shouldDefaultExcludeUriPatternsToEmptySet() {
        HttpEndpointInfoCollectorSettings settings = new HttpEndpointInfoCollectorSettings(
                true,
                null,
                EnumSet.of(HttpRequestMethod.GET),
                EnumSet.of(HandlerType.CONTROLLER)
        );

        assertTrue(settings.excludeUriPatterns().isEmpty());
    }

    @Test
    @DisplayName("should default excludeHttpMethods to empty set when null")
    void shouldDefaultExcludeMethodsToEmptySet() {
        HttpEndpointInfoCollectorSettings settings = new HttpEndpointInfoCollectorSettings(
                true,
                Set.of("/actuator/**"),
                null,
                EnumSet.of(HandlerType.CONTROLLER)
        );

        assertTrue(settings.excludeHttpMethods().isEmpty());
    }

    @Test
    @DisplayName("should default excludeHandlerTypes to empty set when null")
    void shouldDefaultExcludeHandlerTypesToEmptySet() {
        HttpEndpointInfoCollectorSettings settings = new HttpEndpointInfoCollectorSettings(
                true,
                Set.of("/actuator/**"),
                EnumSet.of(HttpRequestMethod.GET),
                null
        );

        assertTrue(settings.excludeHandlerTypes().isEmpty());
    }

    @Test
    @DisplayName("should default all null collections to empty sets")
    void shouldDefaultAllNullCollectionsToEmptySets() {
        HttpEndpointInfoCollectorSettings settings = new HttpEndpointInfoCollectorSettings(
                false,
                null,
                null,
                null
        );

        assertTrue(settings.excludeUriPatterns().isEmpty());
        assertTrue(settings.excludeHttpMethods().isEmpty());
        assertTrue(settings.excludeHandlerTypes().isEmpty());
    }

    @Test
    @DisplayName("should make defensive copies of all collections")
    void shouldMakeDefensiveCopies() {
        Set<String> uriPatterns = new HashSet<>();
        uriPatterns.add("/internal/**");

        var methods = EnumSet.of(HttpRequestMethod.GET);
        var handlerTypes = EnumSet.of(HandlerType.CONTROLLER);

        HttpEndpointInfoCollectorSettings settings = new HttpEndpointInfoCollectorSettings(
                true,
                uriPatterns,
                methods,
                handlerTypes
        );

        uriPatterns.add("/admin/**");
        methods.add(HttpRequestMethod.POST);
        handlerTypes.add(HandlerType.FUNCTIONAL);

        assertEquals(Set.of("/internal/**"), settings.excludeUriPatterns());
        assertEquals(Set.of(HttpRequestMethod.GET), settings.excludeHttpMethods());
        assertEquals(Set.of(HandlerType.CONTROLLER), settings.excludeHandlerTypes());
    }

    @Test
    @DisplayName("should preserve includeToolInternal flag")
    void shouldPreserveIncludeToolInternalFlag() {
        HttpEndpointInfoCollectorSettings settings = new HttpEndpointInfoCollectorSettings(
                true,
                Set.of(),
                EnumSet.noneOf(HttpRequestMethod.class),
                EnumSet.noneOf(HandlerType.class)
        );

        assertTrue(settings.includeToolInternal());
    }
}