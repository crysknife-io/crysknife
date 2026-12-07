<#-- the instance's own subscription; the factory's lazy one stays, so that the next event creates the bean again -->
beanManager.lookupBean(EventManager.class).getInstance().getRegistry().unsubscribe(${target}.class, instance);
