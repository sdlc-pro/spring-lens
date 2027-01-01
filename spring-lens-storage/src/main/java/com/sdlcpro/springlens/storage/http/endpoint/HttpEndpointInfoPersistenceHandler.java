package com.sdlcpro.springlens.storage.http.endpoint;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.listener.http.endpoint.HttpEndpointInfoCollectionListener;
import com.sdlcpro.springlens.model.http.endpoint.HttpEndpointInfo;
import com.sdlcpro.springlens.repository.http.HttpEndpointInfoRepository;

@SpringLensInternalComponent
public class HttpEndpointInfoPersistenceHandler implements HttpEndpointInfoCollectionListener {
    private final HttpEndpointInfoRepository httpEndpointInfoRepository;

    public HttpEndpointInfoPersistenceHandler(HttpEndpointInfoRepository httpEndpointInfoRepository) {
        this.httpEndpointInfoRepository = httpEndpointInfoRepository;
    }

    @Override
    public void onHttpEndpointInfoCollected(HttpEndpointInfo httpEndpointInfo) {
        if (httpEndpointInfo != null) {
            this.httpEndpointInfoRepository.save(httpEndpointInfo);
        }
    }
}
