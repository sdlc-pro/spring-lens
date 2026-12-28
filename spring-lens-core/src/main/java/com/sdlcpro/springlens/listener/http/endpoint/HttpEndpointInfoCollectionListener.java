package com.sdlcpro.springlens.listener.http.endpoint;

import com.sdlcpro.springlens.model.http.endpoint.HttpEndpointInfo;

/**
 * Functional callback contract for receiving collected {@link HttpEndpointInfo}
 * domain models during framework scanning and route discovery phases.
 */
@FunctionalInterface
public interface HttpEndpointInfoCollectionListener {
    /**
     * Callback method triggered when EndpointInfo is collected.
     *
     * @param httpEndpointInfo the collected HTTP endpoint metadata
     */
    void onHttpEndpointInfoCollected(HttpEndpointInfo httpEndpointInfo);
}
