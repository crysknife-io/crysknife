<#ftl auto_esc=false>
<#-- Values are printed into Java source, not HTML: no HTML escaping. Strings are Java-escaped by the generator; css and html are whole Java expressions. -->
<#if initRootElement>
@jsinterop.annotations.JsFunction
    private interface HTMLElementAccessor {
        elemental2.dom.HTMLElement getElement();
    }
</#if>
    private final EventHandlerRegistration eventHandlerRegistration = new EventHandlerRegistration();

    private static boolean isInjected = false;
<#if html??>

    // the template HTML is a compile-time constant: parsed once, cloned for every instance
    private static io.crysknife.ui.common.client.CompiledTemplate compiledTemplate;
</#if>

    private void setAndInitTemplate(${bean} instance, Interceptor interceptor) {
<#if css??>
        if (!isInjected) {
          StyleInjector.fromString(${css}).inject();
          isInjected = true;
        }
</#if>
<#if initRootElement>
        elemental2.core.Reflect.set(instance, "__root_element__", elemental2.dom.DomGlobal.document.createElement("${rootTag}"));
        interceptor.addGetMethodInterceptor(Reflect.objectProperty("${rootElementPropertyName}", instance), new java.util.function.BiFunction<Object, String, Object>() {
                @Override
                public Object apply(Object o, String s) {
                    return new HTMLElementAccessor() {
                    @Override
                    public elemental2.dom.HTMLElement getElement() {
                        return (elemental2.dom.HTMLElement) elemental2.core.Reflect.get(instance, "__root_element__");
                        }
                    };
                }
        });
</#if>
<#list attributes as attribute>
       instance.getElement().setAttribute("${attribute.name}", "${attribute.value}");
</#list>
<#if html??>
       if (compiledTemplate == null) {
           compiledTemplate = io.crysknife.ui.common.client.CompiledTemplate.compile(${html});
       }
       compiledTemplate.renderInto(instance.getElement());
</#if>
<#if i18n?has_content>
       // translated in the fresh template copy, before nested components come in
<#list i18n as statement>
       ${statement}
</#list>
</#if>
<#if elements?has_content>
       // resolved before any replacement, so nested components cannot shadow outer data fields
       elemental2.dom.Element[] _targets = TemplateUtil.resolveAll(instance.getElement()<#list elements as element>, "${element.name}"</#list>);
</#if>
<#list elements as element>
       if (Js.asPropertyMap(instance).get(Reflect.objectProperty("${element.mangledName}", instance)) == null) {
           Js.asPropertyMap(instance).set(Reflect.objectProperty("${element.mangledName}", instance), _targets[${element?index}]);
       } else {
<#if element.elementoIsElement>
           elemental2.dom.Element _new = (elemental2.dom.Element) ((${element.element}) Js.asPropertyMap(instance).get(Reflect.objectProperty("${element.mangledName}", instance))).element();
<#elseif element.isElement>
           elemental2.dom.Element _new = ((io.crysknife.client.IsElement) Js.asPropertyMap(instance).get(Reflect.objectProperty("${element.mangledName}", instance))).getElement();
<#else>
           elemental2.dom.Element _new = (${element.element}) Js.asPropertyMap(instance).get(Reflect.objectProperty("${element.mangledName}", instance));
</#if>
<#if element.useBean>
           TemplateUtil.replaceElementUseBean(_targets[${element?index}], _new);
<#else>
           TemplateUtil.replaceElement(_targets[${element?index}], _new);
</#if>
       }
<#if element.roles?has_content>
       {
           io.crysknife.ui.security.SecurityContext _secCtx = (io.crysknife.ui.security.SecurityContext) beanManager.lookupBean(io.crysknife.ui.security.SecurityContext.class).getInstance();
           Object _field = Js.asPropertyMap(instance).get(Reflect.objectProperty("${element.mangledName}", instance));
<#if element.elementoIsElement>
           elemental2.dom.Element _el = _field == null ? null : Js.uncheckedCast(((${element.element}) _field).element());
<#elseif element.isElement>
           elemental2.dom.Element _el = _field == null ? null : Js.uncheckedCast(((io.crysknife.client.IsElement) _field).getElement());
<#else>
           elemental2.dom.Element _el = Js.uncheckedCast(_field);
</#if>
           if (_el != null) {
               // the SecurityContext outlives the bean: its guard holds the element weakly and
               // unsubscribes once the element is gone, so a bean that is never destroyed is not kept
               io.crysknife.client.internal.weak.WeakReference<elemental2.dom.Element> _elRef = new io.crysknife.client.internal.weak.WeakReference<>(_el);
               Runnable[] _guard = new Runnable[1];
               // the inline display the element had when the guard hid it, restored when shown
               String[] _display = new String[1];
               _guard[0] = () -> {
                   elemental2.dom.Element _target = _elRef.get();
                   if (_target == null) {
                       _secCtx.removeChangeListener(_guard[0]);
                       return;
                   }
                   // HTML and SVG elements both have style; elemental2 declares it on HTMLElement only
                   elemental2.dom.HTMLElement _styled = Js.uncheckedCast(_target);
                   boolean _allowed = _secCtx.isUserInAllRoles(<#list element.roles as role>"${role}"<#if role?has_next>, </#if></#list>);
                   if (!_allowed && _display[0] == null) {
                       _display[0] = _styled.style.display;
                       _styled.style.display = "none";
                   } else if (_allowed && _display[0] != null) {
                       _styled.style.display = _display[0];
                       _display[0] = null;
                   }
               };
               _guard[0].run();
               _secCtx.addChangeListener(_guard[0]);
               eventHandlerRegistration.onClear(instance, () -> _secCtx.removeChangeListener(_guard[0]));
           }
       }
</#if>
</#list>

<#list events as event>
    <#list event.eventTypes as type>
    <#if event.rootBound>
       eventHandlerRegistration.add(instance, new EventHandlerHolder("${type}", instance.getElement(), (e) -> {
    <#elseif event.elementoIsElement>
       eventHandlerRegistration.add(instance, new EventHandlerHolder("${type}", (elemental2.dom.Element) ((org.jboss.elemento.IsElement) Js.asPropertyMap(instance).get(Reflect.objectProperty("${event.mangleName}", instance))).element(), (e) -> {
    <#elseif event.isElement>
       eventHandlerRegistration.add(instance, new EventHandlerHolder("${type}", ((io.crysknife.client.IsElement) Js.asPropertyMap(instance).get(Reflect.objectProperty("${event.mangleName}", instance))).getElement(), (e) -> {
    <#else>
       eventHandlerRegistration.add(instance, new EventHandlerHolder("${type}", ((elemental2.dom.Element) Js.asPropertyMap(instance).get(Reflect.objectProperty("${event.mangleName}", instance))), (e) -> {
    </#if>
           ${event.call}
       }));
    </#list>
</#list>
    }
