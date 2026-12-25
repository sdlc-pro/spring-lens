package com.sdlcpro.springlens.model.http.endpoint;

import com.sdlcpro.springlens.model.http.HttpRequestMethod;
import com.sdlcpro.springlens.util.DefensiveCopies;
import com.sdlcpro.springlens.util.Preconditions;

import java.util.List;
import java.util.Set;

/**
 * Immutable snapshot describing a discovered Spring HTTP endpoint.
 * <p>
 * This model captures all routing metadata required by the Spring Lens
 * telemetry engine, including route path, supported HTTP methods,
 * media types, handler information, and method signature details.
 *
 * @param id                unique endpoint identifier
 * @param path              canonical endpoint path
 * @param httpMethods       supported HTTP methods
 * @param consumes          supported request media types
 * @param produces          supported response media types
 * @param handlerClassName  fully qualified handler class name
 * @param handlerMethodName handler method name
 * @param handlerMethodParams  ordered method parameter representations
 * @param handlerMethodReturnType        handler return type
 * @param handlerType       handler classification
 */
public record HttpEndpointInfo(
        int id,
        String path,
        Set<HttpRequestMethod> httpMethods,
        Set<String> consumes,
        Set<String> produces,
        String handlerClassName,
        String handlerMethodName,
        List<String> handlerMethodParams,
        String handlerMethodReturnType,
        HandlerType handlerType
) {

    public HttpEndpointInfo {

        Preconditions.isTrue(
                id > 0,
                "The value of id must be positive value"
        );

        Preconditions.notNull(
                path,
                "The value of path must not be null"
        );

        Preconditions.notEmpty(
                httpMethods,
                "Set of httpMethods must not be empty"
        );

        Preconditions.hasText(
                handlerClassName,
                "The value of handlerClassName must be provided"
        );

        Preconditions.hasText(
                handlerMethodName,
                "The value of handlerMethodName must be provided"
        );

        Preconditions.hasText(
                handlerMethodReturnType,
                "The value of handlerMethodReturnType must be provided"
        );

        Preconditions.notNull(
                handlerType,
                "The value of handlerType must not be null"
        );

        httpMethods = DefensiveCopies.immutableEnumSetOrEmpty(httpMethods);
        consumes = DefensiveCopies.immutableSetOrEmpty(consumes);
        produces = DefensiveCopies.immutableSetOrEmpty(produces);
        handlerMethodParams = DefensiveCopies.immutableListOrEmpty(handlerMethodParams);
    }
}
