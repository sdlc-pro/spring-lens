package com.sdlcpro.springlens.insight.support.matcher;

import com.sdlcpro.springlens.matcher.Matcher;
import org.springframework.util.CollectionUtils;

import java.util.Collection;

public abstract class CollectionContainsMatcher<T, V> implements Matcher<T> {
    private final Collection<? extends V> collection;

    public CollectionContainsMatcher(Collection<? extends V> collection) {
        this.collection = collection;
    }

    protected abstract V getProvidedValue(T context);

    @Override
    public boolean matches(T context) {
        return context != null
                && !CollectionUtils.isEmpty(this.collection)
                && this.collection.contains(this.getProvidedValue(context));
    }
}
