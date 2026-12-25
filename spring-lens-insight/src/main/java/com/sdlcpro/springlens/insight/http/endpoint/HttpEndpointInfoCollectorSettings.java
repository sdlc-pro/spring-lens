package com.sdlcpro.springlens.insight.http.endpoint;

import com.sdlcpro.springlens.model.http.HttpRequestMethod;
import com.sdlcpro.springlens.model.http.endpoint.HandlerType;
import com.sdlcpro.springlens.util.DefensiveCopies;

import java.util.Set;

/**
 * Immutable configuration settings used by endpoint information collectors.
 * <p>
 * This configuration controls which endpoints are considered during endpoint
 * discovery and collection.
 * </p>
 *
 * <ul>
 *     <li>{@code includeToolInternal} determines whether internal framework
 *     endpoints should be included.</li>
 *     <li>{@code excludeUriPatterns} defines URI path patterns to ignore.</li>
 *     <li>{@code excludeHttpMethods} defines HTTP methods to exclude.</li>
 *     <li>{@code excludeHandlerTypes} defines handler architectures to skip.</li>
 * </ul>
 *
 * <p>
 * All collection-based properties are defensively copied during construction to
 * guarantee immutability and prevent external modifications after
 * instantiation.
 * </p>
 *
 * @param includeToolInternal whether internally exposed endpoints should be collected
 * @param excludeUriPatterns  URI path patterns to ignore
 * @param excludeHttpMethods      HTTP methods to exclude
 * @param excludeHandlerTypes handler types to exclude
 */
public record HttpEndpointInfoCollectorSettings(
        boolean includeToolInternal,
        Set<String> excludeUriPatterns,
        Set<HttpRequestMethod> excludeHttpMethods,
        Set<HandlerType> excludeHandlerTypes
) {

    /**
     * Creates immutable collector settings.
     */
    public HttpEndpointInfoCollectorSettings {
        excludeUriPatterns = DefensiveCopies.immutableSetOrEmpty(excludeUriPatterns);
        excludeHttpMethods = DefensiveCopies.immutableEnumSetOrEmpty(excludeHttpMethods);
        excludeHandlerTypes = DefensiveCopies.immutableEnumSetOrEmpty(excludeHandlerTypes);
    }
}
