package ${package};

import java.util.function.BiConsumer;

import io.crysknife.ui.databinding.internal.BindableProxy;
import io.crysknife.ui.databinding.internal.BindingAgent;

public class ${proxy} extends ${bean} implements BindableProxy<${bean}> {

    private ${bean} target;
    private final BindingAgent agent;

<#list properties as prop>
<#if prop.bindable>
    private ${prop.proxyType?no_esc} _proxy_${prop.name};
</#if>
<#if prop.list>
    @SuppressWarnings({"unchecked", "rawtypes"})
    private io.crysknife.ui.databinding.internal.ObservableList _observable_${prop.name};
</#if>
</#list>

    public ${proxy}() {
        this.target = new ${bean}();
        this.agent = new BindingAgent(this, createPropertySetter());
    }

    public ${proxy}(${bean} target) {
        this.target = target;
        this.agent = new BindingAgent(this, createPropertySetter());
    }

    private BiConsumer<String, Object> createPropertySetter() {
        return (property, value) -> setPropertyValue(property, value);
    }

<#list properties as prop>
<#if prop.bindable>
    @Override
    public ${prop.type?no_esc} ${prop.getterName}() {
        ${prop.type?no_esc} raw = target.${prop.getterName}();
        if (raw == null) return null;
        if (_proxy_${prop.name} == null || _proxy_${prop.name}.unwrap() != raw) {
            _proxy_${prop.name} = new ${prop.proxyType?no_esc}(raw);
        }
        return _proxy_${prop.name};
    }

    @Override
    @SuppressWarnings("unchecked")
    public void set${prop.capitalizedName}(${prop.type?no_esc} value) {
        if (value instanceof BindableProxy) {
            value = (${prop.type?no_esc}) ((BindableProxy<?>) value).unwrap();
        }
        ${prop.type?no_esc} oldValue = target.${prop.getterName}();
        target.set${prop.capitalizedName}(value);
        if (oldValue != value) {
            _proxy_${prop.name} = null;
            agent.onPropertyChanged(this, "${prop.name}", oldValue, value);
        }
    }

<#elseif prop.list>
    @Override
    @SuppressWarnings({"unchecked", "rawtypes"})
    public ${prop.type?no_esc} ${prop.getterName}() {
        ${prop.type?no_esc} raw = target.${prop.getterName}();
        if (raw == null) return null;
        if (_observable_${prop.name} == null) {
            _observable_${prop.name} = new io.crysknife.ui.databinding.internal.ObservableList(
                raw, "${prop.name}", (java.util.function.Consumer<String>) propName -> agent.onCollectionChanged(propName));
        }
        return _observable_${prop.name};
    }

    @Override
    public void set${prop.capitalizedName}(${prop.type?no_esc} value) {
        ${prop.type?no_esc} oldValue = target.${prop.getterName}();
        target.set${prop.capitalizedName}(value);
        if (oldValue != value) {
            _observable_${prop.name} = null;
            agent.onPropertyChanged(this, "${prop.name}", oldValue, value);
        }
    }

<#else>
    @Override
    public ${prop.type?no_esc} ${prop.getterName}() {
        return target.${prop.getterName}();
    }

    @Override
    public void set${prop.capitalizedName}(${prop.type?no_esc} value) {
        ${prop.type?no_esc} oldValue = target.${prop.getterName}();
        target.set${prop.capitalizedName}(value);
        if (!java.util.Objects.equals(oldValue, value)) {
            agent.onPropertyChanged(this, "${prop.name}", oldValue, value);
        }
    }

</#if>
</#list>

    @Override
    public void setTarget(${bean} target) {
        this.target = target;
<#list properties as prop>
<#if prop.bindable>
        _proxy_${prop.name} = null;
</#if>
<#if prop.list>
        _observable_${prop.name} = null;
</#if>
</#list>
    }

    @Override
    public ${bean} unwrap() {
        return target;
    }

    @Override
    public BindingAgent getBindingAgent() {
        return agent;
    }

    @Override
    public Object getPropertyValue(String propertyName) {
        switch (propertyName) {
<#list properties as prop>
            case "${prop.name}":
<#if prop.bindable || prop.list>
                return ${prop.getterName}();
<#else>
                return target.${prop.getterName}();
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
