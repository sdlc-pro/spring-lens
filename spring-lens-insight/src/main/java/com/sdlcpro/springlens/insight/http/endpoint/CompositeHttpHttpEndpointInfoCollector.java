package com.sdlcpro.springlens.insight.http.endpoint;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.insight.http.HttpRequestMethodMatcher;
import com.sdlcpro.springlens.insight.http.HttpUriMatcher;
import com.sdlcpro.springlens.insight.util.SafeListenerInvoker;
import com.sdlcpro.springlens.listener.http.endpoint.HttpEndpointInfoCollectionListener;
import com.sdlcpro.springlens.matcher.CompositeMatcher;
import com.sdlcpro.springlens.model.http.endpoint.HttpEndpointInfo;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.web.servlet.HandlerMapping;

import java.util.LinkedList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@SpringLensInternalComponent
public final class CompositeHttpHttpEndpointInfoCollector implements SmartInitializingSingleton, HttpEndpointInfoCollector {
    private final List<HandlerMapping> handlerMappings;
    private final List<HttpEndpointInfoCollector> httpEndpointInfoCollectors;
    private final ObjectProvider<HttpEndpointInfoCollectionListener> endpointInfoCollectionListenerProvider;

    public CompositeHttpHttpEndpointInfoCollector(HttpEndpointInfoCollectorSettings settings,
                                                  List<HandlerMapping> handlerMappings,
                                                  ObjectProvider<HttpEndpointInfoCollectionListener> endpointInfoCollectionListenerProvider) {
        this.handlerMappings = handlerMappings;
        this.endpointInfoCollectionListenerProvider = endpointInfoCollectionListenerProvider;

        AtomicInteger idGenerator = new AtomicInteger(0);
        var matcher = createCollectionMatcher(settings);
        this.httpEndpointInfoCollectors = List.of(
                new RequestMappingHandlerMappingHttpEndpointInfoCollector(idGenerator, matcher),
                new RouterFunctionMappingHttpEndpointInfoCollector(idGenerator, matcher)
        );
    }

    private static CompositeMatcher<HttpEndpointInfoContext> createCollectionMatcher(HttpEndpointInfoCollectorSettings settings) {
        var matcher = new CompositeMatcher<HttpEndpointInfoContext>();

        if (!settings.includeToolInternal()) {
            matcher.addExcludeMatcher(new ToolInternalHttpEndpointMatcher<>());
        }

        matcher.addExcludeMatcher(new HttpUriMatcher<>(settings.excludeUriPatterns()));
        matcher.addExcludeMatcher(new HttpRequestMethodMatcher<>(settings.excludeHttpMethods()));
        matcher.addExcludeMatcher(new HandlerTypeMatcher<>(settings.excludeHandlerTypes()));

        return matcher;
    }

    @Override
    public void afterSingletonsInstantiated() {
        var endpointInfos = new LinkedList<HttpEndpointInfo>();
        for (HandlerMapping mapping : this.handlerMappings) {
            var collectedEndpointInfos = this.collect(mapping);
            if (collectedEndpointInfos != null && !collectedEndpointInfos.isEmpty()) {
                endpointInfos.addAll(collectedEndpointInfos);
            }
        }

        if (!endpointInfos.isEmpty()) {
            this.publishBeanDefinitionInfo(endpointInfos);
        }
    }

    @Override
    public List<HttpEndpointInfo> collect(HandlerMapping mapping) {
        return this.httpEndpointInfoCollectors.stream()
                .filter(c -> c.supports(mapping))
                .findFirst()
                .stream()
                .map(collector -> collector.collect(mapping))
                .findFirst()
                .orElse(List.of());

    }

    private void publishBeanDefinitionInfo(List<HttpEndpointInfo> httpEndpointInfos) {
        for (HttpEndpointInfo httpEndpointInfo : httpEndpointInfos) {
            SafeListenerInvoker.invoke(
                    this.endpointInfoCollectionListenerProvider,
                    httpEndpointInfo,
                    HttpEndpointInfoCollectionListener::onHttpEndpointInfoCollected
            );
        }
    }
}

