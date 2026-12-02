<#if isDependent>
beanManager.lookupBean(EventManager.class).getInstance().getRegistry().subscribe(${target}.class, instance, _event_ -> _event_ instanceof ${instanceOf}, _event_ -> {
    ${call?no_esc}    });
<#else>
beanManager.lookupBean(EventManager.class).getInstance().getRegistry().subscribe(${target}.class, this, _event_ -> _event_ instanceof ${instanceOf}, ${consumer});
</#if>
