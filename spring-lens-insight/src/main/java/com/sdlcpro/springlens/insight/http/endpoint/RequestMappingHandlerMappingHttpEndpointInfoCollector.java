package com.sdlcpro.springlens.insight.http.endpoint;

import com.sdlcpro.springlens.accessor.DeferredResultAccessor;
import com.sdlcpro.springlens.matcher.CompositeMatcher;
import com.sdlcpro.springlens.model.http.HttpRequestMethod;
import com.sdlcpro.springlens.model.http.endpoint.HandlerType;
import com.sdlcpro.springlens.model.http.endpoint.HttpEndpointInfo;
import com.sdlcpro.springlens.util.ClassInspector;
import org.springframework.http.MediaType;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;
import java.util.EnumSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

public class RequestMappingHandlerMappingHttpEndpointInfoCollector extends AbstractHttpEndpointInfoCollector {

    protected RequestMappingHandlerMappingHttpEndpointInfoCollector(
            AtomicInteger idGenerator,
            CompositeMatcher<HttpEndpointInfoContext> endpointInfoCollectionMatcher) {
        super(idGenerator, endpointInfoCollectionMatcher);
    }

    @Override
    public boolean supports(HandlerMapping mapping) {
        return mapping instanceof RequestMappingHandlerMapping;
    }

    @Override
    public List<HttpEndpointInfo> collectHttpEndpointInfos(HandlerMapping mapping) {
        return ((RequestMappingHandlerMapping) mapping).getHandlerMethods()
                .entrySet()
                .stream()
                .flatMap(e -> toEndpointInfoList(e.getKey(), e.getValue()).stream())
                .toList();

    }

    private List<HttpEndpointInfo> toEndpointInfoList(RequestMappingInfo mappingInfo, HandlerMethod handlerMethod) {
        var endpointInfos = new LinkedList<HttpEndpointInfo>();

        var httpMethods = mappingInfo.getMethodsCondition().getMethods();
        var httpRequestMethods = httpMethods.isEmpty()
                ? EnumSet.of(HttpRequestMethod.UNDEFINED)
                : httpMethods.stream()
                .map(m -> HttpRequestMethod.from(m.name()))
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(HttpRequestMethod.class)));

        var deferredConsumes = DeferredResultAccessor.<Set<String>>of(() -> {
            var consumesCondition = mappingInfo.getConsumesCondition();
            return consumesCondition.isEmpty() ? Set.of() : consumesCondition.getConsumableMediaTypes()
                    .stream()
                    .map(MediaType::toString)
                    .collect(Collectors.toSet());
        });

        var deferredProduces = DeferredResultAccessor.<Set<String>>of(() -> {
            var producesCondition = mappingInfo.getProducesCondition();
            return producesCondition.isEmpty() ? Set.of() : producesCondition.getProducibleMediaTypes()
                    .stream()
                    .map(MediaType::toString)
                    .collect(Collectors.toSet());

        });

        Class<?> handlerClass = handlerMethod.getBeanType();
        String handlerClassName = ClassInspector.getQualifiedClassName(handlerClass);
        Method method = handlerMethod.getMethod();
        String handlerMethodName = ClassInspector.getMethodName(method);
        String returnType = ClassInspector.getQualifiedMethodReturnType(method);

        var deferredMethodParameters = DeferredResultAccessor.of(() -> ClassInspector.getMethodParameters(method));

        Set<String> paths = mappingInfo.getDirectPaths();
        for (String path : paths) {
            var endpointContext = new HttpEndpointInfoContext(
                    handlerClass,
                    path,
                    httpRequestMethods,
                    HandlerType.CONTROLLER
            );

            if (super.isEligibleToCollectInfo(endpointContext)) {
                endpointInfos.add(new HttpEndpointInfo(
                        super.nextEndpointInfoId(),
                        path,
                        httpRequestMethods,
                        deferredConsumes.getResult(),
                        deferredProduces.getResult(),
                        handlerClassName,
                        handlerMethodName,
                        deferredMethodParameters.getResult(),
                        returnType,
                        HandlerType.CONTROLLER
                ));
            }
        }

        return endpointInfos;
    }
}
