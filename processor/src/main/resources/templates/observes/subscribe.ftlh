<#if isDependent>
beanManager.lookupBean(EventManager.class).getInstance().getRegistry().subscribeWeakly(${target}.class, instance, _event_ -> _event_ instanceof ${instanceOf}, ${qualifiers?no_esc}, ${priority}, (_owner_, _event_) -> ${consumer}((${bean}) _owner_, _event_));
<#else>
beanManager.lookupBean(EventManager.class).getInstance().getRegistry().subscribe(${target}.class, instance, _event_ -> _event_ instanceof ${instanceOf}, ${qualifiers?no_esc}, ${priority}, ${consumer});
</#if>
