/*
 * Copyright (C) 2015 Red Hat, Inc. and/or its affiliates.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package io.crysknife.ui.navigation.client.internal;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jakarta.enterprise.event.Event;

import io.crysknife.client.BeanManager;
import io.crysknife.client.utils.CreationalCallback;
import io.crysknife.ui.navigation.client.HistoryToken;
import io.crysknife.ui.navigation.client.NavigationEvent;
import io.crysknife.ui.navigation.client.PageRequest;

/**
 * The part of a {@link PageNode} that is the same for every page. The generator extends it once
 * per {@code @Page}, in the package of the page, and overrides only what the page declares: its
 * {@code @PageState} fields, its lifecycle methods and its security check.
 *
 * @param <P> the page class
 */
public abstract class AbstractPageNode<P> implements PageNode<P> {

    protected final BeanManager beanManager;
    private final Event<NavigationEvent> event;
    private final String name;
    private final String url;
    private final Class<P> type;
    private final boolean dependent;

    /**
     * @param dependent whether a page instance is destroyed when the page is left
     */
    protected AbstractPageNode(BeanManager beanManager, Event<NavigationEvent> event, String name,
                               String url, Class<P> type, boolean dependent) {
        this.beanManager = beanManager;
        this.event = event;
        this.name = name;
        this.url = url;
        this.type = type;
        this.dependent = dependent;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }

    @Override
    public String getURL() {
        return url;
    }

    @Override
    public Class<P> contentType() {
        return type;
    }

    @Override
    public void produceContent(CreationalCallback<P> callback) {
        callback.callback(beanManager.lookupBean(type).getInstance());
    }

    @Override
    public void pageHiding(P page, NavigationControl control) {
        control.proceed();
    }

    @Override
    public void pageHidden(P page) {
    }

    @Override
    public void pageShowing(P page, HistoryToken state, NavigationControl control) {
        event.fire(new NavigationEvent(new PageRequest(name, stateMap(state))));
        injectState(page, state);
        showing(page, state, control);
    }

    @Override
    public void pageShown(P page, HistoryToken state) {
        // the fields were set before @PageShowing, which may have changed them
        shown(page, state);
    }

    @Override
    public void pageUpdate(P page, HistoryToken state) {
        injectState(page, state);
        updated(page, state);
    }

    @Override
    public void destroy(P page) {
        if (dependent) {
            beanManager.destroyBean(page);
        }
    }

    /** A key with one value maps to the value, a key with several to the list of them. */
    private static Map<String, Object> stateMap(HistoryToken state) {
        Map<String, Object> map = new HashMap<>();
        for (String key : state.getState().keySet()) {
            List<String> values = state.getState().get(key);
            if (!values.isEmpty()) {
                map.put(key, values.size() == 1 ? values.get(0) : values);
            }
        }
        return map;
    }

    /** Sets the {@code @PageState} fields of the page from the state. */
    protected void injectState(P page, HistoryToken state) {
    }

    /** Calls the {@code @PageShowing} method; must call {@code control.proceed()} unless it does. */
    protected void showing(P page, HistoryToken state, NavigationControl control) {
        control.proceed();
    }

    /** Calls the {@code @PageShown} method. */
    protected void shown(P page, HistoryToken state) {
    }

    /** Calls the {@code @PageUpdate} method. */
    protected void updated(P page, HistoryToken state) {
    }
}
