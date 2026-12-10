/*
 * Copyright © 2020 Treblereel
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

package io.crysknife.ui.templates.generator.events;

import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Types;

import io.crysknife.exception.UnableToCompleteException;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.ui.templates.client.annotation.EventHandler;
import io.crysknife.ui.templates.client.annotation.ForEvent;
import io.crysknife.validation.Check;
import io.crysknife.validation.Validator;


/**
 * Checks of an {@code @EventHandler} method. Every check guards itself, since checks run in no
 * particular order and each one reports its own error.
 */
public class EventHandlerValidator extends Validator<ExecutableElement> {

    public EventHandlerValidator(IOCContext context) {
        super(context);
        TypeMirror event = context.getGenerationContext().getElements()
                .getTypeElement(elemental2.dom.Event.class.getCanonicalName()).asType();
        Types types = context.getGenerationContext().getTypes();

        addCheck(new Check<ExecutableElement>() {
            @Override
            public void check(ExecutableElement method) throws UnableToCompleteException {
                if (method.getModifiers().contains(Modifier.STATIC)) {
                    log(method, "@%s method must not be static", EventHandler.class.getSimpleName());
                }
            }
        });
        addCheck(new Check<ExecutableElement>() {
            @Override
            public void check(ExecutableElement method) throws UnableToCompleteException {
                if (!method.getReturnType().getKind().equals(TypeKind.VOID)) {
                    log(method, "@%s method must have no return type", EventHandler.class.getSimpleName());
                }
            }
        });
        addCheck(new Check<ExecutableElement>() {
            @Override
            public void check(ExecutableElement method) throws UnableToCompleteException {
                if (method.getParameters().size() != 1) {
                    log(method, "@%s method must have one parameter", EventHandler.class.getSimpleName());
                }
            }
        });
        addCheck(new Check<ExecutableElement>() {
            @Override
            public void check(ExecutableElement method) throws UnableToCompleteException {
                if (method.getParameters().size() != 1) {
                    return;
                }
                TypeMirror parameter = method.getParameters().get(0).asType();
                if (parameter.getKind() != TypeKind.DECLARED
                        || !types.isAssignable(types.erasure(parameter), event)) {
                    log(method, "The parameter of an @%s method must be an elemental2.dom.Event",
                            EventHandler.class.getSimpleName());
                }
            }
        });
        addCheck(new Check<ExecutableElement>() {
            @Override
            public void check(ExecutableElement method) throws UnableToCompleteException {
                if (method.getParameters().size() == 1
                        && method.getParameters().get(0).getAnnotation(ForEvent.class) == null) {
                    log(method, "The parameter of an @%s method must be annotated with @%s",
                            EventHandler.class.getSimpleName(), ForEvent.class.getSimpleName());
                }
            }
        });
    }
}
