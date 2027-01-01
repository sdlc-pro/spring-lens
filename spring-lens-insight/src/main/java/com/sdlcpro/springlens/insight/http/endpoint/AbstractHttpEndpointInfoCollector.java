package com.sdlcpro.springlens.insight.http.endpoint;

import com.sdlcpro.springlens.matcher.CompositeMatcher;
import com.sdlcpro.springlens.model.http.endpoint.HttpEndpointInfo;
import com.sdlcpro.springlens.util.Preconditions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.servlet.HandlerMapping;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Base class for {@link HttpEndpointInfoCollector} implementations, providing shared
 * ID generation and inclusion-matching logic for discovered endpoints.
 *
 * <p>Subclasses implement {@link HttpEndpointInfoCollector#collect}, typically wrapping each
 * candidate handler entry (e.g. a {@code RequestMappingInfo}/{@code HandlerMethod} pair)
 * in an {@link HttpEndpointInfoContext}, filtering it via
 * {@link #isEligibleToCollectInfo(HttpEndpointInfoContext)}, and assigning it an ID via
 * {@link #nextEndpointInfoId()} before adding it to the result list.</p>
 */
public abstract class AbstractHttpEndpointInfoCollector implements HttpEndpointInfoCollector {
    private static final Logger logger = LoggerFactory.getLogger(AbstractHttpEndpointInfoCollector.class);

    private final AtomicInteger idGenerator;

    private final CompositeMatcher<HttpEndpointInfoContext> endpointInfoCollectionMatcher;

    /**
     * @param idGenerator                   shared counter for assigning unique endpoint IDs
     * @param endpointInfoCollectionMatcher matcher used to filter eligible endpoint contexts
     * @throws NullPointerException if either argument is {@code null}
     */
    protected AbstractHttpEndpointInfoCollector(
            AtomicInteger idGenerator,
            CompositeMatcher<HttpEndpointInfoContext> endpointInfoCollectionMatcher) {
        this.idGenerator = Preconditions.requireNonNull(idGenerator, "The value of idGenerator must not be null");
        this.endpointInfoCollectionMatcher = Preconditions.requireNonNull(
                endpointInfoCollectionMatcher, "CompositeMatcher<EndpointInfoContext> must not be null");
    }

    /**
     * Returns whether the given context is eligible for collection based on the
     * configured matcher.
     */
    protected boolean isEligibleToCollectInfo(HttpEndpointInfoContext context) {
        return this.endpointInfoCollectionMatcher.matches(context);
    }

    /**
     * Atomically returns the next unique endpoint identifier.
     */
    protected int nextEndpointInfoId() {
        return this.idGenerator.incrementAndGet();
    }

    @Override
    public List<HttpEndpointInfo> collect(HandlerMapping mapping) {
        if (mapping != null && this.supports(mapping)) {
            try {
                return this.collectHttpEndpointInfos(mapping);
            } catch (Exception ex) {
                logger.debug("Failed to collect the HttpEndpointInfo due to ex: {}", ex.getMessage());
            }
        }

        return List.of();
    }

    protected abstract List<HttpEndpointInfo> collectHttpEndpointInfos(HandlerMapping mapping);
}
