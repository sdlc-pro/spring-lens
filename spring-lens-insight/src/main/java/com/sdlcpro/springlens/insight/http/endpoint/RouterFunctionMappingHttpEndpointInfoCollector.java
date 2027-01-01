package com.sdlcpro.springlens.insight.http.endpoint;

import com.sdlcpro.springlens.matcher.CompositeMatcher;
import com.sdlcpro.springlens.model.http.HttpRequestMethod;
import com.sdlcpro.springlens.model.http.endpoint.HandlerType;
import com.sdlcpro.springlens.model.http.endpoint.HttpEndpointInfo;
import com.sdlcpro.springlens.util.ClassInspector;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.HandlerMapping;
import org.springframework.web.servlet.function.*;
import org.springframework.web.servlet.function.support.RouterFunctionMapping;

import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

public class RouterFunctionMappingHttpEndpointInfoCollector extends AbstractHttpEndpointInfoCollector {
    private static final List<String> FUNCTIONAL_METHOD_PARAMETERS = List.of("ServerRequest request");
    private static final String FUNCTIONAL_METHOD_RETURN_TYPE = "ServerResponse";

    protected RouterFunctionMappingHttpEndpointInfoCollector(
            AtomicInteger idGenerator,
            CompositeMatcher<HttpEndpointInfoContext> endpointInfoCollectionMatcher) {
        super(idGenerator, endpointInfoCollectionMatcher);
    }

    @Override
    public boolean supports(HandlerMapping mapping) {
        return mapping instanceof RouterFunctionMapping;
    }

    @Override
    public List<HttpEndpointInfo> collectHttpEndpointInfos(HandlerMapping mapping) {
        RouterFunction<?> routerFunction = ((RouterFunctionMapping) mapping).getRouterFunction();
        var endpointVisitor = new FunctionalEndpointVisitor();
        routerFunction.accept(endpointVisitor);
        return endpointVisitor.getEndpoints();
    }

    private class FunctionalEndpointVisitor implements RouterFunctions.Visitor {
        private final List<HttpEndpointInfo> endpoints;
        private final Deque<String> prefixStack;

        public FunctionalEndpointVisitor() {
            this.endpoints = new LinkedList<>();
            this.prefixStack = new LinkedList<>();
        }

        @Override
        public void startNested(RequestPredicate predicate) {
            String nestedPrefix = extractPath(predicate);
            if (!nestedPrefix.isEmpty()) {
                prefixStack.addLast(nestedPrefix);
            }
        }

        @Override
        public void endNested(RequestPredicate predicate) {
            if (!prefixStack.isEmpty()) {
                String nestedPrefix = extractPath(predicate);
                if (!nestedPrefix.isEmpty()) {
                    prefixStack.removeLast();
                }
            }
        }

        @Override
        public void route(RequestPredicate predicate, HandlerFunction<?> handlerFunction) {
            String leafPath = extractPath(predicate);
            String absolutePath = buildAbsolutePath(this.prefixStack, leafPath);

            EnumSet<HttpRequestMethod> httpRequestMethods = extractHttpRequestMethods(predicate);
            Set<String> consumes = extractConsumes(predicate);
            Set<String> produces = extractProduces(predicate);

            Class<?> handlerClass = handlerFunction.getClass();
            String handlerClassName = ClassInspector.getQualifiedClassName(handlerClass);
            String handlerMethodName = handlerClassName.contains("$$Lambda") ? "lambda$expression" : "handle";

            var endpointContext = new HttpEndpointInfoContext(
                    handlerClass,
                    absolutePath,
                    httpRequestMethods,
                    HandlerType.FUNCTIONAL
            );

            if (RouterFunctionMappingHttpEndpointInfoCollector.this.isEligibleToCollectInfo(endpointContext)) {
                this.endpoints.add(new HttpEndpointInfo(
                        RouterFunctionMappingHttpEndpointInfoCollector.this.nextEndpointInfoId(),
                        absolutePath,
                        httpRequestMethods,
                        consumes,
                        produces,
                        handlerClassName,
                        handlerMethodName,
                        FUNCTIONAL_METHOD_PARAMETERS,
                        FUNCTIONAL_METHOD_RETURN_TYPE,
                        HandlerType.FUNCTIONAL
                ));
            }
        }

        @Override
        public void resources(Function<ServerRequest, Optional<Resource>> lookupFunction) {

        }

        @Override
        public void attributes(Map<String, Object> attributes) {

        }

        @Override
        public void unknown(RouterFunction<?> routerFunction) {

        }

        private static String buildAbsolutePath(Deque<String> prefixes, String leafPath) {
            StringBuilder builder = new StringBuilder();
            for (String prefix : prefixes) {
                appendSegment(builder, prefix);
            }
            appendSegment(builder, leafPath);

            String path = builder.toString();
            return path.isEmpty() ? "/" : path;
        }

        private static void appendSegment(StringBuilder builder, String segment) {
            if (segment == null || segment.isEmpty() || "/".equals(segment)) {
                return;
            }

            if (!segment.startsWith("/")) {
                builder.append("/");
            }

            builder.append(segment);

            if (builder.length() > 1 && builder.charAt(builder.length() - 1) == '/') {
                builder.setLength(builder.length() - 1);
            }
        }

        private static String extractPath(RequestPredicate predicate) {
            String predicateString = predicate.toString();

            if (predicateString.contains("&&")) {
                String[] parts = predicateString.split("&&");
                for (String part : parts) {
                    String clean = part.replace("(", "").replace(")", "").trim();
                    if (clean.startsWith("/")) {
                        return clean;
                    }

                    if (!clean.isEmpty() && isMethodOrHeader(clean)) {
                        return clean;
                    }
                }
                return "";
            } else {
                String clean = predicateString.replace("(", "").replace(")", "").trim();
                if (clean.startsWith("/")) {
                    return clean;
                }
                if (!clean.isEmpty() && isMethodOrHeader(clean)) {
                    return clean;
                }
                return "";
            }
        }

        private static boolean isMethodOrHeader(String segment) {
            String upper = segment.toUpperCase();
            if (upper.equals("GET") || upper.equals("POST") || upper.equals("PUT") ||
                    upper.equals("DELETE") || upper.equals("PATCH") || upper.equals("OPTIONS") || upper.equals("HEAD")) {
                return false;
            }

            return !segment.contains(":") && !segment.contains("==") && !segment.contains("=");
        }

        private static EnumSet<HttpRequestMethod> extractHttpRequestMethods(RequestPredicate predicate) {
            String str = predicate.toString().toUpperCase();
            if (str.contains("GET")) return EnumSet.of(HttpRequestMethod.GET);
            if (str.contains("POST")) return EnumSet.of(HttpRequestMethod.POST);
            if (str.contains("PUT")) return EnumSet.of(HttpRequestMethod.PUT);
            if (str.contains("DELETE")) return EnumSet.of(HttpRequestMethod.DELETE);
            if (str.contains("PATCH")) return EnumSet.of(HttpRequestMethod.PATCH);
            if (str.contains("OPTIONS")) return EnumSet.of(HttpRequestMethod.OPTIONS);
            if (str.contains("TRACE")) return EnumSet.of(HttpRequestMethod.TRACE);
            return EnumSet.of(HttpRequestMethod.UNDEFINED);
        }

        private static Set<String> extractConsumes(RequestPredicate predicate) {
            return Set.of("*/*");
        }

        private static Set<String> extractProduces(RequestPredicate predicate) {
            return Set.of("*/*");
        }

        public List<HttpEndpointInfo> getEndpoints() {
            return this.endpoints;
        }
    }
}
