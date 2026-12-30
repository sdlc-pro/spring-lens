package com.sdlcpro.springlens.storage.http.endpoint;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.model.http.endpoint.HttpEndpointInfo;
import com.sdlcpro.springlens.query.Filter;
import com.sdlcpro.springlens.query.PageRequest;
import com.sdlcpro.springlens.query.PageResponse;
import com.sdlcpro.springlens.query.QueryExecutor;
import com.sdlcpro.springlens.repository.http.HttpEndpointInfoRepository;
import com.sdlcpro.springlens.util.Preconditions;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

@SpringLensInternalComponent
public class InMemoryHttpEndpointInfoRepository implements HttpEndpointInfoRepository {
    private final QueryExecutor<HttpEndpointInfo> queryExecutor;
    private final List<HttpEndpointInfo> httpEndpointInfos;

    public InMemoryHttpEndpointInfoRepository() {
        this.queryExecutor = new QueryExecutor<>(HttpEndpointInfo.class);
        this.httpEndpointInfos = new CopyOnWriteArrayList<>();
    }

    @Override
    public PageResponse<HttpEndpointInfo> findAll(PageRequest pageRequest) {
        return this.findAll(Filter.UNFILTERED, pageRequest);
    }

    @Override
    public PageResponse<HttpEndpointInfo> findAll(Filter filter, PageRequest pageRequest) {
        return this.queryExecutor.execute(this.httpEndpointInfos, filter, pageRequest);
    }

    @Override
    public void save(HttpEndpointInfo entity) {
        Preconditions.notNull(entity, "HttpEndpointInfo must not be null");
        this.httpEndpointInfos.add(entity);
    }

    @Override
    public List<HttpEndpointInfo> findAll() {
        return List.copyOf(this.httpEndpointInfos);
    }

    @Override
    public Optional<HttpEndpointInfo> findById(Integer id) {
        return this.httpEndpointInfos.stream()
                .filter(i -> Objects.equals(i.id(), id))
                .findFirst();
    }

    @Override
    public void deleteById(Integer id) {
        throw new UnsupportedOperationException("HttpEndpointInfo delete operation is not supported");
    }

    @Override
    public long count() {
        return this.httpEndpointInfos.size();
    }
}
