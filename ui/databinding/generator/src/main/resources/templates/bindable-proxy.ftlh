<#-- Snapshot of every property of the target, taken before a delegated method runs. The items of
     a collection or map are copied only if someone listens: nobody else sees a change in place. -->
<#macro snapshot>
        boolean bindable$watched = !bindable$listeners.isEmpty();
<#list properties as prop>
        Object bindable$old_${prop.name} = bindable$target.${prop.getterName}();
<#if prop.collection>
        java.util.List<?> bindable$items_${prop.name} = !bindable$watched || bindable$old_${prop.name} == null ? null
            : new java.util.ArrayList<>((java.util.Collection<?>) bindable$old_${prop.name});
<#elseif prop.map>
        java.util.Map<?, ?> bindable$items_${prop.name} = !bindable$watched || bindable$old_${prop.name} == null ? null
            : new java.util.HashMap<>((java.util.Map<?, ?>) bindable$old_${prop.name});
</#if>
</#list>
</#macro>
<#-- Publishes the properties a delegated method changed. -->
<#macro publish>
<#list properties as prop>
            Object bindable$new_${prop.name} = bindable$target.${prop.getterName}();
<#if prop.bindable>
            if (bindable$old_${prop.name} != bindable$new_${prop.name}) {
                bindable$fire("${prop.name}", bindable$old_${prop.name}, bindable$new_${prop.name});
            }
<#elseif prop.collection || prop.map>
            if (bindable$old_${prop.name} != bindable$new_${prop.name}) {
<#if prop.observable??>
                _observable_${prop.name} = null;
</#if>
                bindable$fire("${prop.name}", bindable$old_${prop.name}, bindable$new_${prop.name});
            } else if (bindable$items_${prop.name} != null && !io.crysknife.ui.databinding.internal.Snapshots.same(
<#if prop.collection>
                    bindable$items_${prop.name}, (java.util.Collection<?>) bindable$new_${prop.name})) {
<#else>
                    bindable$items_${prop.name}, (java.util.Map<?, ?>) bindable$new_${prop.name})) {
</#if>
                bindable$fireCollection("${prop.name}");
            }
<#else>
            if (!java.util.Objects.equals(bindable$old_${prop.name}, bindable$new_${prop.name})) {
                bindable$fire("${prop.name}", bindable$old_${prop.name}, bindable$new_${prop.name});
            }
</#if>
</#list>
</#macro>
package ${package};

import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.PropertyListener;

public class ${proxy} extends ${bean} implements BindableProxy<${bean}> {

    private ${bean} bindable$target;
    private final java.util.List<PropertyListener> bindable$listeners = new java.util.ArrayList<>();

<#list properties as prop>
<#if prop.observable??>
    @SuppressWarnings({"unchecked", "rawtypes"})
    private ${prop.observable} _observable_${prop.name};
</#if>
</#list>

    public ${proxy}(${bean} target) {
        this.bindable$target = target;
    }

    private void bindable$fire(String property, Object oldValue, Object newValue) {
        // a copy: a listener may remove itself (or others) while the change is published
        for (PropertyListener listener : new java.util.ArrayList<>(bindable$listeners)) {
            listener.onPropertyChanged(this, property, oldValue, newValue);
        }
    }

<#if delegates?has_content>
    @SuppressWarnings("unchecked")
    private static <V> V bindable$raw(V value) {
        return value instanceof BindableProxy ? (V) ((BindableProxy<?>) value).unwrap() : value;
    }

</#if>
    private void bindable$fireCollection(String property) {
        Object current = getPropertyValue(property);
        bindable$fire(property, current, current);
    }

    @Override
    public void addPropertyListener(PropertyListener listener) {
        bindable$listeners.add(listener);
    }

    @Override
    public void removePropertyListener(PropertyListener listener) {
        bindable$listeners.remove(listener);
    }

    @Override
    public int propertyListenerCount() {
        return bindable$listeners.size();
    }

<#list properties as prop>
<#if prop.bindable>
    @Override
    public ${prop.getterType?no_esc} ${prop.getterName}() {
        if (bindable$target == null) {
            return super.${prop.getterName}();
        }
        ${prop.getterType?no_esc} raw = bindable$target.${prop.getterName}();
        if (raw == null) return null;
        // the declared type's factory: the value may be a non-bindable subclass
        return (${prop.getterType?no_esc}) io.crysknife.ui.databinding.internal.BindableProxyRegistry.proxyFor(raw, ${prop.typeLiteral?no_esc}.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void set${prop.capitalizedName}(${prop.type?no_esc} value) {
        if (bindable$target == null) {
            super.set${prop.capitalizedName}(value);
            return;
        }
        if (value instanceof BindableProxy) {
            value = (${prop.type?no_esc}) ((BindableProxy<?>) value).unwrap();
        }
        ${prop.getterType?no_esc} oldValue = bindable$target.${prop.getterName}();
        bindable$target.set${prop.capitalizedName}(value);
        if (oldValue != value) {
            bindable$fire("${prop.name}", oldValue, value);
        }
    }

<#elseif prop.observable??>
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public ${prop.getterType?no_esc} ${prop.getterName}() {
        if (bindable$target == null) {
            return super.${prop.getterName}();
        }
        ${prop.getterType?no_esc} raw = bindable$target.${prop.getterName}();
        if (raw == null) return null;
        if (_observable_${prop.name} == null || _observable_${prop.name}.unwrap() != raw) {
            _observable_${prop.name} = new ${prop.observable}(
                raw, "${prop.name}", (java.util.function.Consumer<String>) propName -> bindable$fireCollection(propName)<#if prop.elementBindable>,
                (java.util.function.UnaryOperator<Object>) element -> io.crysknife.ui.databinding.internal.BindableProxyRegistry.proxyFor(element, ${prop.elementType?no_esc}.class)</#if>);
        }
        return _observable_${prop.name};
    }

    @Override
    public void set${prop.capitalizedName}(${prop.type?no_esc} value) {
        if (bindable$target == null) {
            super.set${prop.capitalizedName}(value);
            return;
        }
        ${prop.getterType?no_esc} oldValue = bindable$target.${prop.getterName}();
        bindable$target.set${prop.capitalizedName}(value);
        if (oldValue != value) {
            _observable_${prop.name} = null;
            bindable$fire("${prop.name}", oldValue, value);
        }
    }

<#else>
    @Override
    public ${prop.getterType?no_esc} ${prop.getterName}() {
        if (bindable$target == null) {
            return super.${prop.getterName}();
        }
        return bindable$target.${prop.getterName}();
    }

    @Override
    public void set${prop.capitalizedName}(${prop.type?no_esc} value) {
        if (bindable$target == null) {
            super.set${prop.capitalizedName}(value);
            return;
        }
        ${prop.getterType?no_esc} oldValue = bindable$target.${prop.getterName}();
        bindable$target.set${prop.capitalizedName}(value);
        if (!java.util.Objects.equals(oldValue, value)) {
            bindable$fire("${prop.name}", oldValue, value);
        }
    }

</#if>
</#list>

<#list delegates as method>
    @Override
    ${method.signature?no_esc} {
        if (bindable$target == null) {
            <#if !method.returnsVoid>return </#if>super.${method.call?no_esc};
<#if method.returnsVoid>
            return;
</#if>
        }
<@snapshot/>
        try {
            <#if !method.returnsVoid>return </#if>bindable$target.${method.targetCall?no_esc};
        } finally {
<@publish/>
        }
    }

</#list>
    @Override
    public String toString() {
        return bindable$target == null ? super.toString() : bindable$target.toString();
    }

<#if overridesEquals>
    @Override
    public boolean equals(Object other) {
        if (bindable$target == null) {
            return super.equals(other);
        }
        return bindable$target.equals(other instanceof BindableProxy ? ((BindableProxy<?>) other).unwrap() : other);
    }

</#if>
<#if overridesHashCode>
    @Override
    public int hashCode() {
        return bindable$target == null ? super.hashCode() : bindable$target.hashCode();
    }

</#if>
    @Override
    public ${bean} unwrap() {
        return bindable$target;
    }

    @Override
    public Object getPropertyValue(String propertyName) {
        switch (propertyName) {
<#list properties as prop>
            case "${prop.name}":
<#if prop.bindable || prop.observable??>
                return ${prop.getterName}();
<#else>
                return bindable$target.${prop.getterName}();
</#if>
</#list>
            default:
                throw new IllegalArgumentException("Unknown property: " + propertyName);
        }
    }

    public static Class<?> bindablePropertyType(String propertyPath) {
        int dot = propertyPath.indexOf('.');
        String head = dot < 0 ? propertyPath : propertyPath.substring(0, dot);
        switch (head) {
<#list properties as prop>
            case "${prop.name}":
<#if prop.bindable>
                return dot < 0 ? ${prop.typeLiteral?no_esc}.class
                    : ${prop.proxyType?no_esc}.bindablePropertyType(propertyPath.substring(dot + 1));
<#else>
                return dot < 0 ? ${prop.typeLiteral?no_esc}.class : null;
</#if>
</#list>
            default:
                return null;
        }
    }

    @Override
    public Class<?> getPropertyType(String propertyPath) {
        return bindablePropertyType(propertyPath);
    }

    public static io.crysknife.ui.databinding.api.Converter<?, ?> bindableDefaultConverter(String propertyPath) {
        int dot = propertyPath.indexOf('.');
        String head = dot < 0 ? propertyPath : propertyPath.substring(0, dot);
        switch (head) {
<#list properties as prop>
<#if prop.bindable>
            case "${prop.name}":
                return dot < 0 ? null : ${prop.proxyType?no_esc}.bindableDefaultConverter(propertyPath.substring(dot + 1));
<#elseif prop.defaultConverter??>
            case "${prop.name}":
                return dot < 0 ? ${prop.defaultConverter?no_esc} : null;
</#if>
</#list>
            default:
                return null;
        }
    }

    @Override
    public io.crysknife.ui.databinding.api.Converter<?, ?> getDefaultConverter(String propertyPath) {
        return bindableDefaultConverter(propertyPath);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void setPropertyValue(String propertyName, Object value) {
        switch (propertyName) {
<#list properties as prop>
            case "${prop.name}":
                this.set${prop.capitalizedName}((${prop.type?no_esc}) value);
                break;
</#list>
            default:
                throw new IllegalArgumentException("Unknown property: " + propertyName);
        }
    }
}
