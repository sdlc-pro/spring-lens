package com.sdlcpro.springlens.autoconfigure.http.endpoint;

import com.sdlcpro.springlens.annotation.SpringLensInternalComponent;
import com.sdlcpro.springlens.model.http.HttpRequestMethod;
import com.sdlcpro.springlens.model.http.endpoint.HandlerType;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;

@SpringLensInternalComponent
@ConfigurationProperties(prefix = "spring.lens.http.endpoint")
public class SpringLensHttpEndpointProperties {
    private boolean enabled = true;
    private final Include include = new Include();
    private final Exclude exclude = new Exclude();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Include getInclude() {
        return include;
    }

    public Exclude getExclude() {
        return exclude;
    }

    public static final class Include {
        private boolean toolInternal = false;

        public boolean isToolInternal() {
            return toolInternal;
        }

        public void setToolInternal(boolean toolInternal) {
            this.toolInternal = toolInternal;
        }
    }

    public static final class Exclude {
        private Set<String> uriPatterns = new LinkedHashSet<>();
        private Set<HttpRequestMethod> methods = EnumSet.noneOf(HttpRequestMethod.class);
        private Set<HandlerType> handlerTypes = EnumSet.noneOf(HandlerType.class);

        public Set<String> getUriPatterns() {
            return uriPatterns;
        }

        public void setUriPatterns(Set<String> uriPatterns) {
            this.uriPatterns = uriPatterns;
        }

        public Set<HttpRequestMethod> getMethods() {
            return methods;
        }

        public void setMethods(Set<HttpRequestMethod> methods) {
            this.methods = methods;
        }

        public Set<HandlerType> getHandlerTypes() {
            return handlerTypes;
        }

        public void setHandlerTypes(Set<HandlerType> handlerTypes) {
            this.handlerTypes = handlerTypes;
        }
    }
}
